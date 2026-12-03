package com.hc05.companion.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.hc05.companion.core.designsystem.HcColors

private val RevealEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Custom editorial vector illustration for Screen 01 depicting a community health worker
 * bridging rural households with calm offline connectivity arcs.
 */
@Composable
fun WelcomeCommunityIllustration(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = RevealEase)
            )
        }
    }

    val sageFill = HcColors.PrimaryContainer
    val sageBorder = HcColors.PrimaryBorder
    val forestGreen = HcColors.ForestGreen
    val primaryAccent = HcColors.Primary
    val warmSurface = HcColors.Surface

    val hillPath = remember { Path() }
    val leftHomePath = remember { Path() }
    val rightHomePath = remember { Path() }
    val bridgeArcPath = remember { Path() }
    val crossPath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
    ) {
        val p = progress.value
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.50f
        val circleR = minOf(w, h) * 0.42f

        // 1. Calm botanical sage backdrop medallion
        drawCircle(
            color = sageFill.copy(alpha = 0.92f * p),
            radius = circleR * (0.92f + 0.08f * p),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = sageBorder.copy(alpha = p),
            radius = circleR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.2.dp.toPx())
        )

        // 2. Subtle offline care waves rising gently above the worker
        val waveAlpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
        if (waveAlpha > 0f) {
            listOf(1.18f, 1.38f).forEachIndexed { idx, mult ->
                val arcR = circleR * 0.42f * mult
                val alphaScale = if (idx == 0) 0.48f else 0.24f
                drawArc(
                    color = primaryAccent.copy(alpha = alphaScale * waveAlpha),
                    startAngle = -132f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - circleR * 0.28f - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 3. Rolling rural horizon and pathway curve
        val baseY = cy + circleR * 0.42f
        hillPath.reset()
        hillPath.moveTo(cx - circleR * 0.88f, baseY)
        hillPath.quadraticTo(
            cx,
            baseY - circleR * 0.24f,
            cx + circleR * 0.88f,
            baseY
        )
        drawPath(
            path = hillPath,
            color = primaryAccent.copy(alpha = 0.55f * p),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // 4. Dotted connection arc linking the two rural homes through the worker
        val linkAlpha = ((p - 0.2f) / 0.8f).coerceIn(0f, 1f)
        bridgeArcPath.reset()
        bridgeArcPath.moveTo(cx - circleR * 0.56f, baseY - circleR * 0.10f)
        bridgeArcPath.quadraticTo(
            cx,
            cy - circleR * 0.62f,
            cx + circleR * 0.56f,
            baseY - circleR * 0.10f
        )
        drawPath(
            path = bridgeArcPath,
            color = sageBorder.copy(alpha = linkAlpha),
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                    phase = 0f
                )
            )
        )

        // 5. Left rural home silhouette
        val leftHouseCx = cx - circleR * 0.56f
        val houseW = circleR * 0.30f
        val houseH = circleR * 0.26f
        val houseBottom = baseY - circleR * 0.04f
        leftHomePath.reset()
        leftHomePath.moveTo(leftHouseCx - houseW * 0.58f, houseBottom - houseH * 0.55f)
        leftHomePath.lineTo(leftHouseCx, houseBottom - houseH * 1.08f)
        leftHomePath.lineTo(leftHouseCx + houseW * 0.58f, houseBottom - houseH * 0.55f)
        leftHomePath.lineTo(leftHouseCx + houseW * 0.46f, houseBottom - houseH * 0.55f)
        leftHomePath.lineTo(leftHouseCx + houseW * 0.46f, houseBottom)
        leftHomePath.lineTo(leftHouseCx - houseW * 0.46f, houseBottom)
        leftHomePath.lineTo(leftHouseCx - houseW * 0.46f, houseBottom - houseH * 0.55f)
        leftHomePath.close()
        drawPath(path = leftHomePath, color = warmSurface.copy(alpha = p))
        drawPath(
            path = leftHomePath,
            color = forestGreen.copy(alpha = p),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 6. Right rural home silhouette
        val rightHouseCx = cx + circleR * 0.56f
        rightHomePath.reset()
        rightHomePath.moveTo(rightHouseCx - houseW * 0.58f, houseBottom - houseH * 0.55f)
        rightHomePath.lineTo(rightHouseCx, houseBottom - houseH * 1.08f)
        rightHomePath.lineTo(rightHouseCx + houseW * 0.58f, houseBottom - houseH * 0.55f)
        rightHomePath.lineTo(rightHouseCx + houseW * 0.46f, houseBottom - houseH * 0.55f)
        rightHomePath.lineTo(rightHouseCx + houseW * 0.46f, houseBottom)
        rightHomePath.lineTo(rightHouseCx - houseW * 0.46f, houseBottom)
        rightHomePath.lineTo(rightHouseCx - houseW * 0.46f, houseBottom - houseH * 0.55f)
        rightHomePath.close()
        drawPath(path = rightHomePath, color = warmSurface.copy(alpha = p))
        drawPath(
            path = rightHomePath,
            color = forestGreen.copy(alpha = p),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 7. Center frontline health worker + clinical field kit emblem
        val workerRise = (1f - p) * 10.dp.toPx()
        val headY = cy - circleR * 0.24f + workerRise
        val headR = circleR * 0.13f
        drawCircle(
            color = forestGreen.copy(alpha = p),
            radius = headR,
            center = Offset(cx, headY)
        )

        val torsoTop = headY + headR * 1.3f
        val torsoW = circleR * 0.40f
        val torsoH = circleR * 0.44f
        drawRoundRect(
            color = forestGreen.copy(alpha = p),
            topLeft = Offset(cx - torsoW * 0.5f, torsoTop),
            size = Size(torsoW, torsoH),
            cornerRadius = CornerRadius(torsoW * 0.42f, torsoW * 0.42f)
        )

        // Field care emblem pinned cleanly on center chest / satchel
        val badgeR = circleR * 0.14f
        val badgeCy = torsoTop + torsoH * 0.46f
        drawCircle(
            color = warmSurface.copy(alpha = p),
            radius = badgeR,
            center = Offset(cx, badgeCy)
        )
        val crossArm = badgeR * 0.56f
        crossPath.reset()
        crossPath.moveTo(cx - crossArm, badgeCy)
        crossPath.lineTo(cx + crossArm, badgeCy)
        crossPath.moveTo(cx, badgeCy - crossArm)
        crossPath.lineTo(cx, badgeCy + crossArm)
        drawPath(
            path = crossPath,
            color = primaryAccent.copy(alpha = p),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Clean geometric language & script emblem for Screen 02.
 */
@Composable
fun LanguageEditorialBadge(modifier: Modifier = Modifier) {
    val bg = HcColors.PrimaryContainer
    val border = HcColors.PrimaryBorder
    val stroke = HcColors.ForestGreen

    Canvas(modifier = modifier.size(64.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.46f
        drawCircle(color = bg, radius = r, center = Offset(cx, cy))
        drawCircle(color = border, radius = r, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))

        val globeR = r * 0.48f
        drawCircle(color = stroke, radius = globeR, center = Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
        drawOval(
            color = stroke,
            topLeft = Offset(cx - globeR * 0.46f, cy - globeR),
            size = Size(globeR * 0.92f, globeR * 2f),
            style = Stroke(1.6.dp.toPx())
        )
        drawLine(
            color = stroke,
            start = Offset(cx - globeR, cy),
            end = Offset(cx + globeR, cy),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Clean clinical readiness badge for Screen 03.
 */
@Composable
fun FieldReadyEditorialBadge(modifier: Modifier = Modifier) {
    val bg = HcColors.PrimaryContainer
    val border = HcColors.PrimaryBorder
    val stroke = HcColors.ForestGreen
    val accent = HcColors.Primary

    val shieldPath = remember { Path() }
    val checkPath = remember { Path() }

    Canvas(modifier = modifier.size(64.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.46f
        drawCircle(color = bg, radius = r, center = Offset(cx, cy))
        drawCircle(color = border, radius = r, center = Offset(cx, cy), style = Stroke(1.2.dp.toPx()))

        val sw = r * 0.46f
        shieldPath.reset()
        shieldPath.moveTo(cx, cy - sw * 1.05f)
        shieldPath.lineTo(cx + sw * 0.88f, cy - sw * 0.65f)
        shieldPath.lineTo(cx + sw * 0.88f, cy + sw * 0.05f)
        shieldPath.cubicTo(
            cx + sw * 0.88f, cy + sw * 0.65f,
            cx + sw * 0.40f, cy + sw * 0.98f,
            cx, cy + sw * 1.12f
        )
        shieldPath.cubicTo(
            cx - sw * 0.40f, cy + sw * 0.98f,
            cx - sw * 0.88f, cy + sw * 0.65f,
            cx - sw * 0.88f, cy + sw * 0.05f
        )
        shieldPath.lineTo(cx - sw * 0.88f, cy - sw * 0.65f)
        shieldPath.close()

        drawPath(
            path = shieldPath,
            color = stroke,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        checkPath.reset()
        checkPath.moveTo(cx - sw * 0.34f, cy + sw * 0.04f)
        checkPath.lineTo(cx - sw * 0.06f, cy + sw * 0.32f)
        checkPath.lineTo(cx + sw * 0.38f, cy - sw * 0.22f)
        drawPath(
            path = checkPath,
            color = accent,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
