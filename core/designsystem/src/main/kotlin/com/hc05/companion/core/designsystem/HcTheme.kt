package com.hc05.companion.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object HcSpacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
}

object HcRadius {
    val xs = 8.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 18.dp
    val pill = 999.dp
}

@Immutable
data class HcColorPalette(
    val isDark: Boolean,
    val Background: Color,
    val Surface: Color,
    val SurfaceSubtle: Color,
    val SurfaceMuted: Color,
    val Border: Color,
    val BorderStrong: Color,
    val ForestGreen: Color,
    val Primary: Color,
    val PrimaryDark: Color,
    val PrimaryContainer: Color,
    val PrimaryBorder: Color,
    val OnPrimary: Color,
    val TextPrimary: Color,
    val TextSecondary: Color,
    val TextTertiary: Color,
    val Urgent: Color,
    val UrgentContainer: Color,
    val UrgentBorder: Color,
    val Warning: Color,
    val WarningContainer: Color,
    val WarningBorder: Color,
    val Success: Color,
    val SuccessContainer: Color,
    val OfflinePillBg: Color,
    val OfflinePillText: Color
)

val LightHcPalette = HcColorPalette(
    isDark = false,
    Background = Color(0xFFF7F8F4),      // Warm ivory canvas
    Surface = Color(0xFFFFFFFF),         // Elevated pure white card & list surface
    SurfaceSubtle = Color(0xFFEFF3EE),   // Soft sage-ivory tonal container
    SurfaceMuted = Color(0xFFE3EAE3),    // Muted sage inactive fill
    Border = Color(0xFFE5EAE4),          // Hairline warm sage border
    BorderStrong = Color(0xFFCAD4CD),    // Crisp interactive outline
    ForestGreen = Color(0xFF10372E),     // Deep signature forest green
    Primary = Color(0xFF1A5E48),         // High-contrast emerald accent
    PrimaryDark = Color(0xFF10372E),     // Deep forest foreground on sage containers
    PrimaryContainer = Color(0xFFE6F0EB),// Muted sage container
    PrimaryBorder = Color(0xFFC3D8CE),   // Sage outline
    OnPrimary = Color(0xFFFFFFFF),
    TextPrimary = Color(0xFF101A15),     // Near-black botanical ink
    TextSecondary = Color(0xFF4D5D55),   // Balanced slate-sage copy
    TextTertiary = Color(0xFF74847C),    // Muted metadata
    Urgent = Color(0xFFC62828),          // Clinical emergency red
    UrgentContainer = Color(0xFFFDECEC),
    UrgentBorder = Color(0xFFF3C6C6),
    Warning = Color(0xFF9A5B13),
    WarningContainer = Color(0xFFFCF4E8),
    WarningBorder = Color(0xFFECD7B8),
    Success = Color(0xFF1A5E48),
    SuccessContainer = Color(0xFFE6F0EB),
    OfflinePillBg = Color(0xFFFFFFFF),
    OfflinePillText = Color(0xFF23342C)
)

val DarkHcPalette = HcColorPalette(
    isDark = true,
    Background = Color(0xFF0C120F),
    Surface = Color(0xFF141D19),
    SurfaceSubtle = Color(0xFF1B2721),
    SurfaceMuted = Color(0xFF24332C),
    Border = Color(0xFF24312A),
    BorderStrong = Color(0xFF36483E),
    ForestGreen = Color(0xFF184A3C),
    Primary = Color(0xFF53B891),
    PrimaryDark = Color(0xFFCBEADF),
    PrimaryContainer = Color(0xFF17362A),
    PrimaryBorder = Color(0xFF285845),
    OnPrimary = Color(0xFF071A13),
    TextPrimary = Color(0xFFEDF2EE),
    TextSecondary = Color(0xFFACC0B5),
    TextTertiary = Color(0xFF7B8E84),
    Urgent = Color(0xFFEF6C64),
    UrgentContainer = Color(0xFF341816),
    UrgentBorder = Color(0xFF612B27),
    Warning = Color(0xFFE5AA5C),
    WarningContainer = Color(0xFF2D2212),
    WarningBorder = Color(0xFF543E1F),
    Success = Color(0xFF53B891),
    SuccessContainer = Color(0xFF17362A),
    OfflinePillBg = Color(0xFF1B2721),
    OfflinePillText = Color(0xFFD0DCD6)
)

val LocalHcColors = staticCompositionLocalOf { LightHcPalette }

object HcColors {
    val current: HcColorPalette
        @Composable @ReadOnlyComposable get() = LocalHcColors.current

    val Background: Color @Composable @ReadOnlyComposable get() = current.Background
    val Surface: Color @Composable @ReadOnlyComposable get() = current.Surface
    val SurfaceSubtle: Color @Composable @ReadOnlyComposable get() = current.SurfaceSubtle
    val SurfaceMuted: Color @Composable @ReadOnlyComposable get() = current.SurfaceMuted
    val Border: Color @Composable @ReadOnlyComposable get() = current.Border
    val BorderStrong: Color @Composable @ReadOnlyComposable get() = current.BorderStrong
    val ForestGreen: Color @Composable @ReadOnlyComposable get() = current.ForestGreen
    val Primary: Color @Composable @ReadOnlyComposable get() = current.Primary
    val PrimaryDark: Color @Composable @ReadOnlyComposable get() = current.PrimaryDark
    val PrimaryContainer: Color @Composable @ReadOnlyComposable get() = current.PrimaryContainer
    val PrimaryBorder: Color @Composable @ReadOnlyComposable get() = current.PrimaryBorder
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = current.OnPrimary
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = current.TextPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = current.TextSecondary
    val TextTertiary: Color @Composable @ReadOnlyComposable get() = current.TextTertiary
    val Urgent: Color @Composable @ReadOnlyComposable get() = current.Urgent
    val UrgentContainer: Color @Composable @ReadOnlyComposable get() = current.UrgentContainer
    val UrgentBorder: Color @Composable @ReadOnlyComposable get() = current.UrgentBorder
    val Warning: Color @Composable @ReadOnlyComposable get() = current.Warning
    val WarningContainer: Color @Composable @ReadOnlyComposable get() = current.WarningContainer
    val WarningBorder: Color @Composable @ReadOnlyComposable get() = current.WarningBorder
    val Success: Color @Composable @ReadOnlyComposable get() = current.Success
    val SuccessContainer: Color @Composable @ReadOnlyComposable get() = current.SuccessContainer
    val OfflinePillBg: Color @Composable @ReadOnlyComposable get() = current.OfflinePillBg
    val OfflinePillText: Color @Composable @ReadOnlyComposable get() = current.OfflinePillText
}

private fun hcMaterialLightScheme(p: HcColorPalette) = lightColorScheme(
    primary = p.Primary,
    onPrimary = p.OnPrimary,
    primaryContainer = p.PrimaryContainer,
    onPrimaryContainer = p.PrimaryDark,
    secondary = p.ForestGreen,
    onSecondary = Color.White,
    secondaryContainer = p.SurfaceSubtle,
    onSecondaryContainer = p.TextPrimary,
    background = p.Background,
    onBackground = p.TextPrimary,
    surface = p.Surface,
    onSurface = p.TextPrimary,
    surfaceVariant = p.SurfaceSubtle,
    onSurfaceVariant = p.TextSecondary,
    outline = p.Border,
    outlineVariant = p.BorderStrong,
    error = p.Urgent,
    onError = Color.White,
    errorContainer = p.UrgentContainer,
    onErrorContainer = p.Urgent
)

private fun hcMaterialDarkScheme(p: HcColorPalette) = darkColorScheme(
    primary = p.Primary,
    onPrimary = p.OnPrimary,
    primaryContainer = p.PrimaryContainer,
    onPrimaryContainer = p.PrimaryDark,
    secondary = p.ForestGreen,
    onSecondary = Color.White,
    secondaryContainer = p.SurfaceSubtle,
    onSecondaryContainer = p.TextPrimary,
    background = p.Background,
    onBackground = p.TextPrimary,
    surface = p.Surface,
    onSurface = p.TextPrimary,
    surfaceVariant = p.SurfaceSubtle,
    onSurfaceVariant = p.TextSecondary,
    outline = p.Border,
    outlineVariant = p.BorderStrong,
    error = p.Urgent,
    onError = p.OnPrimary,
    errorContainer = p.UrgentContainer,
    onErrorContainer = p.Urgent
)

private fun hcTypography(p: HcColorPalette) = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        color = p.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        color = p.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        color = p.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        color = p.TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        color = p.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = p.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
        color = p.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        color = p.TextTertiary
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        color = p.TextPrimary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = p.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = p.TextTertiary
    )
)

val HcShapes = Shapes(
    small = RoundedCornerShape(HcRadius.xs),
    medium = RoundedCornerShape(HcRadius.md),
    large = RoundedCornerShape(HcRadius.lg)
)

@Composable
fun HcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkHcPalette else LightHcPalette
    val colorScheme = if (darkTheme) hcMaterialDarkScheme(palette) else hcMaterialLightScheme(palette)

    CompositionLocalProvider(
        LocalHcColors provides palette,
        LocalHcReducedMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = hcTypography(palette),
            shapes = HcShapes,
            content = content
        )
    }
}
