package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WindahDarkColorScheme = darkColorScheme(
    primary = AccentCoral,
    onPrimary = TextPrimary,
    primaryContainer = AccentCoralDark,
    onPrimaryContainer = AccentCoral,
    secondary = AccentCyan,
    onSecondary = BgObsidian,
    secondaryContainer = AccentCyanDark,
    onSecondaryContainer = AccentCyan,
    tertiary = ViralGold,
    onTertiary = BgObsidian,
    tertiaryContainer = ViralGoldDark,
    onTertiaryContainer = ViralGold,
    background = BgObsidian,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceInput,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = BgObsidian,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceModal,
    surfaceContainerHigh = SurfaceInput,
    surfaceContainerHighest = SurfaceChip,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
    error = ErrorRed,
    onError = BgObsidian,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WindahClipTrackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WindahDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
