package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Forest900,
    onPrimary = Color.White,
    primaryContainer = Sage100,
    onPrimaryContainer = Forest950,
    secondary = Forest700,
    onSecondary = Color.White,
    secondaryContainer = Sage50,
    onSecondaryContainer = Forest900,
    tertiary = AmberBar,
    onTertiary = Forest950,
    tertiaryContainer = Cream100,
    onTertiaryContainer = TextPrimary,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Sage50,
    onSurfaceVariant = TextSecondary,
    outline = BorderMist,
    outlineVariant = BorderCheck,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = DangerRed
)

private val DarkColors = darkColorScheme(
    primary = Sage200,
    onPrimary = Forest950,
    primaryContainer = Forest800,
    onPrimaryContainer = Sage100,
    secondary = Sage300,
    onSecondary = Forest950,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = AmberBar,
    onTertiary = Forest950,
    tertiaryContainer = DarkCreamCard,
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFECACA)
)

@Immutable
data class TrackerExtendedColors(
    val goalsCardBg: Color,
    val goalsCardHeaderBg: Color,
    val goalsCardBorder: Color,
    val goalCheckBorder: Color,
    val tabStripBg: Color,
    val amberAccent: Color,
    val amberSoft: Color,
    val mutedText: Color,
    val checkActiveBg: Color,
    val checkActiveContent: Color,
    val checkBorder: Color,
    val dangerSoft: Color,
    val dangerBorder: Color,
    val dangerText: Color,
    val stickyBg: Color,
)

private val LightExtendedColors = TrackerExtendedColors(
    goalsCardBg = Cream50,
    goalsCardHeaderBg = Cream100,
    goalsCardBorder = Cream200,
    goalCheckBorder = CreamBorder,
    tabStripBg = TabStripBg,
    amberAccent = AmberBar,
    amberSoft = AmberLight,
    mutedText = TextMuted,
    checkActiveBg = Forest900,
    checkActiveContent = Color.White,
    checkBorder = BorderCheck,
    dangerSoft = DangerSoft,
    dangerBorder = DangerBorder,
    dangerText = DangerRed,
    stickyBg = CardWhite,
)

private val DarkExtendedColors = TrackerExtendedColors(
    goalsCardBg = DarkCreamCard,
    goalsCardHeaderBg = Color(0xFF2B271B),
    goalsCardBorder = DarkCreamBorder,
    goalCheckBorder = Color(0xFF7D7458),
    tabStripBg = Color(0xFF0A1210),
    amberAccent = AmberBar,
    amberSoft = Color(0xFF3A2918),
    mutedText = DarkTextSecondary,
    checkActiveBg = Sage200,
    checkActiveContent = Forest950,
    checkBorder = Color(0xFF3E5952),
    dangerSoft = Color(0xFF351414),
    dangerBorder = Color(0xFF7F1D1D),
    dangerText = Color(0xFFFCA5A5),
    stickyBg = DarkSurface,
)

val LocalTrackerColors = staticCompositionLocalOf { LightExtendedColors }

private val TrackerShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun HabitTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTrackerColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = TrackerShapes,
            content = content
        )
    }
}
