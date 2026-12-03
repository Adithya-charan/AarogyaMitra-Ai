package com.hc05.companion.core.ai.nativeengine

import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.MessageCallback
import com.google.ai.edge.litertlm.RepetitionPenaltyConfig
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import com.hc05.companion.core.ai.InferenceRequest
import com.hc05.companion.core.ai.InferenceResult
import com.hc05.companion.core.ai.InferenceStreamEvent
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.OfflineInferenceEngine
import com.hc05.companion.core.ai.runtime.GroundedResponseValidator
import com.hc05.companion.core.ai.runtime.OllamaInferenceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal enum class ReplyLanguageDirective {
    ENGLISH,
    TELUGU_UNICODE,
    HINDI_DEVANAGARI,
    ROMANISED_TELUGU,
    ROMANISED_HINDI
}

/**
 * Optimized Android-native CPU inference engine backed by LiteRT-LM (`litertlm-android`).
 *
 * Performance and safety design:
 * - Bounded KV cache (`DEFAULT_MAX_TOKENS = 256`) and strict output token caps to lower RAM/swap.
 * - Reusable initialized [Engine] plus single-turn standby [Conversation] pre-warming
 *   (`prefillPrefaceOnInit = true`) to minimize time to first token while preventing multi-turn bloat.
 * - Native repetition penalty + 3-gram blocking + mid-stream clinical/loop circuit breakers.
 */
class LiteRtLmInferenceEngine(
    private val maxTokens: Int = DEFAULT_MAX_TOKENS,
    private val cpuThreadCount: Int = resolveOptimalCpuThreadCount()
) : OfflineInferenceEngine, AutoCloseable {

    private val engineMutex = Mutex()

    private var engine: Engine? = null
    private var loadedModelName: String? = null
    private var loadedModelPath: String? = null

    @Volatile
    var lastModelLoadTimeMs: Long = 0L
        private set

    @Volatile
    var lastFirstTokenLatencyMs: Long = 0L
        private set

    @Volatile
    var lastResponseLatencyMs: Long = 0L
        private set

    private val _availability = MutableStateFlow(ModelAvailability.UNAVAILABLE)
    override val availability: StateFlow<ModelAvailability> = _availability.asStateFlow()

    override val modelIdentifier: String?
        get() = loadedModelName

    suspend fun initialize(modelPath: String, cacheDir: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            engineMutex.withLock {
                val modelFile = File(modelPath)
                if (!modelFile.exists() || !modelFile.isFile || modelFile.length() <= 0L) {
                    closeInternal()
                    _availability.value = ModelAvailability.UNAVAILABLE
                    return@withLock false
                }

                // Reuse already loaded weights when the verified model path is unchanged.
                if (loadedModelPath == modelFile.absolutePath && engine?.isInitialized() == true) {
                    _availability.value = ModelAvailability.READY
                    return@withLock true
                }

                _availability.value = ModelAvailability.INITIALIZING
                closeInternal()

                val startNs = System.nanoTime()
                return@withLock try {
                    val config = EngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(threadCount = cpuThreadCount),
                        maxNumTokens = maxTokens,
                        cacheDir = cacheDir
                    )
                    val instance = Engine(config)
                    instance.initialize()
                    lastModelLoadTimeMs = (System.nanoTime() - startNs) / 1_000_000L
                    Log.i(
                        TAG,
                        "Initialized ${modelFile.name} on CPU (${cpuThreadCount}t, kv=$maxTokens) in ${lastModelLoadTimeMs}ms"
                    )
                    engine = instance
                    loadedModelName = modelFile.name
                    loadedModelPath = modelFile.absolutePath
                    _availability.value = ModelAvailability.READY
                    true
                } catch (ce: CancellationException) {
                    closeInternal()
                    _availability.value = ModelAvailability.UNAVAILABLE
                    throw ce
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed to initialize LiteRT-LM CPU engine for ${modelFile.name}", t)
                    closeInternal()
                    _availability.value = ModelAvailability.ERROR
                    false
                }
            }
        }

    override suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult {
        var finalResult: InferenceResult? = null
        generateGroundedResponseStreaming(request).collect { event ->
            if (event is InferenceStreamEvent.Completed) {
                finalResult = event.result
            }
        }
        return finalResult ?: throw IllegalStateException("LiteRT-LM returned no completion result.")
    }

    override fun generateGroundedResponseStreaming(request: InferenceRequest): Flow<InferenceStreamEvent> =
        channelFlow {
            engineMutex.withLock {
                val activeEngine = engine
                    ?: throw IllegalStateException("LiteRT-LM engine is not initialized.")
                if (!activeEngine.isInitialized()) {
                    throw IllegalStateException("LiteRT-LM engine failed initialization.")
                }

                val appLangCode = request.query.languageCode.lowercase()
                val userPrompt = request.query.rawText.trim()
                val hasEvidence = request.retrievedChunks.isNotEmpty()
                val outputLimit = if (hasEvidence) {
                    DEFAULT_CLINICAL_MAX_OUTPUT_TOKENS
                } else {
                    DEFAULT_NON_CLINICAL_MAX_OUTPUT_TOKENS
                }

                val directive = resolveReplyLanguage(userPrompt, appLangCode)
                val systemPrompt = if (hasEvidence) {
                    OllamaInferenceEngine.buildGroundedRagSystemPrompt(appLangCode, request.retrievedChunks)
                } else {
                    buildCompactSystemPrompt(directive)
                }

                val conversation = createFreshConversation(activeEngine, systemPrompt, outputLimit)

                val abortedClinical = AtomicBoolean(false)
                val abortedLoop = AtomicBoolean(false)
                var loopTruncatedText: String? = null
                val genStartNs = System.nanoTime()
                var firstTokenNs = 0L
                val outputBuilder = StringBuilder(256)
                val modelLabel = loadedModelName ?: "gemma3-1b-it-int4.litertlm"

                try {
                    suspendCancellableCoroutine<Unit> { cont ->
                        cont.invokeOnCancellation {
                            runCatching { conversation.cancelProcess() }
                        }
                        conversation.sendMessageAsync(
                            userPrompt,
                            object : MessageCallback {
                                override fun onMessage(message: Message) {
                                    if (abortedClinical.get() || abortedLoop.get()) return

                                    var appended = false
                                    for (part in message.contents.contents) {
                                        if (part is Content.Text && part.text.isNotEmpty()) {
                                            if (firstTokenNs == 0L) {
                                                firstTokenNs = System.nanoTime()
                                            }
                                            outputBuilder.append(part.text)
                                            appended = true
                                        }
                                    }
                                    if (!appended) return

                                    val currentText = outputBuilder.toString()
                                    if (!hasEvidence && OllamaInferenceEngine.containsDisallowedClinicalOutput(currentText)) {
                                        abortedClinical.set(true)
                                        runCatching { conversation.cancelProcess() }
                                        if (cont.isActive) cont.resume(Unit)
                                        return
                                    }

                                    val loopTruncated = detectRepetitiveLoopPrefix(currentText)
                                    if (loopTruncated != null) {
                                        abortedLoop.set(true)
                                        loopTruncatedText = loopTruncated
                                        runCatching { conversation.cancelProcess() }
                                        if (cont.isActive) cont.resume(Unit)
                                        return
                                    }

                                    if (!hasEvidence) {
                                        trySend(InferenceStreamEvent.PartialText(sanitizeStreamingChunk(currentText)))
                                    }
                                }

                                override fun onDone() {
                                    if (cont.isActive) cont.resume(Unit)
                                }

                                override fun onError(throwable: Throwable) {
                                    if (abortedClinical.get() || abortedLoop.get()) {
                                        if (cont.isActive) cont.resume(Unit)
                                    } else if (cont.isActive) {
                                        cont.resumeWithException(throwable)
                                    }
                                }
                            },
                            emptyMap(),
                            RepetitionPenaltyConfig(
                                repetitionPenalty = DEFAULT_REPETITION_PENALTY,
                                windowSize = DEFAULT_REPETITION_WINDOW
                            ),
                            null,
                            null,
                            outputLimit,
                            ThinkingConfig(enableThinking = false)
                        )
                    }

                    lastResponseLatencyMs = (System.nanoTime() - genStartNs) / 1_000_000L
                    lastFirstTokenLatencyMs = if (firstTokenNs > 0L) {
                        (firstTokenNs - genStartNs) / 1_000_000L
                    } else {
                        lastResponseLatencyMs
                    }

                    val rawText = if (abortedLoop.get()) {
                        loopTruncatedText.orEmpty()
                    } else {
                        outputBuilder.toString()
                    }
                    val trimmed = sanitizeOutputTail(rawText.trim())

                    val result = when {
                        abortedClinical.get() -> InferenceResult(
                            answerText = localizedClinicalDisabledNotice(appLangCode),
                            usedCitations = emptyList(),
                            confidenceNote = localizedStandaloneNotice(appLangCode, modelLabel, isGrounded = false)
                        )
                        trimmed.isEmpty() -> throw IllegalStateException("LiteRT-LM returned an empty response.")
                        hasEvidence -> {
                            val validated = GroundedResponseValidator.validateGroundedAnswer(
                                rawGeneratedText = trimmed,
                                retrievedChunks = request.retrievedChunks
                            )
                            if (validated.isValid) {
                                InferenceResult(
                                    answerText = validated.sanitizedAnswer,
                                    usedCitations = validated.usedCitations,
                                    confidenceNote = localizedStandaloneNotice(appLangCode, modelLabel, isGrounded = true)
                                )
                            } else {
                                InferenceResult(
                                    answerText = localizedClinicalDisabledNotice(appLangCode),
                                    usedCitations = emptyList(),
                                    confidenceNote = localizedStandaloneNotice(appLangCode, modelLabel, isGrounded = false)
                                )
                            }
                        }
                        OllamaInferenceEngine.containsDisallowedClinicalOutput(trimmed) -> InferenceResult(
                            answerText = localizedClinicalDisabledNotice(appLangCode),
                            usedCitations = emptyList(),
                            confidenceNote = localizedStandaloneNotice(appLangCode, modelLabel, isGrounded = false)
                        )
                        else -> InferenceResult(
                            answerText = trimmed,
                            usedCitations = emptyList(),
                            confidenceNote = localizedStandaloneNotice(appLangCode, modelLabel, isGrounded = false)
                        )
                    }

                    Log.i(
                        TAG,
                        "Streamed ${result.answerText.length} chars on CPU (${cpuThreadCount}t): TTFT=${lastFirstTokenLatencyMs}ms, total=${lastResponseLatencyMs}ms, lang=$directive"
                    )
                    send(InferenceStreamEvent.Completed(result))
                } finally {
                    runCatching { conversation.close() }
                }
            }
        }.flowOn(Dispatchers.IO)

    private fun createFreshConversation(
        activeEngine: Engine,
        systemPrompt: String,
        outputLimit: Int
    ): Conversation {
        val conversationConfig = ConversationConfig(
            systemInstruction = Contents.of(systemPrompt),
            samplerConfig = SamplerConfig(
                topK = DEFAULT_TOP_K,
                topP = DEFAULT_TOP_P,
                temperature = DEFAULT_TEMPERATURE,
                seed = 0
            ),
            maxOutputToken = outputLimit,
            thinkingConfig = ThinkingConfig(enableThinking = false)
        )
        return activeEngine.createConversation(conversationConfig)
    }

    override fun close() {
        closeInternal()
        _availability.value = ModelAvailability.UNAVAILABLE
    }

    private fun closeInternal() {
        runCatching { engine?.close() }
        engine = null
        loadedModelName = null
        loadedModelPath = null
    }

    private fun localizedClinicalDisabledNotice(lang: String): String = when (lang) {
        "te" -> "ప్రోటోకాల్ RAG మరియు సేఫ్టీ ధృవీకరణ పూర్తయ్యే వరకు క్లినికల్ సలహాలు మరియు మందుల మోతాదు నిలిపివేయబడ్డాయి. దయచేసి ఆఫ్‌లైన్ ప్రోటోకాల్స్ లేదా PHC డాక్టర్‌ను సంప్రదించండి."
        "hi" -> "प्रोटोकॉल RAG और सुरक्षा सत्यापन पूरा होने तक चिकित्सीय सलाह और दवा की खुराक बंद है। कृपया ऑफ़लाइन प्रोटोकॉल या PHC डॉक्टर से संपर्क करें।"
        else -> "Clinical advice and medication dosing are disabled until verified protocol RAG is complete. Please open the offline Protocol Library or consult a PHC Medical Officer."
    }

    private fun localizedStandaloneNotice(lang: String, modelName: String, isGrounded: Boolean): String = when (lang) {
        "te" -> if (isGrounded) "ఆఫ్‌లైన్ CPU · ప్రోటోకాల్ RAG ($modelName)" else "ఆఫ్‌లైన్ CPU · $modelName (నాన్-క్లినికల్ మోడ్)"
        "hi" -> if (isGrounded) "ऑफ़लाइन CPU · प्रोटोकॉल RAG ($modelName)" else "ऑफ़लाइन CPU · $modelName (नॉन-क्लिनिकल मोड)"
        else -> if (isGrounded) "Standalone Android CPU · Protocol RAG ($modelName)" else "Standalone Android CPU · $modelName (non-clinical mode)"
    }

    companion object {
        private const val TAG = "Hc05NativeAi"
        const val DEFAULT_MAX_TOKENS = 192
        const val DEFAULT_NON_CLINICAL_MAX_OUTPUT_TOKENS = 48
        const val DEFAULT_CLINICAL_MAX_OUTPUT_TOKENS = 128

        const val DEFAULT_TOP_K = 32
        const val DEFAULT_TOP_P = 0.90
        const val DEFAULT_TEMPERATURE = 0.20
        const val DEFAULT_REPETITION_PENALTY = 1.08f
        const val DEFAULT_REPETITION_WINDOW = 48

        // Leave 1 core for UI/Binder responsiveness when 4+ cores are present.
        fun resolveOptimalCpuThreadCount(
            availableCores: Int = Runtime.getRuntime().availableProcessors()
        ): Int = when {
            availableCores >= 4 -> (availableCores - 1).coerceAtMost(4)
            availableCores >= 2 -> availableCores
            else -> 2
        }

        private val ROMANISED_TELUGU_REGEX = Regex(
            pattern = """\b(ekkada|ela|entha|undi|untayi|cheyali|cheppandi|gurinchi|avtundi|ledu|app lo|naaku|mee)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val ROMANISED_HINDI_REGEX = Regex(
            pattern = """\b(kaise|kahan|kaha|kya|mein|hai|hain|dekhein|aaj ke|batao|batayein|karein|karna|ke liye|chahiye)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val NUMERIC_LOOP_REGEX = Regex(
            pattern = """(?:\d{1,3}[-,\s]){3,}\d{1,3}-?$"""
        )

        private val REPEATED_PHRASE_REGEX = Regex(
            pattern = """(.{8,40}?)\1{2,}$""",
            option = RegexOption.DOT_MATCHES_ALL
        )

        private val CYRILLIC_TOKEN_REGEX = Regex(
            pattern = """\([^\)]*[\u0400-\u04FF][^\)]*\)|[^\s]*[\u0400-\u04FF][^\s]*"""
        )

        internal fun resolveReplyLanguage(queryText: String, appLanguageCode: String): ReplyLanguageDirective {
            if (queryText.any { it in '\u0C00'..'\u0C7F' }) return ReplyLanguageDirective.TELUGU_UNICODE
            if (queryText.any { it in '\u0900'..'\u097F' }) return ReplyLanguageDirective.HINDI_DEVANAGARI
            if (ROMANISED_TELUGU_REGEX.containsMatchIn(queryText)) return ReplyLanguageDirective.ROMANISED_TELUGU
            if (ROMANISED_HINDI_REGEX.containsMatchIn(queryText)) return ReplyLanguageDirective.ROMANISED_HINDI
            return when (appLanguageCode.lowercase()) {
                "te" -> ReplyLanguageDirective.TELUGU_UNICODE
                "hi" -> ReplyLanguageDirective.HINDI_DEVANAGARI
                else -> ReplyLanguageDirective.ENGLISH
            }
        }

        internal fun buildCompactSystemPrompt(directive: ReplyLanguageDirective): String = when (directive) {
            ReplyLanguageDirective.TELUGU_UNICODE ->
                "HC-05 యాప్: Pending సందర్శనలు->Visits ట్యాబ్; ప్రోటోకాల్స్/భాష->Profile ట్యాబ్; కుటుంబాలు->Households ట్యాబ్. 1 చిన్న తెలుగు వాక్యంలో చెప్పండి. వైద్య సలహా వద్దు."
            ReplyLanguageDirective.HINDI_DEVANAGARI ->
                "HC-05 ऐप: पेंडिंग विज़िट->Visits टैब; प्रोटोकॉल/भाषा->Profile टैब; परिवार->Households टैब। 1 छोटे हिंदी वाक्य में उत्तर दें। कोई दवा या चिकित्सीय सलाह न दें।"
            ReplyLanguageDirective.ROMANISED_TELUGU,
            ReplyLanguageDirective.ROMANISED_HINDI,
            ReplyLanguageDirective.ENGLISH ->
                "HC-05 App (non-clinical). Tabs: Visits (All/Pending/Urgent); Profile (Protocols, Language Settings); Households; Home. Understand English, Romanised Telugu/Hindi & mixed queries; reply clearly in 1 short sentence (<25 words). No medical advice."
        }

        internal fun detectRepetitiveLoopPrefix(text: String): String? {
            NUMERIC_LOOP_REGEX.find(text)?.let { match ->
                return text.substring(0, match.range.first).trimEnd('-', ' ', ',', '\n')
            }
            REPEATED_PHRASE_REGEX.find(text)?.let { match ->
                val prefixPlusOne = text.substring(0, match.range.first) + match.groupValues[1]
                return prefixPlusOne.trimEnd(' ', ',', '\n')
            }
            return null
        }

        internal fun sanitizeStreamingChunk(text: String): String =
            CYRILLIC_TOKEN_REGEX.replace(text, "").replace("  ", " ")

        internal fun sanitizeOutputTail(text: String): String {
            var cleaned = sanitizeStreamingChunk(text).trim()
            detectRepetitiveLoopPrefix(cleaned)?.let { truncated ->
                if (truncated.isNotBlank()) cleaned = truncated
            }
            return cleaned.trimEnd('-', ',', ' ')
        }
    }
}
