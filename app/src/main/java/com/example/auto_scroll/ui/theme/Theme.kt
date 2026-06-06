package com.example.auto_scroll.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/**
 * AirScroll uses one rich, dark Material 3 scheme with a violet primary, cyan secondary and
 * amber tertiary, plus a wider accent palette ([Color.kt]) used for solid colour tiles.
 * Dynamic colour is intentionally off so the design is consistent across devices.
 */
private val AirScrollColorScheme = darkColorScheme(
    primary = AirViolet,
    onPrimary = AirOnAccent,
    primaryContainer = AirVioletC,
    onPrimaryContainer = AirOnSurface,

    secondary = AirCyan,
    onSecondary = AirOnAccent,
    secondaryContainer = AirCyanC,
    onSecondaryContainer = AirOnSurface,

    tertiary = AirAmber,
    onTertiary = AirOnAccent,
    tertiaryContainer = AirAmberC,
    onTertiaryContainer = AirOnSurface,

    background = AirBg,
    onBackground = AirOnSurface,
    surface = AirSurface,
    onSurface = AirOnSurface,
    surfaceVariant = AirSurfaceHi,
    onSurfaceVariant = AirOnSurfaceVariant,
    surfaceContainer = AirSurfaceHi,
    surfaceContainerHigh = AirSurfaceHi,

    error = AirError,
    onError = AirOnAccent,
    outline = AirOutline,
    outlineVariant = AirOutline,
)

@Composable
fun AirScrollTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AirScrollColorScheme,
        typography = Typography,
        content = content,
    )
}
