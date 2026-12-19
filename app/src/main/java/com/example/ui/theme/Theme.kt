package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PixelLabDarkColorScheme = darkColorScheme(
    primary = PixelBlue,
    onPrimary = StudioVoid,
    primaryContainer = PixelBlueContainer,
    onPrimaryContainer = PixelBlueOnContainer,
    secondary = PixelAmber,
    onSecondary = StudioVoid,
    secondaryContainer = PixelAmberContainer,
    onSecondaryContainer = PixelAmberOnContainer,
    tertiary = PixelCyan,
    onTertiary = StudioVoid,
    background = StudioVoid,
    onBackground = StudioOnSurface,
    surface = StudioSurface,
    onSurface = StudioOnSurface,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioOnSurfaceVariant,
    surfaceContainerLowest = StudioVoid,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioBorder,
    outline = StudioOutline,
    outlineVariant = StudioBorder,
    error = PixelRed,
    onError = StudioVoid
)

private val PixelLabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PixelLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelLabDarkColorScheme,
        typography = PixelLabTypography,
        shapes = PixelLabShapes,
        content = content
    )
}
