package com.hc05.companion.core.ai

/**
 * Pure Kotlin contracts for offline clinical AI, RAG retrieval, protocol citations,
 * and deterministic pre-inference safety escalation.
 *
 * This module has zero dependencies on Jetpack Compose, Android Context, or Room.
 */

enum class ModelAvailability {
    UNAVAILABLE,
    INITIALIZING,
    READY,
    ERROR
}

data class AssistantEngineStatus(
    val safetyEngineConnected: Boolean,
    val retrieverConnected: Boolean,
    val modelAvailability: ModelAvailability,
    val modelIdentifier: String? = null
) {
    val isOperational: Boolean
        get() = safetyEngineConnected && modelAvailability == ModelAvailability.READY
}

data class AssistantQuery(
    val rawText: String,
    val languageCode: String,
    val householdContextTag: String? = null
)

data class DangerSignMatch(
    val ruleId: String,
    val label: String,
    val severity: String,
    val recommendedProtocolId: String? = null
)

sealed interface SafetyPreCheckResult {
    data object SafeToProceed : SafetyPreCheckResult

    data class EmergencyEscalation(
        val dangerSigns: List<DangerSignMatch>,
        val escalationSummary: String,
        val immediateActionInstruction: String,
        val matchedProtocolId: String? = null
    ) : SafetyPreCheckResult

    data class OutOfScope(
        val reason: String
    ) : SafetyPreCheckResult

    data class ClarificationNeeded(
        val prompt: String,
        val suggestedOptions: List<String>
    ) : SafetyPreCheckResult
}

data class ProtocolCitation(
    val protocolId: String,
    val protocolCode: String,
    val sectionTitle: String,
    val excerpt: String,
    val sourceLabel: String
)

data class RetrievedProtocolChunk(
    val citation: ProtocolCitation,
    val relevanceScore: Float
)

data class InferenceRequest(
    val query: AssistantQuery,
    val retrievedChunks: List<RetrievedProtocolChunk>
)

data class InferenceResult(
    val answerText: String,
    val usedCitations: List<ProtocolCitation>,
    val confidenceNote: String? = null
)

/**
 * Structured response contract rendered by the HC-05 Assistant UI.
 * All four clinical/conversational response shapes plus the honest unavailable
 * state are represented explicitly.
 */
sealed interface AssistantResponse {
    data class ProtocolAnswer(
        val answerText: String,
        val citations: List<ProtocolCitation>,
        val clinicalNotice: String? = null
    ) : AssistantResponse

    data class EmergencyReferral(
        val headline: String,
        val dangerSigns: List<DangerSignMatch>,
        val immediateInstruction: String,
        val citations: List<ProtocolCitation> = emptyList(),
        val suggestedProtocolId: String? = null
    ) : AssistantResponse

    data class Clarification(
        val question: String,
        val options: List<String> = emptyList()
    ) : AssistantResponse

    data class OutOfScopeRefusal(
        val reason: String,
        val guidance: String
    ) : AssistantResponse

    data class EngineUnavailable(
        val status: AssistantEngineStatus,
        val suggestedProtocolId: String? = null
    ) : AssistantResponse
}
