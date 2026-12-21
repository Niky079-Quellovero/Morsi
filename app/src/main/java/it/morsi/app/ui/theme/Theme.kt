package it.morsi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import it.morsi.app.domain.model.AccentPalette

private val MorsiDarkColorScheme = darkColorScheme(
    primary = MorsiSage,
    onPrimary = MorsiOnSage,
    primaryContainer = MorsiSageContainer,
    onPrimaryContainer = MorsiOnSageContainer,
    secondary = MorsiSageDim,
    onSecondary = MorsiOnSage,
    secondaryContainer = MorsiSurfaceElevated,
    onSecondaryContainer = MorsiTextPrimary,
    tertiary = MacroCarbsColor,
    onTertiary = MorsiOnSage,
    background = MorsiBackground,
    onBackground = MorsiTextPrimary,
    surface = MorsiSurface,
    onSurface = MorsiTextPrimary,
    surfaceVariant = MorsiSurfaceElevated,
    onSurfaceVariant = MorsiTextSecondary,
    surfaceContainerLowest = MorsiBackground,
    surfaceContainerLow = MorsiSurface,
    surfaceContainer = MorsiSurface,
    surfaceContainerHigh = MorsiSurfaceElevated,
    surfaceContainerHighest = MorsiSurfaceElevated,
    outline = MorsiOutline,
    outlineVariant = MorsiOutlineSubtle
)

private data class AccentColors(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
    val secondary: Color
)

private fun accentColors(palette: AccentPalette): AccentColors = when (palette) {
    AccentPalette.SAGE -> AccentColors(
        Color(0xFF49B879), Color(0xFF1B3427), Color(0xFFAEEBC7), Color(0xFF2C8F5A)
    )
    AccentPalette.OCEAN -> AccentColors(
        Color(0xFF31A9E0), Color(0xFF172D3A), Color(0xFFB8E8FF), Color(0xFF237BAA)
    )
    AccentPalette.AMBER -> AccentColors(
        Color(0xFFF0AE32), Color(0xFF3B2C16), Color(0xFFFFE1A8), Color(0xFFB77A1D)
    )
    AccentPalette.ROSE -> AccentColors(
        Color(0xFFED668B), Color(0xFF3A202A), Color(0xFFFFC1D2), Color(0xFFB74769)
    )
    AccentPalette.VIOLET -> AccentColors(
        Color(0xFF9B7CF2), Color(0xFF2B2240), Color(0xFFD7C8FF), Color(0xFF7553C4)
    )
}

/** Dark Morsi theme with a user-selectable accent palette. */
@Composable
fun MorsiTheme(
    accentPalette: AccentPalette = AccentPalette.SAGE,
    content: @Composable () -> Unit
) {
    val accent = accentColors(accentPalette)
    MaterialTheme(
        colorScheme = MorsiDarkColorScheme.copy(
            primary = accent.primary,
            onPrimary = Color(0xFF101714),
            primaryContainer = accent.container,
            onPrimaryContainer = accent.onContainer,
            secondary = accent.secondary,
            onSecondary = Color(0xFF101714)
        ),
        typography = Typography,
        content = content
    )
}
