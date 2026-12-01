package com.hc05.companion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcFilterChip
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIconTile
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSectionHeader
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.HealthWorker
import com.hc05.companion.core.model.SmsDispatchStatus
import com.hc05.companion.core.model.ThemePreference
import com.hc05.companion.core.model.WorkerRole
import com.hc05.companion.ui.common.connectivityLabel
import com.hc05.companion.ui.viewmodel.ProfileUiState

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onOpenProtocolLibrary: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onUpdateWorkerProfile: (HealthWorker) -> Unit,
    onUpdateSmsStatus: (smsId: String, status: SmsDispatchStatus) -> Unit,
    onDeleteSms: (smsId: String) -> Unit,
    onResetDemoData: () -> Unit
) {
    val worker = uiState.worker
    var showEditWorkerSheet by remember { mutableStateOf(false) }
    var showSmsQueueSheet by remember { mutableStateOf(false) }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "profile_header") {
                Text(
                    text = hcString(LocR.string.profile_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = HcColors.TextPrimary
                )
            }

            item(key = "profile_identity") {
                HcPanel(
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.Border
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HcIconTile(
                            icon = HcIcons.WorkerProfile,
                            tint = Color.White,
                            containerColor = HcColors.ForestGreen,
                            borderColor = HcColors.ForestGreen,
                            size = 46.dp,
                            iconSize = 22.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = worker?.name ?: "Sunita Devi",
                                style = MaterialTheme.typography.titleLarge,
                                color = HcColors.TextPrimary
                            )
                            Text(
                                text = "${worker?.role?.name ?: "ASHA"} · ${worker?.ward ?: "Ward 4"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HcColors.Primary
                            )
                        }
                        if (worker != null) {
                            TextButton(
                                onClick = { showEditWorkerSheet = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = hcString(LocR.string.action_edit),
                                    tint = HcColors.Primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(hcString(LocR.string.action_edit), color = HcColors.Primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HcHairlineDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    ProfileDetailRow(
                        label = hcString(LocR.string.profile_id_label),
                        value = worker?.workerCode ?: "ASHA-TG-042"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileDetailRow(
                        label = hcString(LocR.string.profile_phc_label),
                        value = worker?.phcName ?: "Rampur PHC"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileDetailRow(
                        label = hcString(LocR.string.profile_subcentre_label),
                        value = worker?.subCentre ?: "Sub-Centre Ward 4"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ProfileDetailRow(
                        label = hcString(LocR.string.profile_village_label),
                        value = worker?.villageName ?: "Rampur Sector B"
                    )
                }
            }

            item(key = "profile_tools") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HcSectionHeader(title = hcString(LocR.string.profile_section_tools))
                    HcPanel(
                        containerColor = HcColors.Surface,
                        borderColor = HcColors.Border,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        ProfileActionRow(
                            icon = HcIcons.ProtocolManual,
                            title = hcString(LocR.string.profile_protocol_library),
                            subtitle = hcString(LocR.string.profile_protocol_desc),
                            onClick = onOpenProtocolLibrary
                        )
                        HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(
                            icon = Icons.Outlined.Language,
                            title = hcString(LocR.string.profile_language_settings),
                            subtitle = hcString(
                                LocR.string.profile_language_desc,
                                uiState.currentLanguage.nativeName
                            ),
                            onClick = onOpenLanguageSettings
                        )
                        HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileActionRow(
                            icon = Icons.Outlined.Sms,
                            title = hcString(LocR.string.sms_queue_title),
                            subtitle = "${uiState.queuedSmsCount} queued · ${uiState.pendingSmsList.size} total",
                            onClick = { showSmsQueueSheet = true }
                        )
                    }
                }
            }

            item(key = "profile_appearance") {
                HcPanel(
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.Border,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = hcString(LocR.string.theme_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = HcColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HcFilterChip(
                            label = hcString(LocR.string.theme_system),
                            selected = uiState.themePreference == ThemePreference.SYSTEM,
                            onClick = { onSelectTheme(ThemePreference.SYSTEM) }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.theme_light),
                            selected = uiState.themePreference == ThemePreference.LIGHT,
                            onClick = { onSelectTheme(ThemePreference.LIGHT) }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.theme_dark),
                            selected = uiState.themePreference == ThemePreference.DARK,
                            onClick = { onSelectTheme(ThemePreference.DARK) }
                        )
                    }
                }
            }

            item(key = "profile_storage") {
                HcPanel(
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.Border
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HcIconTile(
                            icon = Icons.Outlined.CloudOff,
                            tint = HcColors.Primary,
                            containerColor = HcColors.PrimaryContainer,
                            borderColor = HcColors.PrimaryBorder,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hcString(LocR.string.profile_storage_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = HcColors.TextPrimary
                                )
                                HcStatusBadge(
                                    label = connectivityLabel(uiState.connectivityState),
                                    tone = BadgeTone.NEUTRAL
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = hcString(
                                    LocR.string.profile_storage_desc,
                                    uiState.householdCount,
                                    uiState.visitCount
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = HcColors.TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onResetDemoData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, HcColors.BorderStrong),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = HcColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = hcString(LocR.string.profile_reset_demo),
                            color = HcColors.TextPrimary
                        )
                    }

                    if (uiState.resetBannerVisible) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HcStatusBadge(
                            label = hcString(LocR.string.profile_reset_done),
                            tone = BadgeTone.EMERALD
                        )
                    }
                }
            }
        }
    }

    if (showEditWorkerSheet && worker != null) {
        EditWorkerProfileSheet(
            worker = worker,
            onDismiss = { showEditWorkerSheet = false },
            onSave = { updated ->
                onUpdateWorkerProfile(updated)
                showEditWorkerSheet = false
            }
        )
    }

    if (showSmsQueueSheet) {
        SmsQueueSheet(
            pendingSmsList = uiState.pendingSmsList,
            onDismiss = { showSmsQueueSheet = false },
            onUpdateSmsStatus = onUpdateSmsStatus,
            onDeleteSms = onDeleteSms
        )
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = HcColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = HcColors.TextPrimary
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HcIconTile(
            icon = icon,
            tint = HcColors.Primary,
            containerColor = HcColors.PrimaryContainer,
            borderColor = HcColors.PrimaryBorder,
            size = 40.dp
        )
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = HcColors.TextTertiary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditWorkerProfileSheet(
    worker: HealthWorker,
    onDismiss: () -> Unit,
    onSave: (HealthWorker) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(worker.id) { mutableStateOf(worker.name) }
    var role by remember(worker.id) { mutableStateOf(worker.role) }
    var workerCode by remember(worker.id) { mutableStateOf(worker.workerCode) }
    var village by remember(worker.id) { mutableStateOf(worker.villageName) }
    var subCentre by remember(worker.id) { mutableStateOf(worker.subCentre) }
    var phc by remember(worker.id) { mutableStateOf(worker.phcName) }
    var ward by remember(worker.id) { mutableStateOf(worker.ward) }
    var phone by remember(worker.id) { mutableStateOf(worker.phoneNumber) }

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
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(
                text = hcString(LocR.string.worker_edit_title),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkerRole.entries.forEach { r ->
                    HcFilterChip(
                        label = r.name,
                        selected = role == r,
                        onClick = { role = r }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(hcString(LocR.string.label_worker_name)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = workerCode,
                onValueChange = { workerCode = it },
                label = { Text(hcString(LocR.string.label_worker_code)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = village,
                onValueChange = { village = it },
                label = { Text(hcString(LocR.string.label_worker_village)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subCentre,
                onValueChange = { subCentre = it },
                label = { Text(hcString(LocR.string.label_worker_subcentre)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phc,
                onValueChange = { phc = it },
                label = { Text(hcString(LocR.string.label_worker_phc)) },
                singleLine = true,
                colors = hcTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ward,
                    onValueChange = { ward = it },
                    label = { Text(hcString(LocR.string.label_worker_ward)) },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(hcString(LocR.string.label_worker_phone)) },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.weight(1.3f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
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
                        onSave(
                            worker.copy(
                                name = name,
                                role = role,
                                workerCode = workerCode,
                                villageName = village,
                                subCentre = subCentre,
                                phcName = phc,
                                ward = ward,
                                phoneNumber = phone
                            )
                        )
                    },
                    enabled = name.isNotBlank(),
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
