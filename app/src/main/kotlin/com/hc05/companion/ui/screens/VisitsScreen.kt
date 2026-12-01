package com.hc05.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcFilterChip
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIconTile
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcLoadingState
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSearchBar
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.AppointmentCategory
import com.hc05.companion.core.model.AppointmentItem
import com.hc05.companion.core.model.Household
import com.hc05.companion.core.model.VisitPriority
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitTask
import com.hc05.companion.core.model.VisitType
import com.hc05.companion.ui.common.visitStatusLabel
import com.hc05.companion.ui.common.visitStatusTone
import com.hc05.companion.ui.common.visitTypeLabel
import com.hc05.companion.ui.viewmodel.VisitFilter
import com.hc05.companion.ui.viewmodel.VisitsSectionMode
import com.hc05.companion.ui.viewmodel.VisitsUiState

@Composable
fun VisitsScreen(
    uiState: VisitsUiState,
    onSectionModeChange: (VisitsSectionMode) -> Unit,
    onFilterChange: (VisitFilter) -> Unit,
    onCareCategoryChange: (AppointmentCategory?) -> Unit,
    onSearchChange: (String) -> Unit,
    onRecordVisit: (visitId: String, status: VisitStatus, bp: String, tempC: String, notes: String) -> Unit,
    onScheduleVisit: (
        household: Household,
        memberName: String,
        visitType: VisitType,
        priority: VisitPriority,
        reason: String
    ) -> Unit,
    onToggleCareCompleted: (appointmentId: String) -> Unit,
    onAddCareMilestone: (
        householdId: String,
        beneficiaryName: String,
        category: AppointmentCategory,
        title: String,
        dueDateLabel: String,
        dueTimeLabel: String,
        locationLabel: String,
        notes: String
    ) -> Unit,
    onOpenHouseholdDetail: (String) -> Unit
) {
    var activeVisitForModal by remember { mutableStateOf<VisitTask?>(null) }
    var showNewVisitSheet by remember { mutableStateOf(false) }
    var showNewCareSheet by remember { mutableStateOf(false) }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hcString(LocR.string.visits_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HcColors.TextPrimary
                        )
                        Text(
                            text = hcString(LocR.string.visits_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                    Button(
                        onClick = {
                            if (uiState.sectionMode == VisitsSectionMode.DAILY_VISITS) {
                                showNewVisitSheet = true
                            } else {
                                showNewCareSheet = true
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.sectionMode == VisitsSectionMode.DAILY_VISITS) {
                                hcString(LocR.string.action_add_visit)
                            } else {
                                hcString(LocR.string.action_add_care_milestone)
                            },
                            color = HcColors.OnPrimary
                        )
                    }
                }

                // Mode Switch: Daily Visits vs Maternal/Immunisation/Chronic Care Tracking
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HcFilterChip(
                        label = hcString(LocR.string.nav_visits),
                        selected = uiState.sectionMode == VisitsSectionMode.DAILY_VISITS,
                        onClick = { onSectionModeChange(VisitsSectionMode.DAILY_VISITS) },
                        modifier = Modifier.weight(1f)
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.section_care_tracking),
                        selected = uiState.sectionMode == VisitsSectionMode.CARE_TRACKING,
                        onClick = { onSectionModeChange(VisitsSectionMode.CARE_TRACKING) },
                        modifier = Modifier.weight(1.3f)
                    )
                }

                HcSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = hcString(LocR.string.visits_search_hint),
                    clearContentDescription = hcString(LocR.string.assistant_clear)
                )

                if (uiState.sectionMode == VisitsSectionMode.DAILY_VISITS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HcFilterChip(
                            label = "${hcString(LocR.string.filter_all)} (${uiState.totalCount})",
                            selected = uiState.selectedFilter == VisitFilter.ALL,
                            onClick = { onFilterChange(VisitFilter.ALL) }
                        )
                        HcFilterChip(
                            label = "${hcString(LocR.string.filter_due_today)} (${uiState.pendingCount})",
                            selected = uiState.selectedFilter == VisitFilter.PENDING,
                            onClick = { onFilterChange(VisitFilter.PENDING) }
                        )
                        HcFilterChip(
                            label = "${hcString(LocR.string.filter_urgent)} (${uiState.urgentCount})",
                            selected = uiState.selectedFilter == VisitFilter.URGENT,
                            onClick = { onFilterChange(VisitFilter.URGENT) }
                        )
                        HcFilterChip(
                            label = "${hcString(LocR.string.filter_completed)} (${uiState.completedCount})",
                            selected = uiState.selectedFilter == VisitFilter.COMPLETED,
                            onClick = { onFilterChange(VisitFilter.COMPLETED) }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HcFilterChip(
                            label = hcString(LocR.string.filter_all),
                            selected = uiState.selectedCareCategory == null,
                            onClick = { onCareCategoryChange(null) }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.care_cat_anc),
                            selected = uiState.selectedCareCategory == AppointmentCategory.ANC,
                            onClick = { onCareCategoryChange(AppointmentCategory.ANC) }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.care_cat_immunisation),
                            selected = uiState.selectedCareCategory == AppointmentCategory.IMMUNISATION,
                            onClick = { onCareCategoryChange(AppointmentCategory.IMMUNISATION) }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.care_cat_chronic),
                            selected = uiState.selectedCareCategory == AppointmentCategory.CHRONIC_CARE,
                            onClick = { onCareCategoryChange(AppointmentCategory.CHRONIC_CARE) }
                        )
                    }
                }
            }

            HcHairlineDivider()

            when {
                uiState.isLoading -> {
                    HcLoadingState(message = hcString(LocR.string.loading_records))
                }
                uiState.sectionMode == VisitsSectionMode.DAILY_VISITS && uiState.visits.isEmpty() -> {
                    HcEmptyState(
                        icon = Icons.Outlined.EventAvailable,
                        title = hcString(LocR.string.empty_visits_title),
                        description = hcString(LocR.string.empty_visits_desc)
                    )
                }
                uiState.sectionMode == VisitsSectionMode.CARE_TRACKING && uiState.appointments.isEmpty() -> {
                    HcEmptyState(
                        icon = Icons.Outlined.EventAvailable,
                        title = hcString(LocR.string.empty_visits_title),
                        description = hcString(LocR.string.empty_visits_desc)
                    )
                }
                uiState.sectionMode == VisitsSectionMode.DAILY_VISITS -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HcColors.Surface),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.visits,
                            key = { _, item -> item.id }
                        ) { index, visit ->
                            VisitScheduleRow(
                                visit = visit,
                                onOpenHousehold = { onOpenHouseholdDetail(visit.householdId) },
                                onRecordClick = { activeVisitForModal = visit }
                            )
                            if (index < uiState.visits.lastIndex) {
                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                        item(key = "visits_bottom_divider") {
                            HcHairlineDivider()
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HcColors.Surface),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.appointments,
                            key = { _, item -> item.id }
                        ) { index, apt ->
                            CareTrackingRow(
                                appointment = apt,
                                onOpenHousehold = { onOpenHouseholdDetail(apt.householdId) },
                                onToggleDone = { onToggleCareCompleted(apt.id) }
                            )
                            if (index < uiState.appointments.lastIndex) {
                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                        item(key = "care_bottom_divider") {
                            HcHairlineDivider()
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

    if (showNewVisitSheet) {
        NewVisitSheet(
            households = uiState.households,
            onDismiss = { showNewVisitSheet = false },
            onCreate = { household, memberName, type, priority, reason ->
                onScheduleVisit(household, memberName, type, priority, reason)
                showNewVisitSheet = false
            }
        )
    }

    if (showNewCareSheet) {
        AddCareMilestoneSheet(
            households = uiState.households,
            onDismiss = { showNewCareSheet = false },
            onSave = { hhId, name, cat, title, date, time, location, notes ->
                onAddCareMilestone(hhId, name, cat, title, date, time, location, notes)
                showNewCareSheet = false
            }
        )
    }
}

@Composable
private fun VisitScheduleRow(
    visit: VisitTask,
    onOpenHousehold: () -> Unit,
    onRecordClick: () -> Unit
) {
    val isUrgentPending = visit.priority == VisitPriority.URGENT && visit.status == VisitStatus.PENDING
    val railColor = when {
        isUrgentPending -> HcColors.Urgent
        visit.status == VisitStatus.COMPLETED -> HcColors.Primary
        else -> HcColors.BorderStrong
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenHousehold)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .width(3.dp)
                .height(54.dp)
                .background(railColor, RoundedCornerShape(2.dp))
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${visit.householdId} · ${visitTypeLabel(visit.visitType)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HcColors.Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isUrgentPending) {
                        HcStatusBadge(
                            label = hcString(LocR.string.filter_urgent),
                            tone = BadgeTone.URGENT
                        )
                    }
                    HcStatusBadge(
                        label = visitStatusLabel(visit.status),
                        tone = visitStatusTone(visit.status)
                    )
                }
            }

            Text(
                text = visit.memberName,
                style = MaterialTheme.typography.titleMedium,
                color = HcColors.TextPrimary
            )
            Text(
                text = visit.reasonSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = HcColors.TextSecondary
            )

            if (visit.recordedBp.isNotBlank() || visit.recordedTempC.isNotBlank() || visit.clinicalNotes.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HcColors.Background, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val vitals = buildList {
                        if (visit.recordedBp.isNotBlank()) add("BP ${visit.recordedBp} mmHg")
                        if (visit.recordedTempC.isNotBlank()) add("${visit.recordedTempC}°C")
                    }.joinToString("  ·  ")
                    if (vitals.isNotBlank()) {
                        Text(
                            text = vitals,
                            style = MaterialTheme.typography.labelMedium,
                            color = HcColors.Primary
                        )
                    }
                    if (visit.clinicalNotes.isNotBlank()) {
                        Text(
                            text = visit.clinicalNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (visit.status == VisitStatus.COMPLETED) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = HcColors.TextTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${visit.scheduledDateLabel} · ${visit.scheduledTimeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HcColors.TextTertiary
                    )
                }

                OutlinedButton(
                    onClick = onRecordClick,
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
    }
}

@Composable
private fun CareTrackingRow(
    appointment: AppointmentItem,
    onOpenHousehold: () -> Unit,
    onToggleDone: () -> Unit
) {
    val icon = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> HcIcons.VaccineVial
        AppointmentCategory.ANC -> HcIcons.MaternalHeart
        AppointmentCategory.CHRONIC_CARE -> Icons.Outlined.MonitorHeart
    }
    val tag = when (appointment.category) {
        AppointmentCategory.IMMUNISATION -> hcString(LocR.string.care_cat_immunisation)
        AppointmentCategory.ANC -> hcString(LocR.string.care_cat_anc)
        AppointmentCategory.CHRONIC_CARE -> hcString(LocR.string.care_cat_chronic)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpenHousehold)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HcIconTile(
            icon = icon,
            tint = if (appointment.isCompleted) HcColors.TextTertiary else HcColors.Primary,
            containerColor = if (appointment.isCompleted) HcColors.SurfaceSubtle else HcColors.PrimaryContainer,
            borderColor = if (appointment.isCompleted) HcColors.Border else HcColors.PrimaryBorder,
            size = 40.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HcStatusBadge(
                    label = tag,
                    tone = if (appointment.isCompleted) BadgeTone.NEUTRAL else BadgeTone.EMERALD,
                    showDot = false
                )
                Text(
                    text = appointment.householdId,
                    style = MaterialTheme.typography.labelSmall,
                    color = HcColors.TextTertiary
                )
            }
            Text(
                text = appointment.beneficiaryName,
                style = MaterialTheme.typography.titleSmall.copy(
                    textDecoration = if (appointment.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (appointment.isCompleted) HcColors.TextTertiary else HcColors.TextPrimary
            )
            Text(
                text = appointment.title,
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary
            )
            Text(
                text = "${appointment.dueDateLabel} · ${appointment.dueTimeLabel} · ${appointment.locationLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = HcColors.TextTertiary
            )
        }
        OutlinedButton(
            onClick = onToggleDone,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(1.dp, if (appointment.isCompleted) HcColors.BorderStrong else HcColors.Primary),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (appointment.isCompleted) {
                    hcString(LocR.string.care_completed_label)
                } else {
                    hcString(LocR.string.care_mark_done)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (appointment.isCompleted) HcColors.TextSecondary else HcColors.Primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCareMilestoneSheet(
    households: List<Household>,
    onDismiss: () -> Unit,
    onSave: (
        householdId: String,
        beneficiaryName: String,
        category: AppointmentCategory,
        title: String,
        dueDateLabel: String,
        dueTimeLabel: String,
        locationLabel: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedHousehold by remember(households) { mutableStateOf(households.firstOrNull()) }
    var beneficiaryName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppointmentCategory.ANC) }
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("Tomorrow") }
    var dueTime by remember { mutableStateOf("10:00 AM") }
    var location by remember { mutableStateOf("Sub-Centre Ward 4") }
    var showError by remember { mutableStateOf(false) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = hcString(LocR.string.action_add_care_milestone),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                households.forEach { hh ->
                    HcFilterChip(
                        label = "${hh.id} · ${hh.headName}",
                        selected = hh.id == selectedHousehold?.id,
                        onClick = { selectedHousehold = hh }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HcFilterChip(
                    label = hcString(LocR.string.care_cat_anc),
                    selected = category == AppointmentCategory.ANC,
                    onClick = { category = AppointmentCategory.ANC }
                )
                HcFilterChip(
                    label = hcString(LocR.string.care_cat_immunisation),
                    selected = category == AppointmentCategory.IMMUNISATION,
                    onClick = { category = AppointmentCategory.IMMUNISATION }
                )
                HcFilterChip(
                    label = hcString(LocR.string.care_cat_chronic),
                    selected = category == AppointmentCategory.CHRONIC_CARE,
                    onClick = { category = AppointmentCategory.CHRONIC_CARE }
                )
            }

            OutlinedTextField(
                value = beneficiaryName,
                onValueChange = {
                    beneficiaryName = it
                    if (showError) showError = false
                },
                label = { Text(hcString(LocR.string.label_member_name)) },
                singleLine = true,
                isError = showError && beneficiaryName.isBlank(),
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (showError) showError = false
                },
                label = { Text(hcString(LocR.string.label_reason)) },
                singleLine = true,
                isError = showError && title.isBlank(),
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Date") },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueTime,
                    onValueChange = { dueTime = it },
                    label = { Text("Time") },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Facility / Location") },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (showError) {
                Text(
                    text = hcString(LocR.string.validation_required_field),
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.Urgent
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    border = BorderStroke(1.dp, HcColors.BorderStrong),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(hcString(LocR.string.action_cancel), color = HcColors.TextPrimary)
                }
                Button(
                    onClick = {
                        val hhId = selectedHousehold?.id ?: "HH-101"
                        if (beneficiaryName.isBlank() || title.isBlank()) {
                            showError = true
                        } else {
                            onSave(hhId, beneficiaryName, category, title, dueDate, dueTime, location, "")
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(hcString(LocR.string.action_save), color = HcColors.OnPrimary)
                }
            }
        }
    }
}
