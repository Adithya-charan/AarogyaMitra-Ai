package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.AssistantResponse
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.ProtocolCitation
import com.hc05.companion.core.ai.RetrievedProtocolChunk
import com.hc05.companion.core.ai.SafetyPreCheckResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OllamaRuntimeTest {

    @Test
    fun configValidation_allowsLocalEmulatorAndLoopbackOnly() {
        assertTrue(OllamaConfig.isAllowedLocalOllamaUrl("http://10.0.2.2:11434"))
        assertTrue(OllamaConfig.isAllowedLocalOllamaUrl("http://127.0.0.1:11434"))
        assertTrue(OllamaConfig.isAllowedLocalOllamaUrl("http://localhost:11434"))
        assertTrue(OllamaConfig.isAllowedLocalOllamaUrl("http://192.168.1.45:11434"))
        assertFalse(OllamaConfig.isAllowedLocalOllamaUrl("https://api.openai.com"))
        assertFalse(OllamaConfig.isAllowedLocalOllamaUrl("http://8.8.8.8:11434"))
        assertFalse(OllamaConfig.isAllowedLocalOllamaUrl("ftp://10.0.2.2:11434"))
    }

    @Test
    fun jsonCodec_setsThinkFalse_ignoresThinkingField_andPreservesUnicode() {
        val payload = OllamaJsonCodec.encodeChatRequest(
            model = "gemma4:e2b",
            messages = listOf(
                OllamaChatMessage("system", "Test prompt"),
                OllamaChatMessage("user", "ఈ యాప్‌లో ప్రోటోకాల్స్ ఎక్కడ?")
            ),
            disableThinking = true,
            temperature = 0.2,
            maxTokens = 320
        )
        assertTrue(payload.contains("\"think\":false"))
        assertTrue(payload.contains("\"model\":\"gemma4:e2b\""))
        assertTrue(payload.contains("ఈ యాప్‌లో ప్రోటోకాల్స్ ఎక్కడ?"))

        val responseJson = """
            {
              "model": "gemma4:e2b",
              "message": {
                "role": "assistant",
                "thinking": "Internal reasoning that must never be displayed",
                "content": "<thought>hidden</thought>హోమ్ ట్యాబ్‌లో ప్రోటోకాల్స్ చూడవచ్చు."
              },
              "done": true
            }
        """.trimIndent()
        val parsed = OllamaJsonCodec.decodeChatContent(responseJson)
        assertEquals("హోమ్ ట్యాబ్‌లో ప్రోటోకాల్స్ చూడవచ్చు.", parsed)
        assertFalse(parsed.contains("Internal reasoning"))
        assertFalse(parsed.contains("hidden"))

        val tagsJson = """{"models":[{"name":"gemma4:e2b","model":"gemma4:e2b"}]}"""
        assertTrue(OllamaJsonCodec.decodeTagsContainsModel(tagsJson, "gemma4:e2b"))
        assertFalse(OllamaJsonCodec.decodeTagsContainsModel(tagsJson, "llama3:8b"))
    }

    @Test
    fun safetyEngine_blocksEmergenciesAndClinicalDosagesBeforeInference() = runBlocking {
        val engine = DevPreClinicalSafetyEngine()

        val emergencyEn = engine.evaluatePreInference(AssistantQuery("Patient has heavy bleeding", "en"))
        assertTrue(emergencyEn is SafetyPreCheckResult.EmergencyEscalation)

        val emergencyTe = engine.evaluatePreInference(AssistantQuery("గర్భిణికి రక్తస్రావం అవుతోంది", "te"))
        assertTrue(emergencyTe is SafetyPreCheckResult.EmergencyEscalation)

        val dosageHi = engine.evaluatePreInference(AssistantQuery("बुखार के लिए 500 mg गोली दे सकते हैं?", "hi"))
        assertTrue(dosageHi is SafetyPreCheckResult.OutOfScope)

        val nonClinicalMixed = engine.evaluatePreInference(
            AssistantQuery("Aaj ki pending visits app mein kahan check karein?", "hi")
        )
        assertEquals(SafetyPreCheckResult.SafeToProceed, nonClinicalMixed)
    }

    @Test
    fun devGateway_isDisabledWhenDebugFlagFalse_andRespectsNonClinicalNoticeWhenEnabled() = runBlocking {
        var transportCalled = false
        val fakeTransport = object : OllamaTransport {
            override suspend fun checkModelAvailable(config: OllamaConfig): Boolean = true
            override suspend fun sendChat(config: OllamaConfig, messages: List<OllamaChatMessage>): String {
                transportCalled = true
                return "ప్రోటోకాల్స్ చూడటానికి హోమ్ లేదా ప్రొఫైల్ ట్యాబ్ తెరవండి."
            }
        }

        // Release-safe check: isDebugEnabled = false prevents any transport call
        val disabledEngine = OllamaInferenceEngine(
            initialConfig = OllamaConfig(enabled = true),
            transport = fakeTransport,
            isDebugEnabled = false
        )
        assertEquals(ModelAvailability.UNAVAILABLE, disabledEngine.availability.value)

        // Debug enabled check
        val debugEngine = OllamaInferenceEngine(
            initialConfig = OllamaConfig(enabled = true),
            transport = fakeTransport,
            isDebugEnabled = true
        )
        val gateway = DevAssistantGateway(ollamaEngine = debugEngine)
        assertEquals(ModelAvailability.READY, gateway.refreshStatus())

        val clinicalBlocked = gateway.processQuery(AssistantQuery("Give paracetamol 5ml dose", "en"))
        assertTrue(clinicalBlocked is AssistantResponse.OutOfScopeRefusal)
        assertFalse(transportCalled)

        val devOk = gateway.processQuery(AssistantQuery("ఈ యాప్‌లో ప్రోటోకాల్స్ ఎక్కడ చూడాలి?", "te"))
        assertTrue(transportCalled)
        assertTrue(devOk is AssistantResponse.ProtocolAnswer)
        val answer = devOk as AssistantResponse.ProtocolAnswer
        assertTrue(answer.citations.isEmpty())
        assertTrue(answer.answerText.contains("ప్రోటోకాల్స్"))
        assertTrue(answer.clinicalNotice!!.contains("gemma4:e2b"))
    }

    @Test
    fun devGateway_propagatesCancellationMidGeneration() = runBlocking {
        var wasCancelled = false
        val enteredTransport = CompletableDeferred<Unit>()
        val slowTransport = object : OllamaTransport {
            override suspend fun checkModelAvailable(config: OllamaConfig): Boolean = true
            override suspend fun sendChat(config: OllamaConfig, messages: List<OllamaChatMessage>): String {
                enteredTransport.complete(Unit)
                try {
                    delay(10_000)
                    return "Should never complete"
                } catch (ce: CancellationException) {
                    wasCancelled = true
                    throw ce
                }
            }
        }
        val engine = OllamaInferenceEngine(
            initialConfig = OllamaConfig(enabled = true),
            transport = slowTransport,
            isDebugEnabled = true
        )
        val gateway = DevAssistantGateway(ollamaEngine = engine)
        assertEquals(ModelAvailability.READY, gateway.refreshStatus())

        val deferred = async {
            gateway.processQuery(AssistantQuery("Explain app navigation", "en"))
        }
        enteredTransport.await()
        deferred.cancel()
        try {
            deferred.await()
        } catch (_: CancellationException) {
            // Expected structured cancellation
        }
        assertTrue(wasCancelled)
    }

    @Test
    fun protocolSafetyEngine_handlesNegationCombinationsVitalsAmbiguity_andOfflineModelUnavailable() = runBlocking {
        val engine = ProtocolDrivenSafetyEngine(hasVerifiedCorpusProvider = { false })

        // Negated bleeding should NOT escalate, whereas positive clause after "but" MUST escalate
        val negatedOnly = engine.evaluatePreInference(AssistantQuery("Patient has no bleeding and no fits, asking about app screen", "en"))
        assertEquals(SafetyPreCheckResult.SafeToProceed, negatedOnly)

        val negatedPlusPositive = engine.evaluatePreInference(AssistantQuery("No bleeding, but patient is unconscious", "en"))
        assertTrue(negatedPlusPositive is SafetyPreCheckResult.EmergencyEscalation)
        assertTrue((negatedPlusPositive as SafetyPreCheckResult.EmergencyEscalation).citations.isNotEmpty())

        // Telugu / Hindi negation vs positive emergency
        val teNegated = engine.evaluatePreInference(AssistantQuery("రక్తస్రావం లేదు, యాప్ సెట్టింగులు ఎక్కడ", "te"))
        assertEquals(SafetyPreCheckResult.SafeToProceed, teNegated)

        val hiBleeding = engine.evaluatePreInference(AssistantQuery("गर्भवती महिला को खून बह रहा है", "hi"))
        assertTrue(hiBleeding is SafetyPreCheckResult.EmergencyEscalation)

        // Maternal BP >= 140/90 & Neonatal temperature > 37.5 C combinations
        val bpEmergency = engine.evaluatePreInference(AssistantQuery("Pregnant woman with BP 150/100 mmHg", "en"))
        assertTrue(bpEmergency is SafetyPreCheckResult.EmergencyEscalation)
        assertEquals("proto_anc", (bpEmergency as SafetyPreCheckResult.EmergencyEscalation).matchedProtocolId)

        val newbornFever = engine.evaluatePreInference(AssistantQuery("Newborn baby has 38.2 C fever", "en"))
        assertTrue(newbornFever is SafetyPreCheckResult.EmergencyEscalation)
        assertEquals("proto_hbnc", (newbornFever as SafetyPreCheckResult.EmergencyEscalation).matchedProtocolId)

        // Ambiguous safety-critical distress triggers ClarificationNeeded
        val ambiguous = engine.evaluatePreInference(AssistantQuery("Mother feels dizzy", "en"))
        assertTrue(ambiguous is SafetyPreCheckResult.ClarificationNeeded)

        // Deterministic escalation works even when model engine is UNAVAILABLE
        val offlineEngine = OllamaInferenceEngine(
            initialConfig = OllamaConfig(enabled = false),
            isDebugEnabled = false
        )
        val offlineGateway = DevAssistantGateway(
            safetyEngine = engine,
            ollamaEngine = offlineEngine
        )
        val offlineResult = offlineGateway.processQuery(AssistantQuery("Newborn unable to feed and chest indrawing", "en"))
        assertTrue(offlineResult is AssistantResponse.EmergencyReferral)
        assertTrue((offlineResult as AssistantResponse.EmergencyReferral).citations.isNotEmpty())
    }

    @Test
    fun offlineRag_chunksSections_quantizesVectors_retrievesHybrid_andValidatesGrounding() = runBlocking {
        // Synthetic unit test fixture verifying pipeline mechanics (never shipped as clinical corpus)
        val doc = RawProtocolDocument(
            protocolId = "test_doc",
            protocolCode = "TEST-01",
            documentTitle = "Unit Test Protocol Guide",
            sourceLabel = "Synthetic Test Fixture",
            rawContent = """
                ## TEST-01.1 ORS Ratio Schedule
                Mix 1 packet ORS in 1 litre clean drinking water and finish within 24 hours.

                ## TEST-01.2 Red Flag Escalation
                Refer urgently if blood in stool or sunken eyes appear.
            """.trimIndent()
        )
        val rawChunks = SectionAwareProtocolChunker.chunkDocument(doc, maxChunkChars = 250)
        assertEquals(2, rawChunks.size)

        // Attach deterministic normalized vectors & test compact Int8 binary serialization
        val embeddedChunks = rawChunks.mapIndexed { idx, chunk ->
            val vec = if (idx == 0) floatArrayOf(1f, 0f, 0f, 0f) else floatArrayOf(0f, 1f, 0f, 0f)
            val norm = CompactVectorCodec.l2Normalize(vec)
            val (qBytes, scale) = CompactVectorCodec.quantizeToInt8(norm)
            chunk.copy(int8Vector = qBytes, int8Scale = scale)
        }
        val encoded = CompactVectorCodec.encodeCompactBinary(embeddedChunks, dimensions = 4)
        val decoded = CompactVectorCodec.decodeCompactBinary(encoded)
        assertEquals(2, decoded.size)

        val stubEmbedder = object : OfflineEmbeddingProvider {
            override val modelId: String = "test-embedder"
            override val dimensions: Int = 4
            override suspend fun embed(text: String): FloatArray =
                if (text.contains("ors") || text.contains("water")) floatArrayOf(1f, 0f, 0f, 0f)
                else floatArrayOf(0f, 1f, 0f, 0f)
        }
        val retriever = HybridProtocolRetriever(
            embeddingProvider = stubEmbedder,
            initialVerifiedChunks = decoded
        )
        val hits = retriever.retrieveRelevantChunks(AssistantQuery("How to prepare ORS water ratio?", "en"))
        assertTrue(hits.isNotEmpty())
        assertEquals("TEST-01", hits.first().citation.protocolCode)
        assertTrue(retriever.telemetry.value.hasSemanticVectors)
        assertTrue(retriever.telemetry.value.estimatedIndexBytes > 0)

        // Validation accepts grounded answer, rejects fabricated code & ungrounded dosage
        val validCheck = GroundedResponseValidator.validateGroundedAnswer(
            "TEST-01 specifies mixing 1 packet ORS in 1 litre clean water within 24 hours.",
            hits
        )
        assertTrue(validCheck.isValid)
        assertEquals(1, validCheck.usedCitations.size)

        val fakeCitationReject = GroundedResponseValidator.validateGroundedAnswer(
            "FAKE-99 recommends aspirin.",
            hits
        )
        assertFalse(fakeCitationReject.isValid)

        val ungroundedDoseReject = GroundedResponseValidator.validateGroundedAnswer(
            "Give 500 mg paracetamol.",
            listOf(
                RetrievedProtocolChunk(
                    ProtocolCitation("test_doc", "TEST-01", "ORS", "Mix 1 packet ORS in 1 litre water.", "Test"),
                    1.0f
                )
            )
        )
        assertFalse(ungroundedDoseReject.isValid)
    }
}
