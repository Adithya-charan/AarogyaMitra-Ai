package com.hc05.companion.core.ai.nativeengine

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.DigestInputStream
import java.security.MessageDigest

enum class InstallPhase {
    CHECKING_STORAGE,
    COPYING_AND_HASHING,
    VERIFYING_RUNTIME
}

enum class ModelInstallError {
    INSUFFICIENT_STORAGE,
    CORRUPTED_FILE,
    INCOMPATIBLE_MODEL,
    IO_ERROR
}

sealed interface ModelInstallState {
    data object NotInstalled : ModelInstallState
    data object Checking : ModelInstallState
    data class Installing(
        val progress: Float,
        val phase: InstallPhase
    ) : ModelInstallState
    data class Installed(
        val modelName: String,
        val filePath: String,
        val sizeBytes: Long,
        val sha256Hex: String
    ) : ModelInstallState
    data class Failed(
        val reason: ModelInstallError,
        val detail: String
    ) : ModelInstallState
}

/**
 * Manages offline model installation, SHA-256 verification, storage checks,
 * persistent storage under `filesDir/models/`, and automatic detection on launch.
 */
class LocalModelInstaller(
    context: Context,
    private val liteRtEngine: LiteRtLmInferenceEngine,
    private val modelSpec: TrustedModelSpec = LocalModelCatalog.GEMMA_3_1B_IT_INT4
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val installMutex = Mutex()

    private val modelsDir: File
        get() = File(appContext.filesDir, "models").apply { mkdirs() }

    private val cacheDirPath: String
        get() = File(appContext.cacheDir, "litertlm").apply { mkdirs() }.absolutePath

    private val _installState = MutableStateFlow<ModelInstallState>(ModelInstallState.NotInstalled)
    val installState: StateFlow<ModelInstallState> = _installState.asStateFlow()

    /**
     * Automatically detects an already-installed or sideloaded model off the main thread,
     * verifies file size and SHA-256 integrity, and connects it to [liteRtEngine].
     */
    suspend fun detectAndLoadInstalledModel(): ModelInstallState = withContext(Dispatchers.IO) {
        installMutex.withLock {
            val persistentFile = File(modelsDir, modelSpec.fileName)
            if (persistentFile.exists() && persistentFile.isFile) {
                _installState.value = ModelInstallState.Checking
                return@withLock verifyAndInitializeExisting(persistentFile)
            }

            // Also check scoped external drop folder (`Android/data/<pkg>/files/models/<file>`)
            // so ADB or offline sideloaded weights install automatically into persistent storage.
            val sideloadDir = appContext.getExternalFilesDir(null)?.let { File(it, "models") }
            val sideloadFile = sideloadDir?.let { File(it, modelSpec.fileName) }
            if (sideloadFile != null && sideloadFile.exists() && sideloadFile.isFile) {
                val sidecarHash = readOptionalSidecarSha256(sideloadFile)
                val result = installFromStreamInternal(
                    sourceName = sideloadFile.name,
                    declaredSizeBytes = sideloadFile.length(),
                    expectedSha256Override = sidecarHash,
                    openStream = { FileInputStream(sideloadFile) }
                )
                if (result is ModelInstallState.Installed) {
                    runCatching { sideloadFile.delete() }
                }
                return@withLock result
            }

            _installState.value = ModelInstallState.NotInstalled
            ModelInstallState.NotInstalled
        }
    }

    /**
     * Imports a `.litertlm` model file selected offline via Android SAF (`OpenDocument`).
     */
    suspend fun installFromUri(uri: Uri): ModelInstallState = withContext(Dispatchers.IO) {
        installMutex.withLock {
            val meta = queryUriMetadata(uri)
            installFromStreamInternal(
                sourceName = meta.first,
                declaredSizeBytes = meta.second,
                expectedSha256Override = null,
                openStream = {
                    appContext.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Unable to open selected model URI.")
                }
            )
        }
    }

    suspend fun removeInstalledModel() = withContext(Dispatchers.IO) {
        installMutex.withLock {
            liteRtEngine.close()
            File(modelsDir, modelSpec.fileName).delete()
            File(modelsDir, ".staging_${modelSpec.fileName}.tmp").delete()
            prefs.edit().clear().apply()
            _installState.value = ModelInstallState.NotInstalled
        }
    }

    private suspend fun verifyAndInitializeExisting(file: File): ModelInstallState {
        val actualSize = file.length()
        if (!ModelIntegrityVerifier.isSizeValid(actualSize, modelSpec.expectedSizeBytes)) {
            file.delete()
            prefs.edit().clear().apply()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.CORRUPTED_FILE,
                detail = "Size mismatch: found $actualSize bytes, expected ${modelSpec.expectedSizeBytes} bytes."
            )
            _installState.value = failed
            return failed
        }

        val computedHash = computeSha256(file)
        val expectedHash = modelSpec.expectedSha256 ?: prefs.getString(KEY_SHA256, null)
        if (expectedHash != null && !computedHash.equals(expectedHash, ignoreCase = true)) {
            file.delete()
            prefs.edit().clear().apply()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.CORRUPTED_FILE,
                detail = "SHA-256 verification failed for installed model."
            )
            _installState.value = failed
            return failed
        }

        _installState.value = ModelInstallState.Installing(0.95f, InstallPhase.VERIFYING_RUNTIME)
        val initialized = liteRtEngine.initialize(file.absolutePath, cacheDirPath)
        if (!initialized) {
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.INCOMPATIBLE_MODEL,
                detail = "LiteRT-LM CPU engine rejected ${file.name}."
            )
            _installState.value = failed
            return failed
        }

        saveManifest(file, actualSize, computedHash)
        val installed = ModelInstallState.Installed(
            modelName = modelSpec.displayName,
            filePath = file.absolutePath,
            sizeBytes = actualSize,
            sha256Hex = computedHash
        )
        _installState.value = installed
        return installed
    }

    private suspend fun installFromStreamInternal(
        sourceName: String?,
        declaredSizeBytes: Long?,
        expectedSha256Override: String?,
        openStream: () -> InputStream
    ): ModelInstallState {
        _installState.value = ModelInstallState.Installing(0f, InstallPhase.CHECKING_STORAGE)

        if (sourceName != null && !sourceName.endsWith(".litertlm", ignoreCase = true)) {
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.INCOMPATIBLE_MODEL,
                detail = "Expected ${modelSpec.fileName} (.litertlm format), got $sourceName."
            )
            _installState.value = failed
            return failed
        }

        val expectedSize = modelSpec.expectedSizeBytes
        val freeBytes = availableBytes(modelsDir)
        if (!ModelIntegrityVerifier.hasSufficientStorage(freeBytes, expectedSize)) {
            val neededMb = (expectedSize + STORAGE_SAFETY_MARGIN_BYTES) / (1024 * 1024)
            val freeMb = freeBytes / (1024 * 1024)
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.INSUFFICIENT_STORAGE,
                detail = "Need ${neededMb} MB free internal storage (only ${freeMb} MB available)."
            )
            _installState.value = failed
            return failed
        }

        if (declaredSizeBytes != null && declaredSizeBytes > 0L &&
            !ModelIntegrityVerifier.isSizeValid(declaredSizeBytes, expectedSize)
        ) {
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.CORRUPTED_FILE,
                detail = "Selected file size ($declaredSizeBytes bytes) does not match trusted model size ($expectedSize bytes)."
            )
            _installState.value = failed
            return failed
        }

        val stagingFile = File(modelsDir, ".staging_${modelSpec.fileName}.tmp")
        val targetFile = File(modelsDir, modelSpec.fileName)
        stagingFile.delete()

        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        var lastReportedProgress = 0f

        try {
            _installState.value = ModelInstallState.Installing(0.01f, InstallPhase.COPYING_AND_HASHING)
            openStream().use { rawIn ->
                DigestInputStream(rawIn, digest).use { hashedIn ->
                    FileOutputStream(stagingFile).use { out ->
                        val buffer = ByteArray(COPY_BUFFER_BYTES)
                        while (true) {
                            val read = hashedIn.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            copied += read
                            val p = (copied.toFloat() / expectedSize.toFloat()).coerceIn(0.01f, 0.90f)
                            if (p - lastReportedProgress >= 0.02f) {
                                lastReportedProgress = p
                                _installState.value = ModelInstallState.Installing(
                                    progress = p,
                                    phase = InstallPhase.COPYING_AND_HASHING
                                )
                            }
                        }
                        out.flush()
                    }
                }
            }
        } catch (ce: CancellationException) {
            stagingFile.delete()
            _installState.value = ModelInstallState.NotInstalled
            throw ce
        } catch (t: Throwable) {
            stagingFile.delete()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.IO_ERROR,
                detail = t.message ?: "Failed while copying model file."
            )
            _installState.value = failed
            return failed
        }

        if (!ModelIntegrityVerifier.isSizeValid(copied, expectedSize)) {
            stagingFile.delete()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.CORRUPTED_FILE,
                detail = "Copied $copied bytes, expected $expectedSize bytes."
            )
            _installState.value = failed
            return failed
        }

        val sha256Hex = digest.digest().toHexString()
        val expectedHash = expectedSha256Override ?: modelSpec.expectedSha256
        if (expectedHash != null && !sha256Hex.equals(expectedHash, ignoreCase = true)) {
            stagingFile.delete()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.CORRUPTED_FILE,
                detail = "SHA-256 checksum mismatch."
            )
            _installState.value = failed
            return failed
        }

        liteRtEngine.close()
        targetFile.delete()
        if (!stagingFile.renameTo(targetFile)) {
            stagingFile.delete()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.IO_ERROR,
                detail = "Could not move model into persistent storage."
            )
            _installState.value = failed
            return failed
        }

        _installState.value = ModelInstallState.Installing(0.95f, InstallPhase.VERIFYING_RUNTIME)
        val initialized = liteRtEngine.initialize(targetFile.absolutePath, cacheDirPath)
        if (!initialized) {
            targetFile.delete()
            prefs.edit().clear().apply()
            val failed = ModelInstallState.Failed(
                reason = ModelInstallError.INCOMPATIBLE_MODEL,
                detail = "LiteRT-LM CPU engine failed to open ${targetFile.name}."
            )
            _installState.value = failed
            return failed
        }

        saveManifest(targetFile, copied, sha256Hex)
        val installed = ModelInstallState.Installed(
            modelName = modelSpec.displayName,
            filePath = targetFile.absolutePath,
            sizeBytes = copied,
            sha256Hex = sha256Hex
        )
        _installState.value = installed
        return installed
    }

    private fun saveManifest(file: File, sizeBytes: Long, sha256Hex: String) {
        prefs.edit()
            .putString(KEY_FILE_NAME, file.name)
            .putString(KEY_FILE_PATH, file.absolutePath)
            .putLong(KEY_SIZE_BYTES, sizeBytes)
            .putString(KEY_SHA256, sha256Hex)
            .putLong(KEY_VERIFIED_AT, System.currentTimeMillis())
            .apply()
    }

    private fun queryUriMetadata(uri: Uri): Pair<String?, Long?> {
        var name: String? = null
        var size: Long? = null
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return name to size
    }

    private fun readOptionalSidecarSha256(modelFile: File): String? {
        val sidecar = File(modelFile.parentFile, "${modelFile.name}.sha256")
        if (!sidecar.exists() || !sidecar.isFile) return null
        val token = runCatching { sidecar.readText().trim().split(Regex("\\s+")).firstOrNull() }.getOrNull()
        return token?.takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F' } }
    }

    private fun availableBytes(dir: File): Long {
        val stat = StatFs(dir.absolutePath)
        return stat.availableBytes
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(COPY_BUFFER_BYTES)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String =
        joinToString("") { "%02x".format(it) }

    companion object {
        internal const val STORAGE_SAFETY_MARGIN_BYTES = 128L * 1024L * 1024L
        private const val COPY_BUFFER_BYTES = 64 * 1024
        private const val PREFS_NAME = "hc05_local_model_manifest"
        private const val KEY_FILE_NAME = "file_name"
        private const val KEY_FILE_PATH = "file_path"
        private const val KEY_SIZE_BYTES = "size_bytes"
        private const val KEY_SHA256 = "sha256_hex"
        private const val KEY_VERIFIED_AT = "verified_at_ms"
    }
}

object ModelIntegrityVerifier {
    fun isSizeValid(actualBytes: Long, expectedBytes: Long): Boolean =
        actualBytes > 0L && actualBytes == expectedBytes

    fun hasSufficientStorage(availableBytes: Long, requiredModelBytes: Long): Boolean =
        availableBytes >= (requiredModelBytes + LocalModelInstaller.STORAGE_SAFETY_MARGIN_BYTES)
}
