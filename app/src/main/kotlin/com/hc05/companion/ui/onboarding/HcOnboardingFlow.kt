package com.hc05.companion.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcHairlineDivider
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcRadius
import com.hc05.companion.core.designsystem.HcResponsiveContainer
import com.hc05.companion.core.designsystem.hcPressScale
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.core.model.AppLanguage
import kotlinx.coroutines.launch

private val EditorialEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Three-screen editorial onboarding flow:
 * 1. Welcome ("Care, beyond connectivity.")
 * 2. Language selection ("Your language. Your comfort.")
 * 3. Ready for the field ("Ready for every visit.")
 */
@Composable
fun HcOnboardingFlow(
    selectedLanguage: AppLanguage,
    reduceMotion: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSkip: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    fun goToPage(page: Int) {
        scope.launch {
            if (reduceMotion) {
                pagerState.scrollToPage(page)
            } else {
                pagerState.animateScrollToPage(
                    page = page,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        goToPage(pagerState.currentPage - 1)
    }

    HcResponsiveContainer(
        modifier = modifier
            .fillMaxSize()
            .background(HcColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top progress indicator + discreet Skip control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OnboardingProgressPills(
                    pageCount = 3,
                    currentPage = pagerState.currentPage,
                    reduceMotion = reduceMotion
                )

                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkip()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = hcString(LocR.string.onboarding_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = HcColors.TextSecondary
                    )
                }
            }

            // Smooth horizontal onboarding pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> WelcomeOnboardingPage(
                        reduceMotion = reduceMotion,
                        onContinue = { goToPage(1) }
                    )
                    1 -> LanguageOnboardingPage(
                        selectedLanguage = selectedLanguage,
                        reduceMotion = reduceMotion,
                        onSelectLanguage = onSelectLanguage,
                        onContinue = { goToPage(2) }
                    )
                    else -> ReadyForFieldOnboardingPage(
                        isVisible = pagerState.currentPage == 2,
                        reduceMotion = reduceMotion,
                        onGetStarted = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onComplete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingProgressPills(
    pageCount: Int,
    currentPage: Int,
    reduceMotion: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { idx ->
            val selected = idx == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 26.dp else 7.dp,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                label = "pill_w"
            )
            val color by animateColorAsState(
                targetValue = if (selected) HcColors.ForestGreen else HcColors.BorderStrong,
                animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
                label = "pill_c"
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(7.dp)
                    .background(color, CircleShape)
            )
        }
    }
}

@Composable
private fun WelcomeOnboardingPage(
    reduceMotion: Boolean,
    onContinue: () -> Unit
) {
    val contentReveal = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            contentReveal.snapTo(1f)
        } else {
            contentReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, delayMillis = 80, easing = EditorialEase)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(0.6f))

        WelcomeCommunityIllustration(reduceMotion = reduceMotion)

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val p = contentReveal.value
                    alpha = p
                    translationY = 14.dp.toPx() * (1f - p)
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = hcString(LocR.string.onboarding_welcome_headline),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 27.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                ),
                color = HcColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = hcString(LocR.string.onboarding_welcome_body),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 23.sp
                ),
                color = HcColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        OnboardingPrimaryButton(
            label = hcString(LocR.string.onboarding_continue),
            onClick = onContinue
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun LanguageOnboardingPage(
    selectedLanguage: AppLanguage,
    reduceMotion: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onContinue: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        LanguageEditorialBadge()

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = hcString(LocR.string.onboarding_lang_headline),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 26.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.25).sp
            ),
            color = HcColors.TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppLanguage.entries.forEach { language ->
                val isSelected = language == selectedLanguage
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) HcColors.PrimaryContainer else HcColors.Surface,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                    label = "onb_lang_bg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) HcColors.ForestGreen else HcColors.Border,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else 160),
                    label = "onb_lang_border"
                )
                val interaction = remember { MutableInteractionSource() }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp)
                        .hcPressScale(interaction, 0.98f)
                        .clip(RoundedCornerShape(HcRadius.lg))
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.RadioButton
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectLanguage(language)
                        },
                    shape = RoundedCornerShape(HcRadius.lg),
                    color = bgColor,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                                color = HcColors.TextPrimary
                            )
                            Text(
                                text = language.englishName,
                                style = MaterialTheme.typography.bodySmall,
                                color = HcColors.TextSecondary
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = HcColors.ForestGreen,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            RadioButton(
                                selected = false,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    unselectedColor = HcColors.BorderStrong
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        OnboardingPrimaryButton(
            label = hcString(LocR.string.onboarding_continue),
            onClick = onContinue
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ReadyForFieldOnboardingPage(
    isVisible: Boolean,
    reduceMotion: Boolean,
    onGetStarted: () -> Unit
) {
    val staggerProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(isVisible, reduceMotion) {
        if (reduceMotion) {
            staggerProgress.snapTo(1f)
        } else if (isVisible) {
            staggerProgress.snapTo(0f)
            staggerProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = EditorialEase)
            )
        }
    }

    val features = listOf(
        HcIcons.VisitsClipboard to hcString(LocR.string.onboarding_feat_visits),
        HcIcons.ProtocolManual to hcString(LocR.string.onboarding_feat_protocols),
        HcIcons.EmergencyAlert to hcString(LocR.string.onboarding_feat_referrals)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        FieldReadyEditorialBadge()

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = hcString(LocR.string.onboarding_ready_headline),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 26.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.25).sp
            ),
            color = HcColors.TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(HcRadius.lg),
            color = HcColors.Surface,
            border = BorderStroke(1.dp, HcColors.Border),
            shadowElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                features.forEachIndexed { index, (icon, label) ->
                    val startFrac = index * 0.16f
                    val itemReveal = ((staggerProgress.value - startFrac) / (1f - startFrac)).coerceIn(0f, 1f)
                    FeatureHighlightRow(
                        icon = icon,
                        label = label,
                        modifier = Modifier.graphicsLayer {
                            alpha = itemReveal
                            translationY = 10.dp.toPx() * (1f - itemReveal)
                        }
                    )
                    if (index < features.lastIndex) {
                        HcHairlineDivider(modifier = Modifier.padding(horizontal = 18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))

        OnboardingPrimaryButton(
            label = hcString(LocR.string.onboarding_get_started),
            onClick = onGetStarted
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(HcColors.PrimaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = HcColors.PrimaryDark,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = HcColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OnboardingPrimaryButton(
    label: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .hcPressScale(interaction, 0.98f),
        shape = RoundedCornerShape(HcRadius.pill),
        colors = ButtonDefaults.buttonColors(containerColor = HcColors.ForestGreen),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}
