package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.game.BoardPoint
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.game.SnakesGameState
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SnakesAnimatedToken
import kotlin.math.hypot

@Composable
fun SnakesBoardCanvas(
    gameState: SnakesGameState,
    animatedToken: SnakesAnimatedToken?,
    modifier: Modifier = Modifier,
    isHumanDecisionActive: Boolean = false,
    onTokenSelect: () -> Unit = {}
) {
    val themeColors = LudoTheme.colors
    val pulseWaveState = if (isHumanDecisionActive) {
        val transition = rememberInfiniteTransition(label = "snakes_token_select_pulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 560, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "snakes_token_select_wave"
        )
    } else {
        null
    }

    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val badgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val tileColors = remember {
        listOf(
            Color(0xFFFFF8E8),
            Color(0xFFEAF5EA),
            Color(0xFFEBF2FD),
            Color(0xFFFFEFE6),
            Color(0xFFF6ECFA)
        )
    }

    val snakePalettes = remember {
        listOf(
            Color(0xFF1F9D55) to Color(0xFF81E6D9),
            Color(0xFFD93848) to Color(0xFFFFB085),
            Color(0xFF6B46C1) to Color(0xFFD6BCFA),
            Color(0xFF0F766E) to Color(0xFF99F6E4)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("snakes_board_canvas")
            .semantics { contentDescription = "Snakes and Ladders 10 by 10 board" }
            .pointerInput(isHumanDecisionActive, gameState.players, gameState.currentPlayerIndex) {
                if (!isHumanDecisionActive) return@pointerInput
                detectTapGestures { tapOffset ->
                    val boardSize = size.width.coerceAtMost(size.height).toFloat()
                    val left = (size.width - boardSize) / 2f
                    val top = (size.height - boardSize) / 2f
                    val pad = boardSize * 0.036f
                    val innerSize = boardSize - pad * 2f
                    val cell = innerSize / 10f
                    val active = gameState.currentPlayer
                    if (active.isHuman) {
                        val pt = SnakesAndLaddersEngine.squareToBoardPoint(active.position)
                        val cx = left + pad + pt.x * cell
                        val cy = top + pad + pt.y * cell
                        val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                        if (dist <= cell * 1.45f) {
                            onTokenSelect()
                        }
                    }
                }
            }
    ) {
        val boardSize = size.minDimension
        val left = (size.width - boardSize) / 2f
        val top = (size.height - boardSize) / 2f

        // Drop shadow & 3D wooden rim
        drawRoundRect(
            color = themeColors.boardRimShadow,
            topLeft = Offset(left + boardSize * 0.014f, top + boardSize * 0.022f),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.055f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(themeColors.boardFrameLight, themeColors.boardFrameMid, themeColors.boardFrameDark),
                start = Offset(left, top),
                end = Offset(left + boardSize, top + boardSize)
            ),
            topLeft = Offset(left, top),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.055f)
        )

        val pad = boardSize * 0.036f
        val innerSize = boardSize - pad * 2f
        val iLeft = left + pad
        val iTop = top + pad
        val cell = innerSize / 10f

        drawRoundRect(
            color = themeColors.boardSurfaceHighlight,
            topLeft = Offset(iLeft, iTop),
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(cell * 0.18f)
        )

        fun toCanvas(pt: BoardPoint): Offset =
            Offset(iLeft + pt.x * cell, iTop + pt.y * cell)

        // 1. Draw 1..100 numbered boustrophedon tiles
        for (sq in 1..100) {
            val pt = SnakesAndLaddersEngine.squareToBoardPoint(sq)
            val colIdx = (pt.x - 0.5f).toInt()
            val rowIdx = (pt.y - 0.5f).toInt()
            val tileLeft = iLeft + colIdx * cell
            val tileTop = iTop + rowIdx * cell

            val fillColor = when (sq) {
                100 -> GoldAccent.copy(alpha = 0.85f)
                1 -> Color(0xFFC8E6C9)
                else -> tileColors[(sq + rowIdx * 2) % tileColors.size]
            }

            drawRect(
                color = fillColor,
                topLeft = Offset(tileLeft, tileTop),
                size = Size(cell, cell)
            )
            drawRect(
                color = themeColors.boardTileBorder.copy(alpha = 0.85f),
                topLeft = Offset(tileLeft, tileTop),
                size = Size(cell, cell),
                style = Stroke(width = cell * 0.03f)
            )

            // Number text
            drawIntoCanvas { canvas ->
                numberPaint.textSize = cell * 0.30f
                numberPaint.color = when (sq) {
                    100 -> Color(0xFF4A2E00).toArgb()
                    1 -> Color(0xFF0F4C1E).toArgb()
                    else -> Color(0xFF31394A).toArgb()
                }
                canvas.nativeCanvas.drawText(
                    sq.toString(),
                    tileLeft + cell * 0.12f,
                    tileTop + cell * 0.35f,
                    numberPaint
                )
                if (sq == 100) {
                    badgePaint.textSize = cell * 0.23f
                    badgePaint.color = Color(0xFF6B4500).toArgb()
                    canvas.nativeCanvas.drawText(
                        "WIN",
                        tileLeft + cell * 0.50f,
                        tileTop + cell * 0.78f,
                        badgePaint
                    )
                } else if (sq == 1) {
                    badgePaint.textSize = cell * 0.21f
                    badgePaint.color = Color(0xFF145A26).toArgb()
                    canvas.nativeCanvas.drawText(
                        "GO",
                        tileLeft + cell * 0.50f,
                        tileTop + cell * 0.78f,
                        badgePaint
                    )
                }
            }
        }

        // 2. Draw Wooden Ladders
        SnakesAndLaddersEngine.LADDERS.forEach { ladder ->
            val start = toCanvas(SnakesAndLaddersEngine.squareToBoardPoint(ladder.start))
            val end = toCanvas(SnakesAndLaddersEngine.squareToBoardPoint(ladder.end))
            val dx = end.x - start.x
            val dy = end.y - start.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val ux = dx / dist
            val uy = dy / dist
            val px = -uy
            val py = ux
            val halfWidth = cell * 0.17f

            val leftRailStart = Offset(start.x + px * halfWidth, start.y + py * halfWidth)
            val leftRailEnd = Offset(end.x + px * halfWidth, end.y + py * halfWidth)
            val rightRailStart = Offset(start.x - px * halfWidth, start.y - py * halfWidth)
            val rightRailEnd = Offset(end.x - px * halfWidth, end.y - py * halfWidth)

            // Subtle shadow under ladder
            val shadowOffset = Offset(cell * 0.04f, cell * 0.05f)
            drawLine(
                color = Color.Black.copy(alpha = 0.20f),
                start = leftRailStart + shadowOffset,
                end = leftRailEnd + shadowOffset,
                strokeWidth = cell * 0.09f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.20f),
                start = rightRailStart + shadowOffset,
                end = rightRailEnd + shadowOffset,
                strokeWidth = cell * 0.09f,
                cap = StrokeCap.Round
            )

            // Rungs
            val rungCount = (dist / (cell * 0.42f)).toInt().coerceIn(3, 14)
            for (r in 1 until rungCount) {
                val t = r.toFloat() / rungCount.toFloat()
                val cx = start.x + dx * t
                val cy = start.y + dy * t
                drawLine(
                    color = Color(0xFFB47028),
                    start = Offset(cx + px * halfWidth, cy + py * halfWidth),
                    end = Offset(cx - px * halfWidth, cy - py * halfWidth),
                    strokeWidth = cell * 0.075f,
                    cap = StrokeCap.Round
                )
            }

            // Wooden Rails
            drawLine(
                color = Color(0xFF7D4512),
                start = leftRailStart,
                end = leftRailEnd,
                strokeWidth = cell * 0.095f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF7D4512),
                start = rightRailStart,
                end = rightRailEnd,
                strokeWidth = cell * 0.095f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFD69447),
                start = leftRailStart,
                end = leftRailEnd,
                strokeWidth = cell * 0.045f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFD69447),
                start = rightRailStart,
                end = rightRailEnd,
                strokeWidth = cell * 0.045f,
                cap = StrokeCap.Round
            )
        }

        // 3. Draw S-Curved Snakes (Head -> Tail)
        SnakesAndLaddersEngine.SNAKES.forEachIndexed { idx, snake ->
            val head = toCanvas(SnakesAndLaddersEngine.squareToBoardPoint(snake.start))
            val tail = toCanvas(SnakesAndLaddersEngine.squareToBoardPoint(snake.end))
            val (bodyColor, bellyColor) = snakePalettes[idx % snakePalettes.size]

            val dx = tail.x - head.x
            val dy = tail.y - head.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val px = -dy / dist
            val py = dx / dist
            val wave = cell * 0.58f * if (idx % 2 == 0) 1f else -1f

            val c1 = Offset(head.x + dx * 0.30f + px * wave, head.y + dy * 0.30f + py * wave)
            val c2 = Offset(head.x + dx * 0.70f - px * wave, head.y + dy * 0.70f - py * wave)

            val path = Path().apply {
                moveTo(head.x, head.y)
                cubicTo(c1.x, c1.y, c2.x, c2.y, tail.x, tail.y)
            }

            // Shadow
            drawPath(
                path = path,
                color = Color.Black.copy(alpha = 0.22f),
                style = Stroke(width = cell * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Outer snake body
            drawPath(
                path = path,
                color = bodyColor,
                style = Stroke(width = cell * 0.21f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Highlight stripe
            drawPath(
                path = path,
                color = bellyColor.copy(alpha = 0.78f),
                style = Stroke(width = cell * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Snake Head with cute friendly eyes
            val headR = cell * 0.21f
            drawCircle(
                color = bodyColor,
                radius = headR,
                center = head
            )
            drawCircle(
                color = Color.White,
                radius = headR * 0.30f,
                center = Offset(head.x - headR * 0.34f, head.y - headR * 0.24f)
            )
            drawCircle(
                color = Color.White,
                radius = headR * 0.30f,
                center = Offset(head.x + headR * 0.34f, head.y - headR * 0.24f)
            )
            drawCircle(
                color = Color(0xFF1A202C),
                radius = headR * 0.16f,
                center = Offset(head.x - headR * 0.34f, head.y - headR * 0.24f)
            )
            drawCircle(
                color = Color(0xFF1A202C),
                radius = headR * 0.16f,
                center = Offset(head.x + headR * 0.34f, head.y - headR * 0.24f)
            )
        }

        // 4. Draw Player Tokens (with clustering offsets on shared squares)
        val playersByPos = gameState.players.groupBy { it.position }
        gameState.players.forEachIndexed { idx, player ->
            val anim = animatedToken?.takeIf { it.color == player.color }
            val basePt = anim?.point ?: SnakesAndLaddersEngine.squareToBoardPoint(player.position)
            val group = if (anim != null) listOf(player) else playersByPos[player.position].orEmpty()
            val slotIdx = group.indexOfFirst { it.color == player.color }.coerceAtLeast(0)
            val spread = if (group.size > 1) cell * 0.19f else 0f
            val offsetAngle = slotIdx * (Math.PI * 2.0 / group.size.coerceAtLeast(1))
            val hopLift = if (anim != null) anim.hopElevation * cell * 0.36f else 0f

            val center = Offset(
                x = iLeft + basePt.x * cell + (kotlin.math.cos(offsetAngle) * spread).toFloat(),
                y = iTop + basePt.y * cell + (kotlin.math.sin(offsetAngle) * spread).toFloat() - hopLift
            )

            drawSnakesToken(
                center = center,
                radius = cell * 0.27f,
                color = player.color,
                isActive = idx == gameState.currentPlayerIndex,
                isSelectable = isHumanDecisionActive && idx == gameState.currentPlayerIndex && player.isHuman,
                pulseProgress = pulseWaveState?.value ?: 0f,
                hopElevation = anim?.hopElevation ?: 0f
            )
        }
    }
}

private fun boostSnakesTokenTone(color: Color, lift: Float): Color = Color(
    red = (color.red + (1f - color.red) * lift).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * lift).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * lift).coerceIn(0f, 1f),
    alpha = 1f
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSnakesToken(
    center: Offset,
    radius: Float,
    color: PlayerColor,
    isActive: Boolean,
    isSelectable: Boolean = false,
    pulseProgress: Float = 0f,
    hopElevation: Float = 0f
) {
    val palette = color.palette()
    val r = radius
    val hop = hopElevation.coerceIn(0f, 1.3f)

    // Pulsing selectable golden halo (preserved for 3s human decision window)
    if (isSelectable) {
        drawCircle(
            color = GoldAccent.copy(alpha = 0.96f - 0.30f * pulseProgress),
            radius = r * (1.42f + 0.42f * pulseProgress),
            center = center,
            style = Stroke(width = r * 0.28f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.52f),
            radius = r * 1.28f,
            center = center
        )
    } else if (isActive) {
        drawCircle(
            color = GoldAccent.copy(alpha = 0.58f),
            radius = r * 1.36f,
            center = center
        )
    }

    // Soft two-layer grounded cast shadow that responds naturally to hop elevation
    val shadowOffsetY = r * (0.30f + hop * 0.52f)
    val outerShadowW = r * (2.28f - hop * 0.22f)
    val outerShadowH = r * (1.80f - hop * 0.18f)
    drawOval(
        color = Color.Black.copy(alpha = (0.24f - hop * 0.06f).coerceAtLeast(0.07f)),
        topLeft = Offset(center.x - outerShadowW / 2f + r * 0.08f, center.y - outerShadowH / 2f + shadowOffsetY),
        size = Size(outerShadowW, outerShadowH)
    )
    val coreShadowW = r * (1.90f - hop * 0.26f)
    val coreShadowH = r * (1.44f - hop * 0.22f)
    drawOval(
        color = Color.Black.copy(alpha = (0.42f - hop * 0.12f).coerceAtLeast(0.12f)),
        topLeft = Offset(center.x - coreShadowW / 2f + r * 0.05f, center.y - coreShadowH / 2f + shadowOffsetY * 0.88f),
        size = Size(coreShadowW, coreShadowH)
    )

    // Crisp dark outer contour rim & bright pearl-ivory pedestal base
    val baseCenter = Offset(center.x, center.y + r * 0.10f)
    drawCircle(
        color = Color(0xFF0B1220).copy(alpha = 0.86f),
        radius = r * 1.09f,
        center = baseCenter
    )
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF3EFE2), Color(0xFFDCD3BE)),
            startY = baseCenter.y - r * 1.00f,
            endY = baseCenter.y + r * 1.00f
        ),
        radius = r * 1.01f,
        center = baseCenter
    )
    drawCircle(
        color = palette.dark,
        radius = r * 0.93f,
        center = Offset(center.x, center.y + r * 0.07f)
    )

    // Elevated glossy dome body with brightened high-contrast radial gradient
    val domeCenter = Offset(center.x, center.y - r * 0.06f)
    val specularTop = boostSnakesTokenTone(palette.light, 0.50f)
    val vibrantMid = boostSnakesTokenTone(palette.base, 0.16f)
    val deepRim = palette.dark

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(specularTop, vibrantMid, palette.base, deepRim),
            center = Offset(domeCenter.x - r * 0.31f, domeCenter.y - r * 0.31f),
            radius = r * 1.46f
        ),
        radius = r * 0.90f,
        center = domeCenter
    )
    drawCircle(
        color = Color(0xFF0B1220).copy(alpha = 0.46f),
        radius = r * 0.90f,
        center = domeCenter,
        style = Stroke(width = r * 0.075f)
    )

    // Lower-right bounce rim light for richer 3D curvature
    drawCircle(
        color = boostSnakesTokenTone(palette.light, 0.34f).copy(alpha = 0.40f),
        radius = r * 0.79f,
        center = Offset(domeCenter.x + r * 0.04f, domeCenter.y + r * 0.05f),
        style = Stroke(width = r * 0.055f)
    )

    // Sculpted recessed collar groove & ivory ring
    drawCircle(
        color = deepRim.copy(alpha = 0.65f),
        radius = r * 0.64f,
        center = Offset(domeCenter.x, domeCenter.y + r * 0.03f),
        style = Stroke(width = r * 0.11f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.98f),
        radius = r * 0.56f,
        center = domeCenter,
        style = Stroke(width = r * 0.135f)
    )

    // Raised jewel crown button
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(specularTop, vibrantMid, deepRim),
            center = Offset(domeCenter.x - r * 0.13f, domeCenter.y - r * 0.13f),
            radius = r * 0.48f
        ),
        radius = r * 0.38f,
        center = domeCenter
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.64f),
        radius = r * 0.38f,
        center = domeCenter,
        style = Stroke(width = r * 0.05f)
    )

    // Glossy specular crescent & dual shine reflections
    drawArc(
        color = Color.White.copy(alpha = 0.78f),
        startAngle = 200f,
        sweepAngle = 72f,
        useCenter = false,
        topLeft = Offset(domeCenter.x - r * 0.72f, domeCenter.y - r * 0.72f),
        size = Size(r * 1.44f, r * 1.44f),
        style = Stroke(width = r * 0.09f, cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.98f),
        radius = r * 0.19f,
        center = Offset(domeCenter.x - r * 0.27f, domeCenter.y - r * 0.29f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = r * 0.085f,
        center = Offset(domeCenter.x - r * 0.09f, domeCenter.y - r * 0.13f)
    )
}
