package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PlayXoDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = PulseCoral,
    onSecondary = TextPrimary,
    secondaryContainer = PulseCoralContainer,
    onSecondaryContainer = PulseCoral,
    tertiary = LuminousMint,
    onTertiary = ObsidianBg,
    tertiaryContainer = LuminousMintContainer,
    onTertiaryContainer = LuminousMint,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHighlight,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = PulseCoral,
    onError = TextPrimary
)

val PlayXoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PlayXoTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PlayXoDarkColorScheme,
        typography = PlayXoTypography,
        shapes = PlayXoShapes,
        content = content
    )
}
