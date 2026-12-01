package com.hc05.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcConnectivityPill
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIconTile
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcLoadingState
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSectionHeader
import com.hc05.companion.core.designsystem.HcSegmentedProgressBar
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.ActivityLog
import com.hc05.companion.core.model.AppointmentCategory
import com.hc05.companion.core.model.AppointmentItem
import com.hc05.companion.core.model.SmsDispatchStatus
import com.hc05.companion.core.model.VisitPriority
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitTask
import com.hc05.companion.ui.common.connectivityKind
import com.hc05.companion.ui.common.connectivityLabel
import com.hc05.companion.ui.common.visitTypeLabel
import com.hc05.companion.ui.viewmodel.HomeUiState
import com.hc05.companion.ui.viewmodel.TimePeriod

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenVisits: () -> Unit,
    onOpenVisitsUrgent: () -> Unit,
    onOpenCareTracking: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenProtocols: () -> Unit,
    onOpenHouseholdDetail: (String) -> Unit,
    onRecordVisit: (
        visitId: String,
        status: VisitStatus,
        bp: String,
        tempC: String,
        notes: String
    ) -> Unit,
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

    val workerName = uiState.worker?.name ?: "Sunita Devi"
    val workerInitials = remember(workerName) {
        workerName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "HC" }
    }
    val greeting = when (uiState.timePeriod) {
        TimePeriod.MORNING -> hcString(LocR.string.greeting_morning, workerName)
        TimePeriod.AFTERNOON -> hcString(LocR.string.greeting_afternoon, workerName)
        TimePeriod.EVENING -> hcString(LocR.string.greeting_evening, workerName)
    }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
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
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // 1. Editorial Workspace Header
                item(key = "home_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "HC-05 · ${uiState.worker?.role?.name ?: "ASHA"}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = HcColors.Primary
                                )
                            )
                            HcConnectivityPill(
                                label = connectivityLabel(uiState.connectivityState),
                                kind = connectivityKind(uiState.connectivityState),
                                onClick = { showOfflineSheet = true }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(HcColors.ForestGreen, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = workerInitials,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = HcColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = HcColors.Primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    val village = uiState.worker?.villageName ?: "Rampur Sector B"
                                    val phc = uiState.worker?.phcName ?: "Rampur PHC"
                                    Text(
                                        text = "${uiState.formattedDate} · $village ($phc)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HcColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Daily Visit Overview
                item(key = "home_daily_overview") {
                    val percent = (uiState.completionFraction * 100).toInt()
                    HcPanel(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        containerColor = HcColors.Surface,
                        borderColor = HcColors.Border,
                        contentPadding = PaddingValues(16.dp),
                        onClick = onOpenVisits
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hcString(LocR.string.today_summary_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = HcColors.TextPrimary
                                )
                                Text(
                                    text = hcString(
                                        LocR.string.daily_progress_label,
                                        uiState.completedCount,
                                        uiState.totalTodayCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HcColors.TextSecondary
                                )
                            }
                            HcStatusBadge(
                                label = hcString(LocR.string.daily_progress_percent, percent),
                                tone = BadgeTone.EMERALD,
                                showDot = false
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HcSegmentedProgressBar(
                            completedFraction = uiState.completionFraction,
                            urgentFraction = uiState.urgentFraction,
                            height = 8.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OverviewMetricColumn(
                                label = hcString(LocR.string.metric_completed),
                                value = uiState.completedCount.toString(),
                                accentColor = HcColors.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            OverviewMetricColumn(
                                label = hcString(LocR.string.metric_remaining),
                                value = uiState.remainingCount.toString(),
                                accentColor = HcColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            OverviewMetricColumn(
                                label = hcString(LocR.string.metric_urgent),
                                value = uiState.urgentCount.toString(),
                                accentColor = if (uiState.urgentCount > 0) HcColors.Urgent else HcColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HcHairlineDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = hcString(LocR.string.synthetic_data_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextTertiary
                        )
                    }
                }

                // 3. Distinctive Health Assistant Entry + Emergency Referral & Protocols
                item(key = "home_actions_strip") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HcPanel(
                            containerColor = HcColors.PrimaryContainer,
                            borderColor = HcColors.PrimaryBorder,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
                            onClick = onOpenAssistant
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HcIconTile(
                                    icon = HcIcons.AssistantNode,
                                    tint = Color.White,
                                    containerColor = HcColors.ForestGreen,
                                    borderColor = HcColors.ForestGreen,
                                    size = 42.dp,
                                    iconSize = 21.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hcString(LocR.string.assistant_banner_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HcColors.PrimaryDark
                                    )
                                    Text(
                                        text = hcString(LocR.string.assistant_banner_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HcColors.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = hcString(LocR.string.assistant_banner_cta),
                                    tint = HcColors.PrimaryDark
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActionStripButton(
                                title = hcString(LocR.string.emergency_referral_title),
                                subtitle = hcString(LocR.string.emergency_referral_subtitle),
                                badgeText = if (uiState.queuedSmsCount > 0) "SMS: ${uiState.queuedSmsCount}" else null,
                                icon = HcIcons.EmergencyAlert,
                                iconTint = HcColors.Urgent,
                                iconBg = HcColors.UrgentContainer,
                                borderColor = HcColors.UrgentBorder,
                                onClick = { showEmergencySheet = true },
                                modifier = Modifier.weight(1f)
                            )
                            ActionStripButton(
                                title = hcString(LocR.string.protocol_quick_title),
                                subtitle = hcString(LocR.string.protocol_quick_subtitle),
                                badgeText = null,
                                icon = HcIcons.ProtocolManual,
                                iconTint = HcColors.Primary,
                                iconBg = HcColors.PrimaryContainer,
                                borderColor = HcColors.Border,
                                onClick = onOpenProtocols,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4. Prioritised Household Visit List
                item(key = "home_prioritised_visits") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HcHairlineDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            HcSectionHeader(
                                title = hcString(LocR.string.section_prioritised_visits),
                                actionLabel = hcString(LocR.string.action_view_all),
                                onActionClick = if (uiState.urgentCount > 0) onOpenVisitsUrgent else onOpenVisits
                            )
                        }

                        if (uiState.prioritisedVisits.isEmpty()) {
                            HcEmptyState(
                                icon = HcIcons.VisitsClipboard,
                                title = hcString(LocR.string.visit_status_completed),
                                description = hcString(
                                    LocR.string.daily_progress_label,
                                    uiState.completedCount,
                                    uiState.totalTodayCount
                                )
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HcColors.Surface)
                            ) {
                                HcHairlineDivider()
                                uiState.prioritisedVisits.forEachIndexed { index, visit ->
                                    PrioritisedVisitRow(
                                        visit = visit,
                                        onOpenHousehold = { onOpenHouseholdDetail(visit.householdId) },
                                        onRecordClick = { activeVisitForModal = visit }
                                    )
                                    if (index < uiState.prioritisedVisits.lastIndex) {
                                        HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                                HcHairlineDivider()
                            }
                        }
                    }
                }

                // 5. Upcoming Maternal, Immunisation & Chronic Care Reminders
                if (uiState.upcomingAppointments.isNotEmpty()) {
                    item(key = "home_appointments_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                HcSectionHeader(
                                    title = hcString(LocR.string.section_care_tracking),
                                    actionLabel = hcString(LocR.string.action_view_all),
                                    onActionClick = onOpenCareTracking
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HcColors.Surface)
                            ) {
                                HcHairlineDivider()
                                uiState.upcomingAppointments.forEachIndexed { index, appointment ->
                                    AppointmentRow(
                                        appointment = appointment,
                                        onClick = { onOpenHouseholdDetail(appointment.householdId) }
                                    )
                                    if (index < uiState.upcomingAppointments.lastIndex) {
                                        HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                    }
                                }
                                HcHairlineDivider()
                            }
                        }
                    }
                }

                // 6. Recent Household Activity
                if (uiState.recentActivity.isNotEmpty()) {
                    item(key = "home_recent_activity") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                HcSectionHeader(title = hcString(LocR.string.section_recent_activity))
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(HcColors.Surface)
                            ) {
                                HcHairlineDivider()
                                uiState.recentActivity.forEachIndexed { index, log ->
                                    RecentActivityRow(
                                        log = log,
                                        onClick = {
                                            if (log.householdId.startsWith("HH-")) {
                                                onOpenHouseholdDetail(log.householdId)
                                            }
                                        }
                                    )
                                    if (index < uiState.recentActivity.lastIndex) {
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
private fun OverviewMetricColumn(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(HcColors.Background, RoundedCornerShape(8.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum",
                color = accentColor
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HcColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionStripButton(
    title: String,
    subtitle: String,
    badgeText: String?,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HcPanel(
        modifier = modifier.heightIn(min = 100.dp),
        containerColor = HcColors.Surface,
        borderColor = borderColor,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HcIconTile(
                icon = icon,
                tint = iconTint,
                containerColor = iconBg,
                borderColor = borderColor,
                size = 34.dp,
                iconSize = 18.dp
            )
            if (!badgeText.isNullOrBlank()) {
                HcStatusBadge(label = badgeText, tone = BadgeTone.WARNING, showDot = false)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = HcColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = HcColors.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PrioritisedVisitRow(
    visit: VisitTask,
    onOpenHousehold: () -> Unit,
    onRecordClick: () -> Unit
) {
    val isUrgent = visit.priority == VisitPriority.URGENT
    val railColor = when (visit.priority) {
        VisitPriority.URGENT -> HcColors.Urgent
        VisitPriority.SCHEDULED -> HcColors.Primary
        VisitPriority.ROUTINE -> HcColors.BorderStrong
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenHousehold)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(48.dp)
                .background(railColor, RoundedCornerShape(2.dp))
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = visit.memberName,
                    style = MaterialTheme.typography.titleSmall,
                    color = HcColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isUrgent) {
                    HcStatusBadge(
                        label = hcString(LocR.string.filter_urgent),
                        tone = BadgeTone.URGENT
                    )
                }
            }
            Text(
                text = "${visit.householdId} · ${visitTypeLabel(visit.visitType)} · ${visit.scheduledTimeLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = HcColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = visit.reasonSummary,
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        OutlinedButton(
            onClick = onRecordClick,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(1.dp, HcColors.Primary),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = hcString(LocR.string.action_record_visit),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.Primary
            )
        }
    }
}

@Composable
private fun AppointmentRow(
    appointment: AppointmentItem,
    onClick: () -> Unit
) {
    val icon = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> HcIcons.VaccineVial
        AppointmentCategory.ANC -> HcIcons.MaternalHeart
        AppointmentCategory.CHRONIC_CARE -> Icons.Outlined.MonitorHeart
    }
    val tint = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> HcColors.Primary
        AppointmentCategory.ANC -> HcColors.Warning
        AppointmentCategory.CHRONIC_CARE -> HcColors.ForestGreen
    }
    val container = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> HcColors.PrimaryContainer
        AppointmentCategory.ANC -> HcColors.WarningContainer
        AppointmentCategory.CHRONIC_CARE -> HcColors.SurfaceSubtle
    }
    val border = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> HcColors.PrimaryBorder
        AppointmentCategory.ANC -> HcColors.WarningBorder
        AppointmentCategory.CHRONIC_CARE -> HcColors.Border
    }
    val tag = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> "UIP"
        AppointmentCategory.ANC -> "ANC"
        AppointmentCategory.CHRONIC_CARE -> "NCD"
    }
    val badgeTone = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> BadgeTone.EMERALD
        AppointmentCategory.ANC -> BadgeTone.WARNING
        AppointmentCategory.CHRONIC_CARE -> BadgeTone.NEUTRAL
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HcIconTile(
            icon = icon,
            tint = tint,
            containerColor = container,
            borderColor = border,
            size = 38.dp,
            iconSize = 19.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = appointment.beneficiaryName,
                style = MaterialTheme.typography.titleSmall,
                color = HcColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = appointment.title,
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${appointment.dueDateLabel} · ${appointment.dueTimeLabel} · ${appointment.locationLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = HcColors.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HcStatusBadge(label = tag, tone = badgeTone, showDot = false)
    }
}

@Composable
private fun RecentActivityRow(
    log: ActivityLog,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = HcColors.TextTertiary,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.title,
                style = MaterialTheme.typography.titleSmall,
                color = HcColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = log.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = log.timestampLabel,
            style = MaterialTheme.typography.labelSmall,
            color = HcColors.TextTertiary
        )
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HcColors.Surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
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
                containerColor = HcColors.Background,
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
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(hcString(LocR.string.action_close), color = HcColors.OnPrimary)
            }
        }
    }
}
