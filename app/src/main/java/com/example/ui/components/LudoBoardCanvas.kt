package com.example.ui.components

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.game.BoardPoint
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardTileBorder
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InactiveBaseFill
import com.example.ui.theme.InactiveBaseInner
import com.example.viewmodel.AnimatedTokenOverride
import com.example.viewmodel.CaptureBurstEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class RenderedToken(
    val token: TokenState,
    val center: Offset,
    val baseRadius: Float,
    val isSelectable: Boolean,
    val hopElevation: Float
)

@Composable
fun LudoBoardCanvas(
    gameState: LudoGameState,
    animatedToken: AnimatedTokenOverride?,
    captureBurst: CaptureBurstEffect?,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "token_selection_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_ring"
    )

    val latestState by rememberUpdatedState(gameState)
    val latestOnTokenTap by rememberUpdatedState(onTokenTap)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("ludo_board_canvas")
            .semantics {
                contentDescription = "Ludo game board, ${gameState.currentPlayer.name}'s turn"
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val state = latestState
                    if (!state.currentPlayer.isHuman ||
                        state.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION ||
                        state.isPaused
                    ) {
                        return@detectTapGestures
                    }

                    val boardSize = minOf(size.width.toFloat(), size.height.toFloat())
                    val framePad = boardSize * 0.032f
                    val innerSize = boardSize - framePad * 2f
                    val cellSize = innerSize / LudoBoardGeometry.GRID_SIZE
                    val originX = (size.width - innerSize) / 2f
                    val originY = (size.height - innerSize) / 2f

                    val selectableTokens = state.currentPlayer.tokens.filter {
                        it.id in state.validTokenIds
                    }
                    if (selectableTokens.isEmpty()) return@detectTapGestures

                    var closestId: Int? = null
                    var bestDist = Float.MAX_VALUE
                    val hitThreshold = cellSize * 1.15f

                    for (token in selectableTokens) {
                        val pt = LudoBoardGeometry.getBoardPoint(token.color, token.id, token.progress)
                        val cx = originX + pt.x * cellSize
                        val cy = originY + pt.y * cellSize
                        val dist = hypot(tapOffset.x - cx, tapOffset.y - cy)
                        if (dist <= hitThreshold && dist < bestDist) {
                            bestDist = dist
                            closestId = token.id
                        }
                    }

                    if (closestId != null) {
                        latestOnTokenTap(closestId)
                    }
                }
            }
    ) {
        val boardSize = minOf(size.width, size.height)
        val boardLeft = (size.width - boardSize) / 2f
        val boardTop = (size.height - boardSize) / 2f
        val framePad = boardSize * 0.032f
        val innerSize = boardSize - framePad * 2f
        val origin = Offset(boardLeft + framePad, boardTop + framePad)
        val cell = innerSize / LudoBoardGeometry.GRID_SIZE

        // 1. 3D Wooden Frame + Drop Shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.42f),
            topLeft = Offset(boardLeft + boardSize * 0.008f, boardTop + boardSize * 0.018f),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.06f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(BoardWoodLight, BoardWoodDark),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.055f)
        )
        drawRoundRect(
            color = GoldAccent.copy(alpha = 0.45f),
            topLeft = Offset(boardLeft + framePad * 0.35f, boardTop + framePad * 0.35f),
            size = Size(boardSize - framePad * 0.7f, boardSize - framePad * 0.7f),
            cornerRadius = CornerRadius(boardSize * 0.048f),
            style = Stroke(width = cell * 0.06f)
        )

        // 2. Inner Cream Board Surface
        drawRoundRect(
            color = BoardCream,
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.03f)
        )

        // 3. Draw 52 Outer Track Cells
        LudoBoardGeometry.OUTER_TRACK.forEachIndexed { trackIdx, coord ->
            val cellTopLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell)
            val startColor = when (trackIdx) {
                PlayerColor.RED.startTrackIndex -> PlayerColor.RED
                PlayerColor.GREEN.startTrackIndex -> PlayerColor.GREEN
                PlayerColor.YELLOW.startTrackIndex -> PlayerColor.YELLOW
                PlayerColor.BLUE.startTrackIndex -> PlayerColor.BLUE
                else -> null
            }
            val isActiveStart = startColor != null && startColor in gameState.activeColors
            val fillColor = if (isActiveStart) {
                startColor.palette().base
            } else if (startColor != null) {
                Color(0xFFEAE3D5)
            } else {
                BoardCream
            }

            drawTrackCell(
                topLeft = cellTopLeft,
                cellSize = cell,
                fillColor = fillColor,
                isStarSafe = trackIdx in LudoBoardGeometry.STAR_SAFE_INDICES,
                isStartArrow = isActiveStart
            )
        }

        // 4. Draw Home Stretches (5 cells per color)
        LudoBoardGeometry.HOME_STRETCH_COORDS.forEach { (color, coords) ->
            val isActive = color in gameState.activeColors
            val fill = if (isActive) color.palette().base else Color(0xFFE4DDD0)
            coords.forEach { coord ->
                drawTrackCell(
                    topLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell),
                    cellSize = cell,
                    fillColor = fill,
                    isStarSafe = false,
                    isStartArrow = false
                )
            }
        }

        // 5. Draw 4 Corner Home Bases (6x6 each)
        drawHomeBase(origin, cell, PlayerColor.RED, 0, 0, gameState)
        drawHomeBase(origin, cell, PlayerColor.GREEN, 9, 0, gameState)
        drawHomeBase(origin, cell, PlayerColor.YELLOW, 9, 9, gameState)
        drawHomeBase(origin, cell, PlayerColor.BLUE, 0, 9, gameState)

        // 6. Draw Central 3x3 Home Triangle Area
        drawCenterHomeArea(origin, cell, gameState.activeColors)

        // 7. Compute Token Screen Positions with Multi-Token Cluster Offsets
        val allTokens = gameState.players.flatMap { it.tokens }
        val nonAnimatedTokens = allTokens.filter { tok ->
            animatedToken == null || !(tok.color == animatedToken.color && tok.id == animatedToken.tokenId)
        }

        // Group tokens sharing same logical spot so stacked pawns remain distinct
        val groupedBySpot = nonAnimatedTokens.groupBy { tok ->
            when {
                tok.isInBase -> "base_${tok.color.name}_${tok.id}"
                tok.isFinished -> "finish_${tok.color.name}_${tok.id}"
                tok.isInHomeStretch -> "stretch_${tok.color.name}_${tok.progress}"
                else -> "track_${LudoBoardGeometry.getTrackIndex(tok.color, tok.progress)}"
            }
        }

        val renderedList = mutableListOf<RenderedToken>()
        val activeTurnColor = gameState.currentPlayer.color
        val selectableIds = if (
            gameState.currentPlayer.isHuman &&
            gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION
        ) {
            gameState.validTokenIds.toSet()
        } else {
            emptySet()
        }

        groupedBySpot.values.forEach { group ->
            val count = group.size
            group.forEachIndexed { index, token ->
                val basePt = LudoBoardGeometry.getBoardPoint(token.color, token.id, token.progress)
                val offsetDelta = computeClusterOffset(index, count, cell)
                val center = Offset(
                    x = origin.x + basePt.x * cell + offsetDelta.x,
                    y = origin.y + basePt.y * cell + offsetDelta.y
                )
                val scaleFactor = when {
                    token.isInBase -> 0.42f
                    token.isFinished -> 0.28f
                    count > 1 -> 0.31f
                    else -> 0.39f
                }
                renderedList.add(
                    RenderedToken(
                        token = token,
                        center = center,
                        baseRadius = cell * scaleFactor,
                        isSelectable = token.color == activeTurnColor && token.id in selectableIds,
                        hopElevation = 0f
                    )
                )
            }
        }

        // Add animating token on top
        if (animatedToken != null) {
            val animCenter = Offset(
                x = origin.x + animatedToken.point.x * cell,
                y = origin.y + animatedToken.point.y * cell - animatedToken.hopElevation * cell * 0.48f
            )
            val tokenObj = allTokens.firstOrNull {
                it.color == animatedToken.color && it.id == animatedToken.tokenId
            } ?: TokenState(animatedToken.tokenId, animatedToken.color, 0)
            renderedList.add(
                RenderedToken(
                    token = tokenObj,
                    center = animCenter,
                    baseRadius = cell * (0.41f + animatedToken.hopElevation * 0.08f),
                    isSelectable = false,
                    hopElevation = animatedToken.hopElevation
                )
            )
        }

        // Sort so selectable & animating tokens draw on top
        val sortedTokens = renderedList.sortedWith(
            compareBy<RenderedToken> { it.isSelectable }.thenBy { it.hopElevation > 0f }
        )

        sortedTokens.forEach { item ->
            draw3dToken(
                rendered = item,
                pulseProgress = pulseProgress
            )
        }

        // 8. Capture Burst Effect
        if (captureBurst != null) {
            val burstCenter = Offset(
                x = origin.x + captureBurst.point.x * cell,
                y = origin.y + captureBurst.point.y * cell
            )
            drawCircle(
                color = GoldAccent.copy(alpha = 0.65f),
                radius = cell * 0.85f,
                center = burstCenter,
                style = Stroke(width = cell * 0.14f)
            )
            drawCircle(
                color = captureBurst.capturedColor.palette().light.copy(alpha = 0.4f),
                radius = cell * 0.52f,
                center = burstCenter
            )
        }
    }
}

private fun computeClusterOffset(index: Int, count: Int, cell: Float): Offset {
    if (count <= 1) return Offset.Zero
    val spread = cell * 0.21f
    val angle = (2.0 * PI * index / count) - PI / 4.0
    return Offset(
        x = (cos(angle) * spread).toFloat(),
        y = (sin(angle) * spread).toFloat()
    )
}

private fun DrawScope.drawTrackCell(
    topLeft: Offset,
    cellSize: Float,
    fillColor: Color,
    isStarSafe: Boolean,
    isStartArrow: Boolean
) {
    drawRect(
        color = fillColor,
        topLeft = topLeft,
        size = Size(cellSize, cellSize)
    )
    // Subtle 3D top-left highlight bevel
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = topLeft,
        end = Offset(topLeft.x + cellSize, topLeft.y),
        strokeWidth = cellSize * 0.04f
    )
    drawRect(
        color = BoardTileBorder,
        topLeft = topLeft,
        size = Size(cellSize, cellSize),
        style = Stroke(width = cellSize * 0.035f)
    )

    val center = Offset(topLeft.x + cellSize / 2f, topLeft.y + cellSize / 2f)
    if (isStarSafe) {
        drawStarEmblem(
            center = center,
            outerRadius = cellSize * 0.34f,
            innerRadius = cellSize * 0.15f,
            color = Color(0xFFB39B6B)
        )
    } else if (isStartArrow) {
        drawStarEmblem(
            center = center,
            outerRadius = cellSize * 0.30f,
            innerRadius = cellSize * 0.14f,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

private fun DrawScope.drawHomeBase(
    origin: Offset,
    cell: Float,
    color: PlayerColor,
    startCol: Int,
    startRow: Int,
    gameState: LudoGameState
) {
    val isActive = color in gameState.activeColors
    val isCurrentTurn = isActive && gameState.currentPlayer.color == color
    val palette = color.palette()
    val baseLeft = origin.x + startCol * cell
    val baseTop = origin.y + startRow * cell
    val baseSize = 6f * cell

    val outerFill = if (isActive) palette.base else InactiveBaseFill
    val innerFill = if (isActive) BoardCream else InactiveBaseInner

    // Outer colored frame
    drawRoundRect(
        brush = if (isActive) {
            Brush.linearGradient(
                colors = listOf(palette.light, palette.base, palette.dark),
                start = Offset(baseLeft, baseTop),
                end = Offset(baseLeft + baseSize, baseTop + baseSize)
            )
        } else {
            Brush.linearGradient(listOf(InactiveBaseFill, Color(0xFFC5BEB0)))
        },
        topLeft = Offset(baseLeft, baseTop),
        size = Size(baseSize, baseSize),
        cornerRadius = CornerRadius(cell * 0.45f)
    )

    // Active turn glowing highlight on home base
    if (isCurrentTurn) {
        drawRoundRect(
            color = GoldAccent,
            topLeft = Offset(baseLeft + cell * 0.08f, baseTop + cell * 0.08f),
            size = Size(baseSize - cell * 0.16f, baseSize - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.40f),
            style = Stroke(width = cell * 0.16f)
        )
    }

    // Inner recessed yard
    val inset = cell * 0.92f
    drawRoundRect(
        color = innerFill,
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f)
    )
    drawRoundRect(
        color = if (isActive) palette.dark.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.08f),
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f),
        style = Stroke(width = cell * 0.06f)
    )

    // 4 recessed token sockets
    val slots = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(color)
    slots.forEach { slot ->
        val slotCenter = Offset(origin.x + slot.x * cell, origin.y + slot.y * cell)
        val socketRadius = cell * 0.58f
        drawCircle(
            color = if (isActive) palette.base.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.07f),
            radius = socketRadius,
            center = slotCenter
        )
        drawCircle(
            color = if (isActive) palette.base else Color(0xFFB5AEA0),
            radius = socketRadius,
            center = slotCenter,
            style = Stroke(width = cell * 0.06f)
        )
    }
}

private fun DrawScope.drawCenterHomeArea(
    origin: Offset,
    cell: Float,
    activeColors: Set<PlayerColor>
) {
    val left = origin.x + 6f * cell
    val top = origin.y + 6f * cell
    val right = origin.x + 9f * cell
    val bottom = origin.y + 9f * cell
    val cx = origin.x + 7.5f * cell
    val cy = origin.y + 7.5f * cell

    fun triangleColor(color: PlayerColor): Color =
        if (color in activeColors) color.palette().base else InactiveBaseFill

    // Left (Red)
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(cx, cy)
            lineTo(left, bottom)
            close()
        },
        color = triangleColor(PlayerColor.RED)
    )
    // Top (Green)
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(right, top)
            lineTo(cx, cy)
            close()
        },
        color = triangleColor(PlayerColor.GREEN)
    )
    // Right (Yellow)
    drawPath(
        path = Path().apply {
            moveTo(right, top)
            lineTo(right, bottom)
            lineTo(cx, cy)
            close()
        },
        color = triangleColor(PlayerColor.YELLOW)
    )
    // Bottom (Blue)
    drawPath(
        path = Path().apply {
            moveTo(left, bottom)
            lineTo(cx, cy)
            lineTo(right, bottom)
            close()
        },
        color = triangleColor(PlayerColor.BLUE)
    )

    // Crisp diagonal borders
    drawLine(Color.White.copy(alpha = 0.85f), Offset(left, top), Offset(right, bottom), strokeWidth = cell * 0.06f)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(right, top), Offset(left, bottom), strokeWidth = cell * 0.06f)
    drawRect(
        color = BoardWoodDark,
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = cell * 0.07f)
    )

    // Center golden medallion
    drawCircle(
        color = BoardWoodDark,
        radius = cell * 0.42f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = GoldAccent,
        radius = cell * 0.34f,
        center = Offset(cx, cy)
    )
    drawStarEmblem(
        center = Offset(cx, cy),
        outerRadius = cell * 0.22f,
        innerRadius = cell * 0.10f,
        color = BoardWoodDark
    )
}

private fun DrawScope.draw3dToken(
    rendered: RenderedToken,
    pulseProgress: Float
) {
    val palette = rendered.token.color.palette()
    val r = rendered.baseRadius
    val c = rendered.center

    // Selectable pulsing golden halo
    if (rendered.isSelectable) {
        val haloRadius = r * (1.28f + 0.32f * pulseProgress)
        drawCircle(
            color = GoldAccent.copy(alpha = 0.85f - 0.35f * pulseProgress),
            radius = haloRadius,
            center = c,
            style = Stroke(width = r * 0.26f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = r * 1.24f,
            center = c
        )
    }

    // Drop shadow (shifts further down when hopping!)
    val shadowOffset = r * (0.24f + rendered.hopElevation * 0.42f)
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = r * (1.02f - rendered.hopElevation * 0.12f),
        center = Offset(c.x + r * 0.06f, c.y + shadowOffset)
    )

    // 3D Pawn base rim
    drawCircle(
        color = palette.dark,
        radius = r,
        center = Offset(c.x, c.y + r * 0.08f)
    )

    // Main glossy spherical body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.light, palette.base, palette.dark),
            center = Offset(c.x - r * 0.28f, c.y - r * 0.28f),
            radius = r * 1.4f
        ),
        radius = r * 0.92f,
        center = c
    )

    // White inner collar ring
    drawCircle(
        color = Color.White.copy(alpha = 0.82f),
        radius = r * 0.56f,
        center = c,
        style = Stroke(width = r * 0.14f)
    )

    // Inner crown dot
    drawCircle(
        color = palette.dark,
        radius = r * 0.32f,
        center = c
    )

    // Glossy specular shine dot
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = r * 0.16f,
        center = Offset(c.x - r * 0.26f, c.y - r * 0.28f)
    )
}

private fun DrawScope.drawStarEmblem(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 5
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * PI / points) - PI / 2.0
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = outerRadius * 0.15f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
    drawPath(path = path, color = color)
}
