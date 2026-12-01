package com.hc05.companion.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.ConnectivityBadgeKind
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.ClinicalTag
import com.hc05.companion.core.model.ConnectivityState
import com.hc05.companion.core.model.ProtocolCategory
import com.hc05.companion.core.model.RiskLevel
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitType

@Composable
fun visitTypeLabel(type: VisitType): String {
    val resId = when (type) {
        VisitType.ANC_CHECKUP -> LocR.string.visit_type_anc
        VisitType.HBNC_NEWBORN -> LocR.string.visit_type_hbnc
        VisitType.IMMUNISATION -> LocR.string.visit_type_immunisation
        VisitType.GENERAL_FOLLOWUP -> LocR.string.visit_type_followup
        VisitType.NUTRITION_CHECK -> LocR.string.visit_type_nutrition
        VisitType.POSTNATAL_CARE -> LocR.string.visit_type_postnatal
    }
    return hcString(resId)
}

@Composable
fun visitStatusLabel(status: VisitStatus): String {
    val resId = when (status) {
        VisitStatus.PENDING -> LocR.string.visit_status_pending
        VisitStatus.COMPLETED -> LocR.string.visit_status_completed
        VisitStatus.REFERRED -> LocR.string.visit_status_referred
        VisitStatus.RESCHEDULED -> LocR.string.visit_status_rescheduled
    }
    return hcString(resId)
}

fun visitStatusTone(status: VisitStatus): BadgeTone = when (status) {
    VisitStatus.COMPLETED -> BadgeTone.EMERALD
    VisitStatus.REFERRED -> BadgeTone.URGENT
    VisitStatus.RESCHEDULED -> BadgeTone.WARNING
    VisitStatus.PENDING -> BadgeTone.NEUTRAL
}

@Composable
fun riskLevelLabel(riskLevel: RiskLevel): String {
    val resId = when (riskLevel) {
        RiskLevel.HIGH -> LocR.string.risk_high
        RiskLevel.MODERATE -> LocR.string.risk_moderate
        RiskLevel.LOW -> LocR.string.risk_low
    }
    return hcString(resId)
}

fun riskLevelTone(riskLevel: RiskLevel): BadgeTone = when (riskLevel) {
    RiskLevel.HIGH -> BadgeTone.URGENT
    RiskLevel.MODERATE -> BadgeTone.WARNING
    RiskLevel.LOW -> BadgeTone.EMERALD
}

@Composable
fun connectivityLabel(state: ConnectivityState): String = when (state) {
    ConnectivityState.OFFLINE -> hcString(LocR.string.conn_offline)
    ConnectivityState.LIMITED -> hcString(LocR.string.conn_limited)
    ConnectivityState.ONLINE_LOCAL_FIRST -> hcString(LocR.string.conn_online_local)
}

fun connectivityKind(state: ConnectivityState): ConnectivityBadgeKind = when (state) {
    ConnectivityState.OFFLINE -> ConnectivityBadgeKind.OFFLINE
    ConnectivityState.LIMITED -> ConnectivityBadgeKind.LIMITED
    ConnectivityState.ONLINE_LOCAL_FIRST -> ConnectivityBadgeKind.ONLINE_LOCAL
}

fun clinicalTagLabel(tag: ClinicalTag): String? = when (tag) {
    ClinicalTag.NONE -> null
    ClinicalTag.ANC -> "ANC"
    ClinicalTag.HIGH_RISK_ANC -> "High-Risk ANC"
    ClinicalTag.NEWBORN -> "HBNC Newborn"
    ClinicalTag.INFANT_IMMUNISATION -> "Immunisation"
    ClinicalTag.CHRONIC_CARE -> "Chronic Care"
    ClinicalTag.ELDERLY -> "Elderly Care"
}

@Immutable
data class ProtocolEntry(
    val id: String,
    val code: String,
    val category: ProtocolCategory,
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:StringRes val bodyRes: Int,
    val tone: BadgeTone
)

object StaticProtocolCatalog {
    val entries: List<ProtocolEntry> = listOf(
        ProtocolEntry(
            id = "proto_anc",
            code = "ANC-01",
            category = ProtocolCategory.MATERNAL,
            titleRes = LocR.string.proto_anc_title,
            subtitleRes = LocR.string.proto_anc_sub,
            bodyRes = LocR.string.proto_anc_body,
            tone = BadgeTone.URGENT
        ),
        ProtocolEntry(
            id = "proto_hbnc",
            code = "HBNC-02",
            category = ProtocolCategory.NEWBORN_CHILD,
            titleRes = LocR.string.proto_hbnc_title,
            subtitleRes = LocR.string.proto_hbnc_sub,
            bodyRes = LocR.string.proto_hbnc_body,
            tone = BadgeTone.EMERALD
        ),
        ProtocolEntry(
            id = "proto_imm",
            code = "UIP-03",
            category = ProtocolCategory.NEWBORN_CHILD,
            titleRes = LocR.string.proto_imm_title,
            subtitleRes = LocR.string.proto_imm_sub,
            bodyRes = LocR.string.proto_imm_body,
            tone = BadgeTone.EMERALD
        ),
        ProtocolEntry(
            id = "proto_ors",
            code = "IMNCI-04",
            category = ProtocolCategory.NEWBORN_CHILD,
            titleRes = LocR.string.proto_ors_title,
            subtitleRes = LocR.string.proto_ors_sub,
            bodyRes = LocR.string.proto_ors_body,
            tone = BadgeTone.WARNING
        ),
        ProtocolEntry(
            id = "proto_fever",
            code = "NVBDCP-05",
            category = ProtocolCategory.FEVER_TRIAGE,
            titleRes = LocR.string.proto_fever_title,
            subtitleRes = LocR.string.proto_fever_sub,
            bodyRes = LocR.string.proto_fever_body,
            tone = BadgeTone.WARNING
        ),
        ProtocolEntry(
            id = "proto_emerg",
            code = "REF-06",
            category = ProtocolCategory.FEVER_TRIAGE,
            titleRes = LocR.string.proto_emerg_title,
            subtitleRes = LocR.string.proto_emerg_sub,
            bodyRes = LocR.string.proto_emerg_body,
            tone = BadgeTone.URGENT
        )
    )
}
