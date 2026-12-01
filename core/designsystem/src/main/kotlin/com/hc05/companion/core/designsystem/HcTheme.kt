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
    Background = Color(0xFFF7F8F5),
    Surface = Color(0xFFFFFFFF),
    SurfaceSubtle = Color(0xFFF0F2EE),
    SurfaceMuted = Color(0xFFE6EAE5),
    Border = Color(0xFFE2E7E3),
    BorderStrong = Color(0xFFC9D1CB),
    ForestGreen = Color(0xFF123D32),
    Primary = Color(0xFF247A5A),
    PrimaryDark = Color(0xFF123D32),
    PrimaryContainer = Color(0xFFE6F2ED),
    PrimaryBorder = Color(0xFFBBD7CB),
    OnPrimary = Color(0xFFFFFFFF),
    TextPrimary = Color(0xFF17231E),
    TextSecondary = Color(0xFF47574F),
    TextTertiary = Color(0xFF6B7B73),
    Urgent = Color(0xFFB32D25),
    UrgentContainer = Color(0xFFFCECEA),
    UrgentBorder = Color(0xFFE8BEBA),
    Warning = Color(0xFF8C5314),
    WarningContainer = Color(0xFFFBF3E6),
    WarningBorder = Color(0xFFE4CFAF),
    Success = Color(0xFF247A5A),
    SuccessContainer = Color(0xFFE6F2ED),
    OfflinePillBg = Color(0xFFEEF1EC),
    OfflinePillText = Color(0xFF25352E)
)

val DarkHcPalette = HcColorPalette(
    isDark = true,
    Background = Color(0xFF0F1512),
    Surface = Color(0xFF161E1A),
    SurfaceSubtle = Color(0xFF1D2621),
    SurfaceMuted = Color(0xFF25302A),
    Border = Color(0xFF28342E),
    BorderStrong = Color(0xFF394840),
    ForestGreen = Color(0xFF1E5747),
    Primary = Color(0xFF48A882),
    PrimaryDark = Color(0xFFC6E8D9),
    PrimaryContainer = Color(0xFF163227),
    PrimaryBorder = Color(0xFF295846),
    OnPrimary = Color(0xFF081A13),
    TextPrimary = Color(0xFFECF1ED),
    TextSecondary = Color(0xFFB1C0B8),
    TextTertiary = Color(0xFF82928A),
    Urgent = Color(0xFFE4675E),
    UrgentContainer = Color(0xFF321715),
    UrgentBorder = Color(0xFF5D2824),
    Warning = Color(0xFFE0A458),
    WarningContainer = Color(0xFF2C2111),
    WarningBorder = Color(0xFF533D1F),
    Success = Color(0xFF48A882),
    SuccessContainer = Color(0xFF163227),
    OfflinePillBg = Color(0xFF1D2621),
    OfflinePillText = Color(0xFFD0DBD5)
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
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp,
        color = p.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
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
        fontSize = 12.sp,
        lineHeight = 16.sp,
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
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.25.sp,
        color = p.TextTertiary
    )
)

val HcShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp)
)

@Composable
fun HcTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkHcPalette else LightHcPalette
    val colorScheme = if (darkTheme) hcMaterialDarkScheme(palette) else hcMaterialLightScheme(palette)

    CompositionLocalProvider(LocalHcColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = hcTypography(palette),
            shapes = HcShapes,
            content = content
        )
    }
}
