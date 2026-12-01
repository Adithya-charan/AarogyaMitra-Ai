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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import com.hc05.companion.core.model.Household
import com.hc05.companion.core.model.RiskLevel
import com.hc05.companion.ui.common.riskLevelLabel
import com.hc05.companion.ui.common.riskLevelTone
import com.hc05.companion.ui.viewmodel.HouseholdFilter
import com.hc05.companion.ui.viewmodel.HouseholdsUiState

@Composable
fun HouseholdsScreen(
    uiState: HouseholdsUiState,
    onFilterChange: (HouseholdFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenHouseholdDetail: (String) -> Unit,
    onAddHousehold: (
        headName: String,
        hamletOrWard: String,
        landmark: String,
        riskLevel: RiskLevel,
        hasPregnantMember: Boolean,
        hasInfantMember: Boolean,
        notes: String
    ) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }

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
                            text = hcString(LocR.string.households_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HcColors.TextPrimary
                        )
                        Text(
                            text = hcString(LocR.string.households_subtitle, uiState.totalCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(hcString(LocR.string.action_add_household), color = HcColors.OnPrimary)
                    }
                }

                HcSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = hcString(LocR.string.households_search_hint),
                    clearContentDescription = hcString(LocR.string.assistant_clear)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HcFilterChip(
                        label = hcString(LocR.string.filter_all),
                        selected = uiState.selectedFilter == HouseholdFilter.ALL,
                        onClick = { onFilterChange(HouseholdFilter.ALL) }
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.filter_high_risk),
                        selected = uiState.selectedFilter == HouseholdFilter.HIGH_RISK,
                        onClick = { onFilterChange(HouseholdFilter.HIGH_RISK) }
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.filter_anc),
                        selected = uiState.selectedFilter == HouseholdFilter.ANC,
                        onClick = { onFilterChange(HouseholdFilter.ANC) }
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.filter_infant),
                        selected = uiState.selectedFilter == HouseholdFilter.INFANT,
                        onClick = { onFilterChange(HouseholdFilter.INFANT) }
                    )
                }
            }

            HcHairlineDivider()

            when {
                uiState.isLoading -> {
                    HcLoadingState(message = hcString(LocR.string.loading_records))
                }
                uiState.households.isEmpty() -> {
                    HcEmptyState(
                        icon = HcIcons.HouseholdsGroup,
                        title = hcString(LocR.string.empty_households_title),
                        description = hcString(LocR.string.empty_households_desc)
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HcColors.Surface),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.households,
                            key = { _, item -> item.id }
                        ) { index, household ->
                            HouseholdDirectoryRow(
                                household = household,
                                onClick = { onOpenHouseholdDetail(household.id) }
                            )
                            if (index < uiState.households.lastIndex) {
                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                        item(key = "hh_bottom_divider") {
                            HcHairlineDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddHouseholdSheet(
            onDismiss = { showAddSheet = false },
            onSave = { head, ward, landmark, risk, anc, infant, notes ->
                onAddHousehold(head, ward, landmark, risk, anc, infant, notes)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun HouseholdDirectoryRow(
    household: Household,
    onClick: () -> Unit
) {
    val railColor = when (household.riskLevel) {
        RiskLevel.HIGH -> HcColors.Urgent
        RiskLevel.MODERATE -> HcColors.Warning
        RiskLevel.LOW -> HcColors.Primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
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
        HcIconTile(
            icon = HcIcons.HomeWorkspace,
            tint = HcColors.Primary,
            containerColor = HcColors.PrimaryContainer,
            borderColor = HcColors.PrimaryBorder,
            size = 40.dp,
            iconSize = 19.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = household.id,
                    style = MaterialTheme.typography.labelMedium,
                    color = HcColors.Primary
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = HcColors.TextTertiary
                )
                Text(
                    text = hcString(LocR.string.members_count, household.totalMembers),
                    style = MaterialTheme.typography.labelSmall,
                    color = HcColors.TextTertiary
                )
            }
            Text(
                text = household.headName,
                style = MaterialTheme.typography.titleMedium,
                color = HcColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${household.hamletOrWard} · ${household.landmark}",
                style = MaterialTheme.typography.bodySmall,
                color = HcColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HcStatusBadge(
                    label = riskLevelLabel(household.riskLevel),
                    tone = riskLevelTone(household.riskLevel)
                )
                if (household.hasPregnantMember) {
                    HcStatusBadge(label = "ANC", tone = BadgeTone.WARNING, showDot = false)
                }
                if (household.hasInfantMember) {
                    HcStatusBadge(
                        label = hcString(LocR.string.filter_infant),
                        tone = BadgeTone.EMERALD,
                        showDot = false
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = HcColors.TextTertiary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHouseholdSheet(
    onDismiss: () -> Unit,
    onSave: (
        headName: String,
        hamletOrWard: String,
        landmark: String,
        riskLevel: RiskLevel,
        hasPregnantMember: Boolean,
        hasInfantMember: Boolean,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var headName by remember { mutableStateOf("") }
    var ward by remember { mutableStateOf("Ward 4") }
    var landmark by remember { mutableStateOf("") }
    var riskLevel by remember { mutableStateOf(RiskLevel.LOW) }
    var hasPregnant by remember { mutableStateOf(false) }
    var hasInfant by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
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
                text = hcString(LocR.string.household_new_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )

            OutlinedTextField(
                value = headName,
                onValueChange = {
                    headName = it
                    if (showError) showError = false
                },
                label = { Text(hcString(LocR.string.label_head_name)) },
                singleLine = true,
                isError = showError && headName.isBlank(),
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ward,
                onValueChange = { ward = it },
                label = { Text(hcString(LocR.string.label_hamlet_ward)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it },
                label = { Text(hcString(LocR.string.label_landmark)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = hcString(LocR.string.label_risk_level),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RiskLevel.entries.forEach { level ->
                    HcFilterChip(
                        label = riskLevelLabel(level),
                        selected = riskLevel == level,
                        onClick = { riskLevel = level }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = hasPregnant,
                    onCheckedChange = { hasPregnant = it },
                    colors = CheckboxDefaults.colors(checkedColor = HcColors.Primary)
                )
                Text(hcString(LocR.string.filter_anc), style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.width(16.dp))
                Checkbox(
                    checked = hasInfant,
                    onCheckedChange = { hasInfant = it },
                    colors = CheckboxDefaults.colors(checkedColor = HcColors.Primary)
                )
                Text(hcString(LocR.string.filter_infant), style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(hcString(LocR.string.label_field_notes)) },
                minLines = 2,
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
                        if (headName.isBlank()) {
                            showError = true
                        } else {
                            onSave(headName, ward, landmark, riskLevel, hasPregnant, hasInfant, notes)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(hcString(LocR.string.action_save_household), color = HcColors.OnPrimary)
                }
            }
        }
    }
}
