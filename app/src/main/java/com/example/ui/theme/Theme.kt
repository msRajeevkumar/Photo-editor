package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ChitraDarkColorScheme = darkColorScheme(
    primary = CoralAccent,
    onPrimary = Color(0xFF140806),
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralGlow,
    secondary = VioletAccent,
    onSecondary = Color(0xFF120B24),
    secondaryContainer = VioletContainer,
    onSecondaryContainer = VioletGlow,
    tertiary = CyanAccent,
    onTertiary = Color(0xFF041A20),
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CyanAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = Color(0xFF313142),
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = ErrorRed,
    onError = Color(0xFF28050B),
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed,
)

private val ChitraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ChitraStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ChitraDarkColorScheme,
        typography = ChitraTypography,
        shapes = ChitraShapes,
        content = content,
    )
}
