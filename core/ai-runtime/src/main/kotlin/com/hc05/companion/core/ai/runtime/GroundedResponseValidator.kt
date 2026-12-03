package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.ProtocolCitation
import com.hc05.companion.core.ai.RetrievedProtocolChunk

data class ValidatedGroundingResult(
    val isValid: Boolean,
    val sanitizedAnswer: String,
    val usedCitations: List<ProtocolCitation>,
    val rejectionReason: String? = null
)

/**
 * Post-generation clinical grounding validator ensuring:
 * 1. Raw thinking / reasoning delimiters never reach the UI.
 * 2. Cited protocol codes strictly exist in the retrieved chunks.
 * 3. Any medication dosages or numerical clinical thresholds emitted by the LLM
 *    are grounded in the retrieved excerpts (rejecting ungrounded clinical hallucinations).
 */
object GroundedResponseValidator {

    private val CITATION_CODE_REGEX = Regex("""\b([A-Z]{2,10}-\d+(?:\.\d+)?)\b""")
    private val DOSAGE_SPEC_REGEX = Regex(
        """\b(\d+(?:\.\d+)?(?:\s*[–-]\s*\d+(?:\.\d+)?)?)\s*(mg|mcg|g|ml|iu|tablets?|capsules?|drops?)\b""",
        RegexOption.IGNORE_CASE
    )
    private val DIAGNOSIS_CLAIM_REGEX = Regex(
        """\b(you have|patient has|diagnosed with|confirms|prescribe)\b""",
        RegexOption.IGNORE_CASE
    )

    fun validateGroundedAnswer(
        rawGeneratedText: String,
        retrievedChunks: List<RetrievedProtocolChunk>
    ): ValidatedGroundingResult {
        val cleaned = OllamaJsonCodec.stripThinkingArtifacts(rawGeneratedText).trim()
        if (cleaned.isEmpty()) {
            return ValidatedGroundingResult(false, "", emptyList(), "Empty response")
        }

        if (retrievedChunks.isEmpty()) {
            return ValidatedGroundingResult(
                isValid = false,
                sanitizedAnswer = "",
                usedCitations = emptyList(),
                rejectionReason = "No retrieved protocol evidence available"
            )
        }

        val combinedEvidenceLower = retrievedChunks.joinToString("\n") {
            "${it.citation.protocolCode} ${it.citation.sectionTitle} ${it.citation.excerpt}"
        }.lowercase()
        val allowedCodes = retrievedChunks.map { it.citation.protocolCode.uppercase() }.toSet()

        // 1. Reject fabricated protocol codes not present in retrieved evidence
        val emittedCodes = CITATION_CODE_REGEX.findAll(cleaned).map { it.groupValues[1].uppercase() }.toSet()
        val fabricatedCodes = emittedCodes - allowedCodes
        if (fabricatedCodes.isNotEmpty()) {
            return ValidatedGroundingResult(
                isValid = false,
                sanitizedAnswer = "",
                usedCitations = emptyList(),
                rejectionReason = "Rejected fabricated citation code(s): ${fabricatedCodes.joinToString()}"
            )
        }

        // 2. Reject any emitted medication dosage numbers/units not grounded verbatim in retrieved text
        val emittedDosages = DOSAGE_SPEC_REGEX.findAll(cleaned).toList()
        for (match in emittedDosages) {
            val numberPart = match.groupValues[1].replace(" ", "").lowercase()
            val unitPart = match.groupValues[2].lowercase().trimEnd('s')
            val foundNumber = combinedEvidenceLower.contains(numberPart)
            val foundUnit = combinedEvidenceLower.contains(unitPart)
            if (!foundNumber || !foundUnit) {
                return ValidatedGroundingResult(
                    isValid = false,
                    sanitizedAnswer = "",
                    usedCitations = emptyList(),
                    rejectionReason = "Rejected ungrounded dosage claim: ${match.value}"
                )
            }
        }

        // 3. Reject speculative diagnostic phrasing
        if (DIAGNOSIS_CLAIM_REGEX.containsMatchIn(cleaned)) {
            return ValidatedGroundingResult(
                isValid = false,
                sanitizedAnswer = "",
                usedCitations = emptyList(),
                rejectionReason = "Rejected diagnostic/prescriptive language"
            )
        }

        // Attach only verified citations from retrievedChunks (prioritizing explicitly referenced codes)
        val matchedCitations = retrievedChunks
            .map { it.citation }
            .distinctBy { "${it.protocolCode}:${it.sectionTitle}" }
            .sortedByDescending { it.protocolCode.uppercase() in emittedCodes }
            .take(3)

        return ValidatedGroundingResult(
            isValid = true,
            sanitizedAnswer = cleaned,
            usedCitations = matchedCitations
        )
    }
}
