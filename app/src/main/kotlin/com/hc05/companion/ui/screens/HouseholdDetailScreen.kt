package com.hc05.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcDetailTopBar
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcLoadingState
import com.hc05.companion.core.designsystem.HcMotion
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcRadius
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSectionHeader
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.designsystem.LocalHcReducedMotion
import com.hc05.companion.core.designsystem.hcPressScale
import com.hc05.companion.core.designsystem.hcRipple
import com.hc05.companion.core.designsystem.rememberDebouncedAction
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
    var notesExpanded by remember { mutableStateOf(true) }

    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current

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
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (notesExpanded) 180f else 0f,
                                animationSpec = HcMotion.selectionSpec(reducedMotion),
                                label = "hh_notes_chevron"
                            )
                            val editInteraction = remember { MutableInteractionSource() }

                            HcPanel(
                                modifier = Modifier
                                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                                    .animateContentSize(HcMotion.componentSpec(reducedMotion)),
                                containerColor = HcColors.Surface,
                                borderColor = HcColors.Border,
                                shape = RoundedCornerShape(HcRadius.lg),
                                shadowElevation = 0.dp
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

                                Spacer(modifier = Modifier.height(10.dp))
                                HcHairlineDivider()

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(HcRadius.xs))
                                        .clickable(role = Role.Button) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            notesExpanded = !notesExpanded
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hcString(LocR.string.household_detail_notes),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HcColors.TextSecondary
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ExpandMore,
                                        contentDescription = null,
                                        tint = HcColors.TextSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = chevronRotation }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = notesExpanded,
                                    enter = expandVertically(HcMotion.componentSpec(reducedMotion)) +
                                        fadeIn(HcMotion.selectionSpec(reducedMotion)),
                                    exit = shrinkVertically(HcMotion.selectionSpec(reducedMotion)) +
                                        fadeOut(HcMotion.tapSpec(reducedMotion))
                                ) {
                                    Text(
                                        text = hh.notes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HcColors.TextPrimary,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showEditHouseholdSheet = true
                                        },
                                        interactionSource = editInteraction,
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .hcPressScale(editInteraction, 0.96f),
                                        border = BorderStroke(1.dp, HcColors.BorderStrong),
                                        shape = RoundedCornerShape(HcRadius.pill),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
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
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            memberSheetTarget = true to null
                                        },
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
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(HcRadius.lg),
                                    color = HcColors.Surface,
                                    border = BorderStroke(1.dp, HcColors.Border),
                                    shadowElevation = 0.dp
                                ) {
                                    Column {
                                        detail.members.forEachIndexed { index, member ->
                                            MemberRow(
                                                member = member,
                                                onClick = { memberSheetTarget = true to member }
                                            )
                                            if (index < detail.members.lastIndex) {
                                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.visits.isNotEmpty()) {
                            item(key = "hh_visits") {
                                Column {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                        HcSectionHeader(title = hcString(LocR.string.household_detail_visits))
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        shape = RoundedCornerShape(HcRadius.lg),
                                        color = HcColors.Surface,
                                        border = BorderStroke(1.dp, HcColors.Border),
                                        shadowElevation = 0.dp
                                    ) {
                                        Column {
                                            uiState.visits.forEachIndexed { index, visit ->
                                                val btnInteraction = remember(visit.id) { MutableInteractionSource() }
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
                                                            onClick = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                activeVisitForModal = visit
                                                            },
                                                            interactionSource = btnInteraction,
                                                            modifier = Modifier
                                                                .heightIn(min = 44.dp)
                                                                .hcPressScale(btnInteraction, 0.96f),
                                                            border = BorderStroke(1.dp, HcColors.PrimaryBorder),
                                                            shape = RoundedCornerShape(HcRadius.pill),
                                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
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
                                        }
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
    val haptic = LocalHapticFeedback.current
    val debouncedClick = rememberDebouncedAction(onAction = onClick)
    val ageText = if (member.ageYears > 0) "${member.ageYears}y" else "${member.ageMonths}m"
    val tagLabel = clinicalTagLabel(member.clinicalTag)
    val initial = member.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    val isUrgentTag = member.clinicalTag == ClinicalTag.HIGH_RISK_ANC

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = hcRipple(bounded = true),
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                debouncedClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (isUrgentTag) HcColors.UrgentContainer else HcColors.PrimaryContainer,
                    CircleShape
                )
                .border(
                    1.dp,
                    if (isUrgentTag) HcColors.UrgentBorder else HcColors.PrimaryBorder,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleSmall,
                color = if (isUrgentTag) HcColors.Urgent else HcColors.PrimaryDark
            )
        }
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
                text = "${member.relationshipToHead} · ${member.nextDueLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary
            )
            val historySummary = listOfNotNull(
                member.bloodGroup.takeIf { it.isNotBlank() },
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
