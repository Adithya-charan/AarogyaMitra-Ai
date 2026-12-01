package com.hc05.companion.core.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Deterministic safety engine contract.
 * Implementations MUST inspect queries for obstetric, neonatal, paediatric, and general
 * clinical red flags BEFORE any RAG retrieval or LLM inference runs.
 */
interface ClinicalSafetyEngine {
    suspend fun evaluatePreInference(query: AssistantQuery): SafetyPreCheckResult
}

/**
 * Offline RAG retriever contract over bundled NHM protocols and user-imported text guides.
 */
interface ProtocolRetriever {
    suspend fun retrieveRelevantChunks(
        query: AssistantQuery,
        maxResults: Int = 4
    ): List<RetrievedProtocolChunk>
}

/**
 * On-device local LLM / SLM inference engine contract (e.g. llama.cpp, LiteRT, MediaPipe).
 */
interface OfflineInferenceEngine {
    val availability: StateFlow<ModelAvailability>
    val modelIdentifier: String?

    suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult
}

/**
 * Single façade consumed by the presentation layer (`AssistantViewModel`), isolating
 * UI and Room storage from AI/RAG implementation details.
 */
interface AssistantGateway {
    val engineStatus: Flow<AssistantEngineStatus>

    suspend fun processQuery(query: AssistantQuery): AssistantResponse
}

/**
 * Production orchestration pipeline enforcing deterministic safety checks prior to
 * retrieval and local model inference.
 *
 * The AI/RAG integrator can instantiate this class directly once [ClinicalSafetyEngine],
 * [ProtocolRetriever], and [OfflineInferenceEngine] implementations are ready.
 */
class SafetyFirstAssistantPipeline(
    private val safetyEngine: ClinicalSafetyEngine,
    private val retriever: ProtocolRetriever,
    private val inferenceEngine: OfflineInferenceEngine
) : AssistantGateway {

    private val _status = MutableStateFlow(
        AssistantEngineStatus(
            safetyEngineConnected = true,
            retrieverConnected = true,
            modelAvailability = inferenceEngine.availability.value,
            modelIdentifier = inferenceEngine.modelIdentifier
        )
    )
    override val engineStatus: Flow<AssistantEngineStatus> = _status.asStateFlow()

    override suspend fun processQuery(query: AssistantQuery): AssistantResponse {
        // Mandatory Stage 1: Deterministic safety gate BEFORE retrieval or model inference.
        when (val preCheck = safetyEngine.evaluatePreInference(query)) {
            is SafetyPreCheckResult.EmergencyEscalation -> {
                return AssistantResponse.EmergencyReferral(
                    headline = preCheck.escalationSummary,
                    dangerSigns = preCheck.dangerSigns,
                    immediateInstruction = preCheck.immediateActionInstruction,
                    suggestedProtocolId = preCheck.matchedProtocolId
                )
            }
            is SafetyPreCheckResult.OutOfScope -> {
                return AssistantResponse.OutOfScopeRefusal(
                    reason = preCheck.reason,
                    guidance = "Consult the offline Protocol Library or PHC Medical Officer."
                )
            }
            is SafetyPreCheckResult.ClarificationNeeded -> {
                return AssistantResponse.Clarification(
                    question = preCheck.prompt,
                    options = preCheck.suggestedOptions
                )
            }
            SafetyPreCheckResult.SafeToProceed -> Unit
        }

        // Stage 2: Verify local inference availability honestly before generation.
        val availability = inferenceEngine.availability.value
        if (availability != ModelAvailability.READY) {
            return AssistantResponse.EngineUnavailable(
                status = AssistantEngineStatus(
                    safetyEngineConnected = true,
                    retrieverConnected = true,
                    modelAvailability = availability,
                    modelIdentifier = inferenceEngine.modelIdentifier
                )
            )
        }

        // Stage 3: Offline RAG retrieval + grounded inference.
        val chunks = retriever.retrieveRelevantChunks(query)
        val result = inferenceEngine.generateGroundedResponse(
            InferenceRequest(query = query, retrievedChunks = chunks)
        )
        return AssistantResponse.ProtocolAnswer(
            answerText = result.answerText,
            citations = result.usedCitations,
            clinicalNotice = result.confidenceNote
        )
    }
}

/**
 * Default offline stub active while AI, RAG, and deterministic safety engines are not yet attached.
 * Never generates fake medical advice or fabricated protocol citations.
 */
class UnconnectedAssistantGateway(
    private val protocolMatcher: (String) -> String?
) : AssistantGateway {

    private val _engineStatus = MutableStateFlow(
        AssistantEngineStatus(
            safetyEngineConnected = false,
            retrieverConnected = false,
            modelAvailability = ModelAvailability.UNAVAILABLE,
            modelIdentifier = null
        )
    )
    override val engineStatus: Flow<AssistantEngineStatus> = _engineStatus.asStateFlow()

    override suspend fun processQuery(query: AssistantQuery): AssistantResponse {
        val status = _engineStatus.value
        return AssistantResponse.EngineUnavailable(
            status = status,
            suggestedProtocolId = protocolMatcher(query.rawText)
        )
    }
}
