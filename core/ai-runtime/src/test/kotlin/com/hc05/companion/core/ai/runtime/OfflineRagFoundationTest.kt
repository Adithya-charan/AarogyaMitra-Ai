package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.AssistantResponse
import com.hc05.companion.core.ai.InferenceRequest
import com.hc05.companion.core.ai.InferenceResult
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.OfflineInferenceEngine
import com.hc05.companion.core.ai.ProtocolRetriever
import com.hc05.companion.core.ai.RetrievalAssessment
import com.hc05.companion.core.ai.RetrievedProtocolChunk
import com.hc05.companion.core.ai.SafetyFirstAssistantPipeline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineRagFoundationTest {

    private fun buildSyntheticMultidomainFixtureDocs(): List<RawProtocolDocument> = listOf(
        RawProtocolDocument(
            protocolId = "syn_maternal",
            protocolCode = "TEST-ANC",
            documentTitle = "Synthetic ANC & Hypertension Test Fixture",
            sourceLabel = "Unit Test Fixture A",
            rawContent = """
                --- Page 1 ---
                ## TEST-ANC-1.1 Antenatal Care Visit Schedule
                Schedule minimum 4 ANC visits across trimesters: 1st within 12 weeks, 2nd at 14-26 weeks, 3rd at 28-34 weeks, 4th at 36-40 weeks. Check weight, BP, and haemoglobin (Hb) at every ANC visit.
                --- Page 2 ---
                ## TEST-ANC-1.2 Hypertension Follow-up Thresholds
                Monitor blood pressure (BP) at follow-up visits; systolic >= 140 mmHg or diastolic >= 90 mmHg requires medical officer follow-up. Counsel low-salt diet and record BP reading.
            """.trimIndent()
        ),
        RawProtocolDocument(
            protocolId = "syn_child",
            protocolCode = "TEST-CHILD",
            documentTitle = "Synthetic UIP, Malnutrition & Diabetes Test Fixture",
            sourceLabel = "Unit Test Fixture B",
            rawContent = """
                [Page 4]
                ## TEST-UIP-2.1 Infant Immunisation Schedule
                At birth give BCG, OPV-0, Hep-B birth dose. At 6, 10, 14 weeks give OPV, Pentavalent, Rotavirus, and IPV per schedule.
                --- Page 5 ---
                ## TEST-NUT-2.2 Malnutrition Screening MUAC
                Screen children 6-59 months using MUAC tape: < 11.5 cm indicates Severe Acute Malnutrition (SAM); 11.5 to 12.5 cm indicates MAM.
                --- Page 6 ---
                ## TEST-DM-2.3 Diabetes Follow-up Screening
                Check fasting blood sugar (FBS >= 126 mg/dL) or random blood sugar (RBS >= 200 mg/dL) during NCD follow-up.
            """.trimIndent()
        )
    )

    @Test
    fun localDocumentExtractor_handlesUtf8PagesUncompressedPdfAndRejectsCompressedBinary() {
        val textDoc = "--- Page 1 ---\n# Section 1.1 Intro\nCheck vitals.\u000C# Section 1.2 Follow-up\nCheck BP."
        val textRes = LocalProtocolTextExtractor.extractFromBytes("guide.md", textDoc.toByteArray(Charsets.UTF_8))
        assertTrue(textRes is DocumentExtractionResult.Success)
        assertEquals(2, (textRes as DocumentExtractionResult.Success).detectedPages)

        val simplePdf = "%PDF-1.4\n1 0 obj << /Type /Page >> BT (Section 1.1 Antenatal schedule check) Tj ET\n%%EOF"
        val pdfRes = LocalProtocolTextExtractor.extractFromBytes("sample.pdf", simplePdf.toByteArray(Charsets.ISO_8859_1))
        assertTrue(pdfRes is DocumentExtractionResult.Success)
        assertTrue((pdfRes as DocumentExtractionResult.Success).text.contains("Antenatal schedule check"))

        val binaryPdf = byteArrayOf('%'.code.toByte(), 'P'.code.toByte(), 'D'.code.toByte(), 'F'.code.toByte(), 0x00, 0x01, 0x02, 0x03)
        val binRes = LocalProtocolTextExtractor.extractFromBytes("scanned.pdf", binaryPdf)
        assertTrue(binRes is DocumentExtractionResult.UnsupportedOrEmpty)
    }

    @Test
    fun sectionChunker_preservesExactTitleSectionIdPageRefAndText_andRoundTripsBinaryV2() {
        val doc = buildSyntheticMultidomainFixtureDocs().first()
        val chunks = SectionAwareProtocolChunker.chunkDocument(
            doc = doc,
            maxChunkChars = 520,
            isVerifiedOfficial = false
        )
        assertEquals(2, chunks.size)

        val first = chunks[0]
        assertEquals("Synthetic ANC & Hypertension Test Fixture", first.citation.documentTitle)
        assertEquals("TEST-ANC-1.1", first.sectionId)
        assertEquals("Page 1", first.citation.pageReference)
        assertEquals("Unit Test Fixture A", first.citation.sourceLabel)
        assertTrue(first.citation.excerpt.contains("28-34 weeks"))

        val second = chunks[1]
        assertEquals("TEST-ANC-1.2", second.sectionId)
        assertEquals("Page 2", second.citation.pageReference)
        assertTrue(second.citation.excerpt.contains("140 mmHg"))

        // Verify v2 compact binary serialization preserves pageReference & documentTitle
        val withVec = chunks.map { chunk ->
            val vec = CompactVectorCodec.l2Normalize(floatArrayOf(1f, 0f, 0f, 0f))
            val (q, s) = CompactVectorCodec.quantizeToInt8(vec)
            chunk.copy(int8Vector = q, int8Scale = s)
        }
        val decoded = CompactVectorCodec.decodeCompactBinary(CompactVectorCodec.encodeCompactBinary(withVec, 4))
        assertEquals(2, decoded.size)
        assertEquals("Page 1", decoded[0].citation.pageReference)
        assertEquals("Synthetic ANC & Hypertension Test Fixture", decoded[0].citation.documentTitle)
        assertEquals("TEST-ANC-1.2", decoded[1].sectionId)
        assertEquals("Page 2", decoded[1].citation.pageReference)
    }

    @Test
    fun hybridRetriever_retrievesMultilingualAndCodeMixedQueries_withinContextBudget() = runBlocking {
        val indexed = buildSyntheticMultidomainFixtureDocs().flatMap {
            SectionAwareProtocolChunker.chunkDocument(it, maxChunkChars = 520, isVerifiedOfficial = true)
        }
        val retriever = HybridProtocolRetriever(initialVerifiedChunks = indexed)

        // 1. English ANC schedule
        val enAnc = retriever.retrieveWithAssessment(AssistantQuery("antenatal visit schedule trimesters", "en"))
        assertTrue(enAnc.hasSufficientEvidence)
        assertEquals("TEST-ANC-1.1", enAnc.chunks.first().citation.sectionId)
        assertEquals("Page 1", enAnc.chunks.first().citation.pageReference)

        // 2. Telugu Unicode Immunisation query ("శిశువు టీకా షెడ్యూల్")
        val teImm = retriever.retrieveWithAssessment(AssistantQuery("శిశువు టీకా షెడ్యూల్", "te"))
        assertTrue(teImm.hasSufficientEvidence)
        assertEquals("TEST-UIP-2.1", teImm.chunks.first().citation.sectionId)
        assertEquals("Page 4", teImm.chunks.first().citation.pageReference)

        // 3. Hindi Devanagari Malnutrition query ("बच्चे का कुपोषण MUAC जांच")
        val hiNut = retriever.retrieveWithAssessment(AssistantQuery("बच्चे का कुपोषण MUAC जांच", "hi"))
        assertTrue(hiNut.hasSufficientEvidence)
        assertEquals("TEST-NUT-2.2", hiNut.chunks.first().citation.sectionId)
        assertEquals("Page 5", hiNut.chunks.first().citation.pageReference)

        // 4. Romanised / Code-mixed Hypertension & Diabetes follow-up queries
        val romHtn = retriever.retrieveWithAssessment(AssistantQuery("bp aur raktachaap follow up reading", "hi"))
        assertTrue(romHtn.hasSufficientEvidence)
        assertEquals("TEST-ANC-1.2", romHtn.chunks.first().citation.sectionId)

        val mixDm = retriever.retrieveWithAssessment(AssistantQuery("sugar aur diabetes followup FBS RBS", "hi"))
        assertTrue(mixDm.hasSufficientEvidence)
        assertEquals("TEST-DM-2.3", mixDm.chunks.first().citation.sectionId)

        // Context budget strictly bounded
        assertTrue(enAnc.chunks.size <= 3)
        assertTrue(enAnc.chunks.sumOf { it.citation.excerpt.length } <= HybridProtocolRetriever.DEFAULT_MAX_CONTEXT_EXCERPT_CHARS)
        assertTrue(retriever.telemetry.value.lastRetrievalLatencyMs >= 0L)
    }

    @Test
    fun insufficientEvidence_andSafetyPipeline_refuseOutOfCorpusWithoutCallingLlm_andEscalateEmergenciesFirst() = runBlocking {
        // Empty corpus -> insufficient evidence
        val emptyRetriever = HybridProtocolRetriever()
        val emptyAssess = emptyRetriever.retrieveWithAssessment(AssistantQuery("What is ANC schedule?", "en"))
        assertFalse(emptyAssess.hasSufficientEvidence)
        assertTrue(emptyAssess.chunks.isEmpty())

        // Indexed corpus but unrelated query -> insufficient evidence & NO LLM call
        val indexed = buildSyntheticMultidomainFixtureDocs().flatMap {
            SectionAwareProtocolChunker.chunkDocument(it, isVerifiedOfficial = true)
        }
        val retriever = HybridProtocolRetriever(initialVerifiedChunks = indexed)
        val unrelated = retriever.retrieveWithAssessment(AssistantQuery("chemotherapy orbital propulsion rocket", "en"))
        assertFalse(unrelated.hasSufficientEvidence)
        assertTrue(unrelated.chunks.isEmpty())

        var inferenceInvoked = false
        val spyEngine = object : OfflineInferenceEngine {
            override val availability: StateFlow<ModelAvailability> = MutableStateFlow(ModelAvailability.READY)
            override val modelIdentifier: String = "spy-model"
            override suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult {
                inferenceInvoked = true
                return InferenceResult("should not run", emptyList())
            }
        }

        val safetyEngine = ProtocolDrivenSafetyEngine(hasVerifiedCorpusProvider = retriever::hasVerifiedCorpus)
        val pipeline = SafetyFirstAssistantPipeline(
            safetyEngine = safetyEngine,
            retriever = retriever,
            inferenceEngine = spyEngine,
            hasValidatedRetriever = true
        )

        val refused = pipeline.processQuery(AssistantQuery("Give orbital rocket chemotherapy advice", "en"))
        assertTrue(refused is AssistantResponse.OutOfScopeRefusal)
        assertFalse(inferenceInvoked)

        // Emergency escalation still runs BEFORE retrieval or LLM inference
        var spyRetrieverCalled = false
        val spyRetriever = object : ProtocolRetriever {
            override suspend fun retrieveRelevantChunks(query: AssistantQuery, maxResults: Int): List<RetrievedProtocolChunk> {
                spyRetrieverCalled = true
                return emptyList()
            }

            override suspend fun retrieveWithAssessment(query: AssistantQuery, maxResults: Int): RetrievalAssessment {
                spyRetrieverCalled = true
                return RetrievalAssessment(emptyList(), false)
            }
        }
        val emergencyPipeline = SafetyFirstAssistantPipeline(
            safetyEngine = safetyEngine,
            retriever = spyRetriever,
            inferenceEngine = spyEngine,
            hasValidatedRetriever = true
        )
        val escalated = emergencyPipeline.processQuery(AssistantQuery("గర్భిణికి రక్తస్రావం", "te"))
        assertTrue(escalated is AssistantResponse.EmergencyReferral)
        assertFalse(spyRetrieverCalled)
        assertFalse(inferenceInvoked)
    }
}
