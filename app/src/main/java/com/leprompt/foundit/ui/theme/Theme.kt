package com.leprompt.foundit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECE6),
    onPrimaryContainer = Color(0xFF063D34),
    secondary = InkSecondary,
    onSecondary = Color.White,
    secondaryContainer = Fill,
    onSecondaryContainer = Ink,
    tertiary = Warning,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Fill,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Card,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Card,
    surfaceContainerHighest = Fill,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    outline = Color(0xFFC9C4BA),
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF00201A),
    primaryContainer = Color(0xFF123D35),
    onPrimaryContainer = Color(0xFFBFEDE1),
    secondary = InkSecondaryDark,
    onSecondary = Color.Black,
    secondaryContainer = FillDark,
    onSecondaryContainer = InkDark,
    tertiary = WarningDark,
    background = PaperDark,
    onBackground = InkDark,
    surface = CardDark,
    onSurface = InkDark,
    surfaceVariant = FillDark,
    onSurfaceVariant = InkSecondaryDark,
    surfaceContainerLowest = PaperDark,
    surfaceContainerLow = PaperDark,
    surfaceContainer = PaperDark,
    surfaceContainerHigh = CardDark,
    surfaceContainerHighest = FillDark,
    inverseSurface = InkDark,
    inverseOnSurface = PaperDark,
    outline = Color(0xFF5A564F),
    outlineVariant = LineDark,
    error = DangerDark,
    onError = Color.Black,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Tema foundIt. Dynamic color sengaja dimatikan agar identitas visual konsisten. */
@Composable
fun FoundItTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalFoundItColors provides if (darkTheme) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/** Akses singkat: `FoundIt.colors.danger`. */
object FoundIt {
    val colors: FoundItColors
        @Composable @ReadOnlyComposable get() = LocalFoundItColors.current
}
