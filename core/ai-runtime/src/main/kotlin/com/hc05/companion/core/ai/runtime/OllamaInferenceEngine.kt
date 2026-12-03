package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.InferenceRequest
import com.hc05.companion.core.ai.InferenceResult
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.OfflineInferenceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Modular, debug-only inference provider targeting Ollama `/api/chat` on the
 * developer host laptop (`http://10.0.2.2:11434` by default on Android emulator).
 *
 * Designed strictly for non-clinical development testing until on-device native
 * inference and verified protocol RAG are integrated.
 */
class OllamaInferenceEngine(
    initialConfig: OllamaConfig,
    private val transport: OllamaTransport = HttpUrlConnectionOllamaTransport(),
    private val isDebugEnabled: Boolean
) : OfflineInferenceEngine {

    private val configMutex = Mutex()

    @Volatile
    private var currentConfig: OllamaConfig = if (isDebugEnabled) {
        initialConfig
    } else {
        initialConfig.copy(enabled = false)
    }

    private val _availability = MutableStateFlow(
        if (isDebugEnabled && currentConfig.enabled) ModelAvailability.INITIALIZING
        else ModelAvailability.UNAVAILABLE
    )
    override val availability: StateFlow<ModelAvailability> = _availability.asStateFlow()

    override val modelIdentifier: String?
        get() = if (isDebugEnabled && currentConfig.enabled) {
            currentConfig.modelId.ifBlank { null }
        } else {
            null
        }

    fun snapshotConfig(): OllamaConfig = currentConfig

    suspend fun updateConfig(newConfig: OllamaConfig): ModelAvailability {
        configMutex.withLock {
            currentConfig = if (isDebugEnabled) newConfig else newConfig.copy(enabled = false)
        }
        return refreshAvailability()
    }

    suspend fun refreshAvailability(): ModelAvailability {
        val cfg = currentConfig
        if (!isDebugEnabled || !cfg.enabled) {
            _availability.value = ModelAvailability.UNAVAILABLE
            return ModelAvailability.UNAVAILABLE
        }
        if (!cfg.isEndpointAllowed() || cfg.modelId.isBlank()) {
            _availability.value = ModelAvailability.ERROR
            return ModelAvailability.ERROR
        }

        _availability.value = ModelAvailability.INITIALIZING
        return try {
            val found = transport.checkModelAvailable(cfg)
            val resolved = if (found) ModelAvailability.READY else ModelAvailability.ERROR
            _availability.value = resolved
            resolved
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _availability.value = ModelAvailability.ERROR
            ModelAvailability.ERROR
        }
    }

    override suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult {
        val cfg = currentConfig
        if (!isDebugEnabled || !cfg.enabled) {
            _availability.value = ModelAvailability.UNAVAILABLE
            throw OllamaTransportException(
                OllamaErrorKind.DISABLED,
                "Ollama dev provider is only available in debug builds."
            )
        }

        val langCode = request.query.languageCode.lowercase()
        val hasEvidence = request.retrievedChunks.isNotEmpty()
        val systemPrompt = if (hasEvidence) {
            buildGroundedRagSystemPrompt(langCode, request.retrievedChunks)
        } else {
            buildNonClinicalDevSystemPrompt(langCode)
        }
        val messages = listOf(
            OllamaChatMessage(role = "system", content = systemPrompt),
            OllamaChatMessage(role = "user", content = request.query.rawText.trim())
        )

        val rawReply = try {
            transport.sendChat(cfg, messages)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ote: OllamaTransportException) {
            if (ote.kind == OllamaErrorKind.CONNECTION_FAILED ||
                ote.kind == OllamaErrorKind.MODEL_NOT_FOUND ||
                ote.kind == OllamaErrorKind.INVALID_ENDPOINT
            ) {
                _availability.value = ModelAvailability.ERROR
            }
            throw ote
        }

        if (hasEvidence) {
            val validated = GroundedResponseValidator.validateGroundedAnswer(
                rawGeneratedText = rawReply,
                retrievedChunks = request.retrievedChunks
            )
            return if (validated.isValid) {
                InferenceResult(
                    answerText = validated.sanitizedAnswer,
                    usedCitations = validated.usedCitations,
                    confidenceNote = localizedDevNotice(langCode, cfg.modelId, isGrounded = true)
                )
            } else {
                InferenceResult(
                    answerText = localizedClinicalFallbackNotice(langCode),
                    usedCitations = emptyList(),
                    confidenceNote = localizedDevNotice(langCode, cfg.modelId, isGrounded = false)
                )
            }
        }

        val cleanText = OllamaJsonCodec.stripThinkingArtifacts(rawReply)
        val finalAnswer = if (containsDisallowedClinicalOutput(cleanText)) {
            localizedClinicalFallbackNotice(langCode)
        } else {
            cleanText
        }

        return InferenceResult(
            answerText = finalAnswer,
            // Never attach citations without a verified RAG retriever.
            usedCitations = emptyList(),
            confidenceNote = localizedDevNotice(langCode, cfg.modelId, isGrounded = false)
        )
    }

    companion object {
        private val DISALLOWED_DOSAGE_REGEX = Regex(
            pattern = """\b\d+(\.\d+)?\s*(mg|mcg|g|ml|tablets?|capsules?|drops?|iu)\b""",
            option = RegexOption.IGNORE_CASE
        )
        private val FABRICATED_CITATION_REGEX = Regex(
            pattern = """\b(NHM|ANC|HBNC|IMNCI|DOC)-\d+\b""",
            option = RegexOption.IGNORE_CASE
        )

        fun containsDisallowedClinicalOutput(text: String): Boolean {
            return DISALLOWED_DOSAGE_REGEX.containsMatchIn(text) ||
                FABRICATED_CITATION_REGEX.containsMatchIn(text)
        }

        fun buildGroundedRagSystemPrompt(
            languageCode: String,
            chunks: List<com.hc05.companion.core.ai.RetrievedProtocolChunk>
        ): String {
            val targetLang = when (languageCode) {
                "te" -> "Telugu Unicode script (తెలుగు)"
                "hi" -> "Hindi Devanagari script (हिन्दी)"
                else -> "English"
            }
            val boundedEvidence = buildString(1800) {
                for (chunk in chunks.take(3)) {
                    val c = chunk.citation
                    val meta = buildList {
                        add(c.protocolCode)
                        if (c.sectionId.isNotBlank()) add(c.sectionId)
                        if (!c.pageReference.isNullOrBlank()) add(c.pageReference!!)
                        add(c.sectionTitle)
                    }.joinToString(" | ")
                    val block = "[$meta]\n${c.excerpt}\n\n"
                    if (length + block.length > 1800) break
                    append(block)
                }
            }.trim()

            return """
You are the Health Companion (HC-05) Offline Protocol Assistant running in STRICT EVIDENCE-GROUNDED mode.
[PROTOCOL EVIDENCE]
$boundedEvidence
[/PROTOCOL EVIDENCE]

MANDATORY RULES:
1. Answer EXCLUSIVELY from [PROTOCOL EVIDENCE] above. Do NOT use external medical knowledge or invent facts.
2. Preserve all exact numerical thresholds, dosages, vaccine schedules, and urgent referral triggers verbatim.
3. ONLY cite protocol codes present in [PROTOCOL EVIDENCE]. Never invent diagnoses or prescriptions.
4. If [PROTOCOL EVIDENCE] does not answer the question, state clearly that verified protocol evidence is insufficient and direct the worker to a doctor / PHC Medical Officer.
5. Output ONLY the concise final answer in $targetLang (preserving clinical urgency and numbers). Never include thinking blocks.
            """.trimIndent()
        }

        internal fun buildNonClinicalDevSystemPrompt(languageCode: String): String {
            val appLangDescription = when (languageCode) {
                "te" -> "Telugu Unicode script (తెలుగు)"
                "hi" -> "Hindi Devanagari script (हिन्दी)"
                else -> "English"
            }
            return """
You are the Health Companion (HC-05) Assistant running in NON-CLINICAL DEVELOPMENT TESTING mode via host Ollama ($languageCode UI active).
Accurate HC-05 App Structure (do NOT invent other screen names):
- 5 bottom tabs: Home, Visits, Assistant, Households, Profile.
- Home shows Today's visits, Pending visits, Urgent cases, Ask Assistant, Find Household, Emergency Referral, and Protocols shortcut.
- Visits lets workers filter All/Pending/Urgent visits and switch to Care Appointments.
- Households searches households and opens household/member profiles.
- Profile contains Clinical Protocol Library, Language Settings (English, తెలుగు, हिन्दी), Persistent SMS Referral Queue, Theme toggle, Offline Database Status, and Demo mode.

Safety Rules (MANDATORY):
1. NEVER provide medical diagnosis, clinical treatment advice, medication names, dosages, or triage guidance.
2. NEVER invent protocol codes, numbers, or cite unverified clinical documents.
3. Answer ONLY non-clinical development queries: app navigation, UI features, greetings, translations, or general language tests.
4. If asked anything clinical or medical, decline in 1-2 polite sentences and tell the user to open the offline Protocol Library or contact a PHC Medical Officer.
5. Output ONLY the final direct reply. Never output thinking or reasoning text. Keep answers short (under 75 words).

Language Rule:
- Selected app UI language: $appLangDescription.
- Understand English, Telugu script, Hindi script, Romanised Telugu, Romanised Hindi, and code-mixed text accurately.
- If the user writes in Telugu script, reply in Telugu Unicode script. If in Hindi script, reply in Hindi Devanagari script.
- If the user writes in Romanised Telugu (e.g. ela, ekkada, cheyali) or Romanised Hindi/Hinglish (e.g. kaise, kahan, hai), reply naturally in that same Romanised/code-mixed language unless app language clearly requires $appLangDescription.
- If the user writes in plain English while the selected app language is Telugu or Hindi, reply in $appLangDescription.
            """.trimIndent()
        }

        private fun localizedClinicalFallbackNotice(lang: String): String = when (lang) {
            "te" -> "నాన్-క్లినికల్ డెవలప్‌మెంట్ టెస్టింగ్ మోడ్‌లో మందుల మోతాదు లేదా వైద్య సలహా చూపబడదు. దయచేసి ఆఫ్‌లైన్ ప్రోటోకాల్స్ లేదా PHC డాక్టర్‌ను సంప్రదించండి."
            "hi" -> "नॉन-क्लिनिकल डेवलपमेंट टेस्टिंग मोड में दवा की खुराक या चिकित्सीय सलाह नहीं दी जाती। कृपया ऑफ़लाइन प्रोटोकॉल या PHC डॉक्टर से संपर्क करें।"
            else -> "Clinical advice and medication dosing are disabled in Non-Clinical Development Testing mode. Please open the verified offline Protocol Library or consult a PHC Medical Officer."
        }

        internal fun localizedDevNotice(lang: String, modelId: String, isGrounded: Boolean = false): String = when (lang) {
            "te" -> if (isGrounded) {
                "లోకల్ ప్రోటోకాల్ RAG ఆధారంగా · డెవ్ Ollama ($modelId)"
            } else {
                "నాన్-క్లినికల్ డెవ్ ప్రివ్యూ · ల్యాప్‌టాప్ Ollama ($modelId) · క్లినికల్ వినియోగానికి కాదు"
            }
            "hi" -> if (isGrounded) {
                "ऑफ़लाइन प्रोटोकॉल साक्ष्य पर आधारित · डेव Ollama ($modelId)"
            } else {
                "नॉन-क्लिनिकल डेव प्रीव्यू · लैपटॉप Ollama ($modelId) · क्लिनिकल उपयोग हेतु नहीं"
            }
            else -> if (isGrounded) {
                "Grounded in local protocol evidence · Dev Ollama ($modelId)"
            } else {
                "Non-clinical dev preview · Host Ollama ($modelId) · Not standalone offline inference"
            }
        }
    }
}
