package com.hc05.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcDetailTopBar
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcLoadingState
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSectionHeader
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.ClinicalTag
import com.hc05.companion.core.model.HouseholdMember
import com.hc05.companion.core.model.RiskLevel
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitTask
import com.hc05.companion.ui.common.clinicalTagLabel
import com.hc05.companion.ui.common.riskLevelLabel
import com.hc05.companion.ui.common.riskLevelTone
import com.hc05.companion.ui.common.visitStatusLabel
import com.hc05.companion.ui.common.visitStatusTone
import com.hc05.companion.ui.common.visitTypeLabel
import com.hc05.companion.ui.viewmodel.HouseholdDetailUiState

@Composable
fun HouseholdDetailScreen(
    uiState: HouseholdDetailUiState,
    onBackClick: () -> Unit,
    onUpdateHousehold: (
        householdId: String,
        headName: String,
        hamletOrWard: String,
        landmark: String,
        riskLevel: RiskLevel,
        hasPregnantMember: Boolean,
        hasInfantMember: Boolean,
        notes: String
    ) -> Unit,
    onUpsertMember: (HouseholdMember) -> Unit,
    onDeleteMember: (memberId: String, householdId: String) -> Unit,
    onRecordVisit: (visitId: String, status: VisitStatus, bp: String, tempC: String, notes: String) -> Unit
) {
    val detail = uiState.detail
    var activeVisitForModal by remember { mutableStateOf<VisitTask?>(null) }
    var showEditHouseholdSheet by remember { mutableStateOf(false) }
    var memberSheetTarget by remember { mutableStateOf<Pair<Boolean, HouseholdMember?>?>(null) }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            HcDetailTopBar(
                title = detail?.household?.headName ?: "",
                subtitle = detail?.household?.let { "${it.id} · ${it.hamletOrWard}" },
                backContentDescription = hcString(LocR.string.action_back),
                onBackClick = onBackClick
            )

            when {
                uiState.isLoading -> {
                    HcLoadingState(message = hcString(LocR.string.loading_records))
                }
                detail == null -> {
                    HcEmptyState(
                        icon = HcIcons.HouseholdsGroup,
                        title = hcString(LocR.string.empty_households_title),
                        description = hcString(LocR.string.empty_households_desc)
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "hh_overview") {
                            val hh = detail.household
                            HcPanel(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                                containerColor = HcColors.Surface,
                                borderColor = HcColors.Border
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hh.landmark,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HcColors.TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    HcStatusBadge(
                                        label = riskLevelLabel(hh.riskLevel),
                                        tone = riskLevelTone(hh.riskLevel)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = hcString(LocR.string.household_detail_notes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HcColors.TextSecondary
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = hh.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HcColors.TextPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { showEditHouseholdSheet = true },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        border = BorderStroke(1.dp, HcColors.BorderStrong),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = HcColors.Primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = hcString(LocR.string.action_edit),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = HcColors.Primary
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "hh_members") {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hcString(LocR.string.household_detail_members),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = HcColors.TextPrimary
                                        )
                                        Text(
                                            text = hcString(LocR.string.member_tap_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HcColors.TextTertiary
                                        )
                                    }
                                    TextButton(
                                        onClick = { memberSheetTarget = true to null },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = HcColors.Primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = hcString(LocR.string.member_add_title),
                                            color = HcColors.Primary
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(HcColors.Surface)
                                ) {
                                    HcHairlineDivider()
                                    detail.members.forEachIndexed { index, member ->
                                        MemberRow(
                                            member = member,
                                            onClick = { memberSheetTarget = true to member }
                                        )
                                        if (index < detail.members.lastIndex) {
                                            HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                        }
                                    }
                                    HcHairlineDivider()
                                }
                            }
                        }

                        if (uiState.visits.isNotEmpty()) {
                            item(key = "hh_visits") {
                                Column {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                        HcSectionHeader(title = hcString(LocR.string.household_detail_visits))
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(HcColors.Surface)
                                    ) {
                                        HcHairlineDivider()
                                        uiState.visits.forEachIndexed { index, visit ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${visit.memberName} · ${visitTypeLabel(visit.visitType)}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = HcColors.TextPrimary,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    HcStatusBadge(
                                                        label = visitStatusLabel(visit.status),
                                                        tone = visitStatusTone(visit.status)
                                                    )
                                                }
                                                Text(
                                                    text = visit.reasonSummary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = HcColors.TextSecondary
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { activeVisitForModal = visit },
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                        border = BorderStroke(1.dp, HcColors.Primary),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                                    ) {
                                                        Text(
                                                            text = hcString(LocR.string.action_record_visit),
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = HcColors.Primary
                                                        )
                                                    }
                                                }
                                            }
                                            if (index < uiState.visits.lastIndex) {
                                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                            }
                                        }
                                        HcHairlineDivider()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditHouseholdSheet && detail != null) {
        val hh = detail.household
        EditHouseholdSheet(
            household = hh,
            onDismiss = { showEditHouseholdSheet = false },
            onSave = { head, ward, landmark, risk, anc, infant, notes ->
                onUpdateHousehold(hh.id, head, ward, landmark, risk, anc, infant, notes)
                showEditHouseholdSheet = false
            }
        )
    }

    val activeMemberPair = memberSheetTarget
    if (activeMemberPair != null && detail != null) {
        MemberProfileSheet(
            householdId = detail.household.id,
            existingMember = activeMemberPair.second,
            onDismiss = { memberSheetTarget = null },
            onSave = { updated ->
                onUpsertMember(updated)
                memberSheetTarget = null
            },
            onDelete = { memberId ->
                onDeleteMember(memberId, detail.household.id)
                memberSheetTarget = null
            }
        )
    }

    activeVisitForModal?.let { visit ->
        RecordVisitSheet(
            visit = visit,
            onDismiss = { activeVisitForModal = null },
            onSave = { status, bp, tempC, notes ->
                onRecordVisit(visit.id, status, bp, tempC, notes)
                activeVisitForModal = null
            }
        )
    }
}

@Composable
private fun MemberRow(
    member: HouseholdMember,
    onClick: () -> Unit
) {
    val ageText = if (member.ageYears > 0) "${member.ageYears}y" else "${member.ageMonths}m"
    val tagLabel = clinicalTagLabel(member.clinicalTag)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${member.fullName} ($ageText)",
                    style = MaterialTheme.typography.titleSmall,
                    color = HcColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (tagLabel != null) {
                    HcStatusBadge(
                        label = tagLabel,
                        tone = when (member.clinicalTag) {
                            ClinicalTag.HIGH_RISK_ANC -> BadgeTone.URGENT
                            ClinicalTag.ANC, ClinicalTag.NEWBORN -> BadgeTone.WARNING
                            else -> BadgeTone.EMERALD
                        },
                        showDot = false
                    )
                }
            }
            Text(
                text = "${member.relationshipToHead} · Next: ${member.nextDueLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary
            )
            val historySummary = listOfNotNull(
                member.bloodGroup.takeIf { it.isNotBlank() }?.let { "Blood $it" },
                member.chronicConditions.takeIf { it.isNotBlank() },
                member.lastVitalsSummary.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            if (historySummary.isNotBlank()) {
                Text(
                    text = historySummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.Primary
                )
            } else if (member.notes.isNotBlank() && member.notes != "—") {
                Text(
                    text = member.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.TextTertiary
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = HcColors.TextTertiary
        )
    }
}
