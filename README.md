# AarogyaMitra-Ai

## HC-05 — Frontline Health-Worker Companion (Android)

An offline-first native Android companion application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM**, and **Room Database** for ASHA and ANM workers operating in low-connectivity rural areas.

> **Important Status Notice:** This repository delivers the Android application, offline Room persistence, clinical workflow UI, localisation, and isolated AI integration contracts. On-device AI inference, RAG indexing, and deterministic clinical safety rules are **not yet integrated**. The Field Assistant displays an honest unavailable state until those components are connected and safety-validated.

---

## Modular Architecture

```text
HC05Companion
├── :core:model           # Pure Kotlin domain models & enums (zero Android/Room dependencies)
├── :core:ai-contract     # Isolated Kotlin interfaces for SafetyEngine, RAG, Inference & Orchestrator
├── :core:localization    # SharedPreferences LanguageManager + English / Telugu / Hindi string resources
├── :core:designsystem    # Light Ivory & Dark Forest palettes, typography, custom vector icons, UI components
├── :core:database        # Room Database (HcDatabase v2), Entities, DAOs, TypeConverters, SyntheticDataSeeder
├── :core:data            # OfflineHcRepository, ConnectivityObserver, ThemePreferences
└── :app                  # Jetpack Compose UI, Navigation, MVVM ViewModels, AppContainer
```

### Dependency Flow
- `:app` → `:core:model`, `:core:ai-contract`, `:core:localization`, `:core:designsystem`, `:core:database`, `:core:data`
- `:core:data` → `:core:model`, `:core:database`
- `:core:database` → `:core:model`
- `:core:localization` → `:core:model`
- `:core:ai-contract` → `kotlinx-coroutines-core` (isolated from UI and Room)

---

## Implemented Workflows

1. **Home Workspace (`HomeScreen`)**
   - Personalised time-of-day greeting, health-worker initials badge, village/PHC info, and current date.
   - Real-time `ConnectivityManager` indicator (`Offline · Local DB`, `Limited Signal · Local DB`, `Connected · Local-First`) without `INTERNET` permission.
   - Daily visit summary with segmented progress bar (`Completed`, `Remaining`, `Urgent`), prioritised household visits, upcoming maternal/immunisation/chronic care milestones, and recent activity timeline.
   - Emergency Referral shortcut (`108` / `102` dialer intents, pre-transport checklist, local referral logging, and persistent offline SMS queue).
2. **Visits & Care Tracking (`VisitsScreen`)**
   - **Daily Visits**: Filter by `All`, `Pending`, `Urgent`, `Completed`; search by member, household ID, or reason; log vitals (BP, Temp), field notes, and outcome (`Completed`, `Referred`, `Rescheduled`, `Pending`); schedule new visits.
   - **Care Tracking**: Track and toggle completion for `ANC`, `Immunisation`, and `Chronic Disease` milestones, or add new follow-up milestones.
3. **Households & Individual Patient Profiles (`HouseholdsScreen`, `HouseholdDetailScreen`, `MemberProfileModals`)**
   - Register, edit, search, and filter clearly labelled synthetic households (`All`, `High Risk`, `ANC`, `Under-5`).
   - Add, edit, and remove individual family members with medical history fields: age (years/months), gender, relationship, blood group, clinical tag, chronic conditions, known allergies, maternal/gestational history, immunisation history, last recorded vitals, next due milestone, and notes.
4. **Offline Protocol Library (`ProtocolLibraryScreen`)**
   - Six built-in NHM reference guides (`ANC-01`, `HBNC-02`, `UIP-03`, `IMNCI-04`, `NVBDCP-05`, `REF-06`) with live search and category filters (`All`, `Maternal (ANC)`, `Newborn & Child`, `Fever & Triage`).
   - **Document Import**: Import local `.txt` / `.md` reference guides via Android's Storage Access Framework (`ActivityResultContracts.OpenDocument`) into Room SQLite (`imported_protocols`).
5. **Emergency Referral & Persistent SMS Queue (`EmergencyAndSmsSheets`)**
   - Saving an emergency referral persists an `EmergencyReferralEntity` and automatically enqueues a structured SMS payload in `pending_sms_queue`.
   - Workers can open the system SMS app pre-filled (`ACTION_SENDTO` / `smsto:`), mark messages as sent, or delete entries across app restarts.
6. **Profile, Localisation & Appearance (`ProfileScreen`, `LanguageSettingsScreen`)**
   - Edit local health-worker credentials (`Name`, `Role`, `Worker ID`, `Village`, `Sub-Centre`, `PHC`, `Ward`, `Phone`).
   - Instant offline language switching across **English**, **Telugu (`తెలుగు`)**, and **Hindi (`हिन्दी`)**.
   - Theme switching across **System default**, **Light ivory**, and **Dark forest**.
   - Local SQLite record counts and synthetic dataset reset (`Reset Synthetic Sample Data`).

---

## Room Database Schema (`HcDatabase` v2)

Database file: `hc05_field_companion.db` (`core/database/src/main/kotlin/com/hc05/companion/core/database/HcDatabase.kt`).

| Table | Entity | Primary Key | Key Columns & Relationships |
| :--- | :--- | :--- | :--- |
| `worker_profile` | `WorkerProfileEntity` | `id` | `name`, `role` (`ASHA`/`ANM`), `workerCode`, `villageName`, `subCentre`, `phcName`, `ward`, `phoneNumber` |
| `households` | `HouseholdEntity` | `id` | `headName`, `hamletOrWard`, `landmark`, `riskLevel`, `hasPregnantMember`, `hasInfantMember`, `totalMembers`, `notes`, `isSynthetic` |
| `household_members` | `HouseholdMemberEntity` | `id` | FK `householdId -> households.id` (`CASCADE`), `fullName`, `ageYears`, `ageMonths`, `gender`, `clinicalTag`, `bloodGroup`, `chronicConditions`, `allergies`, `maternalGestationalInfo`, `immunisationHistory`, `lastVitalsSummary` |
| `visit_tasks` | `VisitTaskEntity` | `id` | `householdId`, `memberName`, `visitType`, `priority`, `status`, `scheduledDateLabel`, `scheduledTimeLabel`, `reasonSummary`, `clinicalNotes`, `recordedBp`, `recordedTempC` |
| `appointments` | `AppointmentEntity` | `id` | `householdId`, `beneficiaryName`, `category` (`IMMUNISATION`/`ANC`/`CHRONIC_CARE`), `title`, `dueDateLabel`, `dueTimeLabel`, `locationLabel`, `isCompleted`, `notes` |
| `activity_logs` | `ActivityLogEntity` | `id` | `householdId`, `title`, `subtitle`, `timestampLabel`, `activityType`, `createdAtEpochMillis` |
| `emergency_referrals` | `EmergencyReferralEntity` | `id` | `householdId`, `patientName`, `reason`, `destinationFacility`, `transportType`, `notes`, `createdAtEpochMillis` |
| `pending_sms_queue` | `PendingSmsEntity` | `id` | `referralId`, `householdId`, `recipientNumber`, `recipientLabel`, `messageBody`, `status` (`QUEUED`/`DISPATCHED_TO_APP`/`CONFIRMED_SENT`), timestamps |
| `imported_protocols` | `ImportedProtocolEntity` | `id` | `code`, `title`, `category`, `sourceFileName`, `contentBody`, `importedAtEpochMillis` |

---

## Build & Run Instructions

### Prerequisites
- JDK 17+ (tested with Android Studio JBR 21)
- Android SDK Platform `android-34`, `minSdk = 24`, `targetSdk = 34`
- `local.properties` pointing `sdk.dir` to your Android SDK path

### Build Debug APK & Run Unit Tests
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

### Install & Launch on Emulator
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.hc05.companion/.MainActivity
```

### AI Integration Handover
See [AI_INTEGRATION.md](AI_INTEGRATION.md) for the complete interface contracts, safety-first pipeline specification, and dependency wiring instructions.
