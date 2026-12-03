package com.hc05.companion.core.ai.runtime

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI

data class OllamaChatMessage(
    val role: String,
    val content: String
)

enum class OllamaErrorKind {
    DISABLED,
    INVALID_ENDPOINT,
    CONNECTION_FAILED,
    TIMEOUT,
    MODEL_NOT_FOUND,
    HTTP_ERROR,
    EMPTY_RESPONSE,
    INVALID_PAYLOAD
}

class OllamaTransportException(
    val kind: OllamaErrorKind,
    override val message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

interface OllamaTransport {
    suspend fun checkModelAvailable(config: OllamaConfig): Boolean
    suspend fun sendChat(config: OllamaConfig, messages: List<OllamaChatMessage>): String
}

/**
 * Dependency-free [HttpURLConnection] Ollama client using strict UTF-8 encoding
 * and coroutine cancellation hooks that immediately disconnect open sockets.
 */
class HttpUrlConnectionOllamaTransport : OllamaTransport {

    override suspend fun checkModelAvailable(config: OllamaConfig): Boolean = withContext(Dispatchers.IO) {
        validateConfig(config)
        val endpoint = "${config.normalizedBaseUrl()}/api/tags"
        val connection = (URI.create(endpoint).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = config.healthCheckTimeoutMs
            readTimeout = config.healthCheckTimeoutMs
            setRequestProperty("Accept", "application/json")
        }
        val handle = coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { connection.disconnect() }
            }
        }
        try {
            coroutineContext.ensureActive()
            val code = connection.responseCode
            val body = readUtf8Body(connection, isError = code !in 200..299)
            if (code !in 200..299) {
                throw OllamaTransportException(
                    OllamaErrorKind.HTTP_ERROR,
                    "Ollama health check failed (HTTP $code): $body"
                )
            }
            OllamaJsonCodec.decodeTagsContainsModel(body, config.modelId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ste: SocketTimeoutException) {
            throw OllamaTransportException(
                OllamaErrorKind.TIMEOUT,
                "Timed out connecting to ${config.normalizedBaseUrl()}",
                ste
            )
        } catch (ioe: IOException) {
            coroutineContext.ensureActive()
            throw OllamaTransportException(
                OllamaErrorKind.CONNECTION_FAILED,
                "Could not reach ${config.normalizedBaseUrl()}: ${ioe.message}",
                ioe
            )
        } finally {
            handle?.dispose()
            runCatching { connection.disconnect() }
        }
    }

    override suspend fun sendChat(
        config: OllamaConfig,
        messages: List<OllamaChatMessage>
    ): String = withContext(Dispatchers.IO) {
        validateConfig(config)
        val endpoint = "${config.normalizedBaseUrl()}/api/chat"
        val payloadBytes = OllamaJsonCodec.encodeChatRequest(
            model = config.modelId.trim(),
            messages = messages,
            disableThinking = config.disableThinking,
            temperature = config.temperature,
            maxTokens = config.maxTokens
        ).toByteArray(Charsets.UTF_8)

        val connection = (URI.create(endpoint).toURL().openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = config.connectTimeoutMs
            readTimeout = config.readTimeoutMs
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json; charset=utf-8")
            setFixedLengthStreamingMode(payloadBytes.size)
        }
        val handle = coroutineContext[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { connection.disconnect() }
            }
        }
        try {
            coroutineContext.ensureActive()
            connection.outputStream.use { out ->
                out.write(payloadBytes)
                out.flush()
            }
            coroutineContext.ensureActive()
            val code = connection.responseCode
            val body = readUtf8Body(connection, isError = code !in 200..299)
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                throw OllamaTransportException(
                    OllamaErrorKind.MODEL_NOT_FOUND,
                    "Model ${config.modelId} was not found on Ollama ($body)"
                )
            }
            if (code !in 200..299) {
                throw OllamaTransportException(
                    OllamaErrorKind.HTTP_ERROR,
                    "Ollama returned HTTP $code: $body"
                )
            }
            OllamaJsonCodec.decodeChatContent(body)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ote: OllamaTransportException) {
            throw ote
        } catch (ste: SocketTimeoutException) {
            throw OllamaTransportException(
                OllamaErrorKind.TIMEOUT,
                "Ollama request timed out after ${config.readTimeoutMs}ms",
                ste
            )
        } catch (ioe: IOException) {
            coroutineContext.ensureActive()
            throw OllamaTransportException(
                OllamaErrorKind.CONNECTION_FAILED,
                "Connection error talking to ${config.normalizedBaseUrl()}: ${ioe.message}",
                ioe
            )
        } finally {
            handle?.dispose()
            runCatching { connection.disconnect() }
        }
    }

    private fun validateConfig(config: OllamaConfig) {
        if (!config.enabled) {
            throw OllamaTransportException(
                OllamaErrorKind.DISABLED,
                "Debug Ollama inference is disabled."
            )
        }
        if (!config.isEndpointAllowed()) {
            throw OllamaTransportException(
                OllamaErrorKind.INVALID_ENDPOINT,
                "Endpoint must use http/https targeting local/private host only."
            )
        }
        if (config.modelId.isBlank()) {
            throw OllamaTransportException(
                OllamaErrorKind.MODEL_NOT_FOUND,
                "Model identifier is blank."
            )
        }
    }

    private fun readUtf8Body(connection: HttpURLConnection, isError: Boolean): String {
        val stream = if (isError) connection.errorStream ?: connection.inputStream else connection.inputStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }
}
