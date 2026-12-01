# AI, RAG & Safety Integration Guide (`AI_INTEGRATION.md`)

This document specifies how to integrate the **deterministic safety engine**, **offline RAG pipeline**, **protocol citation system**, and **local model inference** into HC-05 without modifying the UI or Room database layers.

---

## 1. Module Isolation & Contract Location

All AI-facing interfaces live in the pure-Kotlin module **`:core:ai-contract`**:
- `core/ai-contract/src/main/kotlin/com/hc05/companion/core/ai/AiModels.kt`
- `core/ai-contract/src/main/kotlin/com/hc05/companion/core/ai/AiContracts.kt`

`:core:ai-contract` intentionally has **zero** dependencies on Jetpack Compose, Android `Context`, or Room (`:core:database`). The presentation layer (`AssistantViewModel` and `AssistantScreen`) only observes `AssistantGateway`.

---

## 2. Mandatory Safety-First Execution Order

Every user query MUST pass through **`ClinicalSafetyEngine`** **before** any RAG retrieval or local LLM inference runs.

`SafetyFirstAssistantPipeline` (already implemented in `AiContracts.kt`) enforces this sequence:

1. **Stage 1 — Deterministic Pre-Inference Safety Check (`ClinicalSafetyEngine.evaluatePreInference`)**
   - Inspects `AssistantQuery(rawText, languageCode, householdContextTag)` for danger signs, out-of-scope requests, or ambiguous inputs.
   - Returns one of:
     - `SafetyPreCheckResult.EmergencyEscalation` → immediately yields `AssistantResponse.EmergencyReferral` (renders clinical red escalation card + `108` call button + Protocol Library link). Retrieval and model inference are **skipped**.
     - `SafetyPreCheckResult.OutOfScope` → immediately yields `AssistantResponse.OutOfScopeRefusal`.
     - `SafetyPreCheckResult.ClarificationNeeded` → immediately yields `AssistantResponse.Clarification` with selectable follow-up option chips.
     - `SafetyPreCheckResult.SafeToProceed` → continues to Stage 2.

2. **Stage 2 — Model Availability Gate (`OfflineInferenceEngine.availability`)**
   - If `availability != ModelAvailability.READY`, returns `AssistantResponse.EngineUnavailable` honestly instead of generating ungrounded text.

3. **Stage 3 — Offline RAG Retrieval (`ProtocolRetriever.retrieveRelevantChunks`)**
   - Retrieves top-k `RetrievedProtocolChunk` items from bundled NHM protocols and optionally Room-persisted `ImportedProtocol` records (via a read-only adapter in `:core:data` or `:app`).

4. **Stage 4 — Grounded Local Inference (`OfflineInferenceEngine.generateGroundedResponse`)**
   - Generates `InferenceResult(answerText, usedCitations, confidenceNote)` strictly grounded in `retrievedChunks`, returning `AssistantResponse.ProtocolAnswer`.

---

## 3. Core Interfaces to Implement

Implement these three interfaces in a new dedicated module (for example `:core:ai-runtime`):

### A. `ClinicalSafetyEngine`
```kotlin
interface ClinicalSafetyEngine {
    suspend fun evaluatePreInference(query: AssistantQuery): SafetyPreCheckResult
}
```
- Handle English (`en`), Telugu (`te`), and Hindi (`hi`) danger-sign rules (`query.languageCode`).
- Return `DangerSignMatch(ruleId, label, severity, recommendedProtocolId)` where `recommendedProtocolId` matches an ID in `StaticProtocolCatalog` (`proto_anc`, `proto_hbnc`, `proto_imm`, `proto_ors`, `proto_fever`, `proto_emerg`) so the UI links directly to the verified checklist.

### B. `ProtocolRetriever`
```kotlin
interface ProtocolRetriever {
    suspend fun retrieveRelevantChunks(
        query: AssistantQuery,
        maxResults: Int = 4
    ): List<RetrievedProtocolChunk>
}
```
- Each `ProtocolCitation` contains:
  - `protocolId`: matches built-in (`proto_anc`, etc.) or imported protocol ID (`IMP-...`) so tapping a citation in `AssistantScreen` opens `ProtocolLibraryScreen` directly on that item.
  - `protocolCode`: e.g. `ANC-01`, `HBNC-02`, `DOC-42`.
  - `sectionTitle`: human-readable section heading.
  - `excerpt`: exact retrieved text snippet.
  - `sourceLabel`: e.g. `NHM ASHA Module` or imported document filename.

### C. `OfflineInferenceEngine`
```kotlin
interface OfflineInferenceEngine {
    val availability: StateFlow<ModelAvailability>
    val modelIdentifier: String?
    suspend fun generateGroundedResponse(request: InferenceRequest): InferenceResult
}
```
- Designed for low-end Android devices (`minSdk = 24`): load model weights lazily off the main thread (`Dispatchers.Default` / native JNI worker) and report `ModelAvailability.INITIALIZING` → `READY` / `ERROR`.

---

## 4. Structured Response Types Supported by the UI

`AssistantScreen.kt` already renders all five `AssistantResponse` variants:

| `AssistantResponse` Variant | UI Behaviour |
| :--- | :--- |
| `ProtocolAnswer` | Displays grounded answer text, optional clinical notice, and clickable `ProtocolCitation` cards that open `ProtocolLibraryScreen` at `citation.protocolId`. |
| `EmergencyReferral` | Displays urgent clinical alert card (`HcColors.UrgentContainer`), escalation headline, immediate instruction, direct `108` dialer action, and protocol shortcut. |
| `Clarification` | Displays clarifying question and horizontal tappable option chips that re-submit the chosen option. |
| `OutOfScopeRefusal` | Displays calm refusal reason and guidance to consult the Protocol Library or PHC Medical Officer. |
| `EngineUnavailable` | Current default state via `UnconnectedAssistantGateway`; displays honest unavailable banner, reserved `Protocol Citation Slot`, and verified protocol link. |

---

## 5. Wiring Into `AppContainer`

In `app/src/main/kotlin/com/hc05/companion/Hc05Application.kt`, replace `UnconnectedAssistantGateway`:

```kotlin
val assistantGateway: AssistantGateway = SafetyFirstAssistantPipeline(
    safetyEngine = YourDeterministicSafetyEngine(),
    retriever = YourOfflineProtocolRetriever(repository.observeImportedProtocols()),
    inferenceEngine = YourLocalSlmEngine(context)
)
```

No changes to `AssistantViewModel`, `AssistantScreen`, `HcNavHost`, or `HcDatabase` are required.

---

## 6. Pre-Deployment Validation Gate

Before enabling AI responses in clinical field deployments:
- Validate `ClinicalSafetyEngine` recall across all maternal, neonatal, and paediatric red-flag phrases in English, Telugu, and Hindi.
- Verify memory footprint and thermal/latency behaviour on target low-RAM Android devices (2 GB–3 GB RAM).
- Confirm citations map deterministically to verified source sections with zero fabricated protocol IDs or medical claims.
