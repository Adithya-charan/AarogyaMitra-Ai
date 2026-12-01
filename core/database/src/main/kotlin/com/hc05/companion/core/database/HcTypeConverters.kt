package com.hc05.companion.core.database

import androidx.room.TypeConverter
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

class HcTypeConverters {
    @TypeConverter fun fromWorkerRole(v: WorkerRole): String = v.name
    @TypeConverter fun toWorkerRole(v: String): WorkerRole = WorkerRole.valueOf(v)

    @TypeConverter fun fromRiskLevel(v: RiskLevel): String = v.name
    @TypeConverter fun toRiskLevel(v: String): RiskLevel = RiskLevel.valueOf(v)

    @TypeConverter fun fromClinicalTag(v: ClinicalTag): String = v.name
    @TypeConverter fun toClinicalTag(v: String): ClinicalTag = ClinicalTag.valueOf(v)

    @TypeConverter fun fromMemberGender(v: MemberGender): String = v.name
    @TypeConverter fun toMemberGender(v: String): MemberGender = MemberGender.valueOf(v)

    @TypeConverter fun fromVisitType(v: VisitType): String = v.name
    @TypeConverter fun toVisitType(v: String): VisitType = VisitType.valueOf(v)

    @TypeConverter fun fromVisitPriority(v: VisitPriority): String = v.name
    @TypeConverter fun toVisitPriority(v: String): VisitPriority = VisitPriority.valueOf(v)

    @TypeConverter fun fromVisitStatus(v: VisitStatus): String = v.name
    @TypeConverter fun toVisitStatus(v: String): VisitStatus = VisitStatus.valueOf(v)

    @TypeConverter fun fromAppointmentCategory(v: AppointmentCategory): String = v.name
    @TypeConverter fun toAppointmentCategory(v: String): AppointmentCategory = AppointmentCategory.valueOf(v)

    @TypeConverter fun fromActivityType(v: ActivityType): String = v.name
    @TypeConverter fun toActivityType(v: String): ActivityType = ActivityType.valueOf(v)

    @TypeConverter fun fromSmsStatus(v: SmsDispatchStatus): String = v.name
    @TypeConverter fun toSmsStatus(v: String): SmsDispatchStatus = SmsDispatchStatus.valueOf(v)

    @TypeConverter fun fromProtocolCategory(v: ProtocolCategory): String = v.name
    @TypeConverter fun toProtocolCategory(v: String): ProtocolCategory = ProtocolCategory.valueOf(v)
}
