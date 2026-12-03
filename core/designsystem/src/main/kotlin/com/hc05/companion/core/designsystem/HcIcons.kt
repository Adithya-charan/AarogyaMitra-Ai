package com.hc05.companion.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Handcrafted clinical vector iconography for HC-05.
 * Designed on a crisp 24dp viewport with consistent 1.75dp strokes for outdoor legibility.
 */
object HcIcons {
    private const val STROKE_WIDTH = 1.8f

    val ClinicalShieldCross: ImageVector by lazy {
        ImageVector.Builder(
            name = "ClinicalShieldCross",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                verticalLineTo(11.5f)
                curveTo(19f, 16.2f, 15.9f, 19.8f, 12f, 21f)
                curveTo(8.1f, 19.8f, 5f, 16.2f, 5f, 11.5f)
                verticalLineTo(6f)
                close()
                moveTo(12f, 8.5f)
                verticalLineTo(14.5f)
                moveTo(9f, 11.5f)
                horizontalLineTo(15f)
            }
        }.build()
    }

    val HomeWorkspace: ImageVector by lazy {
        ImageVector.Builder(
            name = "HomeWorkspace",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 10.5f)
                lineTo(12f, 4f)
                lineTo(20f, 10.5f)
                verticalLineTo(19.5f)
                curveTo(20f, 20.05f, 19.55f, 20.5f, 19f, 20.5f)
                horizontalLineTo(5f)
                curveTo(4.45f, 20.5f, 4f, 20.05f, 4f, 19.5f)
                close()
                moveTo(9.5f, 20.5f)
                verticalLineTo(14f)
                horizontalLineTo(14.5f)
                verticalLineTo(20.5f)
            }
        }.build()
    }

    val VisitsClipboard: ImageVector by lazy {
        ImageVector.Builder(
            name = "VisitsClipboard",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 4.5f)
                horizontalLineTo(15f)
                verticalLineTo(6.5f)
                horizontalLineTo(9f)
                close()
                moveTo(9f, 5.5f)
                horizontalLineTo(6.5f)
                curveTo(5.67f, 5.5f, 5f, 6.17f, 5f, 7f)
                verticalLineTo(19f)
                curveTo(5f, 19.83f, 5.67f, 20.5f, 6.5f, 20.5f)
                horizontalLineTo(17.5f)
                curveTo(18.33f, 20.5f, 19f, 19.83f, 19f, 19f)
                verticalLineTo(7f)
                curveTo(19f, 6.17f, 18.33f, 5.5f, 17.5f, 5.5f)
                horizontalLineTo(15f)
                moveTo(8.5f, 11.5f)
                lineTo(10.5f, 13.5f)
                lineTo(15.5f, 9.5f)
                moveTo(8.5f, 16.5f)
                horizontalLineTo(15.5f)
            }
        }.build()
    }

    val AssistantNode: ImageVector by lazy {
        ImageVector.Builder(
            name = "AssistantNode",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 5.5f)
                horizontalLineTo(19f)
                curveTo(19.83f, 5.5f, 20.5f, 6.17f, 20.5f, 7f)
                verticalLineTo(15.5f)
                curveTo(20.5f, 16.33f, 19.83f, 17f, 19f, 17f)
                horizontalLineTo(10f)
                lineTo(5.5f, 20.5f)
                verticalLineTo(17f)
                horizontalLineTo(5f)
                curveTo(4.17f, 17f, 3.5f, 16.33f, 3.5f, 15.5f)
                verticalLineTo(7f)
                curveTo(3.5f, 6.17f, 4.17f, 5.5f, 5f, 5.5f)
                close()
                moveTo(12f, 8.8f)
                verticalLineTo(13.8f)
                moveTo(9.5f, 11.3f)
                horizontalLineTo(14.5f)
            }
        }.build()
    }

    val HouseholdsGroup: ImageVector by lazy {
        ImageVector.Builder(
            name = "HouseholdsGroup",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 11f)
                curveTo(10.66f, 11f, 12f, 9.66f, 12f, 8f)
                curveTo(12f, 6.34f, 10.66f, 5f, 9f, 5f)
                curveTo(7.34f, 5f, 6f, 6.34f, 6f, 8f)
                curveTo(6f, 9.66f, 7.34f, 11f, 9f, 11f)
                close()
                moveTo(3.5f, 19.5f)
                curveTo(3.5f, 16.46f, 5.96f, 14f, 9f, 14f)
                curveTo(12.04f, 14f, 14.5f, 16.46f, 14.5f, 19.5f)
                moveTo(16f, 11.5f)
                curveTo(17.38f, 11.5f, 18.5f, 10.38f, 18.5f, 9f)
                curveTo(18.5f, 7.62f, 17.38f, 6.5f, 16f, 6.5f)
                moveTo(16.5f, 14.3f)
                curveTo(18.79f, 14.85f, 20.5f, 16.97f, 20.5f, 19.5f)
            }
        }.build()
    }

    val WorkerProfile: ImageVector by lazy {
        ImageVector.Builder(
            name = "WorkerProfile",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 11.5f)
                curveTo(13.93f, 11.5f, 15.5f, 9.93f, 15.5f, 8f)
                curveTo(15.5f, 6.07f, 13.93f, 4.5f, 12f, 4.5f)
                curveTo(10.07f, 4.5f, 8.5f, 6.07f, 8.5f, 8f)
                curveTo(8.5f, 9.93f, 10.07f, 11.5f, 12f, 11.5f)
                close()
                moveTo(5.5f, 19.5f)
                curveTo(5.5f, 16.19f, 8.41f, 14f, 12f, 14f)
                curveTo(15.59f, 14f, 18.5f, 16.19f, 18.5f, 19.5f)
            }
        }.build()
    }

    val EmergencyAlert: ImageVector by lazy {
        ImageVector.Builder(
            name = "EmergencyAlert",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.5f)
                lineTo(20.5f, 18.5f)
                curveTo(20.88f, 19.17f, 20.4f, 20f, 19.63f, 20f)
                horizontalLineTo(4.37f)
                curveTo(3.6f, 20f, 3.12f, 19.17f, 3.5f, 18.5f)
                close()
                moveTo(12f, 9.5f)
                verticalLineTo(13.5f)
                moveTo(12f, 16.5f)
                verticalLineTo(16.6f)
            }
        }.build()
    }

    val ProtocolManual: ImageVector by lazy {
        ImageVector.Builder(
            name = "ProtocolManual",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 4.5f)
                horizontalLineTo(17.5f)
                curveTo(18.33f, 4.5f, 19f, 5.17f, 19f, 6f)
                verticalLineTo(18.5f)
                curveTo(19f, 19.33f, 18.33f, 20f, 17.5f, 20f)
                horizontalLineTo(6.5f)
                curveTo(5.4f, 20f, 4.5f, 19.1f, 4.5f, 18f)
                verticalLineTo(5.5f)
                curveTo(4.5f, 4.95f, 4.95f, 4.5f, 5.5f, 4.5f)
                close()
                moveTo(8.5f, 4.5f)
                verticalLineTo(20f)
                moveTo(11.5f, 9f)
                horizontalLineTo(16f)
                moveTo(11.5f, 12.5f)
                horizontalLineTo(15f)
            }
        }.build()
    }

    val VaccineVial: ImageVector by lazy {
        ImageVector.Builder(
            name = "VaccineVial",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 4f)
                lineTo(20f, 9f)
                moveTo(17.5f, 6.5f)
                lineTo(15f, 9f)
                moveTo(13.5f, 7.5f)
                lineTo(16.5f, 10.5f)
                lineTo(9.5f, 17.5f)
                horizontalLineTo(6.5f)
                verticalLineTo(14.5f)
                close()
                moveTo(6.5f, 17.5f)
                lineTo(4f, 20f)
                moveTo(10f, 11f)
                lineTo(12f, 13f)
            }
        }.build()
    }

    val MaternalHeart: ImageVector by lazy {
        ImageVector.Builder(
            name = "MaternalHeart",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_WIDTH,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(12f, 20f)
                curveTo(12f, 20f, 4.5f, 15.2f, 4.5f, 9.5f)
                curveTo(4.5f, 6.8f, 6.6f, 4.8f, 9.1f, 4.8f)
                curveTo(10.6f, 4.8f, 11.5f, 5.6f, 12f, 6.5f)
                curveTo(12.5f, 5.6f, 13.4f, 4.8f, 14.9f, 4.8f)
                curveTo(17.4f, 4.8f, 19.5f, 6.8f, 19.5f, 9.5f)
                curveTo(19.5f, 15.2f, 12f, 20f, 12f, 20f)
                close()
                moveTo(7.8f, 11f)
                horizontalLineTo(10f)
                lineTo(11f, 9f)
                lineTo(12.8f, 13f)
                lineTo(13.8f, 11f)
                horizontalLineTo(16.2f)
            }
        }.build()
    }
}
