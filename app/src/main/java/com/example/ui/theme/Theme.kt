package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CosmicArcadeColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidNavy,
    primaryContainer = MidnightSlate,
    onPrimaryContainer = TextPrimary,
    secondary = ElectricGold,
    onSecondary = VoidNavy,
    secondaryContainer = DeepIndigo,
    onSecondaryContainer = ElectricGold,
    tertiary = CandyMagenta,
    onTertiary = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = DeepIndigo,
    onSurface = TextPrimary,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = TextSecondary,
    outline = GlassStroke,
    error = DangerCrimson,
    onError = TextPrimary
)

private val BubblePopShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BubblePopTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicArcadeColorScheme,
        typography = BubblePopTypography,
        shapes = BubblePopShapes,
        content = content
    )
}
