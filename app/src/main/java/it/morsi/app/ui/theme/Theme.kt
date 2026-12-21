package it.morsi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color
import it.morsi.app.domain.model.AccentPalette
import it.morsi.app.domain.model.ThemeMode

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

private val MorsiLightColorScheme = lightColorScheme(
    primary = Color(0xFF287B50),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F1E1),
    onPrimaryContainer = Color(0xFF123B27),
    secondary = Color(0xFF47745B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1EEE5),
    onSecondaryContainer = Color(0xFF1C3828),
    tertiary = Color(0xFF9A690F),
    onTertiary = Color.White,
    background = Color(0xFFF5F7F4),
    onBackground = Color(0xFF202720),
    surface = Color.White,
    onSurface = Color(0xFF202720),
    surfaceVariant = Color(0xFFE9EEE9),
    onSurfaceVariant = Color(0xFF566259),
    outline = Color(0xFFCBD5CC),
    outlineVariant = Color(0xFFE0E7E1)
)

private data class AccentColors(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
    val secondary: Color
)

private fun accentColors(palette: AccentPalette): AccentColors = when (palette) {
    AccentPalette.SAGE -> AccentColors(Color(0xFF49B879), Color(0xFF1B3427), Color(0xFFAEEBC7), Color(0xFF2C8F5A))
    AccentPalette.OCEAN -> AccentColors(Color(0xFF31A9E0), Color(0xFF172D3A), Color(0xFFB8E8FF), Color(0xFF237BAA))
    AccentPalette.AMBER -> AccentColors(Color(0xFFF0AE32), Color(0xFF3B2C16), Color(0xFFFFE1A8), Color(0xFFB77A1D))
    AccentPalette.ROSE -> AccentColors(Color(0xFFED668B), Color(0xFF3A202A), Color(0xFFFFC1D2), Color(0xFFB74769))
    AccentPalette.VIOLET -> AccentColors(Color(0xFF9B7CF2), Color(0xFF2B2240), Color(0xFFD7C8FF), Color(0xFF7553C4))
}

@Composable
fun MorsiTheme(
    accentPalette: AccentPalette = AccentPalette.SAGE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val accent = accentColors(accentPalette)
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val scheme = if (dark) {
        MorsiDarkColorScheme.copy(
            primary = accent.primary,
            onPrimary = Color(0xFF101714),
            primaryContainer = accent.container,
            onPrimaryContainer = accent.onContainer,
            secondary = accent.secondary,
            onSecondary = Color(0xFF101714)
        )
    } else {
        MorsiLightColorScheme.copy(
            primary = accent.secondary,
            primaryContainer = accent.primary.copy(alpha = 0.14f),
            onPrimaryContainer = accent.secondary
        )
    }
    MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
}
