package com.game.launcher.playdock.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MotionNinjaDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = NeonVoid,
    primaryContainer = NeonSurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = NeonSurface,
    onSecondaryContainer = NeonMagenta,
    tertiary = NeonGold,
    onTertiary = NeonVoid,
    background = NeonVoid,
    onBackground = TextPrimary,
    surface = NeonSurface,
    onSurface = TextPrimary,
    surfaceVariant = NeonSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = NeonOutline,
    error = NeonDanger,
    onError = TextPrimary
)

private val MotionNinjaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MotionNinjaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MotionNinjaDarkColorScheme,
        typography = MotionNinjaTypography,
        shapes = MotionNinjaShapes,
        content = content
    )
}
