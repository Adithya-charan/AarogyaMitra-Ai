package com.hc05.companion.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import kotlin.math.PI
import kotlin.math.sin

private val SplashWarmIvory = Color(0xFFF7F8F4)
private val SplashForestGreen = Color(0xFF10372E)
private val SplashSageRipple = Color(0xFF1A5E48)
private val SplashInkPrimary = Color(0xFF101A15)
private val SplashInkSecondary = Color(0xFF4D5D55)

private val StrokeEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val FillEase = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
private val RippleEase = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)
private val TextEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val ExitEase = CubicBezierEasing(0.40f, 0f, 0.20f, 1f)

private const val TOTAL_DURATION_MS = 1600

/**
 * Single-timeline, zero-recomposition startup sequence (1.6 seconds total):
 * - 0.0–0.6s: Seamless handoff from OS splash cross at dead screen center; traces outer forest-green
 *             seal, completes medallion fill, and emits an expanding sage care ripple.
 * - 0.6–1.1s: Reveals app name and "Care, beyond connectivity." below the centered emblem without
 *             shifting emblem geometry.
 * - 1.1–1.6s: Smoothly fades the opaque warm-ivory overlay into the live home dashboard underneath.
 *
 * All frame-by-frame reads happen strictly inside `graphicsLayer` and `Canvas.onDraw` so the
 * composable tree performs zero recompositions while animating at 60 FPS.
 */
@Composable
fun HcStartupLaunchOverlay(
    startAnimation: Boolean,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timelineMs = remember { Animatable(0f) }

    LaunchedEffect(startAnimation) {
        if (!startAnimation) return@LaunchedEffect
        timelineMs.animateTo(
            targetValue = TOTAL_DURATION_MS.toFloat(),
            animationSpec = tween(durationMillis = TOTAL_DURATION_MS, easing = LinearEasing)
        )
        onCompleted()
    }

    // Resolve strings once outside frame loop; paths/measures reused across frames with zero GC churn.
    val appNameText = hcString(LocR.string.app_name)
    val taglineText = hcString(LocR.string.splash_tagline)
    val outerFullPath = remember { Path() }
    val outerPartialPath = remember { Path() }
    val crossFullPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }
    val noRippleInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val exitFrac = ExitEase.transform(((timelineMs.value - 1100f) / 500f).coerceIn(0f, 1f))
                alpha = 1f - exitFrac
            }
            .background(SplashWarmIvory)
            .clickable(
                interactionSource = noRippleInteraction,
                indication = null,
                onClick = { }
            )
    ) {
        // Dead-center emblem locked to physical screen center to match Android SplashScreen icon alignment
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(168.dp)
                .graphicsLayer {
                    val t = timelineMs.value
                    val breathPhase = ((t - 380f) / 420f).coerceIn(0f, 1f)
                    val breathScale = if (t in 380f..800f) {
                        (0.025f * sin(PI * breathPhase)).toFloat()
                    } else {
                        0f
                    }
                    val exitFrac = ExitEase.transform(((t - 1100f) / 500f).coerceIn(0f, 1f))
                    val s = 1f + breathScale + (0.025f * exitFrac)
                    scaleX = s
                    scaleY = s
                    translationY = -12.dp.toPx() * exitFrac
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = timelineMs.value
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val emblemRadius = 46.dp.toPx()

                val outerStrokeFrac = StrokeEase.transform((t / 400f).coerceIn(0f, 1f))
                val fillFrac = FillEase.transform(((t - 340f) / 260f).coerceIn(0f, 1f))
                val rippleFrac = RippleEase.transform(((t - 380f) / 440f).coerceIn(0f, 1f))

                // Subtle expanding care ripple (0.38s - 0.82s)
                if (t >= 380f && rippleFrac < 1f) {
                    val rippleRadius = emblemRadius * (1f + 0.65f * rippleFrac)
                    val rippleAlpha = 0.30f * (1f - rippleFrac)
                    drawCircle(
                        color = SplashSageRipple.copy(alpha = rippleAlpha),
                        radius = rippleRadius,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }

                // Exact 48dp cross matching ic_splash_brand.xml at 1:1 size and center
                val armHalfLen = 24.dp.toPx()
                val armHalfThick = 6.9.dp.toPx()
                crossFullPath.reset()
                crossFullPath.moveTo(cx - armHalfThick, cy - armHalfLen)
                crossFullPath.lineTo(cx + armHalfThick, cy - armHalfLen)
                crossFullPath.lineTo(cx + armHalfThick, cy - armHalfThick)
                crossFullPath.lineTo(cx + armHalfLen, cy - armHalfThick)
                crossFullPath.lineTo(cx + armHalfLen, cy + armHalfThick)
                crossFullPath.lineTo(cx + armHalfThick, cy + armHalfThick)
                crossFullPath.lineTo(cx + armHalfThick, cy + armHalfLen)
                crossFullPath.lineTo(cx - armHalfThick, cy + armHalfLen)
                crossFullPath.lineTo(cx - armHalfThick, cy + armHalfThick)
                crossFullPath.lineTo(cx - armHalfLen, cy + armHalfThick)
                crossFullPath.lineTo(cx - armHalfLen, cy - armHalfThick)
                crossFullPath.lineTo(cx - armHalfThick, cy - armHalfThick)
                crossFullPath.close()

                // Pre-fill Forest Green cross starts at 100% opacity at t = 0ms for seamless handoff
                val preFillAlpha = 1f - fillFrac
                if (preFillAlpha > 0.01f) {
                    drawPath(
                        path = crossFullPath,
                        color = SplashForestGreen.copy(alpha = preFillAlpha)
                    )
                }

                // Outer medallion vector stroke (0.00s - 0.40s)
                if (outerStrokeFrac > 0f && preFillAlpha > 0.01f) {
                    outerFullPath.reset()
                    outerFullPath.arcTo(
                        rect = Rect(
                            left = cx - emblemRadius,
                            top = cy - emblemRadius,
                            right = cx + emblemRadius,
                            bottom = cy + emblemRadius
                        ),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 359.9f,
                        forceMoveTo = true
                    )
                    outerPartialPath.reset()
                    pathMeasure.setPath(outerFullPath, forceClosed = false)
                    pathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = pathMeasure.length * outerStrokeFrac,
                        destination = outerPartialPath,
                        startWithMoveTo = true
                    )
                    drawPath(
                        path = outerPartialPath,
                        color = SplashForestGreen.copy(alpha = preFillAlpha),
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Smooth medallion solid fill + ivory cross inversion (0.34s - 0.60s)
                if (fillFrac > 0f) {
                    drawCircle(
                        color = SplashForestGreen.copy(alpha = fillFrac),
                        radius = emblemRadius
                    )
                    drawPath(
                        path = crossFullPath,
                        color = SplashWarmIvory.copy(alpha = fillFrac)
                    )
                }
            }
        }

        // Brand title & tagline anchored cleanly below the centered emblem (0.60s - 1.10s)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 94.dp)
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val exitFrac = ExitEase.transform(((timelineMs.value - 1100f) / 500f).coerceIn(0f, 1f))
                    translationY = -12.dp.toPx() * exitFrac
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = appNameText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.2.sp,
                color = SplashInkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val nameFrac = TextEase.transform(((timelineMs.value - 600f) / 320f).coerceIn(0f, 1f))
                    alpha = nameFrac
                    translationY = 10.dp.toPx() * (1f - nameFrac)
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = taglineText,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.35.sp,
                color = SplashInkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val tagFrac = TextEase.transform(((timelineMs.value - 720f) / 340f).coerceIn(0f, 1f))
                    alpha = tagFrac
                    translationY = 8.dp.toPx() * (1f - tagFrac)
                }
            )
        }
    }
}
