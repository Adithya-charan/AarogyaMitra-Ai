package com.hc05.companion.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.NotInterested
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.ai.AssistantResponse
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.ai.ProtocolCitation
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIconTile
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcPanel
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.ui.common.StaticProtocolCatalog
import com.hc05.companion.ui.viewmodel.AssistantChatEntry
import com.hc05.companion.ui.viewmodel.AssistantUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    uiState: AssistantUiState,
    onDraftChange: (String) -> Unit,
    onSubmitQuery: (query: String, forcedProtocolId: String?) -> Unit,
    onClearMessages: () -> Unit,
    onOpenProtocolLibrary: (protocolId: String?) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceHintText = hcString(LocR.string.assistant_voice_prepared)

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = hcString(LocR.string.assistant_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = HcColors.TextPrimary
                        )
                        Text(
                            text = hcString(LocR.string.assistant_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        TextButton(
                            onClick = onClearMessages,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = hcString(LocR.string.assistant_clear),
                                color = HcColors.Primary
                            )
                        }
                    } else {
                        HcStatusBadge(
                            label = if (uiState.engineStatus.isOperational) "Local AI Ready" else "Offline UI",
                            tone = if (uiState.engineStatus.isOperational) BadgeTone.EMERALD else BadgeTone.NEUTRAL
                        )
                    }
                }

                HcHairlineDivider()

                // Conversational Workspace
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "engine_notice") {
                        HcPanel(
                            containerColor = HcColors.Surface,
                            borderColor = HcColors.Border,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HcIconTile(
                                    icon = HcIcons.AssistantNode,
                                    tint = HcColors.Primary,
                                    containerColor = HcColors.PrimaryContainer,
                                    borderColor = HcColors.PrimaryBorder,
                                    size = 38.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hcString(LocR.string.assistant_engine_status),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = HcColors.TextPrimary
                                    )
                                    Text(
                                        text = hcString(LocR.string.assistant_engine_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HcColors.TextSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HcStatusBadge(
                                    label = if (uiState.engineStatus.safetyEngineConnected) {
                                        "Safety Engine: Active"
                                    } else {
                                        hcString(LocR.string.ai_status_safety_off)
                                    },
                                    tone = if (uiState.engineStatus.safetyEngineConnected) BadgeTone.EMERALD else BadgeTone.NEUTRAL
                                )
                                HcStatusBadge(
                                    label = if (uiState.engineStatus.modelAvailability == ModelAvailability.READY) {
                                        "Local Model: Ready"
                                    } else {
                                        hcString(LocR.string.ai_status_model_off)
                                    },
                                    tone = if (uiState.engineStatus.modelAvailability == ModelAvailability.READY) BadgeTone.EMERALD else BadgeTone.NEUTRAL
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onOpenProtocolLibrary(null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, HcColors.Primary),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    imageVector = HcIcons.ProtocolManual,
                                    contentDescription = null,
                                    tint = HcColors.Primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = hcString(LocR.string.assistant_open_protocols_btn),
                                    color = HcColors.Primary
                                )
                            }
                        }
                    }

                    item(key = "quick_topics") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = hcString(LocR.string.assistant_quick_topics),
                                style = MaterialTheme.typography.labelLarge,
                                color = HcColors.TextSecondary
                            )
                            val topics = listOf(
                                hcString(LocR.string.assistant_topic_anc) to "proto_anc",
                                hcString(LocR.string.assistant_topic_hbnc) to "proto_hbnc",
                                hcString(LocR.string.assistant_topic_imm) to "proto_imm",
                                hcString(LocR.string.assistant_topic_ors) to "proto_ors"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                topics.forEach { (label, protocolId) ->
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(HcColors.Surface)
                                            .border(1.dp, HcColors.BorderStrong, RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) {
                                                onSubmitQuery(label, protocolId)
                                            }
                                            .padding(horizontal = 13.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = HcColors.TextPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.messages.isEmpty()) {
                        item(key = "assistant_empty") {
                            HcEmptyState(
                                icon = HcIcons.AssistantNode,
                                title = hcString(LocR.string.assistant_empty_title),
                                description = hcString(LocR.string.assistant_empty_desc)
                            )
                        }
                    } else {
                        items(
                            items = uiState.messages,
                            key = { it.id }
                        ) { entry ->
                            AssistantChatBubble(
                                entry = entry,
                                onSelectClarificationOption = { option ->
                                    onSubmitQuery(option, null)
                                },
                                onOpenProtocolLibrary = onOpenProtocolLibrary
                            )
                        }
                    }
                }

                // Bottom Input Bar
                HcHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HcColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                snackbarHostState.showSnackbar(voiceHintText)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(HcColors.Background, RoundedCornerShape(8.dp))
                            .border(1.dp, HcColors.Border, RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MicNone,
                            contentDescription = voiceHintText,
                            tint = HcColors.TextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .background(HcColors.Background, RoundedCornerShape(8.dp))
                            .border(1.dp, HcColors.BorderStrong, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.inputDraft.isEmpty()) {
                            Text(
                                text = hcString(LocR.string.assistant_input_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = HcColors.TextTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = uiState.inputDraft,
                            onValueChange = onDraftChange,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (uiState.inputDraft.isNotBlank()) {
                                        onSubmitQuery(uiState.inputDraft, null)
                                    }
                                }
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = HcColors.TextPrimary),
                            cursorBrush = SolidColor(HcColors.Primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = { onSubmitQuery(uiState.inputDraft, null) },
                        enabled = uiState.inputDraft.isNotBlank() && !uiState.isProcessing,
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HcColors.Primary,
                            disabledContainerColor = HcColors.SurfaceMuted
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = hcString(LocR.string.assistant_send),
                            tint = if (uiState.inputDraft.isNotBlank()) HcColors.OnPrimary else HcColors.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 74.dp)
            )
        }
    }
}

@Composable
private fun AssistantChatBubble(
    entry: AssistantChatEntry,
    onSelectClarificationOption: (String) -> Unit,
    onOpenProtocolLibrary: (String?) -> Unit
) {
    if (entry.isFromUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .background(HcColors.ForestGreen, RoundedCornerShape(10.dp, 10.dp, 2.dp, 10.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Text(
                    text = entry.userText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
        return
    }

    val response = entry.response ?: return
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        when (response) {
            is AssistantResponse.ProtocolAnswer -> {
                HcPanel(
                    modifier = Modifier.fillMaxWidth(0.94f),
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.PrimaryBorder,
                    shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = response.answerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextPrimary
                    )
                    if (!response.clinicalNotice.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = response.clinicalNotice!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextSecondary
                        )
                    }
                    if (response.citations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        CitationsListBlock(
                            citations = response.citations,
                            onOpenProtocol = onOpenProtocolLibrary
                        )
                    }
                }
            }

            is AssistantResponse.EmergencyReferral -> {
                HcPanel(
                    modifier = Modifier.fillMaxWidth(0.94f),
                    containerColor = HcColors.UrgentContainer,
                    borderColor = HcColors.UrgentBorder,
                    shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = HcIcons.EmergencyAlert,
                            contentDescription = null,
                            tint = HcColors.Urgent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = hcString(LocR.string.ai_emergency_header),
                            style = MaterialTheme.typography.labelLarge,
                            color = HcColors.Urgent
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = response.headline,
                        style = MaterialTheme.typography.titleSmall,
                        color = HcColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = response.immediateInstruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HcColors.Urgent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(hcString(LocR.string.referral_call_108), color = Color.White)
                        }
                        if (!response.suggestedProtocolId.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onOpenProtocolLibrary(response.suggestedProtocolId) },
                                border = BorderStroke(1.dp, HcColors.UrgentBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text(hcString(LocR.string.action_protocols), color = HcColors.Urgent)
                            }
                        }
                    }
                }
            }

            is AssistantResponse.Clarification -> {
                HcPanel(
                    modifier = Modifier.fillMaxWidth(0.94f),
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.WarningBorder,
                    shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = HcColors.Warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = hcString(LocR.string.ai_clarification_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = HcColors.Warning
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = response.question,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextPrimary
                    )
                    if (response.options.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            response.options.forEach { option ->
                                OutlinedButton(
                                    onClick = { onSelectClarificationOption(option) },
                                    border = BorderStroke(1.dp, HcColors.BorderStrong),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.heightIn(min = 44.dp)
                                ) {
                                    Text(option, color = HcColors.TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            is AssistantResponse.OutOfScopeRefusal -> {
                HcPanel(
                    modifier = Modifier.fillMaxWidth(0.94f),
                    containerColor = HcColors.SurfaceSubtle,
                    borderColor = HcColors.Border,
                    shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotInterested,
                            contentDescription = null,
                            tint = HcColors.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = hcString(LocR.string.ai_refusal_header),
                            style = MaterialTheme.typography.labelMedium,
                            color = HcColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = response.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = response.guidance,
                        style = MaterialTheme.typography.bodySmall,
                        color = HcColors.TextSecondary
                    )
                }
            }

            is AssistantResponse.EngineUnavailable -> {
                val matchedEntry = StaticProtocolCatalog.entries.firstOrNull { it.id == response.suggestedProtocolId }
                val matchedTitle = matchedEntry?.let { hcString(it.titleRes) }

                HcPanel(
                    modifier = Modifier.fillMaxWidth(0.94f),
                    containerColor = HcColors.Surface,
                    borderColor = HcColors.Border,
                    shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 2.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = HcColors.Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = hcString(LocR.string.assistant_engine_status),
                            style = MaterialTheme.typography.labelMedium,
                            color = HcColors.Primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (matchedTitle != null) {
                            hcString(LocR.string.assistant_placeholder_reply, matchedTitle)
                        } else {
                            hcString(LocR.string.assistant_placeholder_reply_general)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextPrimary
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(HcColors.Background, RoundedCornerShape(8.dp))
                            .border(1.dp, HcColors.Border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = null,
                                tint = HcColors.TextTertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = hcString(LocR.string.assistant_citation_slot_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = HcColors.TextSecondary
                            )
                        }
                        Text(
                            text = hcString(LocR.string.assistant_citation_slot_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = HcColors.TextTertiary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenProtocolLibrary(matchedEntry?.id) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, HcColors.Primary),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = HcIcons.ProtocolManual,
                            contentDescription = null,
                            tint = HcColors.Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (matchedTitle != null) {
                                hcString(LocR.string.assistant_open_matched_protocol, matchedTitle)
                            } else {
                                hcString(LocR.string.assistant_open_protocols_btn)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = HcColors.Primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CitationsListBlock(
    citations: List<ProtocolCitation>,
    onOpenProtocol: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        citations.forEach { citation ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HcColors.Background)
                    .border(1.dp, HcColors.Border, RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { onOpenProtocol(citation.protocolId) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${citation.protocolCode} · ${citation.sectionTitle}",
                    style = MaterialTheme.typography.labelMedium,
                    color = HcColors.Primary
                )
                Text(
                    text = citation.excerpt,
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
