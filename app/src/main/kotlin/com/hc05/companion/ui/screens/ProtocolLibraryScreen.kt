package com.hc05.companion.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.ai.runtime.DocumentExtractionResult
import com.hc05.companion.core.ai.runtime.LocalProtocolTextExtractor
import com.hc05.companion.core.designsystem.BadgeTone
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcDetailTopBar
import com.hc05.companion.core.designsystem.HcEmptyState
import com.hc05.companion.core.designsystem.HcFilterChip
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcMotion
import com.hc05.companion.core.designsystem.HcRadius
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.HcSearchBar
import com.hc05.companion.core.designsystem.HcStatusBadge
import com.hc05.companion.core.designsystem.LocalHcReducedMotion
import com.hc05.companion.core.designsystem.hcPressScale
import com.hc05.companion.core.designsystem.hcRipple
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.ImportedProtocol
import com.hc05.companion.core.model.ProtocolCategory
import com.hc05.companion.ui.common.StaticProtocolCatalog
import com.hc05.companion.ui.viewmodel.ProtocolLibraryUiState
import kotlinx.coroutines.launch

private data class PendingDocumentImport(
    val fileName: String,
    val content: String
)

private data class DisplayProtocolItem(
    val id: String,
    val code: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val tone: BadgeTone,
    val isImported: Boolean
)

@Composable
fun ProtocolLibraryScreen(
    uiState: ProtocolLibraryUiState,
    initialExpandedProtocolId: String? = null,
    onImportProtocol: (title: String, category: ProtocolCategory, fileName: String, contentBody: String) -> Unit,
    onDeleteImportedProtocol: (protocolId: String) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ProtocolCategory.ALL) }
    var expandedId by remember(initialExpandedProtocolId) {
        mutableStateOf(initialExpandedProtocolId ?: StaticProtocolCatalog.entries.first().id)
    }
    var pendingImport by remember { mutableStateOf<PendingDocumentImport?>(null) }

    val importSuccessText = hcString(LocR.string.proto_import_success)
    val importErrorText = hcString(LocR.string.proto_import_error)

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val fileName = resolveFileName(context, uri)
            val result = context.contentResolver.openInputStream(uri)?.use { stream ->
                LocalProtocolTextExtractor.extractFromStream(fileName, stream)
            }
            when (result) {
                is DocumentExtractionResult.Success -> {
                    pendingImport = PendingDocumentImport(fileName = fileName, content = result.text)
                }
                is DocumentExtractionResult.UnsupportedOrEmpty, null -> {
                    scope.launch { snackbarHostState.showSnackbar(importErrorText) }
                }
            }
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar(importErrorText) }
        }
    }

    val staticItems = StaticProtocolCatalog.entries.map { entry ->
        (entry.category) to DisplayProtocolItem(
            id = entry.id,
            code = entry.code,
            title = hcString(entry.titleRes),
            subtitle = hcString(entry.subtitleRes),
            body = hcString(entry.bodyRes),
            tone = entry.tone,
            isImported = false
        )
    }

    val importedItems = uiState.importedProtocols.map { doc: ImportedProtocol ->
        doc.category to DisplayProtocolItem(
            id = doc.id,
            code = doc.code,
            title = doc.title,
            subtitle = doc.sourceFileName,
            body = doc.contentBody,
            tone = BadgeTone.EMERALD,
            isImported = true
        )
    }

    val allItems = importedItems + staticItems
    val filtered = remember(searchQuery, selectedCategory, allItems) {
        val q = searchQuery.trim().lowercase()
        allItems.filter { (cat, item) ->
            val matchesCat = selectedCategory == ProtocolCategory.ALL || cat == selectedCategory
            val matchesQuery = q.isEmpty() ||
                item.code.lowercase().contains(q) ||
                item.title.lowercase().contains(q) ||
                item.subtitle.lowercase().contains(q) ||
                item.body.lowercase().contains(q)
            matchesCat && matchesQuery
        }.map { it.second }
    }

    HcResponsiveContainer(
        modifier = Modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                val importInteraction = remember { MutableInteractionSource() }
                HcDetailTopBar(
                    title = hcString(LocR.string.protocols_title),
                    subtitle = hcString(LocR.string.protocols_subtitle),
                    backContentDescription = hcString(LocR.string.action_back),
                    onBackClick = onBackClick,
                    trailingContent = {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                docPickerLauncher.launch(arrayOf("text/plain", "text/markdown", "text/*"))
                            },
                            interactionSource = importInteraction,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .hcPressScale(importInteraction, 0.96f),
                            border = BorderStroke(1.dp, HcColors.Primary),
                            shape = RoundedCornerShape(HcRadius.pill),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                tint = HcColors.Primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = hcString(LocR.string.action_import_document),
                                style = MaterialTheme.typography.labelMedium,
                                color = HcColors.Primary
                            )
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HcSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = hcString(LocR.string.protocols_search_hint),
                        clearContentDescription = hcString(LocR.string.assistant_clear)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HcFilterChip(
                            label = hcString(LocR.string.proto_cat_all),
                            selected = selectedCategory == ProtocolCategory.ALL,
                            onClick = { selectedCategory = ProtocolCategory.ALL }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.proto_cat_maternal),
                            selected = selectedCategory == ProtocolCategory.MATERNAL,
                            onClick = { selectedCategory = ProtocolCategory.MATERNAL }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.proto_cat_child),
                            selected = selectedCategory == ProtocolCategory.NEWBORN_CHILD,
                            onClick = { selectedCategory = ProtocolCategory.NEWBORN_CHILD }
                        )
                        HcFilterChip(
                            label = hcString(LocR.string.proto_cat_fever),
                            selected = selectedCategory == ProtocolCategory.FEVER_TRIAGE,
                            onClick = { selectedCategory = ProtocolCategory.FEVER_TRIAGE }
                        )
                    }
                }

                HcHairlineDivider()

                if (filtered.isEmpty()) {
                    HcEmptyState(
                        icon = if (searchQuery.isNotBlank()) Icons.Outlined.SearchOff else HcIcons.ProtocolManual,
                        title = hcString(LocR.string.protocols_empty_title),
                        description = hcString(LocR.string.protocols_empty_desc),
                        actionLabel = when {
                            searchQuery.isNotBlank() -> hcString(LocR.string.search_clear_action)
                            selectedCategory != ProtocolCategory.ALL -> hcString(LocR.string.filter_reset_action)
                            else -> null
                        },
                        onActionClick = when {
                            searchQuery.isNotBlank() -> { { searchQuery = "" } }
                            selectedCategory != ProtocolCategory.ALL -> { { selectedCategory = ProtocolCategory.ALL } }
                            else -> null
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HcColors.Surface),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { _, item -> item.id }
                        ) { index, item ->
                            ProtocolDocumentRow(
                                item = item,
                                expanded = expandedId == item.id,
                                onToggle = {
                                    expandedId = if (expandedId == item.id) "" else item.id
                                },
                                onDeleteImported = if (item.isImported) {
                                    { onDeleteImportedProtocol(item.id) }
                                } else null
                            )
                            if (index < filtered.lastIndex) {
                                HcHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        }
                        item(key = "proto_bottom_divider") {
                            HcHairlineDivider()
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    pendingImport?.let { doc ->
        ImportDocumentDialog(
            initialTitle = doc.fileName.substringBeforeLast('.'),
            fileName = doc.fileName,
            onDismiss = { pendingImport = null },
            onConfirm = { title, category ->
                onImportProtocol(title, category, doc.fileName, doc.content)
                pendingImport = null
                scope.launch { snackbarHostState.showSnackbar(importSuccessText) }
            }
        )
    }
}

@Composable
private fun ProtocolDocumentRow(
    item: DisplayProtocolItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDeleteImported: (() -> Unit)?
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HcMotion.selectionSpec(reducedMotion),
        label = "proto_chevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(HcMotion.componentSpec(reducedMotion))
            .clickable(
                interactionSource = interactionSource,
                indication = hcRipple(bounded = true),
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HcStatusBadge(
                    label = item.code,
                    tone = item.tone,
                    showDot = false
                )
                if (item.isImported) {
                    HcStatusBadge(
                        label = hcString(LocR.string.proto_imported_badge),
                        tone = BadgeTone.NEUTRAL,
                        showDot = false
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDeleteImported != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteImported()
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = hcString(LocR.string.action_delete),
                            tint = HcColors.TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = HcColors.TextSecondary,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = HcColors.TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = HcColors.TextSecondary
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(HcMotion.componentSpec(reducedMotion)) +
                fadeIn(HcMotion.selectionSpec(reducedMotion)),
            exit = shrinkVertically(HcMotion.selectionSpec(reducedMotion)) +
                fadeOut(HcMotion.tapSpec(reducedMotion))
        ) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                HcHairlineDivider()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HcColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ImportDocumentDialog(
    initialTitle: String,
    fileName: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: ProtocolCategory) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var category by remember { mutableStateOf(ProtocolCategory.MATERNAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HcColors.Surface,
        shape = RoundedCornerShape(HcRadius.lg),
        title = {
            Text(
                text = hcString(LocR.string.action_import_document),
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = HcColors.TextSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(hcString(LocR.string.label_protocol_title)) },
                    singleLine = true,
                    colors = hcTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HcFilterChip(
                        label = hcString(LocR.string.proto_cat_maternal),
                        selected = category == ProtocolCategory.MATERNAL,
                        onClick = { category = ProtocolCategory.MATERNAL }
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.proto_cat_child),
                        selected = category == ProtocolCategory.NEWBORN_CHILD,
                        onClick = { category = ProtocolCategory.NEWBORN_CHILD }
                    )
                    HcFilterChip(
                        label = hcString(LocR.string.proto_cat_fever),
                        selected = category == ProtocolCategory.FEVER_TRIAGE,
                        onClick = { category = ProtocolCategory.FEVER_TRIAGE }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(title.ifBlank { fileName }, category)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HcColors.Primary),
                shape = RoundedCornerShape(HcRadius.pill),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(hcString(LocR.string.action_save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(hcString(LocR.string.action_cancel), color = HcColors.TextSecondary)
            }
        }
    )
}

private fun resolveFileName(context: android.content.Context, uri: Uri): String {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIdx >= 0 && cursor.moveToFirst()) {
            val name = cursor.getString(nameIdx)
            if (!name.isNullOrBlank()) return name
        }
    }
    return uri.lastPathSegment ?: "imported_protocol.txt"
}
