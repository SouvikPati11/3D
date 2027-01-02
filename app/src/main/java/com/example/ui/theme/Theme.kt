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
    val boardThemeId: String,
    val boardThemeTitle: String,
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
    val boardFrameLight: Color,
    val boardFrameMid: Color,
    val boardFrameDark: Color,
    val boardInlayAccent: Color,
    val boardInlayAccentDark: Color,
    val boardSurface: Color,
    val boardSurfaceHighlight: Color,
    val boardTileAlt: Color,
    val boardTileBorder: Color,
    val boardStarTint: Color,
    val boardStarIcon: Color,
    val inactiveBaseFill: Color,
    val inactiveBaseInner: Color,
    val resumeCardBg: Color,
    val resumeCardBorder: Color,
    val disabledBg: Color,
    val disabledText: Color
)

private val DarkExtendedColors = LudoExtendedColors(
    isDark = true,
    boardThemeId = "classic_wood",
    boardThemeTitle = "Classic Oak",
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
    heroScrimBottom = TabletopMidnight.copy(alpha = 0.72f),
    boardRimShadow = TabletopMidnight.copy(alpha = 0.34f),
    boardFrameLight = BoardWoodLight,
    boardFrameMid = BoardWoodMid,
    boardFrameDark = BoardWoodDark,
    boardInlayAccent = GoldAccent,
    boardInlayAccentDark = GoldAccentDark,
    boardSurface = BoardCream,
    boardSurfaceHighlight = BoardCreamHighlight,
    boardTileAlt = BoardTileAlt,
    boardTileBorder = BoardTileBorder,
    boardStarTint = BoardStarTint,
    boardStarIcon = BoardStarIcon,
    inactiveBaseFill = InactiveBaseFillDark,
    inactiveBaseInner = InactiveBaseInnerDark,
    resumeCardBg = DarkResumeCardBg,
    resumeCardBorder = LudoGreenLight.copy(alpha = 0.72f),
    disabledBg = DarkDisabledSurface,
    disabledText = DarkDisabledText
)

private val LightExtendedColors = LudoExtendedColors(
    isDark = false,
    boardThemeId = "classic_wood",
    boardThemeTitle = "Classic Oak",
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
    heroScrimBottom = BoardWoodMid.copy(alpha = 0.44f),
    boardRimShadow = BoardWoodMid.copy(alpha = 0.22f),
    boardFrameLight = BoardWoodLight,
    boardFrameMid = BoardWoodMid,
    boardFrameDark = BoardWoodDark,
    boardInlayAccent = GoldAccent,
    boardInlayAccentDark = GoldAccentDark,
    boardSurface = BoardCream,
    boardSurfaceHighlight = BoardCreamHighlight,
    boardTileAlt = BoardTileAlt,
    boardTileBorder = BoardTileBorder,
    boardStarTint = BoardStarTint,
    boardStarIcon = BoardStarIcon,
    inactiveBaseFill = InactiveBaseFill,
    inactiveBaseInner = InactiveBaseInner,
    resumeCardBg = LightResumeCardBg,
    resumeCardBorder = LightResumeCardBorder,
    disabledBg = LightDisabledSurface,
    disabledText = LightDisabledText
)

private fun applyBoardThemeToExtendedColors(
    base: LudoExtendedColors,
    boardThemeId: String
): LudoExtendedColors {
    val isDark = base.isDark
    return when (boardThemeId) {
        "royal_emerald" -> if (isDark) {
            base.copy(
                boardThemeId = "royal_emerald",
                boardThemeTitle = "Royal Emerald",
                backgroundTop = Color(0xFF214A36),
                backgroundMiddle = Color(0xFF2C5F46),
                backgroundBottom = Color(0xFF214A36),
                cardSurface = Color(0xFF285840),
                cardElevated = Color(0xFF336C50),
                cardBorder = Color(0xFF538E6F),
                accent = Color(0xFF5BE493),
                onAccent = Color(0xFF1F4E34),
                accentText = Color(0xFF7BF2AC),
                accentBorder = Color(0xFF5BE493),
                accentMutedBg = Color(0xFF5BE493).copy(alpha = 0.20f),
                boardFrameLight = Color(0xFF428B62),
                boardFrameMid = Color(0xFF2F6E4A),
                boardFrameDark = Color(0xFF245439),
                boardInlayAccent = Color(0xFF9DF5BD),
                boardInlayAccentDark = Color(0xFF2F9D5A),
                boardSurface = Color(0xFFF1FAF4),
                boardSurfaceHighlight = Color(0xFFFAFFFB),
                boardTileAlt = Color(0xFFE1F2E7),
                boardTileBorder = Color(0xFF9FC8AE),
                boardStarTint = Color(0xFFD9F0E1),
                boardStarIcon = Color(0xFF2A7F4C)
            )
        } else {
            base.copy(
                boardThemeId = "royal_emerald",
                boardThemeTitle = "Royal Emerald",
                backgroundTop = Color(0xFFEAF6EE),
                backgroundMiddle = Color(0xFFD6ECDD),
                backgroundBottom = Color(0xFFEAF6EE),
                cardSurface = Color(0xFFFFFFFF),
                cardElevated = Color(0xFFF6FCF8),
                cardBorder = Color(0xFFAAD2B7),
                accent = Color(0xFF228E4B),
                onAccent = Color.White,
                accentText = Color(0xFF1F6F3D),
                accentBorder = Color(0xFF1E7540),
                accentMutedBg = Color(0xFFD9F3E2),
                boardFrameLight = Color(0xFF428B62),
                boardFrameMid = Color(0xFF2D6B48),
                boardFrameDark = Color(0xFF245439),
                boardInlayAccent = Color(0xFF8BE8AE),
                boardInlayAccentDark = Color(0xFF248E4D),
                boardSurface = Color(0xFFF2FAF5),
                boardSurfaceHighlight = Color(0xFFFAFFFB),
                boardTileAlt = Color(0xFFE2F2E7),
                boardTileBorder = Color(0xFFA0CBB0),
                boardStarTint = Color(0xFFD9F0E1),
                boardStarIcon = Color(0xFF247A46)
            )
        }

        "celestial_navy" -> if (isDark) {
            base.copy(
                boardThemeId = "celestial_navy",
                boardThemeTitle = "Celestial Navy",
                backgroundTop = Color(0xFF263B6B),
                backgroundMiddle = Color(0xFF314A82),
                backgroundBottom = Color(0xFF263B6B),
                cardSurface = Color(0xFF2E457A),
                cardElevated = Color(0xFF3B5694),
                cardBorder = Color(0xFF5D7BB8),
                accent = Color(0xFF7CBDFC),
                onAccent = Color(0xFF1F3561),
                accentText = Color(0xFF9CD0FF),
                accentBorder = Color(0xFF7CBDFC),
                accentMutedBg = Color(0xFF7CBDFC).copy(alpha = 0.22f),
                boardFrameLight = Color(0xFF4F6EB5),
                boardFrameMid = Color(0xFF375392),
                boardFrameDark = Color(0xFF294074),
                boardInlayAccent = Color(0xFF9ACBFF),
                boardInlayAccentDark = Color(0xFF4B80CF),
                boardSurface = Color(0xFFF2F6FF),
                boardSurfaceHighlight = Color(0xFFFAFCFF),
                boardTileAlt = Color(0xFFE3EBFB),
                boardTileBorder = Color(0xFFA7BAE0),
                boardStarTint = Color(0xFFDDE7FA),
                boardStarIcon = Color(0xFF345CA8)
            )
        } else {
            base.copy(
                boardThemeId = "celestial_navy",
                boardThemeTitle = "Celestial Navy",
                backgroundTop = Color(0xFFEBF1FD),
                backgroundMiddle = Color(0xFFD8E3FA),
                backgroundBottom = Color(0xFFEBF1FD),
                cardSurface = Color(0xFFFFFFFF),
                cardElevated = Color(0xFFF6F9FF),
                cardBorder = Color(0xFFA9BBE3),
                accent = Color(0xFF2B62DE),
                onAccent = Color.White,
                accentText = Color(0xFF254CB3),
                accentBorder = Color(0xFF254FB5),
                accentMutedBg = Color(0xFFDDE7FE),
                boardFrameLight = Color(0xFF4F6EB5),
                boardFrameMid = Color(0xFF36518E),
                boardFrameDark = Color(0xFF2A4175),
                boardInlayAccent = Color(0xFF9CCBFF),
                boardInlayAccentDark = Color(0xFF4277CA),
                boardSurface = Color(0xFFF2F6FF),
                boardSurfaceHighlight = Color(0xFFFAFCFF),
                boardTileAlt = Color(0xFFE3EBFB),
                boardTileBorder = Color(0xFFA7BAE0),
                boardStarTint = Color(0xFFDDE7FA),
                boardStarIcon = Color(0xFF345CA8)
            )
        }

        "golden_crown" -> if (isDark) {
            base.copy(
                boardThemeId = "golden_crown",
                boardThemeTitle = "Golden Crown",
                backgroundTop = Color(0xFF4A3718),
                backgroundMiddle = Color(0xFF5D4620),
                backgroundBottom = Color(0xFF4A3718),
                cardSurface = Color(0xFF56401C),
                cardElevated = Color(0xFF684F25),
                cardBorder = Color(0xFF987539),
                accent = Color(0xFFFFD45E),
                onAccent = Color(0xFF4B340F),
                accentText = Color(0xFFFFE184),
                accentBorder = Color(0xFFFFD45E),
                accentMutedBg = Color(0xFFFFD45E).copy(alpha = 0.24f),
                boardFrameLight = Color(0xFFBD8A2A),
                boardFrameMid = Color(0xFF8C6218),
                boardFrameDark = Color(0xFF634412),
                boardInlayAccent = Color(0xFFFFECA6),
                boardInlayAccentDark = Color(0xFFD49A1F),
                boardSurface = Color(0xFFFFFBF0),
                boardSurfaceHighlight = Color(0xFFFFFEFA),
                boardTileAlt = Color(0xFFF9EED0),
                boardTileBorder = Color(0xFFD8BE86),
                boardStarTint = Color(0xFFF9E8BC),
                boardStarIcon = Color(0xFFA86F05)
            )
        } else {
            base.copy(
                boardThemeId = "golden_crown",
                boardThemeTitle = "Golden Crown",
                backgroundTop = Color(0xFFFCF3DB),
                backgroundMiddle = Color(0xFFF3E2B8),
                backgroundBottom = Color(0xFFFCF3DB),
                cardSurface = Color(0xFFFFFFFF),
                cardElevated = Color(0xFFFFFBF2),
                cardBorder = Color(0xFFDCBD7A),
                accent = Color(0xFFE5A412),
                onAccent = Color(0xFF54380A),
                accentText = Color(0xFF945E00),
                accentBorder = Color(0xFFB37800),
                accentMutedBg = Color(0xFFFFEEBD),
                boardFrameLight = Color(0xFFBD8A2A),
                boardFrameMid = Color(0xFF8B6116),
                boardFrameDark = Color(0xFF634412),
                boardInlayAccent = Color(0xFFFFECA6),
                boardInlayAccentDark = Color(0xFFD49A1F),
                boardSurface = Color(0xFFFFFBF0),
                boardSurfaceHighlight = Color(0xFFFFFEFA),
                boardTileAlt = Color(0xFFF9EED0),
                boardTileBorder = Color(0xFFD8BE86),
                boardStarTint = Color(0xFFF9E8BC),
                boardStarIcon = Color(0xFFA86F05)
            )
        }

        else -> base
    }
}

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
    boardThemeId: String = "classic_wood",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM_DEFAULT -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val baseExtended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val extendedColors = applyBoardThemeToExtendedColors(baseExtended, boardThemeId)
    val baseScheme = if (darkTheme) LudoDarkColorScheme else LudoLightColorScheme
    val colorScheme = baseScheme.copy(
        primary = extendedColors.accent,
        onPrimary = extendedColors.onAccent,
        primaryContainer = extendedColors.accentMutedBg,
        onPrimaryContainer = extendedColors.textPrimary,
        background = extendedColors.backgroundTop,
        onBackground = extendedColors.textPrimary,
        surface = extendedColors.cardSurface,
        onSurface = extendedColors.textPrimary,
        surfaceVariant = extendedColors.cardElevated,
        onSurfaceVariant = extendedColors.textSecondary,
        outline = extendedColors.cardBorder
    )

    CompositionLocalProvider(LocalLudoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LudoTypography,
            shapes = LudoShapes,
            content = content
        )
    }
}
