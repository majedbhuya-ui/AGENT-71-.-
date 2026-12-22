package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Agent71ColorScheme = darkColorScheme(
    primary = TacticalOrange,
    onPrimary = TacticalBgDeep,
    primaryContainer = TacticalOrangeContainer,
    onPrimaryContainer = TacticalOrangeBright,
    secondary = DeltaEmerald,
    onSecondary = TacticalBgDeep,
    secondaryContainer = DeltaEmeraldContainer,
    onSecondaryContainer = DeltaEmeraldBright,
    tertiary = RewardGold,
    onTertiary = TacticalBgDeep,
    tertiaryContainer = RewardGoldContainer,
    onTertiaryContainer = RewardGold,
    background = TacticalBg,
    onBackground = TextPrimary,
    surface = TacticalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = TacticalBgDeep,
    surfaceContainerLow = TacticalBg,
    surfaceContainer = TacticalSurface,
    surfaceContainerHigh = TacticalSurfaceElevated,
    surfaceContainerHighest = TacticalSurfaceHigh,
    outline = TacticalBorder,
    outlineVariant = TacticalBorderSubtle,
    error = DangerCrimson,
    onError = TextPrimary,
    errorContainer = DangerCrimsonContainer,
    onErrorContainer = DangerCrimson
)

val Agent71Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun Agent71Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Agent71ColorScheme,
        typography = Agent71Typography,
        shapes = Agent71Shapes,
        content = content
    )
}
