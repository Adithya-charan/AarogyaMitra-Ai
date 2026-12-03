package com.hc05.companion.core.ai.nativeengine

import com.hc05.companion.core.ai.InferenceRequest
import com.hc05.companion.core.ai.InferenceResult
import com.hc05.companion.core.ai.InferenceStreamEvent
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.OfflineInferenceEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

/**
 * Routes inference strictly to on-device [nativeEngine] whenever an installed
 * model is verified and `READY`, falling back to [debugFallbackEngine] only in
 * debug builds when no standalone local model is loaded.
 */
class RoutableOfflineInferenceEngine(
    private val nativeEngine: LiteRtLmInferenceEngine,
    private val debugFallbackEngine: OfflineInferenceEngine? = null
) : OfflineInferenceEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val fallbackAvailability = debugFallbackEngine?.availability ?: flowOf(ModelAvailability.UNAVAILABLE)

    override val availability: StateFlow<ModelAvailability> = combine(
        nativeEngine.availability,
        fallbackAvailability
    ) { nativeState, fallbackState ->
        when {
            nativeState == ModelAvailability.READY -> ModelAvailability.READY
            nativeState == ModelAvailability.INITIALIZING && fallbackState != ModelAvailability.READY ->
                ModelAvailability.INITIALIZING
            fallbackState != ModelAvailability.UNAVAILABLE -> fallbackState
            else -> nativeState
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = ModelAvailability.UNAVAILABLE
    )

    override val modelIdentifier: String?
        get() = if (nativeEngine.availability.value == ModelAvailability.READY) {
            nativeEngine.modelIdentifier
        } else {
            debugFallbackEngine?.modelIdentifier
        }

    val isUsingStandaloneNative: Boolean
        get() = nativeEngine.availability.value == ModelAvailability.READY

    override suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult {
        return activeEngine().generateGroundedResponse(request)
    }

    override fun generateGroundedResponseStreaming(request: InferenceRequest): Flow<InferenceStreamEvent> {
        return activeEngine().generateGroundedResponseStreaming(request)
    }

    private fun activeEngine(): OfflineInferenceEngine =
        if (nativeEngine.availability.value == ModelAvailability.READY || debugFallbackEngine == null) {
            nativeEngine
        } else {
            debugFallbackEngine
        }
}
