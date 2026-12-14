package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Dice3DView(
    faceValue: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    activeColor: PlayerColor,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    tag: String? = "dice_button"
) {
    val palette = activeColor.palette()
    val themeColors = LudoTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "dice_idle_or_roll")

    val readyWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 660, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dice_ready_wave"
    )

    val showReadyAttention = canRoll && !isRolling

    val settleBounce = remember { Animatable(1f) }
    val landFlash = remember { Animatable(0f) }
    var wasRolling by remember { mutableStateOf(false) }

    LaunchedEffect(isRolling) {
        if (isRolling) {
            wasRolling = true
            landFlash.snapTo(0f)
            settleBounce.snapTo(1f)
        } else {
            val hadRolled = wasRolling
            wasRolling = false
            val startBounce = if (hadRolled) 1.22f else 1.08f
            settleBounce.snapTo(startBounce)
            settleBounce.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.44f, stiffness = 440f)
            )
            if (hadRolled) {
                landFlash.snapTo(1f)
                landFlash.animateTo(0f, tween(durationMillis = 340, easing = FastOutSlowInEasing))
            }
        }
    }

    // Scoped InfiniteTransition starts cleanly from 0° each roll and integrates with Compose InfiniteAnimationPolicy
    val rollAngleDeg = if (isRolling) {
        val rollTransition = rememberInfiniteTransition(label = "dice_active_roll")
        val angle by rollTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dice_roll_angle"
        )
        angle
    } else {
        0f
    }

    val rollRad = (rollAngleDeg * PI / 180.0).toFloat()
    val rollBob = kotlin.math.abs(sin(rollRad))
    val readyScale = 1.0f + 0.08f * readyWave
    val targetScale = when {
        isRolling -> 1.15f + 0.07f * rollBob
        showReadyAttention -> readyScale
        else -> 0.96f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 440f),
        label = "dice_scale"
    )

    val finalScale = when {
        isRolling -> animatedScale
        showReadyAttention -> readyScale
        else -> animatedScale * settleBounce.value
    }
    val rotZ = if (isRolling) rollAngleDeg + sin(rollRad) * 14f else 0f
    val rotX = if (isRolling) sin(rollRad * 1.5f) * 28f else 0f
    val rotY = if (isRolling) cos(rollRad) * 24f else 0f
    val liftHeightPx = when {
        isRolling -> rollBob * 10f
        showReadyAttention -> readyWave * 3.8f
        else -> 0f
    }

    val interactionSource = remember { MutableInteractionSource() }
    val taggedModifier = if (tag != null) modifier.testTag(tag) else modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = taggedModifier
            .size(size)
            .semantics {
                contentDescription = if (canRoll) {
                    "Roll dice for ${activeColor.displayName}, current face $faceValue"
                } else {
                    "Dice showing $faceValue"
                }
                if (!showReadyAttention) {
                    disabled()
                }
            }
            .graphicsLayer {
                scaleX = finalScale
                scaleY = finalScale
                translationY = -liftHeightPx * density
                rotationZ = rotZ
                rotationX = rotX
                rotationY = rotY
                cameraDistance = 14f * density
            }
            .then(
                if (showReadyAttention) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = false, radius = size / 1.5f),
                        role = Role.Button,
                        onClick = onRollClick
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val corner = w * 0.25f

            // Ready glow prompt or rolling / landing flash halo
            val auraAlpha = when {
                isRolling -> 0.26f
                landFlash.value > 0.02f -> landFlash.value * 0.55f
                showReadyAttention -> 0.24f + 0.44f * readyWave
                else -> 0f
            }
            if (auraAlpha > 0f) {
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldAccent.copy(alpha = auraAlpha),
                            palette.light.copy(alpha = auraAlpha * 0.78f),
                            Color.Transparent
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * (if (showReadyAttention) 0.82f + 0.08f * readyWave else 0.76f)
                    ),
                    topLeft = Offset(-w * 0.16f, -h * 0.16f),
                    size = Size(w * 1.32f, h * 1.32f),
                    cornerRadius = CornerRadius(corner * 1.4f)
                )
            }

            if (showReadyAttention) {
                val ringExpand = w * (0.04f + 0.05f * readyWave)
                drawRoundRect(
                    color = GoldAccent.copy(alpha = 0.45f + 0.45f * readyWave),
                    topLeft = Offset(-ringExpand, -ringExpand),
                    size = Size(w + ringExpand * 2f, h * 0.92f + ringExpand * 2f),
                    cornerRadius = CornerRadius(corner * 1.25f),
                    style = Stroke(width = w * 0.045f)
                )
            }

            // Grounded 3D cast shadow (shifts and softens while airborne)
            val liftNorm = (liftHeightPx / 10f).coerceIn(0f, 1f)
            val shadowDrop = h * (0.10f + liftNorm * 0.08f)
            drawRoundRect(
                color = if (themeColors.isDark) {
                    Color.Black.copy(alpha = (0.50f - liftNorm * 0.16f).coerceIn(0f, 1f))
                } else {
                    Color(0xFF2B2016).copy(alpha = (0.30f - liftNorm * 0.10f).coerceIn(0f, 1f))
                },
                topLeft = Offset(w * 0.04f, shadowDrop),
                size = Size(w * 0.94f, h * 0.90f),
                cornerRadius = CornerRadius(corner)
            )

            // 3D extruded lower block depth
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFD5C7AD), Color(0xFFAA9A7C))
                ),
                topLeft = Offset(0f, h * 0.06f),
                size = Size(w, h * 0.94f),
                cornerRadius = CornerRadius(corner)
            )

            // Top ivory die face with warm 3D gradient
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF8F1E3),
                        Color(0xFFE7DAC2)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 0.90f),
                cornerRadius = CornerRadius(corner)
            )

            // Glossy top-left sheen highlight
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.88f),
                        Color.Transparent
                    ),
                    start = Offset(w * 0.05f, h * 0.04f),
                    end = Offset(w * 0.65f, h * 0.48f)
                ),
                topLeft = Offset(w * 0.04f, h * 0.04f),
                size = Size(w * 0.92f, h * 0.82f),
                cornerRadius = CornerRadius(corner * 0.85f)
            )

            // Active border / chamfer edge
            val borderColor = when {
                canRoll -> themeColors.accentBorder
                faceValue == 6 && !isRolling -> GoldAccent
                else -> Color(0xFFB5A280)
            }
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(w * 0.025f, h * 0.025f),
                size = Size(w * 0.95f, h * 0.85f),
                cornerRadius = CornerRadius(corner * 0.90f),
                style = Stroke(width = if (canRoll) w * 0.048f else w * 0.026f)
            )

            // Crisp Carved Pips (1..6)
            val pipColor = when (faceValue.coerceIn(1, 6)) {
                6 -> palette.dark
                1 -> palette.base
                else -> Color(0xFF1A2233)
            }
            val pipRadius = if (faceValue == 1) w * 0.12f else w * 0.090f
            val leftX = w * 0.27f
            val midX = w * 0.50f
            val rightX = w * 0.73f
            val topY = h * 0.235f
            val midY = h * 0.45f
            val botY = h * 0.665f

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
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = pipRadius * 1.06f,
                    center = Offset(center.x + pipRadius * 0.08f, center.y + pipRadius * 0.18f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pipColor.copy(alpha = 0.88f),
                            pipColor,
                            Color.Black.copy(alpha = 0.85f)
                        ),
                        center = Offset(center.x + pipRadius * 0.20f, center.y + pipRadius * 0.20f),
                        radius = pipRadius * 1.3f
                    ),
                    radius = pipRadius,
                    center = center
                )
            }
        }
    }
}
