package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RoozanehLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = IndigoTertiary,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = OnIndigoContainer,
    background = LinenBackground,
    onBackground = InkOnLight,
    surface = WarmSurface,
    onSurface = InkOnLight,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedInkOnLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2EB),
    surfaceContainer = Color(0xFFF1ECE3),
    surfaceContainerHigh = Color(0xFFEBE5DA),
    surfaceContainerHighest = Color(0xFFE5DED1),
    outline = SandOutline,
    outlineVariant = SandOutlineVariant,
    error = ExpenseCoral,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = Color(0xFF5D131D),
)

private val RoozanehDarkColors = darkColorScheme(
    primary = LuminousTeal,
    onPrimary = OnLuminousTeal,
    primaryContainer = NightTealContainer,
    onPrimaryContainer = Color(0xFFC2F5EB),
    secondary = NightAmber,
    onSecondary = Color(0xFF421F04),
    secondaryContainer = NightAmberContainer,
    onSecondaryContainer = Color(0xFFFFDFC2),
    tertiary = NightIndigo,
    onTertiary = Color(0xFF10194A),
    tertiaryContainer = NightIndigoContainer,
    onTertiaryContainer = Color(0xFFDDE3FF),
    background = NightBackground,
    onBackground = MistOnDark,
    surface = NightSurface,
    onSurface = MistOnDark,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = MutedMistOnDark,
    surfaceContainerLowest = Color(0xFF0A1110),
    surfaceContainerLow = Color(0xFF141E1C),
    surfaceContainer = Color(0xFF1A2624),
    surfaceContainerHigh = Color(0xFF21302D),
    surfaceContainerHighest = Color(0xFF283A36),
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = Color(0xFFFF8A95),
    onError = Color(0xFF4E0A14),
    errorContainer = ExpenseContainerDark,
    onErrorContainer = Color(0xFFFFD8DC),
)

val RoozanehShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RoozanehTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) RoozanehDarkColors else RoozanehLightColors
    // Always render in RTL for natural Persian reading flow regardless of system locale
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = RoozanehShapes,
            content = content,
        )
    }
}
