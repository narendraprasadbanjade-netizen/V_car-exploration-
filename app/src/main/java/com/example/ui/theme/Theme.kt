package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WildWorldDarkScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianNight,
    primaryContainer = AmberDeep,
    onPrimaryContainer = AmberSoft,
    secondary = TealHorizon,
    onSecondary = ObsidianNight,
    secondaryContainer = TealDeep,
    onSecondaryContainer = TealSoft,
    tertiary = SignalCoral,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = AbyssalSlate,
    onSurface = TextPrimary,
    surfaceVariant = SteelSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianNight,
    surfaceContainerLow = AbyssalSlate,
    surfaceContainer = SteelSurface,
    surfaceContainerHigh = SteelSurfaceHigh,
    surfaceContainerHighest = SteelBorder,
    outline = SteelBorder,
    outlineVariant = SteelSurfaceHigh,
    error = SignalCoral,
    onError = ObsidianNight
)

val WildWorldShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WildWorldTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WildWorldDarkScheme,
        typography = WildWorldTypography,
        shapes = WildWorldShapes,
        content = content
    )
}
