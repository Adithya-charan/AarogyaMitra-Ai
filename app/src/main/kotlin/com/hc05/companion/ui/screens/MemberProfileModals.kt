package com.hc05.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcConfirmDialog
import com.hc05.companion.core.designsystem.HcFilterChip
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcModalBottomSheet
import com.hc05.companion.core.designsystem.HcMotion
import com.hc05.companion.core.designsystem.HcSheetActionRow
import com.hc05.companion.core.designsystem.LocalHcReducedMotion
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.ClinicalTag
import com.hc05.companion.core.model.Household
import com.hc05.companion.core.model.HouseholdMember
import com.hc05.companion.core.model.MemberGender
import com.hc05.companion.core.model.RiskLevel
import com.hc05.companion.ui.common.clinicalTagLabel
import com.hc05.companion.ui.common.riskLevelLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHouseholdSheet(
    household: Household,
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
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current
    var headName by remember(household.id) { mutableStateOf(household.headName) }
    var ward by remember(household.id) { mutableStateOf(household.hamletOrWard) }
    var landmark by remember(household.id) { mutableStateOf(household.landmark) }
    var riskLevel by remember(household.id) { mutableStateOf(household.riskLevel) }
    var hasPregnant by remember(household.id) { mutableStateOf(household.hasPregnantMember) }
    var hasInfant by remember(household.id) { mutableStateOf(household.hasInfantMember) }
    var notes by remember(household.id) { mutableStateOf(household.notes) }
    var showError by remember { mutableStateOf(false) }

    HcModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${hcString(LocR.string.household_edit_title)} · ${household.id}",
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RiskLevel.entries.forEach { level ->
                    HcFilterChip(
                        label = riskLevelLabel(level),
                        selected = riskLevel == level,
                        onClick = { riskLevel = level }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(role = Role.Checkbox) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hasPregnant = !hasPregnant
                    }
                ) {
                    Checkbox(
                        checked = hasPregnant,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hasPregnant = it
                        },
                        colors = CheckboxDefaults.colors(checkedColor = HcColors.Primary)
                    )
                    Text(hcString(LocR.string.filter_anc), style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(role = Role.Checkbox) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        hasInfant = !hasInfant
                    }
                ) {
                    Checkbox(
                        checked = hasInfant,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hasInfant = it
                        },
                        colors = CheckboxDefaults.colors(checkedColor = HcColors.Primary)
                    )
                    Text(hcString(LocR.string.filter_infant), style = MaterialTheme.typography.bodyMedium)
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(hcString(LocR.string.label_field_notes)) },
                minLines = 2,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showError,
                enter = fadeIn(HcMotion.selectionSpec(reducedMotion)),
                exit = fadeOut(HcMotion.tapSpec(reducedMotion))
            ) {
                Text(
                    text = hcString(LocR.string.validation_required_field),
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.Urgent
                )
            }

            HcSheetActionRow(
                cancelLabel = hcString(LocR.string.action_cancel),
                primaryLabel = hcString(LocR.string.action_save),
                onCancel = onDismiss,
                onConfirm = {
                    if (headName.isBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showError = true
                    } else {
                        onSave(headName, ward, landmark, riskLevel, hasPregnant, hasInfant, notes)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberProfileSheet(
    householdId: String,
    existingMember: HouseholdMember?,
    onDismiss: () -> Unit,
    onSave: (HouseholdMember) -> Unit,
    onDelete: ((memberId: String) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current
    var fullName by remember(existingMember?.id) { mutableStateOf(existingMember?.fullName ?: "") }
    var ageYears by remember(existingMember?.id) { mutableStateOf((existingMember?.ageYears ?: 0).toString()) }
    var ageMonths by remember(existingMember?.id) { mutableStateOf((existingMember?.ageMonths ?: 0).toString()) }
    var gender by remember(existingMember?.id) { mutableStateOf(existingMember?.gender ?: MemberGender.FEMALE) }
    var relationship by remember(existingMember?.id) { mutableStateOf(existingMember?.relationshipToHead ?: "") }
    var clinicalTag by remember(existingMember?.id) { mutableStateOf(existingMember?.clinicalTag ?: ClinicalTag.NONE) }
    var nextDue by remember(existingMember?.id) { mutableStateOf(existingMember?.nextDueLabel ?: "") }
    var bloodGroup by remember(existingMember?.id) { mutableStateOf(existingMember?.bloodGroup ?: "") }
    var chronicConditions by remember(existingMember?.id) { mutableStateOf(existingMember?.chronicConditions ?: "") }
    var allergies by remember(existingMember?.id) { mutableStateOf(existingMember?.allergies ?: "") }
    var maternalInfo by remember(existingMember?.id) { mutableStateOf(existingMember?.maternalGestationalInfo ?: "") }
    var immunisationHistory by remember(existingMember?.id) { mutableStateOf(existingMember?.immunisationHistory ?: "") }
    var lastVitals by remember(existingMember?.id) { mutableStateOf(existingMember?.lastVitalsSummary ?: "") }
    var notes by remember(existingMember?.id) { mutableStateOf(existingMember?.notes ?: "") }
    var showError by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    HcModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingMember == null) {
                        hcString(LocR.string.member_add_title)
                    } else {
                        hcString(LocR.string.member_edit_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = HcColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (existingMember != null && onDelete != null) {
                    TextButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDeleteConfirm = true
                        },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(hcString(LocR.string.action_delete), color = HcColors.Urgent)
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    if (showError) showError = false
                },
                label = { Text(hcString(LocR.string.label_member_name)) },
                singleLine = true,
                isError = showError && fullName.isBlank(),
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ageYears,
                    onValueChange = { ageYears = it.filter(Char::isDigit).take(3) },
                    label = { Text(hcString(LocR.string.label_age_years)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ageMonths,
                    onValueChange = { ageMonths = it.filter(Char::isDigit).take(2) },
                    label = { Text(hcString(LocR.string.label_age_months)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MemberGender.entries.forEach { g ->
                    HcFilterChip(
                        label = g.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = gender == g,
                        onClick = { gender = g }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text(hcString(LocR.string.label_relationship)) },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text(hcString(LocR.string.label_blood_group)) },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(0.9f)
                )
            }

            Text(
                text = hcString(LocR.string.label_clinical_tag),
                style = MaterialTheme.typography.labelLarge,
                color = HcColors.TextPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClinicalTag.entries.forEach { tag ->
                    HcFilterChip(
                        label = clinicalTagLabel(tag) ?: hcString(LocR.string.risk_low),
                        selected = clinicalTag == tag,
                        onClick = { clinicalTag = tag }
                    )
                }
            }

            HcHairlineDivider()

            OutlinedTextField(
                value = chronicConditions,
                onValueChange = { chronicConditions = it },
                label = { Text(hcString(LocR.string.label_chronic_conditions)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = allergies,
                onValueChange = { allergies = it },
                label = { Text(hcString(LocR.string.label_allergies)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = maternalInfo,
                onValueChange = { maternalInfo = it },
                label = { Text(hcString(LocR.string.label_maternal_history)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = immunisationHistory,
                onValueChange = { immunisationHistory = it },
                label = { Text(hcString(LocR.string.label_immunisation_history)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lastVitals,
                onValueChange = { lastVitals = it },
                label = { Text(hcString(LocR.string.label_last_vitals)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nextDue,
                onValueChange = { nextDue = it },
                label = { Text(hcString(LocR.string.label_next_due)) },
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(hcString(LocR.string.label_field_notes)) },
                minLines = 2,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showError,
                enter = fadeIn(HcMotion.selectionSpec(reducedMotion)),
                exit = fadeOut(HcMotion.tapSpec(reducedMotion))
            ) {
                Text(
                    text = hcString(LocR.string.validation_required_field),
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.Urgent
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            HcSheetActionRow(
                cancelLabel = hcString(LocR.string.action_cancel),
                primaryLabel = hcString(LocR.string.action_save),
                onCancel = onDismiss,
                onConfirm = {
                    if (fullName.isBlank()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showError = true
                    } else {
                        onSave(
                            HouseholdMember(
                                id = existingMember?.id ?: "",
                                householdId = householdId,
                                fullName = fullName,
                                ageYears = ageYears.toIntOrNull() ?: 0,
                                ageMonths = ageMonths.toIntOrNull() ?: 0,
                                gender = gender,
                                relationshipToHead = relationship,
                                clinicalTag = clinicalTag,
                                nextDueLabel = nextDue,
                                notes = notes,
                                bloodGroup = bloodGroup,
                                chronicConditions = chronicConditions,
                                allergies = allergies,
                                maternalGestationalInfo = maternalInfo,
                                immunisationHistory = immunisationHistory,
                                lastVitalsSummary = lastVitals
                            )
                        )
                    }
                }
            )
        }
    }

    if (showDeleteConfirm && existingMember != null && onDelete != null) {
        HcConfirmDialog(
            title = hcString(LocR.string.member_remove_confirm_title),
            message = hcString(LocR.string.member_remove_confirm_body, existingMember.fullName),
            confirmLabel = hcString(LocR.string.action_delete),
            cancelLabel = hcString(LocR.string.action_cancel),
            confirmDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingMember.id)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
