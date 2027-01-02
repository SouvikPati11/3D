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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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

private class LockedFaceCache {
    var rollId: Long = 0L
    var ownerColor: PlayerColor? = null
    var lockedFace: Int? = null
}

@Composable
fun Dice3DView(
    faceValue: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    activeColor: PlayerColor,
    onRollClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    tag: String? = "dice_button",
    rollId: Long = 0L,
    isFinalFaceLocked: Boolean = false,
    lockedFinalFace: Int? = null
) {
    val palette = activeColor.palette()
    val themeColors = LudoTheme.colors
    val showReadyAttention = canRoll && !isRolling

    val lockCache = remember { LockedFaceCache() }
    val displayedFace = if (rollId > 0L && isFinalFaceLocked) {
        if (lockCache.rollId != rollId || lockCache.ownerColor != activeColor || lockCache.lockedFace == null) {
            lockCache.rollId = rollId
            lockCache.ownerColor = activeColor
            lockCache.lockedFace = (lockedFinalFace ?: faceValue).coerceIn(1, 6)
        }
        lockCache.lockedFace ?: faceValue.coerceIn(1, 6)
    } else {
        if (lockCache.rollId == rollId && (!isFinalFaceLocked || lockCache.ownerColor != activeColor)) {
            lockCache.rollId = 0L
            lockCache.ownerColor = null
            lockCache.lockedFace = null
        }
        faceValue.coerceIn(1, 6)
    }

    // Idle ready pulse runs only when waiting for human tap; read in Draw/Layer phase to avoid recomposition
    val readyWaveState = if (showReadyAttention) {
        val readyTransition = rememberInfiniteTransition(label = "dice_ready_attention")
        readyTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 660, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dice_ready_wave"
        )
    } else {
        null
    }

    val restingScaleState = animateFloatAsState(
        targetValue = if (canRoll) 1f else 0.96f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dice_resting_scale"
    )

    val rollRotation = remember { Animatable(0f) }
    val settleBounce = remember { Animatable(1f) }
    val landFlash = remember { Animatable(0f) }
    var wasRolling by remember { mutableStateOf(false) }
    var lastStartedRollId by remember { mutableStateOf(0L) }

    LaunchedEffect(isRolling, rollId) {
        if (isRolling) {
            if (rollId > 0L && lastStartedRollId == rollId) {
                return@LaunchedEffect
            }
            if (rollId > 0L) {
                lastStartedRollId = rollId
            }
            wasRolling = true
            landFlash.snapTo(0f)
            settleBounce.snapTo(1f)
            rollRotation.snapTo(0f)
            rollRotation.animateTo(
                targetValue = 720f,
                animationSpec = tween(
                    durationMillis = 680,
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            val hadRolled = wasRolling
            wasRolling = false
            if (hadRolled) {
                val currentDeg = rollRotation.value
                val remainder = currentDeg % 360f
                if (remainder > 1f && remainder < 359f) {
                    val remainingDeg = 360f - remainder
                    val finishMs = ((remainingDeg / 360f) * 160f).toInt().coerceIn(45, 160)
                    rollRotation.animateTo(
                        targetValue = currentDeg + remainingDeg,
                        animationSpec = tween(
                            durationMillis = finishMs,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                rollRotation.snapTo(0f)
                settleBounce.snapTo(1.16f)
                settleBounce.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f)
                )
                landFlash.snapTo(1f)
                landFlash.animateTo(0f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
            } else {
                rollRotation.snapTo(0f)
                settleBounce.snapTo(1f)
                landFlash.snapTo(0f)
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val taggedModifier = if (tag != null) modifier.testTag(tag) else modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = taggedModifier
            .size(size)
            .semantics {
                contentDescription = if (canRoll) {
                    "Roll dice for ${activeColor.displayName}, current face $displayedFace"
                } else {
                    "Dice showing $displayedFace"
                }
                if (!showReadyAttention) {
                    disabled()
                }
            }
            .graphicsLayer {
                val deg = rollRotation.value
                val isSpinning = isRolling || deg > 0.5f
                val p = (deg / 720f).coerceIn(0f, 1f)
                val airArc = sin(p * PI).toFloat()
                val readyWave = readyWaveState?.value ?: 0f

                // Keep the entire spinning die comfortably inside its fixed display box
                val scale = when {
                    isSpinning -> 0.80f + airArc * 0.05f
                    showReadyAttention -> 0.96f + 0.03f * readyWave
                    else -> restingScaleState.value * settleBounce.value.coerceAtMost(1.04f)
                }
                val liftHeightPx = when {
                    isSpinning -> airArc * 1.5f
                    showReadyAttention -> readyWave * 0.8f
                    else -> 0f
                }

                scaleX = scale
                scaleY = scale
                translationY = -liftHeightPx * density
                rotationZ = deg
                rotationX = if (isSpinning) airArc * 16f else 0f
                rotationY = if (isSpinning) airArc * 10f else 0f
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
            val inset = w * 0.04f
            val dieW = w - inset * 2f
            val dieH = h - inset * 2f
            val corner = dieW * 0.24f

            // Grounded 3D cast shadow strictly inside canvas bounds (no clipped black strip)
            drawRoundRect(
                color = if (themeColors.isDark) {
                    themeColors.boardRimShadow.copy(alpha = 0.34f)
                } else {
                    com.example.ui.theme.BoardWoodMid.copy(alpha = 0.18f)
                },
                topLeft = Offset(inset, inset + dieH * 0.08f),
                size = Size(dieW, dieH * 0.92f),
                cornerRadius = CornerRadius(corner)
            )

            // 3D extruded lower block depth
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFD8CCB8), Color(0xFFB5A68C))
                ),
                topLeft = Offset(inset, inset + dieH * 0.04f),
                size = Size(dieW, dieH * 0.92f),
                cornerRadius = CornerRadius(corner)
            )

            // Clean, uniform ivory die face (no diagonal white patch or blotches)
            val faceTop = inset
            val faceHeight = dieH * 0.89f
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFFAF5EA),
                        Color(0xFFF0E6D3)
                    ),
                    start = Offset(inset, faceTop),
                    end = Offset(inset + dieW, faceTop + faceHeight)
                ),
                topLeft = Offset(inset, faceTop),
                size = Size(dieW, faceHeight),
                cornerRadius = CornerRadius(corner)
            )

            // Subtle crisp border / chamfer edge (highlighted gently when ready or rolled 6)
            val borderColor = when {
                canRoll -> GoldAccent
                displayedFace == 6 && !isRolling -> GoldAccent
                else -> Color(0xFFC2B296)
            }
            val borderWidth = if (canRoll) dieW * 0.045f else dieW * 0.028f
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(inset + borderWidth * 0.5f, faceTop + borderWidth * 0.5f),
                size = Size(dieW - borderWidth, faceHeight - borderWidth),
                cornerRadius = CornerRadius(corner * 0.92f),
                style = Stroke(width = borderWidth)
            )

            // Clean, sharp pips (1..6) with zero white halo crescents or dark smudge artifacts
            val pipColor = when (displayedFace) {
                6 -> palette.dark
                1 -> palette.base
                else -> com.example.ui.theme.BoardWoodDark
            }
            val pipRadius = if (displayedFace == 1) dieW * 0.125f else dieW * 0.092f
            val leftX = inset + dieW * 0.27f
            val midX = inset + dieW * 0.50f
            val rightX = inset + dieW * 0.73f
            val topY = faceTop + faceHeight * 0.25f
            val midY = faceTop + faceHeight * 0.50f
            val botY = faceTop + faceHeight * 0.75f

            val pipCoords = when (displayedFace) {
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
                    color = pipColor,
                    radius = pipRadius,
                    center = center
                )
            }
        }
    }
}

enum class ArrowDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN
}

/**
 * Sculpted golden-yellow 3D indicator arrow pointing toward the human player's active dice.
 * Visible ONLY while the human player is awaiting a roll; uses rememberInfiniteTransition
 * read strictly in graphicsLayer phase to avoid recomposition or Robolectric AppNotIdle hangs.
 */
@Composable
fun Yellow3DTurnArrow(
    visible: Boolean,
    modifier: Modifier = Modifier,
    direction: ArrowDirection = ArrowDirection.RIGHT,
    arrowSize: Dp = 28.dp,
    tag: String = "human_turn_arrow"
) {
    if (!visible) return

    val infiniteTransition = rememberInfiniteTransition(label = "yellow_3d_arrow_bob")
    val wave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "yellow_3d_arrow_wave"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(arrowSize)
            .testTag(tag)
            .semantics { contentDescription = "Your turn to roll the dice" }
            .graphicsLayer {
                val shiftPx = (wave * 5f - 2f) * density
                when (direction) {
                    ArrowDirection.RIGHT -> translationX = shiftPx
                    ArrowDirection.LEFT -> translationX = -shiftPx
                    ArrowDirection.DOWN -> translationY = shiftPx
                    ArrowDirection.UP -> translationY = -shiftPx
                }
                val pulse = 1f + 0.08f * wave
                scaleX = pulse
                scaleY = pulse
                rotationZ = when (direction) {
                    ArrowDirection.RIGHT -> 0f
                    ArrowDirection.DOWN -> 90f
                    ArrowDirection.LEFT -> 180f
                    ArrowDirection.UP -> 270f
                }
            }
    ) {
        Canvas(modifier = Modifier.size(arrowSize)) {
            val w = this.size.width
            val h = this.size.height

            fun buildArrowPath(dx: Float = 0f, dy: Float = 0f): Path = Path().apply {
                moveTo(w * 0.08f + dx, h * 0.30f + dy)
                lineTo(w * 0.50f + dx, h * 0.30f + dy)
                lineTo(w * 0.50f + dx, h * 0.12f + dy)
                lineTo(w * 0.94f + dx, h * 0.50f + dy)
                lineTo(w * 0.50f + dx, h * 0.88f + dy)
                lineTo(w * 0.50f + dx, h * 0.70f + dy)
                lineTo(w * 0.08f + dx, h * 0.70f + dy)
                close()
            }

            // Soft drop shadow
            drawPath(
                path = buildArrowPath(dx = w * 0.03f, dy = h * 0.11f),
                color = Color(0xFF4A2B00).copy(alpha = 0.38f)
            )

            // 3D extruded amber bevel base
            drawPath(
                path = buildArrowPath(dx = 0f, dy = h * 0.06f),
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFD98A00), Color(0xFF8C4F00))
                )
            )

            // Bright sculpted yellow-gold top face
            val topPath = buildArrowPath()
            drawPath(
                path = topPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF59D),
                        Color(0xFFFFD600),
                        Color(0xFFFFAB00)
                    ),
                    start = Offset(0f, h * 0.12f),
                    end = Offset(w, h * 0.88f)
                )
            )

            // Crisp dark-amber outline
            drawPath(
                path = topPath,
                color = Color(0xFF6B3D00),
                style = Stroke(width = w * 0.055f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )

            // Glossy top-edge specular highlight
            val glossPath = Path().apply {
                moveTo(w * 0.16f, h * 0.36f)
                lineTo(w * 0.53f, h * 0.36f)
                lineTo(w * 0.53f, h * 0.24f)
                lineTo(w * 0.78f, h * 0.45f)
            }
            drawPath(
                path = glossPath,
                color = Color.White.copy(alpha = 0.72f),
                style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Smooth rotating circular 3-second countdown ring/shadow around the dice during the
 * Snakes & Ladders move decision window. Uses a finite single-shot Animatable(1f -> 0f)
 * keyed on (isActive, rollId) so it stops and hides cleanly with no infinite loops.
 */
@Composable
fun DiceCountdownRing(
    isActive: Boolean,
    rollId: Long,
    ringSize: Dp,
    modifier: Modifier = Modifier,
    totalMs: Long = 3000L,
    accentColor: Color = GoldAccent,
    tag: String = "dice_countdown_ring"
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isActive, rollId, totalMs) {
        if (isActive && totalMs > 0L) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = totalMs.toInt().coerceAtLeast(100),
                    easing = LinearEasing
                )
            )
        } else {
            progress.snapTo(0f)
        }
    }

    if (!isActive) return

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(ringSize)
            .testTag(tag)
            .semantics { contentDescription = "Move selection countdown" }
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val frac = progress.value.coerceIn(0f, 1f)
            if (frac <= 0f) return@Canvas

            val strokePx = size.minDimension * 0.078f
            val inset = strokePx * 0.9f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val sweep = 360f * frac

            // Outer soft shadow halo
            drawArc(
                color = accentColor.copy(alpha = 0.24f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.9f)
            )

            // Track ring
            drawArc(
                color = Color.White.copy(alpha = 0.32f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            // Sweeping countdown arc
            val ringColor = if (frac < 0.34f) Color(0xFFFF5252) else accentColor
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Orbiting leading glow dot at the sweeping edge
            val angleRad = ((-90f + sweep) * PI / 180.0)
            val rx = arcSize.width / 2f
            val ry = arcSize.height / 2f
            val cx = size.width / 2f + (rx * cos(angleRad)).toFloat()
            val cy = size.height / 2f + (ry * sin(angleRad)).toFloat()
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = strokePx * 0.68f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ringColor,
                radius = strokePx * 0.42f,
                center = Offset(cx, cy)
            )
        }
    }
}

