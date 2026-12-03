package com.hc05.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hc05.companion.core.designsystem.HcAnimatedNumberText
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcConnectivityPill
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcFeedbackBanner
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIconTile
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcLoadingState
import com.hc05.companion.core.designsystem.HcModalBottomSheet
import com.hc05.companion.core.designsystem.HcMotion
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcRadius
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSegmentedProgressBar
import com.hc05.companion.core.designsystem.LocalHcReducedMotion
import com.hc05.companion.core.designsystem.hcPressScale
import com.hc05.companion.core.designsystem.hcRipple
import com.hc05.companion.core.designsystem.rememberDebouncedAction
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.SmsDispatchStatus
import com.hc05.companion.core.model.VisitPriority
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitTask
import com.hc05.companion.ui.common.connectivityKind
import com.hc05.companion.ui.common.connectivityLabel
import com.hc05.companion.ui.common.visitTypeLabel
import com.hc05.companion.ui.viewmodel.HomeUiState
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenVisits: () -> Unit,
    onOpenVisitsPending: () -> Unit,
    onOpenVisitsUrgent: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenFindHousehold: () -> Unit,
    onOpenProtocols: () -> Unit,
    onOpenHouseholdDetail: (String) -> Unit,
    onRecordVisit: (
        visitId: String,
        status: VisitStatus,
        bp: String,
        tempC: String,
        notes: String
    ) -> Unit,
    onUndoVisit: (VisitTask) -> Unit = {},
    onSaveEmergencyReferral: (
        householdId: String,
        patientName: String,
        reason: String,
        facility: String,
        transportType: String,
        recipientNumber: String
    ) -> Unit,
    onUpdateSmsStatus: (smsId: String, status: SmsDispatchStatus) -> Unit,
    onDeleteSms: (smsId: String) -> Unit
) {
    var showOfflineSheet by remember { mutableStateOf(false) }
    var showEmergencySheet by remember { mutableStateOf(false) }
    var activeVisitForModal by remember { mutableStateOf<VisitTask?>(null) }
    var undoSnapshotBanner by remember { mutableStateOf<VisitTask?>(null) }

    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current

    LaunchedEffect(undoSnapshotBanner) {
        if (undoSnapshotBanner != null) {
            delay(4_500L)
            undoSnapshotBanner = null
        }
    }

    val workerName = uiState.worker?.name ?: "Sunita Devi"
    val workerInitials = remember(workerName) {
        workerName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "HC" }
    }
    val village = uiState.worker?.villageName ?: "Rampur"
    val urgentItems = remember(uiState.prioritisedVisits) {
        uiState.prioritisedVisits.filter { it.priority == VisitPriority.URGENT }.take(2)
    }

    val debouncedOpenAssistant = rememberDebouncedAction(onAction = onOpenAssistant)
    val debouncedOpenHouseholds = rememberDebouncedAction(onAction = onOpenFindHousehold)
    val debouncedOpenProtocols = rememberDebouncedAction(onAction = onOpenProtocols)
    val debouncedOpenUrgentAll = rememberDebouncedAction(onAction = onOpenVisitsUrgent)

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    HcLoadingState(message = hcString(LocR.string.loading_records))
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (undoSnapshotBanner != null) 88.dp else 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // 1. Clean Personal Header
                    item(key = "home_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(HcColors.ForestGreen, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = workerInitials,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = workerName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = HcColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$village · ${uiState.formattedDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HcColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            HcConnectivityPill(
                                label = connectivityLabel(uiState.connectivityState),
                                kind = connectivityKind(uiState.connectivityState),
                                onClick = { showOfflineSheet = true }
                            )
                        }
                    }

                    // 2. Daily Progress Overview (Canvas progress + fixed-size numeric transition)
                    item(key = "home_summary") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(HcRadius.lg),
                            color = HcColors.Surface,
                            border = BorderStroke(1.dp, HcColors.Border),
                            shadowElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    BigMetricBox(
                                        value = "${uiState.completedCount}/${uiState.totalTodayCount}",
                                        numericOrderKey = uiState.completedCount,
                                        label = hcString(LocR.string.metric_completed),
                                        valueColor = HcColors.Primary,
                                        onClick = onOpenVisits,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BigMetricBox(
                                        value = uiState.remainingCount.toString(),
                                        numericOrderKey = uiState.remainingCount,
                                        label = hcString(LocR.string.metric_remaining),
                                        valueColor = HcColors.TextPrimary,
                                        onClick = onOpenVisitsPending,
                                        modifier = Modifier.weight(1f)
                                    )
                                    BigMetricBox(
                                        value = uiState.urgentCount.toString(),
                                        numericOrderKey = uiState.urgentCount,
                                        label = hcString(LocR.string.metric_urgent),
                                        valueColor = if (uiState.urgentCount > 0) HcColors.Urgent else HcColors.TextPrimary,
                                        onClick = onOpenVisitsUrgent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HcSegmentedProgressBar(
                                    completedFraction = uiState.completionFraction,
                                    urgentFraction = uiState.urgentFraction,
                                    height = 10.dp
                                )
                            }
                        }
                    }

                    // 3. Tactile Quick Actions & Immediate Emergency Referral
                    item(key = "home_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PrimaryTileButton(
                                    label = hcString(LocR.string.assistant_banner_title),
                                    icon = HcIcons.AssistantNode,
                                    containerColor = HcColors.ForestGreen,
                                    contentColor = Color.White,
                                    iconBg = Color.White.copy(alpha = 0.16f),
                                    borderColor = null,
                                    rippleColor = Color.White.copy(alpha = 0.18f),
                                    onClick = debouncedOpenAssistant,
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryTileButton(
                                    label = hcString(LocR.string.home_find_household),
                                    icon = HcIcons.HouseholdsGroup,
                                    containerColor = HcColors.PrimaryContainer,
                                    contentColor = HcColors.PrimaryDark,
                                    iconBg = HcColors.Surface,
                                    borderColor = HcColors.PrimaryBorder,
                                    rippleColor = HcColors.Primary.copy(alpha = 0.16f),
                                    onClick = debouncedOpenHouseholds,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Emergency Referral — immediate access, never debounced/blocked
                            val emergencyInteraction = remember { MutableInteractionSource() }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .hcPressScale(emergencyInteraction, 0.98f),
                                shape = RoundedCornerShape(HcRadius.lg),
                                color = HcColors.UrgentContainer,
                                border = BorderStroke(1.dp, HcColors.UrgentBorder),
                                shadowElevation = 0.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = emergencyInteraction,
                                            indication = hcRipple(bounded = true, color = HcColors.Urgent.copy(alpha = 0.18f)),
                                            role = Role.Button
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showEmergencySheet = true
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(HcColors.Urgent, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = HcIcons.EmergencyAlert,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hcString(LocR.string.emergency_referral_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = HcColors.Urgent
                                        )
                                        Text(
                                            text = hcString(LocR.string.emergency_referral_subtitle),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = HcColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (uiState.queuedSmsCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .background(HcColors.Urgent, RoundedCornerShape(HcRadius.pill))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "${uiState.queuedSmsCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = HcColors.Urgent
                                    )
                                }
                            }
                        }
                    }

                    // 4. Urgent Cases Quick List or All Completed Summary
                    if (urgentItems.isNotEmpty()) {
                        item(key = "home_urgent_list") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hcString(LocR.string.section_urgent_followup),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = HcColors.TextPrimary
                                    )
                                    TextButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            debouncedOpenUrgentAll()
                                        },
                                        modifier = Modifier.heightIn(min = 44.dp)
                                    ) {
                                        Text(
                                            text = hcString(LocR.string.action_view_all),
                                            color = HcColors.Primary
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(HcRadius.lg),
                                    color = HcColors.Surface,
                                    border = BorderStroke(1.dp, HcColors.Border),
                                    shadowElevation = 0.dp
                                ) {
                                    Column {
                                        urgentItems.forEachIndexed { idx, visit ->
                                            SimpleUrgentRow(
                                                visit = visit,
                                                onOpenHousehold = { onOpenHouseholdDetail(visit.householdId) },
                                                onUpdateClick = { activeVisitForModal = visit }
                                            )
                                            if (idx < urgentItems.lastIndex) {
                                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (uiState.totalTodayCount > 0 && uiState.remainingCount == 0) {
                        item(key = "home_all_done") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(HcRadius.lg),
                                color = HcColors.Surface,
                                border = BorderStroke(1.dp, HcColors.PrimaryBorder),
                                shadowElevation = 0.dp
                            ) {
                                HcEmptyState(
                                    icon = Icons.Outlined.CheckCircle,
                                    title = hcString(LocR.string.all_visits_done_title),
                                    description = hcString(LocR.string.all_visits_done_desc),
                                    tint = HcColors.Primary,
                                    containerColor = HcColors.PrimaryContainer,
                                    borderColor = HcColors.PrimaryBorder,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // 5. Simple 1-line Protocols Shortcut
                    item(key = "home_protocols_link") {
                        val protoInteraction = remember { MutableInteractionSource() }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .hcPressScale(protoInteraction, 0.985f),
                            shape = RoundedCornerShape(HcRadius.md),
                            color = HcColors.Surface,
                            border = BorderStroke(1.dp, HcColors.Border),
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = protoInteraction,
                                        indication = hcRipple(bounded = true),
                                        role = Role.Button
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        debouncedOpenProtocols()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = HcIcons.ProtocolManual,
                                    contentDescription = null,
                                    tint = HcColors.Primary,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = hcString(LocR.string.protocol_quick_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = HcColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = HcColors.TextTertiary
                                )
                            }
                        }
                    }
                }
            }

            // Floating Confirmation & Undo Banner
            AnimatedVisibility(
                visible = undoSnapshotBanner != null,
                enter = slideInVertically(HcMotion.componentSpec(reducedMotion)) { it } +
                    fadeIn(HcMotion.selectionSpec(reducedMotion)),
                exit = slideOutVertically(HcMotion.buttonSpec(reducedMotion)) { it } +
                    fadeOut(HcMotion.tapSpec(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                undoSnapshotBanner?.let { snapshot ->
                    HcFeedbackBanner(
                        message = hcString(LocR.string.visit_recorded_banner, snapshot.memberName),
                        undoLabel = hcString(LocR.string.action_undo),
                        onUndo = {
                            onUndoVisit(snapshot)
                            undoSnapshotBanner = null
                        }
                    )
                }
            }
        }
    }

    activeVisitForModal?.let { visit ->
        RecordVisitSheet(
            visit = visit,
            onDismiss = { activeVisitForModal = null },
            onSave = { status, bp, tempC, notes ->
                val prior = visit
                onRecordVisit(visit.id, status, bp, tempC, notes)
                activeVisitForModal = null
                undoSnapshotBanner = prior
            }
        )
    }

    if (showEmergencySheet) {
        EmergencyReferralSheet(
            pendingSmsList = uiState.pendingSmsList,
            onDismiss = { showEmergencySheet = false },
            onSaveReferral = { patient, reason, facility, transport, recipientNumber ->
                onSaveEmergencyReferral("EMERGENCY", patient, reason, facility, transport, recipientNumber)
            },
            onUpdateSmsStatus = onUpdateSmsStatus,
            onDeleteSms = onDeleteSms
        )
    }

    if (showOfflineSheet) {
        OfflineStorageSheet(
            householdCount = uiState.storageStatus.totalHouseholds,
            visitCount = uiState.storageStatus.totalVisits,
            connectivityLabel = connectivityLabel(uiState.connectivityState),
            onDismiss = { showOfflineSheet = false }
        )
    }
}

@Composable
private fun BigMetricBox(
    value: String,
    numericOrderKey: Int,
    label: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val debouncedClick = rememberDebouncedAction(onAction = onClick)
    Column(
        modifier = modifier
            .hcPressScale(interactionSource, 0.96f)
            .clip(RoundedCornerShape(HcRadius.sm))
            .clickable(
                interactionSource = interactionSource,
                indication = hcRipple(bounded = true),
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                debouncedClick()
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HcAnimatedNumberText(
            valueText = value,
            numericOrderKey = numericOrderKey,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = HcColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PrimaryTileButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBg: Color,
    borderColor: Color?,
    rippleColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .heightIn(min = 108.dp)
            .hcPressScale(interactionSource, 0.97f),
        shape = RoundedCornerShape(HcRadius.lg),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = hcRipple(bounded = true, color = rippleColor),
                    role = Role.Button
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SimpleUrgentRow(
    visit: VisitTask,
    onOpenHousehold: () -> Unit,
    onUpdateClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val debouncedOpen = rememberDebouncedAction(onAction = onOpenHousehold)
    val debouncedUpdate = rememberDebouncedAction(onAction = onUpdateClick)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = hcRipple(bounded = true),
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                debouncedOpen()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(HcColors.Urgent, CircleShape)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = visit.memberName,
                style = MaterialTheme.typography.titleSmall,
                color = HcColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${visitTypeLabel(visit.visitType)} · ${visit.scheduledTimeLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                debouncedUpdate()
            },
            modifier = Modifier.heightIn(min = 44.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineStorageSheet(
    householdCount: Int,
    visitCount: Int,
    connectivityLabel: String,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val closeInteraction = remember { MutableInteractionSource() }
    HcModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HcIconTile(
                    icon = Icons.Outlined.CloudOff,
                    tint = HcColors.Primary,
                    containerColor = HcColors.PrimaryContainer,
                    borderColor = HcColors.PrimaryBorder,
                    size = 40.dp
                )
                Column {
                    Text(
                        text = hcString(LocR.string.offline_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = HcColors.TextPrimary
                    )
                    Text(
                        text = connectivityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = HcColors.Primary
                    )
                }
            }

            Text(
                text = hcString(LocR.string.offline_sheet_body),
                style = MaterialTheme.typography.bodyMedium,
                color = HcColors.TextSecondary
            )

            HcPanel(
                containerColor = HcColors.SurfaceSubtle,
                borderColor = HcColors.Border,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = HcColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = hcString(LocR.string.offline_sheet_records, householdCount, visitCount),
                        style = MaterialTheme.typography.labelLarge,
                        color = HcColors.TextPrimary
                    )
                }
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                },
                interactionSource = closeInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .hcPressScale(closeInteraction, 0.975f),
                colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                shape = RoundedCornerShape(HcRadius.md)
            ) {
                Text(hcString(LocR.string.action_close), color = HcColors.OnPrimary)
            }
        }
    }
}
