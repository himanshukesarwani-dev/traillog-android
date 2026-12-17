package com.traillog.steps.ui.theme

import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class TrailColors(
    val isDark: Boolean,
    val puttyGround: Color,
    val stoneSurface: Color,
    val stoneElevated: Color,
    val dayMapCanvas: Color,
    val ruleLine: Color,
    val ruleStrong: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkDisabled: Color,
    val vermilion: Color,
    val onVermilion: Color,
    val vermilionRoute: Color,
    val vermilionTint: Color,
    val forestGreen: Color,
    val forestGreenTint: Color,
    val crimsonError: Color
)

private val DarkTrailColors = TrailColors(
    isDark = true,
    puttyGround = Color(0xFF161513),
    stoneSurface = Color(0xFF23211E),
    stoneElevated = Color(0xFF2D2A26),
    dayMapCanvas = Color(0xFF1B1A17),
    ruleLine = Color(0xFF34312C),
    ruleStrong = Color(0xFF4D4840),
    inkPrimary = Color(0xFFEDEAE2),
    inkSecondary = Color(0xFFB5AFA3),
    inkDisabled = Color(0xFF6E695E),
    vermilion = Color(0xFFE8643D),
    onVermilion = Color(0xFF161513),
    vermilionRoute = Color(0xFFE8643D),
    vermilionTint = Color(0xFF3B2017),
    forestGreen = Color(0xFFE8643D),
    forestGreenTint = Color(0xFF3B2017),
    crimsonError = Color(0xFFFF7272)
)

private val LightTrailColors = TrailColors(
    isDark = false,
    puttyGround = Color(0xFFEDEAE2),
    stoneSurface = Color(0xFFE2DDD3),
    stoneElevated = Color(0xFFF6F4EE),
    dayMapCanvas = Color(0xFFDCE3D6),
    ruleLine = Color(0xFFD1CBC0),
    ruleStrong = Color(0xFFB3ACA0),
    inkPrimary = Color(0xFF141412),
    inkSecondary = Color(0xFF4F4C45),
    inkDisabled = Color(0xFF8F8A7F),
    vermilion = Color(0xFFB32F0C),
    onVermilion = Color(0xFFF6F4EE),
    vermilionRoute = Color(0xFFD9441A),
    vermilionTint = Color(0xFFF5DDD4),
    forestGreen = Color(0xFFB32F0C),
    forestGreenTint = Color(0xFFF5DDD4),
    crimsonError = Color(0xFFB82424)
)

private val LocalTrailColors = staticCompositionLocalOf { DarkTrailColors }

object TrailPalette {
    val isDark: Boolean
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.isDark
    val PuttyGround: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.puttyGround
    val StoneSurface: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.stoneSurface
    val StoneElevated: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.stoneElevated
    val DayMapCanvas: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.dayMapCanvas
    val RuleLine: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.ruleLine
    val RuleStrong: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.ruleStrong
    val InkPrimary: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.inkPrimary
    val InkSecondary: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.inkSecondary
    val InkDisabled: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.inkDisabled
    val Vermilion: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.vermilion
    val OnVermilion: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.onVermilion
    val VermilionRoute: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.vermilionRoute
    val VermilionTint: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.vermilionTint
    val ForestGreen: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.forestGreen
    val ForestGreenTint: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.forestGreenTint
    val CrimsonError: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.crimsonError
}

private val DarkCounterColorScheme = darkColorScheme(
    primary = DarkTrailColors.inkPrimary,
    onPrimary = DarkTrailColors.puttyGround,
    primaryContainer = DarkTrailColors.stoneSurface,
    onPrimaryContainer = DarkTrailColors.inkPrimary,
    secondary = DarkTrailColors.vermilion,
    onSecondary = DarkTrailColors.onVermilion,
    secondaryContainer = DarkTrailColors.vermilionTint,
    onSecondaryContainer = DarkTrailColors.inkPrimary,
    tertiary = DarkTrailColors.forestGreen,
    onTertiary = DarkTrailColors.puttyGround,
    background = DarkTrailColors.puttyGround,
    onBackground = DarkTrailColors.inkPrimary,
    surface = DarkTrailColors.stoneElevated,
    onSurface = DarkTrailColors.inkPrimary,
    surfaceVariant = DarkTrailColors.stoneSurface,
    onSurfaceVariant = DarkTrailColors.inkSecondary,
    outline = DarkTrailColors.ruleStrong,
    outlineVariant = DarkTrailColors.ruleLine,
    error = DarkTrailColors.crimsonError,
    onError = DarkTrailColors.puttyGround,
    errorContainer = Color(0xFF3E1818),
    onErrorContainer = Color(0xFFFFB4B4)
)

private val DaylightCounterColorScheme = lightColorScheme(
    primary = LightTrailColors.inkPrimary,
    onPrimary = LightTrailColors.puttyGround,
    primaryContainer = LightTrailColors.stoneSurface,
    onPrimaryContainer = LightTrailColors.inkPrimary,
    secondary = LightTrailColors.vermilion,
    onSecondary = LightTrailColors.onVermilion,
    secondaryContainer = LightTrailColors.vermilionTint,
    onSecondaryContainer = LightTrailColors.vermilion,
    tertiary = LightTrailColors.forestGreen,
    onTertiary = LightTrailColors.stoneElevated,
    background = LightTrailColors.puttyGround,
    onBackground = LightTrailColors.inkPrimary,
    surface = LightTrailColors.stoneElevated,
    onSurface = LightTrailColors.inkPrimary,
    surfaceVariant = LightTrailColors.stoneSurface,
    onSurfaceVariant = LightTrailColors.inkSecondary,
    outline = LightTrailColors.ruleStrong,
    outlineVariant = LightTrailColors.ruleLine,
    error = LightTrailColors.crimsonError,
    onError = LightTrailColors.stoneElevated,
    errorContainer = Color(0xFFFCE2E2),
    onErrorContainer = LightTrailColors.crimsonError
)

private val CounterTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 68.sp,
        lineHeight = 68.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-2.4).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontSize = 42.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun TrailLogTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkTrailColors else LightTrailColors
    val colorScheme = if (darkTheme) DarkCounterColorScheme else DaylightCounterColorScheme
    CompositionLocalProvider(LocalTrailColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CounterTypography,
            content = content
        )
    }
}
