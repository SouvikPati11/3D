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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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

private data class SnakesRenderedToken(
    val color: PlayerColor,
    val center: Offset,
    val baseRadius: Float,
    val isActive: Boolean,
    val isSelectable: Boolean,
    val hopElevation: Float
)

private data class CachedSnakeGeometry(
    val path: Path,
    val head: Offset,
    val bodyColor: Color,
    val bellyColor: Color
)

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

    val reusablePinPath = remember { Path() }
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

    Box(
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
        // Cached static board layer: 100 numbered tiles, wooden ladders, and S-curved snakes
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val boardSize = size.minDimension
                    val left = (size.width - boardSize) / 2f
                    val top = (size.height - boardSize) / 2f
                    val pad = boardSize * 0.036f
                    val innerSize = boardSize - pad * 2f
                    val iLeft = left + pad
                    val iTop = top + pad
                    val cell = innerSize / 10f

                    fun toCanvas(pt: BoardPoint): Offset =
                        Offset(iLeft + pt.x * cell, iTop + pt.y * cell)

                    val frameBrush = Brush.linearGradient(
                        colors = listOf(themeColors.boardFrameLight, themeColors.boardFrameMid, themeColors.boardFrameDark),
                        start = Offset(left, top),
                        end = Offset(left + boardSize, top + boardSize)
                    )

                    val cachedSnakes = SnakesAndLaddersEngine.SNAKES.mapIndexed { idx, snake ->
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
                        CachedSnakeGeometry(path, head, bodyColor, bellyColor)
                    }

                    onDrawBehind {
                        // Drop shadow & 3D wooden rim
                        drawRoundRect(
                            color = themeColors.boardRimShadow,
                            topLeft = Offset(left + boardSize * 0.014f, top + boardSize * 0.022f),
                            size = Size(boardSize, boardSize),
                            cornerRadius = CornerRadius(boardSize * 0.055f)
                        )
                        drawRoundRect(
                            brush = frameBrush,
                            topLeft = Offset(left, top),
                            size = Size(boardSize, boardSize),
                            cornerRadius = CornerRadius(boardSize * 0.055f)
                        )
                        drawRoundRect(
                            color = themeColors.boardSurfaceHighlight,
                            topLeft = Offset(iLeft, iTop),
                            size = Size(innerSize, innerSize),
                            cornerRadius = CornerRadius(cell * 0.18f)
                        )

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

                            val shadowOffset = Offset(cell * 0.04f, cell * 0.05f)
                            drawLine(
                                color = com.example.ui.theme.BoardWoodMid.copy(alpha = 0.20f),
                                start = leftRailStart + shadowOffset,
                                end = leftRailEnd + shadowOffset,
                                strokeWidth = cell * 0.09f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = com.example.ui.theme.BoardWoodMid.copy(alpha = 0.20f),
                                start = rightRailStart + shadowOffset,
                                end = rightRailEnd + shadowOffset,
                                strokeWidth = cell * 0.09f,
                                cap = StrokeCap.Round
                            )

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

                        // 3. Draw S-Curved Snakes (Head -> Tail) using precomputed Paths
                        cachedSnakes.forEach { snake ->
                            val head = snake.head
                            val headR = cell * 0.21f
                            drawPath(
                                path = snake.path,
                                color = com.example.ui.theme.BoardWoodMid.copy(alpha = 0.22f),
                                style = Stroke(width = cell * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = snake.path,
                                color = snake.bodyColor,
                                style = Stroke(width = cell * 0.21f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawPath(
                                path = snake.path,
                                color = snake.bellyColor.copy(alpha = 0.78f),
                                style = Stroke(width = cell * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            drawCircle(
                                color = snake.bodyColor,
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
                                color = com.example.ui.theme.BoardWoodDark,
                                radius = headR * 0.16f,
                                center = Offset(head.x - headR * 0.34f, head.y - headR * 0.24f)
                            )
                            drawCircle(
                                color = com.example.ui.theme.BoardWoodDark,
                                radius = headR * 0.16f,
                                center = Offset(head.x + headR * 0.34f, head.y - headR * 0.24f)
                            )
                        }
                    }
                }
        )

        // Dynamic token layer: redraws ONLY the 1–4 tokens on hop frames / decision pulse
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boardSize = size.minDimension
            val left = (size.width - boardSize) / 2f
            val top = (size.height - boardSize) / 2f
            val pad = boardSize * 0.036f
            val innerSize = boardSize - pad * 2f
            val iLeft = left + pad
            val iTop = top + pad
            val cell = innerSize / 10f

            val playersByPos = gameState.players.groupBy { it.position }
            val renderedTokens = gameState.players.mapIndexed { idx, player ->
                val anim = animatedToken?.takeIf { it.color == player.color }
                val basePt = anim?.point ?: SnakesAndLaddersEngine.squareToBoardPoint(player.position)
                val group = if (anim != null) listOf(player) else playersByPos[player.position].orEmpty()
                val slotIdx = group.indexOfFirst { it.color == player.color }.coerceAtLeast(0)
                val spread = if (group.size > 1) cell * 0.22f else 0f
                val offsetAngle = slotIdx * (Math.PI * 2.0 / group.size.coerceAtLeast(1))
                val hop = anim?.hopElevation ?: 0f
                val hopLift = if (anim != null) hop * cell * 0.38f else 0f

                val center = Offset(
                    x = iLeft + basePt.x * cell + (kotlin.math.cos(offsetAngle) * spread).toFloat(),
                    y = iTop + basePt.y * cell + (kotlin.math.sin(offsetAngle) * spread).toFloat() - hopLift
                )

                SnakesRenderedToken(
                    color = player.color,
                    center = center,
                    baseRadius = cell * if (group.size > 1) 0.29f else 0.39f,
                    isActive = idx == gameState.currentPlayerIndex,
                    isSelectable = isHumanDecisionActive && idx == gameState.currentPlayerIndex && player.isHuman,
                    hopElevation = hop
                )
            }.sortedWith(
                compareBy<SnakesRenderedToken> { it.isSelectable }
                    .thenBy { it.hopElevation > 0f }
                    .thenBy { it.center.y }
            )

            renderedTokens.forEach { tok ->
                draw3dLocationPinToken(
                    center = tok.center,
                    baseRadius = tok.baseRadius,
                    color = tok.color,
                    pulseProgress = pulseWaveState?.value ?: 0f,
                    isSelectable = tok.isSelectable,
                    isActive = tok.isActive,
                    hopElevation = tok.hopElevation,
                    reusablePinPath = reusablePinPath
                )
            }
        }
    }
}
