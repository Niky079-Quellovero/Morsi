package it.morsi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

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

/**
 * Morsi is designed exclusively for dark mode.
 * Dynamic colors and light schemes are intentionally disabled to keep the
 * charcoal and sage palette consistent across every device and OS setting.
 */
@Composable
fun MorsiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MorsiDarkColorScheme,
        typography = Typography,
        content = content
    )
}
