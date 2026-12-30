package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight

data class PlayerPalette(
    val base: Color,
    val light: Color,
    val dark: Color,
    val onBase: Color,
    val uiTextLight: Color,
    val uiTintLight: Color,
    val uiTintDark: Color
) {
    fun uiAccent(isDark: Boolean): Color = if (isDark) light else uiTextLight
    fun selectedTint(isDark: Boolean): Color = if (isDark) uiTintDark else uiTintLight
}

fun PlayerColor.palette(): PlayerPalette = when (this) {
    PlayerColor.RED -> PlayerPalette(
        base = LudoRed,
        light = LudoRedLight,
        dark = LudoRedDark,
        onBase = Color.White,
        uiTextLight = Color(0xFFB71C1C),
        uiTintLight = Color(0xFFFFEBEE),
        uiTintDark = Color(0xFF3A1C24)
    )
    PlayerColor.GREEN -> PlayerPalette(
        base = LudoGreen,
        light = LudoGreenLight,
        dark = LudoGreenDark,
        onBase = Color.White,
        uiTextLight = Color(0xFF13682B),
        uiTintLight = Color(0xFFE7F6EC),
        uiTintDark = Color(0xFF163326)
    )
    PlayerColor.YELLOW -> PlayerPalette(
        base = LudoYellow,
        light = LudoYellowLight,
        dark = LudoYellowDark,
        onBase = LightInkPrimary,
        uiTextLight = Color(0xFF855200),
        uiTintLight = Color(0xFFFFF4D1),
        uiTintDark = Color(0xFF382D16)
    )
    PlayerColor.BLUE -> PlayerPalette(
        base = LudoBlue,
        light = LudoBlueLight,
        dark = LudoBlueDark,
        onBase = Color.White,
        uiTextLight = Color(0xFF1252B0),
        uiTintLight = Color(0xFFE7F0FF),
        uiTintDark = Color(0xFF172C4C)
    )
}

@Composable
fun LudoGameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = LudoTheme.colors.accent,
    contentColor: Color = LudoTheme.colors.onAccent,
    borderColor: Color? = null,
    minHeight: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable () -> Unit
) {
    val themeColors = LudoTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "button_press_scale"
    )

    val effectiveBorderColor = when {
        !enabled -> themeColors.cardBorder.copy(alpha = 0.55f)
        isFocused -> themeColors.textPrimary
        borderColor != null -> borderColor
        containerColor == themeColors.accent -> themeColors.accentBorder
        else -> themeColors.cardBorder
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isFocused) 2.dp else 1.2.dp, effectiveBorderColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = themeColors.disabledBg,
            disabledContentColor = themeColors.disabledText
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 5.dp,
            pressedElevation = 1.dp,
            focusedElevation = 7.dp,
            hoveredElevation = 7.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(minHeight = minHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        content()
    }
}

@Composable
fun MiniBoardPreview(
    playerCount: Int,
    humanColor: PlayerColor,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val activeColors = remember(playerCount, humanColor) {
        LudoBoardGeometry.buildActiveColors(playerCount, humanColor).toSet()
    }

    Canvas(modifier = modifier) {
        val boardSize = size.minDimension
        val left = (size.width - boardSize) / 2f
        val top = (size.height - boardSize) / 2f

        drawRoundRect(
            color = themeColors.boardRimShadow,
            topLeft = Offset(left + boardSize * 0.02f, top + boardSize * 0.04f),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.09f)
        )

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(themeColors.boardFrameLight, themeColors.boardFrameMid, themeColors.boardFrameDark),
                start = Offset(left, top),
                end = Offset(left + boardSize, top + boardSize)
            ),
            topLeft = Offset(left, top),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.09f)
        )

        val pad = boardSize * 0.055f
        val inner = boardSize - pad * 2f
        val iCell = inner / 15f
        val iLeft = left + pad
        val iTop = top + pad

        drawRoundRect(
            color = themeColors.boardSurface,
            topLeft = Offset(iLeft, iTop),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(inner * 0.05f)
        )

        val orientation = com.example.game.BoardOrientation.forBottomLeftColor(humanColor)
        val corners = listOf(
            orientation.topLeft to Offset(iLeft, iTop),
            orientation.topRight to Offset(iLeft + 9f * iCell, iTop),
            orientation.bottomRight to Offset(iLeft + 9f * iCell, iTop + 9f * iCell),
            orientation.bottomLeft to Offset(iLeft, iTop + 9f * iCell)
        )

        corners.forEach { (color, pos) ->
            val isActive = color in activeColors
            val palette = color.palette()
            val fillColor = if (isActive) palette.base else themeColors.inactiveBaseFill
            drawRoundRect(
                color = fillColor,
                topLeft = pos,
                size = Size(6f * iCell, 6f * iCell),
                cornerRadius = CornerRadius(iCell * 0.65f)
            )
            if (isActive && color == humanColor) {
                drawRoundRect(
                    color = GoldAccent,
                    topLeft = pos,
                    size = Size(6f * iCell, 6f * iCell),
                    cornerRadius = CornerRadius(iCell * 0.65f),
                    style = Stroke(width = iCell * 0.42f)
                )
            }
            if (isActive) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = iCell * 1.45f,
                    center = Offset(pos.x + 3f * iCell, pos.y + 3f * iCell)
                )
                drawCircle(
                    color = palette.light,
                    radius = iCell * 0.65f,
                    center = Offset(pos.x + 3f * iCell, pos.y + 3f * iCell)
                )
            }
        }

        val cLeft = iLeft + 6f * iCell
        val cTop = iTop + 6f * iCell
        val cRight = iLeft + 9f * iCell
        val cBottom = iTop + 9f * iCell
        val cx = iLeft + 7.5f * iCell
        val cy = iTop + 7.5f * iCell

        fun triColor(color: PlayerColor): Color =
            if (color in activeColors) color.palette().base else themeColors.inactiveBaseFill

        drawPath(Path().apply { moveTo(cLeft, cTop); lineTo(cx, cy); lineTo(cLeft, cBottom); close() }, triColor(orientation.topLeft))
        drawPath(Path().apply { moveTo(cLeft, cTop); lineTo(cRight, cTop); lineTo(cx, cy); close() }, triColor(orientation.topRight))
        drawPath(Path().apply { moveTo(cRight, cTop); lineTo(cRight, cBottom); lineTo(cx, cy); close() }, triColor(orientation.bottomRight))
        drawPath(Path().apply { moveTo(cLeft, cBottom); lineTo(cx, cy); lineTo(cRight, cBottom); close() }, triColor(orientation.bottomLeft))

        drawCircle(
            color = GoldAccent,
            radius = iCell * 0.6f,
            center = Offset(cx, cy)
        )
    }
}
