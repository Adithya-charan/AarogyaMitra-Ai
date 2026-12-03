package com.hc05.companion.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Unified tonal segmented control with a GPU-translated active thumb (zero per-frame relayout).
 */
@Composable
fun <T> HcSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current
    val density = LocalDensity.current
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)

    val gapDp = 4.dp
    val gapPx = remember(density) { with(density) { gapDp.toPx() } }
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val thumbX = remember { Animatable(0f) }
    var initialized by remember { mutableIntStateOf(-1) }

    val segmentWidthPx = if (rowWidthPx > 0) {
        (rowWidthPx.toFloat() - gapPx * (options.size - 1)).coerceAtLeast(0f) / options.size.toFloat()
    } else {
        0f
    }
    val segmentWidthDp = with(density) { segmentWidthPx.toDp() }

    LaunchedEffect(selectedIndex, rowWidthPx, options.size, reducedMotion) {
        if (rowWidthPx <= 0) return@LaunchedEffect
        val targetX = (segmentWidthPx + gapPx) * selectedIndex
        if (initialized == -1 || reducedMotion) {
            thumbX.snapTo(targetX)
            initialized = selectedIndex
        } else {
            thumbX.animateTo(
                targetValue = targetX,
                animationSpec = HcMotion.selectionSpec(false)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(HcColors.SurfaceSubtle, RoundedCornerShape(HcRadius.md))
            .border(1.dp, HcColors.Border, RoundedCornerShape(HcRadius.md))
            .padding(4.dp)
            .onSizeChanged { size ->
                if (size.width != rowWidthPx) {
                    rowWidthPx = size.width
                }
            }
    ) {
        if (rowWidthPx > 0) {
            Surface(
                modifier = Modifier
                    .graphicsLayer { translationX = thumbX.value }
                    .width(segmentWidthDp)
                    .height(42.dp),
                shape = RoundedCornerShape(HcRadius.sm),
                color = HcColors.Surface,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, HcColors.Border)
            ) {}
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gapDp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val interactionSource = remember(value) { MutableInteractionSource() }
                val textColor by animateColorAsState(
                    targetValue = when {
                        isSelected && HcColors.current.isDark -> HcColors.TextPrimary
                        isSelected -> HcColors.ForestGreen
                        else -> HcColors.TextSecondary
                    },
                    animationSpec = HcMotion.selectionSpec(reducedMotion),
                    label = "hc_seg_text"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(HcRadius.sm))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = hcRipple(bounded = true),
                            role = Role.Tab
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(value)
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Selective surface container with crisp 1dp border and zero shadow churn.
 */
@Composable
fun HcPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = HcColors.Surface,
    borderColor: Color = HcColors.Border,
    shape: Shape = RoundedCornerShape(HcRadius.md),
    shadowElevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableMod = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Modifier
            .hcPressScale(interactionSource, pressedScale = 0.985f)
            .clickable(
                interactionSource = interactionSource,
                indication = hcRipple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableMod),
        shape = shape,
        color = containerColor,
        shadowElevation = shadowElevation,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Responsive centered width container so wider Android tablets or landscape views stay balanced.
 */
@Composable
fun HcResponsiveContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 680.dp,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth)
        ) {
            content()
        }
    }
}

@Composable
fun HcHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = HcColors.Border
    )
}

@Composable
fun HcSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = HcColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = HcColors.Primary
                )
            }
        }
    }
}

enum class BadgeTone {
    EMERALD,
    URGENT,
    WARNING,
    NEUTRAL
}

@Composable
fun HcStatusBadge(
    label: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    showDot: Boolean = true
) {
    val bgColor: Color
    val borderColor: Color
    val textColor: Color
    when (tone) {
        BadgeTone.EMERALD -> {
            bgColor = HcColors.PrimaryContainer
            borderColor = HcColors.PrimaryBorder
            textColor = HcColors.Primary
        }
        BadgeTone.URGENT -> {
            bgColor = HcColors.UrgentContainer
            borderColor = HcColors.UrgentBorder
            textColor = HcColors.Urgent
        }
        BadgeTone.WARNING -> {
            bgColor = HcColors.WarningContainer
            borderColor = HcColors.WarningBorder
            textColor = HcColors.Warning
        }
        BadgeTone.NEUTRAL -> {
            bgColor = HcColors.SurfaceSubtle
            borderColor = HcColors.Border
            textColor = HcColors.TextSecondary
        }
    }

    Row(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(HcRadius.pill))
            .border(1.dp, borderColor, RoundedCornerShape(HcRadius.pill))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(textColor, CircleShape)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

enum class ConnectivityBadgeKind {
    OFFLINE,
    LIMITED,
    ONLINE_LOCAL
}

@Composable
fun HcConnectivityPill(
    label: String,
    kind: ConnectivityBadgeKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val debouncedClick = rememberDebouncedAction(onAction = onClick)
    val icon = when (kind) {
        ConnectivityBadgeKind.OFFLINE -> Icons.Outlined.CloudOff
        ConnectivityBadgeKind.LIMITED -> Icons.Outlined.SignalCellularAlt
        ConnectivityBadgeKind.ONLINE_LOCAL -> Icons.Outlined.CloudDone
    }
    val iconTint = when (kind) {
        ConnectivityBadgeKind.OFFLINE -> HcColors.TextSecondary
        ConnectivityBadgeKind.LIMITED -> HcColors.Warning
        ConnectivityBadgeKind.ONLINE_LOCAL -> HcColors.Primary
    }

    Surface(
        modifier = modifier
            .heightIn(min = 38.dp)
            .hcPressScale(interactionSource, 0.96f),
        shape = RoundedCornerShape(HcRadius.pill),
        color = HcColors.OfflinePillBg,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, HcColors.Border)
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = hcRipple(bounded = true),
                    role = Role.Button
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    debouncedClick()
                }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = HcColors.OfflinePillText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Draw-phase segmented progress bar rendered inside a single Canvas
 * so value changes never trigger Composition or Layout recalculations.
 */
@Composable
fun HcSegmentedProgressBar(
    completedFraction: Float,
    urgentFraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val reducedMotion = LocalHcReducedMotion.current
    val safeCompleted = completedFraction.coerceIn(0f, 1f)
    val safeUrgent = urgentFraction.coerceIn(0f, (1f - safeCompleted).coerceAtLeast(0f))

    val animCompleted = animateFloatAsState(
        targetValue = safeCompleted,
        animationSpec = HcMotion.componentSpec(reducedMotion),
        label = "hc_completed_progress"
    )
    val animUrgent = animateFloatAsState(
        targetValue = (safeCompleted + safeUrgent).coerceIn(0f, 1f),
        animationSpec = HcMotion.componentSpec(reducedMotion),
        label = "hc_urgent_progress"
    )

    val trackColor = HcColors.SurfaceSubtle
    val borderColor = HcColors.Border
    val primaryColor = HcColors.Primary
    val urgentColor = HcColors.Urgent.copy(alpha = 0.72f)
    val shape = RoundedCornerShape(HcRadius.pill)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
            .border(1.dp, borderColor, shape)
    ) {
        val urgentWidth = size.width * animUrgent.value
        if (urgentWidth > 0f) {
            drawRect(
                color = urgentColor,
                topLeft = Offset.Zero,
                size = Size(urgentWidth, size.height)
            )
        }
        val completedWidth = size.width * animCompleted.value
        if (completedWidth > 0f) {
            drawRect(
                color = primaryColor,
                topLeft = Offset.Zero,
                size = Size(completedWidth, size.height)
            )
        }
    }
}

/**
 * Restrained numeric counter transition using fixed SizeTransform so parent metrics never jump.
 */
@Composable
fun HcAnimatedNumberText(
    valueText: String,
    numericOrderKey: Int,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalHcReducedMotion.current
    AnimatedContent(
        targetState = numericOrderKey to valueText,
        transitionSpec = {
            val spec = if (reducedMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                val forward = targetState.first >= initialState.first
                val enter = slideInVertically(HcMotion.componentSpec()) { h -> if (forward) h / 3 else -h / 3 } +
                    fadeIn(HcMotion.selectionSpec())
                val exit = slideOutVertically(HcMotion.buttonSpec()) { h -> if (forward) -h / 3 else h / 3 } +
                    fadeOut(HcMotion.tapSpec())
                enter togetherWith exit
            }
            spec.using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        modifier = modifier,
        label = "hc_animated_number"
    ) { (_, display) ->
        Text(
            text = display,
            style = style.copy(color = color),
            maxLines = 1
        )
    }
}

@Composable
fun HcSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    onSearchAction: (() -> Unit)? = null
) {
    val reducedMotion = LocalHcReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val fieldInteraction = remember { MutableInteractionSource() }
    val isFocused by fieldInteraction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) HcColors.Primary else HcColors.Border,
        animationSpec = HcMotion.selectionSpec(reducedMotion),
        label = "hc_search_border"
    )
    val iconTint = if (isFocused || query.isNotEmpty()) HcColors.Primary else HcColors.TextTertiary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(HcRadius.md),
        color = HcColors.Surface,
        shadowElevation = 0.dp,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HcColors.TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    interactionSource = fieldInteraction,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchAction?.invoke() }),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = HcColors.TextPrimary),
                    cursorBrush = SolidColor(HcColors.Primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQueryChange("")
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = clearContentDescription,
                        tint = HcColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HcFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalHcReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) HcColors.ForestGreen else HcColors.Surface,
        animationSpec = HcMotion.selectionSpec(reducedMotion),
        label = "chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) HcColors.ForestGreen else HcColors.Border,
        animationSpec = HcMotion.selectionSpec(reducedMotion),
        label = "chip_border"
    )
    val text by animateColorAsState(
        targetValue = if (selected) Color.White else HcColors.TextSecondary,
        animationSpec = HcMotion.selectionSpec(reducedMotion),
        label = "chip_text"
    )

    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .hcPressScale(interactionSource, 0.965f)
            .clip(RoundedCornerShape(HcRadius.sm))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(HcRadius.sm))
            .clickable(
                interactionSource = interactionSource,
                indication = hcRipple(
                    bounded = true,
                    color = if (selected) Color.White.copy(alpha = 0.2f) else HcColors.Primary.copy(alpha = 0.14f)
                ),
                role = Role.Tab
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = text,
            maxLines = 1
        )
    }
}

@Composable
fun HcIconTile(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .background(containerColor, CircleShape)
            .border(1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun HcDetailTopBar(
    title: String,
    subtitle: String? = null,
    backContentDescription: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val debouncedBack = rememberDebouncedAction(onAction = onBackClick)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(HcColors.Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    debouncedBack()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = backContentDescription,
                    tint = HcColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = HcColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = HcColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
        }
        HcHairlineDivider()
    }
}

@Composable
fun HcEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    tint: Color = HcColors.TextSecondary,
    containerColor: Color = HcColors.SurfaceSubtle,
    borderColor: Color = HcColors.Border,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        HcIconTile(
            icon = icon,
            tint = tint,
            containerColor = containerColor,
            borderColor = borderColor,
            size = 48.dp,
            iconSize = 22.dp
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = HcColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = HcColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(HcRadius.pill),
                border = BorderStroke(1.dp, HcColors.PrimaryBorder),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = HcColors.Primary
                )
            }
        }
    }
}

@Composable
fun HcLoadingState(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = HcColors.Primary,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = HcColors.TextSecondary
        )
    }
}

/**
 * Consistent native bottom sheet wrapper with subtle dim scrim, tactile drag handle,
 * rounded top corners, and keyboard-safe bottom padding.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HcModalBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = HcColors.Surface,
        scrimColor = Color(0xFF0A1410).copy(alpha = 0.44f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .background(HcColors.BorderStrong, RoundedCornerShape(HcRadius.pill))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
            content = content
        )
    }
}

/**
 * Uniform two-action modal footer (Cancel + Primary Action) with duplicate-tap protection.
 */
@Composable
fun HcSheetActionRow(
    cancelLabel: String,
    primaryLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    primaryColor: Color = HcColors.Primary
) {
    val haptic = LocalHapticFeedback.current
    val cancelInteraction = remember { MutableInteractionSource() }
    val confirmInteraction = remember { MutableInteractionSource() }
    val debouncedCancel = rememberDebouncedAction(onAction = onCancel)
    val debouncedConfirm = rememberDebouncedAction(onAction = onConfirm)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                debouncedCancel()
            },
            interactionSource = cancelInteraction,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .hcPressScale(cancelInteraction, 0.97f),
            border = BorderStroke(1.dp, HcColors.BorderStrong),
            shape = RoundedCornerShape(HcRadius.md)
        ) {
            Text(cancelLabel, color = HcColors.TextPrimary)
        }
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                debouncedConfirm()
            },
            interactionSource = confirmInteraction,
            enabled = primaryEnabled,
            modifier = Modifier
                .weight(1.4f)
                .heightIn(min = 50.dp)
                .hcPressScale(confirmInteraction, 0.97f, enabled = primaryEnabled),
            colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
            shape = RoundedCornerShape(HcRadius.md),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            Text(primaryLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Unified confirmation dialog following the Health Companion palette and button hierarchy.
 */
@Composable
fun HcConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmDestructive: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val debouncedConfirm = rememberDebouncedAction(onAction = onConfirm)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HcColors.Surface,
        shape = RoundedCornerShape(HcRadius.lg),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = HcColors.TextPrimary
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = HcColors.TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    debouncedConfirm()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (confirmDestructive) HcColors.Urgent else HcColors.ForestGreen
                ),
                shape = RoundedCornerShape(HcRadius.pill),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(confirmLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Text(cancelLabel, color = HcColors.TextSecondary)
            }
        }
    )
}

/**
 * Compact floating confirmation pill with checkmark and optional Undo action.
 */
@Composable
fun HcFeedbackBanner(
    message: String,
    modifier: Modifier = Modifier,
    undoLabel: String? = null,
    onUndo: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val debouncedUndo = if (onUndo != null) rememberDebouncedAction(onAction = onUndo) else null
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HcRadius.md),
        color = HcColors.ForestGreen,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (undoLabel != null && debouncedUndo != null) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        debouncedUndo()
                    },
                    modifier = Modifier.heightIn(min = 40.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = undoLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFFBFEAD8)
                    )
                }
            }
        }
    }
}
