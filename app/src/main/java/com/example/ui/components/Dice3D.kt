package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.LudoTheme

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
    val themeColors = LudoTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "dice_idle_or_roll")

    val rollSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dice_roll_spin"
    )

    val readyPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_ready_pulse"
    )

    // Subtle landing bounce whenever a dice roll settles on a face
    val settleBounce = remember { Animatable(1f) }
    LaunchedEffect(isRolling, faceValue) {
        if (!isRolling) {
            settleBounce.snapTo(1.16f)
            settleBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = 420f)
            )
        }
    }

    val targetScale = when {
        isRolling -> 1.14f
        canRoll -> readyPulse
        else -> 0.96f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "dice_scale"
    )

    val finalScale = if (isRolling) animatedScale else animatedScale * settleBounce.value
    val rotZ = if (isRolling) rollSpin else 0f
    val rotX = if (isRolling) (rollSpin * 0.72f) else 0f
    val rotY = if (isRolling) (rollSpin * 0.35f) else 0f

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
                scaleX = finalScale
                scaleY = finalScale
                rotationZ = rotZ
                rotationX = rotX
                rotationY = rotY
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
            val corner = w * 0.25f

            // Glow aura when ready for human roll
            if (canRoll && !isRolling) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.light.copy(alpha = 0.42f),
                            GoldAccent.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.74f
                    ),
                    topLeft = Offset(-w * 0.12f, -h * 0.12f),
                    size = Size(w * 1.24f, h * 1.24f),
                    cornerRadius = CornerRadius(corner * 1.35f)
                )
            }

            // Grounded 3D drop shadow
            drawRoundRect(
                color = if (themeColors.isDark) {
                    Color.Black.copy(alpha = 0.48f)
                } else {
                    Color(0xFF2D2218).copy(alpha = 0.28f)
                },
                topLeft = Offset(w * 0.04f, h * 0.11f),
                size = Size(w * 0.94f, h * 0.91f),
                cornerRadius = CornerRadius(corner)
            )

            // 3D extruded lower/side block rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFD5C8AE), Color(0xFFAFA083))
                ),
                topLeft = Offset(0f, h * 0.06f),
                size = Size(w, h * 0.94f),
                cornerRadius = CornerRadius(corner)
            )

            // Top ivory face with multi-stop studio shading
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF7F0E2),
                        Color(0xFFE7DBC5)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 0.91f),
                cornerRadius = CornerRadius(corner)
            )

            // Glossy top-left sheen highlight
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.05f, h * 0.04f),
                    end = Offset(w * 0.65f, h * 0.50f)
                ),
                topLeft = Offset(w * 0.04f, h * 0.04f),
                size = Size(w * 0.92f, h * 0.83f),
                cornerRadius = CornerRadius(corner * 0.85f)
            )

            // Outer chamfer / active border
            drawRoundRect(
                color = if (canRoll) themeColors.accent else Color(0xFFBBA989).copy(alpha = 0.65f),
                topLeft = Offset(w * 0.025f, h * 0.025f),
                size = Size(w * 0.95f, h * 0.86f),
                cornerRadius = CornerRadius(corner * 0.90f),
                style = Stroke(width = if (canRoll) w * 0.046f else w * 0.024f)
            )

            // Carved 3D Pips (1..6)
            val pipColor = when (faceValue.coerceIn(1, 6)) {
                6 -> palette.dark
                1 -> palette.base
                else -> Color(0xFF1D2434)
            }
            val pipRadius = if (faceValue == 1) w * 0.115f else w * 0.088f
            val leftX = w * 0.27f
            val midX = w * 0.50f
            val rightX = w * 0.73f
            val topY = h * 0.24f
            val midY = h * 0.455f
            val botY = h * 0.67f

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
                // Bottom inner rim highlight (carved well illusion)
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = pipRadius * 1.05f,
                    center = Offset(center.x + pipRadius * 0.08f, center.y + pipRadius * 0.18f)
                )
                // Recessed pip body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pipColor.copy(alpha = 0.85f),
                            pipColor,
                            Color.Black.copy(alpha = 0.85f)
                        ),
                        center = Offset(center.x + pipRadius * 0.2f, center.y + pipRadius * 0.2f),
                        radius = pipRadius * 1.3f
                    ),
                    radius = pipRadius,
                    center = center
                )
            }
        }
    }
}
