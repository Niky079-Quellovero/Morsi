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
        Color(0xFF6FB08B), Color(0xFF1C2C23), Color(0xFFA7D4BA), Color(0xFF56906F)
    )
    AccentPalette.OCEAN -> AccentColors(
        Color(0xFF72B8D8), Color(0xFF192B36), Color(0xFFB4E2F5), Color(0xFF4C91B5)
    )
    AccentPalette.AMBER -> AccentColors(
        Color(0xFFE0B66C), Color(0xFF342A1B), Color(0xFFF3D7A5), Color(0xFFB68A42)
    )
    AccentPalette.ROSE -> AccentColors(
        Color(0xFFE49AAE), Color(0xFF35212A), Color(0xFFF4C2D0), Color(0xFFB96F86)
    )
    AccentPalette.VIOLET -> AccentColors(
        Color(0xFFB3A0E8), Color(0xFF2A233A), Color(0xFFD8CCFA), Color(0xFF8A78BE)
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
