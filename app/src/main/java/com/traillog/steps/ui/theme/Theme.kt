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
    val amberAccent: Color,
    val crimsonError: Color
)

private val DarkTrailColors = TrailColors(
    isDark = true,
    puttyGround = Color(0xFF121316),
    stoneSurface = Color(0xFF1E2025),
    stoneElevated = Color(0xFF282B31),
    dayMapCanvas = Color(0xFF171A1F),
    ruleLine = Color(0xFF2E3138),
    ruleStrong = Color(0xFF444851),
    inkPrimary = Color(0xFFF1F3F4),
    inkSecondary = Color(0xFF9AA0A6),
    inkDisabled = Color(0xFF5F6368),
    vermilion = Color(0xFF8AB4F8),
    onVermilion = Color(0xFF0A192F),
    vermilionRoute = Color(0xFF669DF6),
    vermilionTint = Color(0xFF1F2F46),
    forestGreen = Color(0xFF34A853),
    forestGreenTint = Color(0xFF193222),
    amberAccent = Color(0xFFF2994A),
    crimsonError = Color(0xFFF28B82)
)

private val LightTrailColors = TrailColors(
    isDark = false,
    puttyGround = Color(0xFFF8F9FA),
    stoneSurface = Color(0xFFFFFFFF),
    stoneElevated = Color(0xFFF1F3F4),
    dayMapCanvas = Color(0xFFE8EEF5),
    ruleLine = Color(0xFFE0E3E7),
    ruleStrong = Color(0xFFBDC1C6),
    inkPrimary = Color(0xFF202124),
    inkSecondary = Color(0xFF5F6368),
    inkDisabled = Color(0xFF9AA0A6),
    vermilion = Color(0xFF1A73E8),
    onVermilion = Color(0xFFFFFFFF),
    vermilionRoute = Color(0xFF1A73E8),
    vermilionTint = Color(0xFFE8F0FE),
    forestGreen = Color(0xFF1E8E3E),
    forestGreenTint = Color(0xFFE6F4EA),
    amberAccent = Color(0xFFE37400),
    crimsonError = Color(0xFFD93025)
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
    val FitBlue: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.vermilion
    val FitEmerald: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.forestGreen
    val FitAmber: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.amberAccent
    val CrimsonError: Color
        @Composable @ReadOnlyComposable get() = LocalTrailColors.current.crimsonError
}

private val DarkCounterColorScheme = darkColorScheme(
    primary = DarkTrailColors.vermilion,
    onPrimary = DarkTrailColors.onVermilion,
    primaryContainer = DarkTrailColors.vermilionTint,
    onPrimaryContainer = DarkTrailColors.inkPrimary,
    secondary = DarkTrailColors.forestGreen,
    onSecondary = DarkTrailColors.puttyGround,
    secondaryContainer = DarkTrailColors.forestGreenTint,
    onSecondaryContainer = DarkTrailColors.inkPrimary,
    tertiary = DarkTrailColors.amberAccent,
    onTertiary = DarkTrailColors.puttyGround,
    background = DarkTrailColors.puttyGround,
    onBackground = DarkTrailColors.inkPrimary,
    surface = DarkTrailColors.stoneSurface,
    onSurface = DarkTrailColors.inkPrimary,
    surfaceVariant = DarkTrailColors.stoneElevated,
    onSurfaceVariant = DarkTrailColors.inkSecondary,
    outline = DarkTrailColors.ruleStrong,
    outlineVariant = DarkTrailColors.ruleLine,
    error = DarkTrailColors.crimsonError,
    onError = DarkTrailColors.puttyGround,
    errorContainer = Color(0xFF411E1D),
    onErrorContainer = Color(0xFFFAD2CF)
)

private val DaylightCounterColorScheme = lightColorScheme(
    primary = LightTrailColors.vermilion,
    onPrimary = LightTrailColors.onVermilion,
    primaryContainer = LightTrailColors.vermilionTint,
    onPrimaryContainer = LightTrailColors.vermilion,
    secondary = LightTrailColors.forestGreen,
    onSecondary = Color.White,
    secondaryContainer = LightTrailColors.forestGreenTint,
    onSecondaryContainer = LightTrailColors.forestGreen,
    tertiary = LightTrailColors.amberAccent,
    onTertiary = Color.White,
    background = LightTrailColors.puttyGround,
    onBackground = LightTrailColors.inkPrimary,
    surface = LightTrailColors.stoneSurface,
    onSurface = LightTrailColors.inkPrimary,
    surfaceVariant = LightTrailColors.stoneElevated,
    onSurfaceVariant = LightTrailColors.inkSecondary,
    outline = LightTrailColors.ruleStrong,
    outlineVariant = LightTrailColors.ruleLine,
    error = LightTrailColors.crimsonError,
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = LightTrailColors.crimsonError
)

private val CounterTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 56.sp,
        lineHeight = 60.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontSize = 40.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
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
