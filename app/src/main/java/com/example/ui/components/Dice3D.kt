package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.GoldAccent

@Composable
fun Dice3DView(
    faceValue: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    activeColor: PlayerColor,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp
) {
    val palette = activeColor.palette()
    val infiniteTransition = rememberInfiniteTransition(label = "dice_idle_or_roll")

    val rollSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dice_roll_spin"
    )

    val readyPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_ready_pulse"
    )

    val scale by animateFloatAsState(
        targetValue = when {
            isRolling -> 1.15f
            canRoll -> readyPulse
            else -> 0.94f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "dice_scale"
    )

    val rotZ = if (isRolling) rollSpin else 0f
    val rotX = if (isRolling) (rollSpin * 0.7f) else 0f

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .testTag("dice_button")
            .semantics {
                contentDescription = if (canRoll) {
                    "Roll dice for ${activeColor.displayName}, current face $faceValue"
                } else {
                    "Dice showing $faceValue"
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotZ
                rotationX = rotX
                cameraDistance = 12f * density
            }
            .clickable(
                enabled = canRoll && !isRolling,
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = size / 1.5f),
                role = Role.Button,
                onClick = onRollClick
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val corner = w * 0.24f

            // Glow halo when it's human player's turn to roll
            if (canRoll && !isRolling) {
                drawRoundRect(
                    color = palette.light.copy(alpha = 0.35f),
                    topLeft = Offset(-w * 0.08f, -h * 0.08f),
                    size = Size(w * 1.16f, h * 1.16f),
                    cornerRadius = CornerRadius(corner * 1.2f)
                )
            }

            // 3D bottom extrusion shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.04f, h * 0.10f),
                size = Size(w * 0.94f, h * 0.92f),
                cornerRadius = CornerRadius(corner)
            )

            // 3D beveled side rim
            drawRoundRect(
                color = Color(0xFFCBBFA8),
                topLeft = Offset(0f, h * 0.06f),
                size = Size(w, h * 0.94f),
                cornerRadius = CornerRadius(corner)
            )

            // Ivory top face with subtle 3D studio gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFEFA), Color(0xFFF3EBDC), Color(0xFFE5DAC4)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 0.93f),
                cornerRadius = CornerRadius(corner)
            )

            // Subtle inner highlight border
            drawRoundRect(
                color = if (canRoll) GoldAccent else Color.White.copy(alpha = 0.75f),
                topLeft = Offset(w * 0.03f, h * 0.03f),
                size = Size(w * 0.94f, h * 0.87f),
                cornerRadius = CornerRadius(corner * 0.88f),
                style = Stroke(width = if (canRoll) w * 0.045f else w * 0.025f)
            )

            // Pips (1..6)
            val pipColor = if (faceValue == 6) palette.dark else Color(0xFF1F2433)
            val pipRadius = w * 0.088f
            val leftX = w * 0.27f
            val midX = w * 0.50f
            val rightX = w * 0.73f
            val topY = h * 0.25f
            val midY = h * 0.465f
            val botY = h * 0.68f

            val pipCoords = when (faceValue.coerceIn(1, 6)) {
                1 -> listOf(Offset(midX, midY))
                2 -> listOf(Offset(leftX, topY), Offset(rightX, botY))
                3 -> listOf(Offset(leftX, topY), Offset(midX, midY), Offset(rightX, botY))
                4 -> listOf(
                    Offset(leftX, topY), Offset(rightX, topY),
                    Offset(leftX, botY), Offset(rightX, botY)
                )
                5 -> listOf(
                    Offset(leftX, topY), Offset(rightX, topY),
                    Offset(midX, midY),
                    Offset(leftX, botY), Offset(rightX, botY)
                )
                else -> listOf(
                    Offset(leftX, topY), Offset(rightX, topY),
                    Offset(leftX, midY), Offset(rightX, midY),
                    Offset(leftX, botY), Offset(rightX, botY)
                )
            }

            pipCoords.forEach { center ->
                // Pip recess highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = pipRadius,
                    center = Offset(center.x, center.y + pipRadius * 0.16f)
                )
                // Main pip
                drawCircle(
                    color = pipColor,
                    radius = pipRadius,
                    center = center
                )
            }
        }
    }
}
