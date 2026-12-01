package com.hc05.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcFilterChip
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.Household
import com.hc05.companion.core.model.VisitPriority
import com.hc05.companion.core.model.VisitStatus
import com.hc05.companion.core.model.VisitTask
import com.hc05.companion.core.model.VisitType
import com.hc05.companion.ui.common.visitStatusLabel
import com.hc05.companion.ui.common.visitTypeLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordVisitSheet(
    visit: VisitTask,
    onDismiss: () -> Unit,
    onSave: (status: VisitStatus, bp: String, tempC: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStatus by remember(visit.id) {
        mutableStateOf(
            if (visit.status == VisitStatus.PENDING) VisitStatus.COMPLETED else visit.status
        )
    }
    var bp by remember(visit.id) { mutableStateOf(visit.recordedBp) }
    var tempC by remember(visit.id) { mutableStateOf(visit.recordedTempC) }
    var notes by remember(visit.id) { mutableStateOf(visit.clinicalNotes) }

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
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = hcString(LocR.string.record_visit_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${visit.memberName} · ${visit.householdId} (${visit.householdHeadName})",
                style = MaterialTheme.typography.bodyMedium,
                color = HcColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            HcHairlineDivider()
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = hcString(LocR.string.label_outcome),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    VisitStatus.COMPLETED,
                    VisitStatus.REFERRED,
                    VisitStatus.RESCHEDULED,
                    VisitStatus.PENDING
                ).forEach { status ->
                    HcFilterChip(
                        label = visitStatusLabel(status),
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bp,
                    onValueChange = { bp = it },
                    label = { Text(hcString(LocR.string.label_bp_optional)) },
                    placeholder = { Text("118/76") },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = tempC,
                    onValueChange = { tempC = it },
                    label = { Text(hcString(LocR.string.label_temp_optional)) },
                    placeholder = { Text("36.8") },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(hcString(LocR.string.label_field_notes)) },
                minLines = 3,
                maxLines = 4,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(hcString(LocR.string.action_cancel), color = HcColors.TextPrimary)
                }
                Button(
                    onClick = { onSave(selectedStatus, bp, tempC, notes) },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(hcString(LocR.string.action_save_visit), color = HcColors.OnPrimary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewVisitSheet(
    households: List<Household>,
    onDismiss: () -> Unit,
    onCreate: (
        household: Household,
        memberName: String,
        visitType: VisitType,
        priority: VisitPriority,
        reason: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedHousehold by remember(households) { mutableStateOf(households.firstOrNull()) }
    var memberName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(VisitType.GENERAL_FOLLOWUP) }
    var selectedPriority by remember { mutableStateOf(VisitPriority.SCHEDULED) }
    var reason by remember { mutableStateOf("") }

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
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Text(
                text = hcString(LocR.string.new_visit_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = hcString(LocR.string.label_select_household),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                households.forEach { hh ->
                    val selected = hh.id == selectedHousehold?.id
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) HcColors.PrimaryContainer else HcColors.Background)
                            .border(
                                1.dp,
                                if (selected) HcColors.Primary else HcColors.Border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedHousehold = hh }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = hh.id,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) HcColors.Primary else HcColors.TextSecondary
                        )
                        Text(
                            text = hh.headName,
                            style = MaterialTheme.typography.labelLarge,
                            color = HcColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = memberName,
                onValueChange = { memberName = it },
                label = { Text(hcString(LocR.string.label_member_name)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = hcString(LocR.string.label_visit_type),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VisitType.entries.forEach { type ->
                    HcFilterChip(
                        label = visitTypeLabel(type),
                        selected = selectedType == type,
                        onClick = { selectedType = type }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = hcString(LocR.string.label_priority),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HcFilterChip(
                    label = hcString(LocR.string.filter_urgent),
                    selected = selectedPriority == VisitPriority.URGENT,
                    onClick = { selectedPriority = VisitPriority.URGENT }
                )
                HcFilterChip(
                    label = hcString(LocR.string.filter_due_today),
                    selected = selectedPriority == VisitPriority.SCHEDULED,
                    onClick = { selectedPriority = VisitPriority.SCHEDULED }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(hcString(LocR.string.label_reason)) },
                minLines = 2,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(hcString(LocR.string.action_cancel), color = HcColors.TextPrimary)
                }
                Button(
                    onClick = {
                        val hh = selectedHousehold ?: return@Button
                        onCreate(hh, memberName, selectedType, selectedPriority, reason)
                    },
                    enabled = selectedHousehold != null,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Text(hcString(LocR.string.action_save_visit), color = HcColors.OnPrimary)
                }
            }
        }
    }
}

@Composable
fun hcTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = HcColors.Primary,
    unfocusedBorderColor = HcColors.BorderStrong,
    focusedLabelColor = HcColors.Primary,
    cursorColor = HcColors.Primary,
    focusedTextColor = HcColors.TextPrimary,
    unfocusedTextColor = HcColors.TextPrimary
)
