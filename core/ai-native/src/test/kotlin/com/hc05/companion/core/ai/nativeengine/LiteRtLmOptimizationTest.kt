package com.hc05.companion.core.ai.nativeengine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiteRtLmOptimizationTest {

    @Test
    fun resolveReplyLanguage_detectsUnicodeRomanisedAndFallbackLanguages() {
        assertEquals(
            ReplyLanguageDirective.TELUGU_UNICODE,
            LiteRtLmInferenceEngine.resolveReplyLanguage("ప్రోటోకాల్స్ ఎక్కడ ఉన్నాయి?", "en")
        )
        assertEquals(
            ReplyLanguageDirective.HINDI_DEVANAGARI,
            LiteRtLmInferenceEngine.resolveReplyLanguage("प्रोटोकॉल कहाँ खोलें?", "en")
        )
        assertEquals(
            ReplyLanguageDirective.ROMANISED_TELUGU,
            LiteRtLmInferenceEngine.resolveReplyLanguage("ee app lo language settings ekkada untayi?", "en")
        )
        assertEquals(
            ReplyLanguageDirective.ROMANISED_HINDI,
            LiteRtLmInferenceEngine.resolveReplyLanguage("Aaj ke pending visits app mein kaise dekhein?", "en")
        )
        assertEquals(
            ReplyLanguageDirective.HINDI_DEVANAGARI,
            LiteRtLmInferenceEngine.resolveReplyLanguage("Where can I open Protocols?", "hi")
        )
        assertEquals(
            ReplyLanguageDirective.ENGLISH,
            LiteRtLmInferenceEngine.resolveReplyLanguage("Where can I open Protocols?", "en")
        )
    }

    @Test
    fun buildCompactSystemPrompt_remainsConciseAndInTargetScript() {
        for (directive in ReplyLanguageDirective.entries) {
            val prompt = LiteRtLmInferenceEngine.buildCompactSystemPrompt(directive)
            assertTrue("Prompt unexpectedly long: ${prompt.length}", prompt.length < 260)
            assertFalse("Prompt must avoid numbered list artifacts", prompt.contains("4."))
        }
    }

    @Test
    fun repetitionSanitizer_truncatesCountingLoopsAndStripsCyrillicArtifacts() {
        val looped = "आप Protocols प्रोफाइल में खोल सकते हैं। 4-5-6-7-8-9-10-"
        val prefix = LiteRtLmInferenceEngine.detectRepetitiveLoopPrefix(looped)
        assertEquals("आप Protocols प्रोफाइल में खोल सकते हैं।", prefix)

        val cyrillicNoise = "आप Protocols (प्रोटोкола) Profile टैब में खोलें।"
        val sanitized = LiteRtLmInferenceEngine.sanitizeOutputTail(cyrillicNoise)
        assertEquals("आप Protocols Profile टैब में खोलें।", sanitized)

        val clean = "Tap Visits to view Pending visits."
        assertNull(LiteRtLmInferenceEngine.detectRepetitiveLoopPrefix(clean))
    }

    @Test
    fun resolveOptimalCpuThreadCount_reservesCoreOnQuadCoreDevices() {
        assertEquals(3, LiteRtLmInferenceEngine.resolveOptimalCpuThreadCount(4))
        assertEquals(2, LiteRtLmInferenceEngine.resolveOptimalCpuThreadCount(2))
        assertEquals(4, LiteRtLmInferenceEngine.resolveOptimalCpuThreadCount(8))
    }
}
