package com.hc05.companion.core.model

enum class WorkerRole {
    ASHA,
    ANM
}

data class HealthWorker(
    val id: String,
    val name: String,
    val role: WorkerRole,
    val workerCode: String,
    val villageName: String,
    val subCentre: String,
    val phcName: String,
    val ward: String,
    val phoneNumber: String
)

enum class RiskLevel {
    LOW,
    MODERATE,
    HIGH
}

enum class ClinicalTag {
    NONE,
    ANC,
    HIGH_RISK_ANC,
    NEWBORN,
    INFANT_IMMUNISATION,
    CHRONIC_CARE,
    ELDERLY
}

enum class MemberGender {
    FEMALE,
    MALE,
    OTHER
}

data class Household(
    val id: String,
    val headName: String,
    val hamletOrWard: String,
    val landmark: String,
    val riskLevel: RiskLevel,
    val hasPregnantMember: Boolean,
    val hasInfantMember: Boolean,
    val totalMembers: Int,
    val lastVisitedEpochMillis: Long,
    val notes: String,
    val isSynthetic: Boolean = true
)

data class HouseholdMember(
    val id: String,
    val householdId: String,
    val fullName: String,
    val ageYears: Int,
    val ageMonths: Int,
    val gender: MemberGender,
    val relationshipToHead: String,
    val clinicalTag: ClinicalTag,
    val nextDueLabel: String,
    val notes: String,
    val bloodGroup: String = "",
    val chronicConditions: String = "",
    val allergies: String = "",
    val maternalGestationalInfo: String = "",
    val immunisationHistory: String = "",
    val lastVitalsSummary: String = ""
)

data class HouseholdWithMembers(
    val household: Household,
    val members: List<HouseholdMember>
)

enum class VisitType {
    ANC_CHECKUP,
    HBNC_NEWBORN,
    IMMUNISATION,
    GENERAL_FOLLOWUP,
    NUTRITION_CHECK,
    POSTNATAL_CARE
}

enum class VisitPriority {
    URGENT,
    SCHEDULED,
    ROUTINE
}

enum class VisitStatus {
    PENDING,
    COMPLETED,
    REFERRED,
    RESCHEDULED
}

data class VisitTask(
    val id: String,
    val householdId: String,
    val householdHeadName: String,
    val memberName: String,
    val visitType: VisitType,
    val priority: VisitPriority,
    val status: VisitStatus,
    val scheduledDateLabel: String,
    val scheduledTimeLabel: String,
    val dueOrder: Int,
    val reasonSummary: String,
    val clinicalNotes: String,
    val recordedBp: String,
    val recordedTempC: String,
    val completedAtEpochMillis: Long?
)

enum class AppointmentCategory {
    IMMUNISATION,
    ANC,
    CHRONIC_CARE
}

data class AppointmentItem(
    val id: String,
    val householdId: String,
    val beneficiaryName: String,
    val category: AppointmentCategory,
    val title: String,
    val dueDateLabel: String,
    val dueTimeLabel: String,
    val locationLabel: String,
    val isDueToday: Boolean,
    val isCompleted: Boolean = false,
    val notes: String = ""
)

enum class ActivityType {
    VISIT_COMPLETED,
    REFERRAL_LOGGED,
    HOUSEHOLD_ADDED,
    VITALS_RECORDED
}

data class ActivityLog(
    val id: String,
    val householdId: String,
    val title: String,
    val subtitle: String,
    val timestampLabel: String,
    val activityType: ActivityType,
    val createdAtEpochMillis: Long
)

data class EmergencyReferral(
    val id: String,
    val householdId: String,
    val patientName: String,
    val reason: String,
    val destinationFacility: String,
    val transportType: String,
    val notes: String,
    val createdAtEpochMillis: Long
)

data class LocalStorageStatus(
    val isOfflineMode: Boolean = true,
    val databaseReady: Boolean = true,
    val pendingLocalRecords: Int = 0,
    val totalHouseholds: Int = 0,
    val totalVisits: Int = 0,
    val lastUpdatedLabel: String = "Local SQLite"
)

enum class AppLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String
) {
    ENGLISH("en", "English", "English"),
    TELUGU("te", "Telugu", "తెలుగు"),
    HINDI("hi", "Hindi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class AssistantMessageRole {
    USER,
    SYSTEM_NOTICE
}

data class AssistantMessage(
    val id: String,
    val role: AssistantMessageRole,
    val text: String,
    val timestampLabel: String,
    val suggestedProtocolId: String? = null
)

data class ProtocolGuide(
    val id: String,
    val categoryKey: String,
    val titleResKey: String,
    val subtitleResKey: String,
    val urgencyLevel: RiskLevel
)

enum class ThemePreference(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemePreference =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class ConnectivityState {
    OFFLINE,
    LIMITED,
    ONLINE_LOCAL_FIRST
}

enum class SmsDispatchStatus {
    QUEUED,
    DISPATCHED_TO_APP,
    CONFIRMED_SENT
}

data class PendingSms(
    val id: String,
    val referralId: String,
    val householdId: String,
    val recipientNumber: String,
    val recipientLabel: String,
    val messageBody: String,
    val status: SmsDispatchStatus,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

data class ImportedProtocol(
    val id: String,
    val code: String,
    val title: String,
    val category: ProtocolCategory,
    val sourceFileName: String,
    val contentBody: String,
    val importedAtEpochMillis: Long
)

enum class ProtocolCategory {
    ALL,
    MATERNAL,
    NEWBORN_CHILD,
    FEVER_TRIAGE
}

