package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorExtHigh = androidx.compose.ui.graphics.Color(0xFF1D3A64)

private val ElminmanDarkColorScheme = darkColorScheme(
    primary = ElminmanBluePrimary,
    onPrimary = ElminmanTextPrimary,
    primaryContainer = ElminmanBlueContainer,
    onPrimaryContainer = ElminmanTextPrimary,
    secondary = ElminmanCyanAccent,
    onSecondary = ElminmanNavyVoid,
    secondaryContainer = ElminmanCyanMuted,
    onSecondaryContainer = ElminmanTextPrimary,
    tertiary = StatusVerified,
    onTertiary = ElminmanNavyVoid,
    tertiaryContainer = StatusVerifiedBg,
    onTertiaryContainer = StatusVerified,
    background = ElminmanNavyVoid,
    onBackground = ElminmanTextPrimary,
    surface = ElminmanNavyDeep,
    onSurface = ElminmanTextPrimary,
    surfaceVariant = ElminmanNavySurface,
    onSurfaceVariant = ElminmanTextSecondary,
    surfaceContainerLowest = ElminmanNavyVoid,
    surfaceContainerLow = ElminmanNavyDeep,
    surfaceContainer = ElminmanNavySurface,
    surfaceContainerHigh = ElminmanNavyHigh,
    surfaceContainerHighest = ColorExtHigh,
    outline = ElminmanNavyOutline,
    outlineVariant = ElminmanNavyHigh,
    error = StatusError,
    onError = ElminmanTextPrimary,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError,
)

val ElminmanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ElminmanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ElminmanDarkColorScheme,
        typography = ElminmanTypography,
        shapes = ElminmanShapes,
        content = content
    )
}
