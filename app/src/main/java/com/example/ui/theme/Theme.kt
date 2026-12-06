package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.AppThemeMode

@Immutable
data class LudoExtendedColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundMiddle: Color,
    val backgroundBottom: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val accentBorder: Color,
    val accentMutedBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val heroScrimBottom: Color,
    val boardRimShadow: Color,
    val inactiveBaseFill: Color,
    val inactiveBaseInner: Color,
    val resumeCardBg: Color,
    val resumeCardBorder: Color,
    val disabledBg: Color,
    val disabledText: Color
)

private val DarkExtendedColors = LudoExtendedColors(
    isDark = true,
    backgroundTop = TabletopMidnight,
    backgroundMiddle = TabletopSurface,
    backgroundBottom = TabletopMidnight,
    cardSurface = TabletopSurface,
    cardElevated = TabletopSurfaceElevated,
    cardBorder = TabletopCardBorder,
    accent = GoldAccent,
    onAccent = TabletopMidnight,
    accentText = GoldAccent,
    accentBorder = GoldAccent,
    accentMutedBg = GoldAccent.copy(alpha = 0.18f),
    textPrimary = IvoryText,
    textSecondary = MutedSlateText,
    heroScrimBottom = TabletopMidnight.copy(alpha = 0.90f),
    boardRimShadow = Color.Black.copy(alpha = 0.52f),
    inactiveBaseFill = InactiveBaseFillDark,
    inactiveBaseInner = InactiveBaseInnerDark,
    resumeCardBg = DarkResumeCardBg,
    resumeCardBorder = LudoGreenLight.copy(alpha = 0.72f),
    disabledBg = DarkDisabledSurface,
    disabledText = DarkDisabledText
)

private val LightExtendedColors = LudoExtendedColors(
    isDark = false,
    backgroundTop = LightTabletopBase,
    backgroundMiddle = LightTabletopMid,
    backgroundBottom = LightTabletopBase,
    cardSurface = LightSurface,
    cardElevated = LightSurfaceElevated,
    cardBorder = LightCardBorder,
    accent = LightPrimaryGold,
    onAccent = LightInkPrimary,
    accentText = LightAccentText,
    accentBorder = LightPrimaryGoldBorder,
    accentMutedBg = LightGoldContainer,
    textPrimary = LightInkPrimary,
    textSecondary = LightInkSecondary,
    heroScrimBottom = Color(0xFF172033).copy(alpha = 0.80f),
    boardRimShadow = Color(0xFF3D2A19).copy(alpha = 0.30f),
    inactiveBaseFill = InactiveBaseFill,
    inactiveBaseInner = InactiveBaseInner,
    resumeCardBg = LightResumeCardBg,
    resumeCardBorder = LightResumeCardBorder,
    disabledBg = LightDisabledSurface,
    disabledText = LightDisabledText
)

private val LocalLudoColors = staticCompositionLocalOf { LightExtendedColors }

object LudoTheme {
    val colors: LudoExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLudoColors.current
}

private val LudoDarkColorScheme = darkColorScheme(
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

private val LudoLightColorScheme = lightColorScheme(
    primary = LightPrimaryGold,
    onPrimary = LightInkPrimary,
    primaryContainer = LightGoldContainer,
    onPrimaryContainer = LightInkPrimary,
    secondary = LudoBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EEFF),
    onSecondaryContainer = LightInkPrimary,
    tertiary = LudoGreen,
    onTertiary = Color.White,
    background = LightTabletopBase,
    onBackground = LightInkPrimary,
    surface = LightSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightInkSecondary,
    outline = LightCardBorder,
    error = LudoRed,
    onError = Color.White
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoMaster3DTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM_DEFAULT -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) LudoDarkColorScheme else LudoLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalLudoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LudoTypography,
            shapes = LudoShapes,
            content = content
        )
    }
}
