package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LudoColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = TabletopMidnight,
    primaryContainer = GoldAccentDark,
    onPrimaryContainer = IvoryText,
    secondary = LudoBlueLight,
    onSecondary = TabletopMidnight,
    secondaryContainer = TabletopSurfaceElevated,
    onSecondaryContainer = IvoryText,
    tertiary = LudoGreenLight,
    onTertiary = TabletopMidnight,
    background = TabletopMidnight,
    onBackground = IvoryText,
    surface = TabletopSurface,
    onSurface = IvoryText,
    surfaceVariant = TabletopSurfaceElevated,
    onSurfaceVariant = MutedSlateText,
    outline = TabletopCardBorder,
    error = LudoRedLight,
    onError = TabletopMidnight
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoMaster3DTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LudoColorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}
