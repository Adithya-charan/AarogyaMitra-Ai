package com.hc05.companion.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.hc05.companion.core.model.ActivityType
import com.hc05.companion.core.model.AppointmentCategory
import com.hc05.companion.core.model.ClinicalTag
import com.hc05.companion.core.model.MemberGender
import com.hc05.companion.core.model.ProtocolCategory
import com.hc05.companion.core.model.RiskLevel
import com.hc05.companion.core.model.SmsDispatchStatus
import com.hc05.companion.core.model.VisitPriority
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitType
import com.hc05.companion.core.model.WorkerRole

@Entity(tableName = "worker_profile")
data class WorkerProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: WorkerRole,
    val workerCode: String,
    val villageName: String,
    val subCentre: String,
    val phcName: String,
    val ward: String,
    val phoneNumber: String
)

@Entity(tableName = "households")
data class HouseholdEntity(
    @PrimaryKey val id: String,
    val headName: String,
    val hamletOrWard: String,
    val landmark: String,
    val riskLevel: RiskLevel,
    val hasPregnantMember: Boolean,
    val hasInfantMember: Boolean,
    val totalMembers: Int,
    val lastVisitedEpochMillis: Long,
    val notes: String,
    val isSynthetic: Boolean
)

@Entity(
    tableName = "household_members",
    foreignKeys = [
        ForeignKey(
            entity = HouseholdEntity::class,
            parentColumns = ["id"],
            childColumns = ["householdId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("householdId")]
)
data class HouseholdMemberEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "visit_tasks", indices = [Index("householdId"), Index("status")])
data class VisitTaskEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "appointments", indices = [Index("householdId")])
data class AppointmentEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "activity_logs", indices = [Index("createdAtEpochMillis")])
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val householdId: String,
    val title: String,
    val subtitle: String,
    val timestampLabel: String,
    val activityType: ActivityType,
    val createdAtEpochMillis: Long
)

@Entity(tableName = "emergency_referrals")
data class EmergencyReferralEntity(
    @PrimaryKey val id: String,
    val householdId: String,
    val patientName: String,
    val reason: String,
    val destinationFacility: String,
    val transportType: String,
    val notes: String,
    val createdAtEpochMillis: Long
)

@Entity(tableName = "pending_sms_queue", indices = [Index("status"), Index("createdAtEpochMillis")])
data class PendingSmsEntity(
    @PrimaryKey val id: String,
    val referralId: String,
    val householdId: String,
    val recipientNumber: String,
    val recipientLabel: String,
    val messageBody: String,
    val status: SmsDispatchStatus,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)

@Entity(tableName = "imported_protocols", indices = [Index("category"), Index("importedAtEpochMillis")])
data class ImportedProtocolEntity(
    @PrimaryKey val id: String,
    val code: String,
    val title: String,
    val category: ProtocolCategory,
    val sourceFileName: String,
    val contentBody: String,
    val importedAtEpochMillis: Long
)
