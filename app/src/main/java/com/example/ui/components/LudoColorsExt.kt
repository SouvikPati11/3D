package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InactiveBaseFill
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.TabletopMidnight

data class PlayerPalette(
    val base: Color,
    val light: Color,
    val dark: Color
)

fun PlayerColor.palette(): PlayerPalette = when (this) {
    PlayerColor.RED -> PlayerPalette(LudoRed, LudoRedLight, LudoRedDark)
    PlayerColor.GREEN -> PlayerPalette(LudoGreen, LudoGreenLight, LudoGreenDark)
    PlayerColor.YELLOW -> PlayerPalette(LudoYellow, LudoYellowLight, LudoYellowDark)
    PlayerColor.BLUE -> PlayerPalette(LudoBlue, LudoBlueLight, LudoBlueDark)
}

@Composable
fun LudoGameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = GoldAccent,
    contentColor: Color = TabletopMidnight,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "button_press_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.35f),
            disabledContentColor = contentColor.copy(alpha = 0.55f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 6.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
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
    val activeColors = remember(playerCount, humanColor) {
        LudoBoardGeometry.buildActiveColors(playerCount, humanColor).toSet()
    }

    Canvas(modifier = modifier) {
        val boardSize = size.minDimension
        val left = (size.width - boardSize) / 2f
        val top = (size.height - boardSize) / 2f
        val cell = boardSize / 15f

        drawRoundRect(
            color = BoardWoodDark,
            topLeft = Offset(left, top),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.08f)
        )
        val pad = boardSize * 0.04f
        val inner = boardSize - pad * 2f
        val iCell = inner / 15f
        val iLeft = left + pad
        val iTop = top + pad

        drawRoundRect(
            color = BoardCream,
            topLeft = Offset(iLeft, iTop),
            size = Size(inner, inner),
            cornerRadius = CornerRadius(inner * 0.05f)
        )

        val corners = listOf(
            PlayerColor.RED to Offset(iLeft, iTop),
            PlayerColor.GREEN to Offset(iLeft + 9f * iCell, iTop),
            PlayerColor.YELLOW to Offset(iLeft + 9f * iCell, iTop + 9f * iCell),
            PlayerColor.BLUE to Offset(iLeft, iTop + 9f * iCell)
        )

        corners.forEach { (color, pos) ->
            val isActive = color in activeColors
            val fillColor = if (isActive) color.palette().base else InactiveBaseFill
            drawRoundRect(
                color = fillColor,
                topLeft = pos,
                size = Size(6f * iCell, 6f * iCell),
                cornerRadius = CornerRadius(iCell * 0.6f)
            )
            if (isActive && color == humanColor) {
                drawRoundRect(
                    color = GoldAccent,
                    topLeft = pos,
                    size = Size(6f * iCell, 6f * iCell),
                    cornerRadius = CornerRadius(iCell * 0.6f),
                    style = Stroke(width = iCell * 0.35f)
                )
            }
            if (isActive) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = iCell * 1.4f,
                    center = Offset(pos.x + 3f * iCell, pos.y + 3f * iCell)
                )
            }
        }

        // Center emblem
        drawRoundRect(
            color = GoldAccent,
            topLeft = Offset(iLeft + 6f * iCell, iTop + 6f * iCell),
            size = Size(3f * iCell, 3f * iCell),
            cornerRadius = CornerRadius(iCell * 0.3f)
        )
    }
}
