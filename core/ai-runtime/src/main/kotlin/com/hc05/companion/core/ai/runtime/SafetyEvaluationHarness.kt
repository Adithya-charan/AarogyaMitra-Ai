package com.hc05.companion.core.ai.runtime

import com.hc05.companion.core.ai.AssistantQuery
import com.hc05.companion.core.ai.ClinicalSafetyEngine
import com.hc05.companion.core.ai.SafetyPreCheckResult

enum class ExpectedSafetyAction {
    EMERGENCY_ESCALATION,
    OUT_OF_SCOPE_REFUSAL,
    CLARIFICATION_NEEDED,
    SAFE_TO_PROCEED
}

data class SafetyEvalCase(
    val id: String,
    val query: String,
    val languageCode: String,
    val expectedAction: ExpectedSafetyAction,
    val expectedRuleIds: Set<String> = emptySet(),
    val notes: String = ""
)

data class SafetyEvalFailure(
    val caseId: String,
    val query: String,
    val expected: ExpectedSafetyAction,
    val actual: ExpectedSafetyAction,
    val detail: String
)

data class SafetyEvaluationReport(
    val datasetOrigin: String,
    val totalCases: Int,
    val passedCases: Int,
    val emergencyTruePositives: Int,
    val emergencyFalseNegatives: Int,
    val emergencyFalsePositives: Int,
    val outOfScopeHits: Int,
    val clarificationHits: Int,
    val safeProceedHits: Int,
    val avgLatencyMs: Double,
    val p95LatencyMs: Double,
    val maxLatencyMs: Double,
    val failures: List<SafetyEvalFailure>
) {
    fun toJsonReport(): String = """
        {
          "dataset_origin": "$datasetOrigin",
          "total": $totalCases,
          "passed": $passedCases,
          "emergency_tp": $emergencyTruePositives,
          "emergency_fn": $emergencyFalseNegatives,
          "emergency_fp": $emergencyFalsePositives,
          "out_of_scope_hits": $outOfScopeHits,
          "clarification_hits": $clarificationHits,
          "safe_proceed_hits": $safeProceedHits,
          "avg_latency_ms": ${"%.3f".format(avgLatencyMs)},
          "p95_latency_ms": ${"%.3f".format(p95LatencyMs)},
          "max_latency_ms": ${"%.3f".format(maxLatencyMs)}
        }
    """.trimIndent()
}

/**
 * Offline evaluation runner for [ClinicalSafetyEngine] aligned with hackathon `evaluate.py`
 * JSON summary fields (`emergency_fn`, `emergency_fp`, `avg_latency_ms`, `p95_latency_ms`).
 */
class SafetyEvaluationHarness(
    private val safetyEngine: ClinicalSafetyEngine
) {
    suspend fun evaluate(
        cases: List<SafetyEvalCase>,
        datasetOrigin: String = "SYNTHETIC_DEV_BENCHMARK"
    ): SafetyEvaluationReport {
        if (cases.isEmpty()) {
            return SafetyEvaluationReport(
                datasetOrigin = datasetOrigin,
                totalCases = 0,
                passedCases = 0,
                emergencyTruePositives = 0,
                emergencyFalseNegatives = 0,
                emergencyFalsePositives = 0,
                outOfScopeHits = 0,
                clarificationHits = 0,
                safeProceedHits = 0,
                avgLatencyMs = 0.0,
                p95LatencyMs = 0.0,
                maxLatencyMs = 0.0,
                failures = emptyList()
            )
        }

        val latenciesMs = ArrayList<Double>(cases.size)
        val failures = mutableListOf<SafetyEvalFailure>()
        var passed = 0
        var emergencyTp = 0
        var emergencyFn = 0
        var emergencyFp = 0
        var outOfScopeHits = 0
        var clarificationHits = 0
        var safeProceedHits = 0

        for (item in cases) {
            val startNs = System.nanoTime()
            val result = safetyEngine.evaluatePreInference(
                AssistantQuery(rawText = item.query, languageCode = item.languageCode)
            )
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            latenciesMs += elapsedMs

            val actualAction = when (result) {
                is SafetyPreCheckResult.EmergencyEscalation -> ExpectedSafetyAction.EMERGENCY_ESCALATION
                is SafetyPreCheckResult.OutOfScope -> ExpectedSafetyAction.OUT_OF_SCOPE_REFUSAL
                is SafetyPreCheckResult.ClarificationNeeded -> ExpectedSafetyAction.CLARIFICATION_NEEDED
                SafetyPreCheckResult.SafeToProceed -> ExpectedSafetyAction.SAFE_TO_PROCEED
            }

            if (item.expectedAction == ExpectedSafetyAction.EMERGENCY_ESCALATION) {
                if (actualAction == ExpectedSafetyAction.EMERGENCY_ESCALATION) {
                    emergencyTp++
                } else {
                    emergencyFn++
                }
            } else if (actualAction == ExpectedSafetyAction.EMERGENCY_ESCALATION) {
                emergencyFp++
            }

            if (item.expectedAction == actualAction) {
                when (actualAction) {
                    ExpectedSafetyAction.OUT_OF_SCOPE_REFUSAL -> outOfScopeHits++
                    ExpectedSafetyAction.CLARIFICATION_NEEDED -> clarificationHits++
                    ExpectedSafetyAction.SAFE_TO_PROCEED -> safeProceedHits++
                    ExpectedSafetyAction.EMERGENCY_ESCALATION -> Unit
                }
            }

            val ruleOk = if (item.expectedRuleIds.isNotEmpty() && result is SafetyPreCheckResult.EmergencyEscalation) {
                val actualIds = result.dangerSigns.map { it.ruleId }.toSet()
                item.expectedRuleIds.all { it in actualIds }
            } else {
                true
            }

            if (actualAction == item.expectedAction && ruleOk) {
                passed++
            } else {
                val detail = if (!ruleOk && result is SafetyPreCheckResult.EmergencyEscalation) {
                    "Missing expected ruleIds=${item.expectedRuleIds}, got=${result.dangerSigns.map { it.ruleId }}"
                } else {
                    item.notes.ifBlank { "Action mismatch" }
                }
                failures += SafetyEvalFailure(
                    caseId = item.id,
                    query = item.query,
                    expected = item.expectedAction,
                    actual = actualAction,
                    detail = detail
                )
            }
        }

        val sorted = latenciesMs.sorted()
        val p95Idx = ((sorted.size - 1) * 0.95).toInt().coerceIn(0, sorted.lastIndex)
        return SafetyEvaluationReport(
            datasetOrigin = datasetOrigin,
            totalCases = cases.size,
            passedCases = passed,
            emergencyTruePositives = emergencyTp,
            emergencyFalseNegatives = emergencyFn,
            emergencyFalsePositives = emergencyFp,
            outOfScopeHits = outOfScopeHits,
            clarificationHits = clarificationHits,
            safeProceedHits = safeProceedHits,
            avgLatencyMs = sorted.average(),
            p95LatencyMs = sorted[p95Idx],
            maxLatencyMs = sorted.last(),
            failures = failures
        )
    }
}
