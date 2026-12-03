package com.hc05.companion.core.designsystem

import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Provides Android system reduced-motion state (`ANIMATOR_DURATION_SCALE <= 0f`)
 * so all motion primitives short-circuit cleanly to instant transitions.
 */
val LocalHcReducedMotion = staticCompositionLocalOf { false }

/**
 * Lightweight, centralised motion hierarchy calibrated for steady 60 FPS on entry-level devices:
 * - Touch feedback: 80–100ms
 * - Button interactions: 100–140ms
 * - Selection transitions: 140–180ms
 * - Component transitions: 180–220ms
 * - Screen transitions: 220–260ms
 */
object HcMotion {
    const val DURATION_TAP = 90
    const val DURATION_BUTTON = 120
    const val DURATION_SELECTION = 160
    const val DURATION_COMPONENT = 200
    const val DURATION_SCREEN = 240

    val EaseEmphasized: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseStandard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EaseExit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    fun <T> tapSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_TAP, easing = EaseStandard)

    fun <T> buttonSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_BUTTON, easing = EaseEmphasized)

    fun <T> selectionSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_SELECTION, easing = EaseEmphasized)

    fun <T> componentSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_COMPONENT, easing = EaseEmphasized)

    fun <T> screenSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_SCREEN, easing = EaseEmphasized)

    fun <T> screenExitSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_SELECTION, easing = EaseExit)

    fun intOffsetSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) snap() else tween(durationMillis = DURATION_COMPONENT, easing = EaseEmphasized)
}

/**
 * Refined native ripple tinted cleanly to the Health Companion palette.
 */
@Composable
fun hcRipple(
    bounded: Boolean = true,
    color: Color = HcColors.Primary.copy(alpha = 0.14f),
    radius: Dp = Dp.Unspecified
): Indication = ripple(
    bounded = bounded,
    color = color,
    radius = radius
)

/**
 * Zero-relayout press-scale feedback operating purely in the Render/Draw phase (`graphicsLayer`).
 * Automatically resets to `1f` when disabled or released so buttons never stick in a pressed state.
 */
@Composable
fun Modifier.hcPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.975f,
    enabled: Boolean = true
): Modifier {
    val reducedMotion = LocalHcReducedMotion.current
    if (reducedMotion) return this

    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = if (pressed) HcMotion.tapSpec(false) else HcMotion.buttonSpec(false),
        label = "hc_press_scale"
    )
    return this.graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Guards navigation, modal triggers, and form submissions against accidental double taps
 * without delaying single taps on the UI thread.
 */
@Composable
fun rememberDebouncedAction(
    cooldownMs: Long = 320L,
    onAction: () -> Unit
): () -> Unit {
    var lastTriggerMs by remember { mutableLongStateOf(0L) }
    return remember(cooldownMs, onAction) {
        {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTriggerMs >= cooldownMs) {
                lastTriggerMs = now
                onAction()
            }
        }
    }
}
