package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.game.LudoBoardGeometry
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardCreamHighlight
import com.example.ui.theme.BoardStarIcon
import com.example.ui.theme.BoardStarTint
import com.example.ui.theme.BoardTileAlt
import com.example.ui.theme.BoardTileBorder
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentDark
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.AnimatedTokenOverride
import com.example.viewmodel.BaseDeployEffect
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
    modifier: Modifier = Modifier,
    baseDeployEffect: BaseDeployEffect? = null
) {
    val themeColors = LudoTheme.colors
    val pulseTransition = rememberInfiniteTransition(label = "token_selection_pulse")
    val pulseProgress by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_ring"
    )

    val deployAnim = remember { Animatable(0f) }
    LaunchedEffect(baseDeployEffect?.key) {
        if (baseDeployEffect != null) {
            deployAnim.snapTo(0f)
            deployAnim.animateTo(1f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
        }
    }

    val captureAnim = remember { Animatable(0f) }
    LaunchedEffect(captureBurst?.key) {
        if (captureBurst != null) {
            captureAnim.snapTo(0f)
            captureAnim.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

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

        // 1. Layered 3D Physical Board Slab & Beveled Wood Frame
        drawRoundRect(
            color = themeColors.boardRimShadow,
            topLeft = Offset(boardLeft + boardSize * 0.008f, boardTop + boardSize * 0.022f),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.062f)
        )
        // Lower physical thickness edge
        drawRoundRect(
            color = Color(0xFF23130A),
            topLeft = Offset(boardLeft, boardTop + boardSize * 0.011f),
            size = Size(boardSize, boardSize * 0.992f),
            cornerRadius = CornerRadius(boardSize * 0.058f)
        )
        // Main walnut wood frame with beveled gradient
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(BoardWoodLight, BoardWoodMid, BoardWoodDark),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardSize, boardSize * 0.988f),
            cornerRadius = CornerRadius(boardSize * 0.055f)
        )
        // Top highlight bevel on outer frame
        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset(boardLeft + 2f, boardTop + 2f),
            size = Size(boardSize - 4f, boardSize * 0.988f - 4f),
            cornerRadius = CornerRadius(boardSize * 0.054f),
            style = Stroke(width = cell * 0.05f)
        )
        // Brass inner inlay trim
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(GoldAccent, GoldAccentDark, GoldAccent),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft + framePad * 0.42f, boardTop + framePad * 0.42f),
            size = Size(boardSize - framePad * 0.84f, boardSize * 0.988f - framePad * 0.84f),
            cornerRadius = CornerRadius(boardSize * 0.044f),
            style = Stroke(width = cell * 0.065f)
        )

        // 2. Recessed Ivory Playing Surface
        drawRoundRect(
            color = BoardCream,
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f)
        )

        // 3. 52 Outer Track Cells (3D beveled tiles, distinct safe stars & directional start tiles)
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
            val isStarSafe = trackIdx in LudoBoardGeometry.STAR_SAFE_INDICES
            val fillColor = when {
                isActiveStart -> startColor.palette().base
                startColor != null -> Color(0xFFE7DFCF)
                isStarSafe -> BoardStarTint
                trackIdx % 2 == 0 -> BoardCreamHighlight
                else -> BoardTileAlt
            }

            drawTrackCell(
                topLeft = cellTopLeft,
                cellSize = cell,
                fillColor = fillColor,
                accentDark = startColor?.palette()?.dark,
                isStarSafe = isStarSafe,
                startColor = if (isActiveStart) startColor else null
            )
        }

        // 4. Home Stretch Lanes (5 sculpted colored cells per arm)
        LudoBoardGeometry.HOME_STRETCH_COORDS.forEach { (color, coords) ->
            val isActive = color in gameState.activeColors
            val palette = color.palette()
            coords.forEachIndexed { idx, coord ->
                val fill = if (isActive) {
                    if (idx == coords.lastIndex) palette.light else palette.base
                } else {
                    Color(0xFFE4DDD0)
                }
                drawTrackCell(
                    topLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell),
                    cellSize = cell,
                    fillColor = fill,
                    accentDark = if (isActive) palette.dark else null,
                    isStarSafe = false,
                    startColor = null
                )
            }
        }

        // 5. Raised 3D Corner Home Bases (6x6 each)
        drawHomeBase(origin, cell, PlayerColor.RED, 0, 0, gameState, themeColors.inactiveBaseFill, themeColors.inactiveBaseInner, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.GREEN, 9, 0, gameState, themeColors.inactiveBaseFill, themeColors.inactiveBaseInner, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.YELLOW, 9, 9, gameState, themeColors.inactiveBaseFill, themeColors.inactiveBaseInner, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.BLUE, 0, 9, gameState, themeColors.inactiveBaseFill, themeColors.inactiveBaseInner, pulseProgress)

        // 6. Faceted 3D Central 3x3 Finishing Area
        drawCenterHomeArea(origin, cell, gameState.activeColors, themeColors.inactiveBaseFill)

        // 7. Token Placement with Smart Clustering & 3D Pawn Rendering
        val allTokens = gameState.players.flatMap { it.tokens }
        val nonAnimatedTokens = allTokens.filter { tok ->
            animatedToken == null || !(tok.color == animatedToken.color && tok.id == animatedToken.tokenId)
        }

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
                    token.isInBase -> 0.43f
                    token.isFinished -> 0.28f
                    count > 1 -> 0.31f
                    else -> 0.40f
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

        if (animatedToken != null) {
            val animCenter = Offset(
                x = origin.x + animatedToken.point.x * cell,
                y = origin.y + animatedToken.point.y * cell - animatedToken.hopElevation * cell * 0.52f
            )
            val tokenObj = allTokens.firstOrNull {
                it.color == animatedToken.color && it.id == animatedToken.tokenId
            } ?: TokenState(animatedToken.tokenId, animatedToken.color, 0)
            renderedList.add(
                RenderedToken(
                    token = tokenObj,
                    center = animCenter,
                    baseRadius = cell * (0.42f + animatedToken.hopElevation * 0.08f),
                    isSelectable = false,
                    hopElevation = animatedToken.hopElevation
                )
            )
        }

        val sortedTokens = renderedList.sortedWith(
            compareBy<RenderedToken> { it.isSelectable }.thenBy { it.hopElevation > 0f }
        )

        sortedTokens.forEach { item ->
            draw3dToken(
                rendered = item,
                pulseProgress = pulseProgress
            )
        }

        // 8. Subtle Base Deploy Expansion Effect
        if (baseDeployEffect != null) {
            val progress = deployAnim.value
            val center = Offset(
                x = origin.x + baseDeployEffect.point.x * cell,
                y = origin.y + baseDeployEffect.point.y * cell
            )
            val palette = baseDeployEffect.color.palette()
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(
                color = GoldAccent.copy(alpha = alpha * 0.85f),
                radius = cell * (0.45f + progress * 0.75f),
                center = center,
                style = Stroke(width = cell * (0.14f * (1f - progress * 0.5f)))
            )
            drawCircle(
                color = palette.light.copy(alpha = alpha * 0.45f),
                radius = cell * (0.35f + progress * 0.50f),
                center = center
            )
        }

        // 9. Capture Shockwave Burst Effect
        if (captureBurst != null) {
            val progress = captureAnim.value
            val burstCenter = Offset(
                x = origin.x + captureBurst.point.x * cell,
                y = origin.y + captureBurst.point.y * cell
            )
            val alpha = (1f - progress * 0.7f).coerceIn(0f, 1f)
            drawCircle(
                color = GoldAccent.copy(alpha = alpha * 0.85f),
                radius = cell * (0.55f + progress * 0.65f),
                center = burstCenter,
                style = Stroke(width = cell * 0.14f)
            )
            drawCircle(
                color = captureBurst.capturedColor.palette().light.copy(alpha = alpha * 0.55f),
                radius = cell * (0.36f + progress * 0.34f),
                center = burstCenter
            )
            for (i in 0 until 8) {
                val angle = (2.0 * PI * i / 8.0)
                val dist = cell * (0.45f + progress * 0.68f)
                drawCircle(
                    color = GoldAccent.copy(alpha = alpha),
                    radius = cell * 0.08f,
                    center = Offset(
                        x = burstCenter.x + (cos(angle) * dist).toFloat(),
                        y = burstCenter.y + (sin(angle) * dist).toFloat()
                    )
                )
            }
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
    accentDark: Color?,
    isStarSafe: Boolean,
    startColor: PlayerColor?
) {
    drawRect(
        color = fillColor,
        topLeft = topLeft,
        size = Size(cellSize, cellSize)
    )
    // 3D top/left highlight bevel
    drawLine(
        color = Color.White.copy(alpha = 0.50f),
        start = topLeft,
        end = Offset(topLeft.x + cellSize, topLeft.y),
        strokeWidth = cellSize * 0.055f
    )
    drawLine(
        color = Color.White.copy(alpha = 0.30f),
        start = topLeft,
        end = Offset(topLeft.x, topLeft.y + cellSize),
        strokeWidth = cellSize * 0.045f
    )
    // Subtle bottom inner shadow bevel
    drawLine(
        color = (accentDark ?: Color(0xFF9C8F78)).copy(alpha = 0.28f),
        start = Offset(topLeft.x, topLeft.y + cellSize),
        end = Offset(topLeft.x + cellSize, topLeft.y + cellSize),
        strokeWidth = cellSize * 0.045f
    )
    drawRect(
        color = BoardTileBorder,
        topLeft = topLeft,
        size = Size(cellSize, cellSize),
        style = Stroke(width = cellSize * 0.032f)
    )

    val center = Offset(topLeft.x + cellSize / 2f, topLeft.y + cellSize / 2f)
    if (isStarSafe) {
        drawCircle(
            color = BoardStarIcon.copy(alpha = 0.14f),
            radius = cellSize * 0.38f,
            center = center
        )
        drawStarEmblem(
            center = center,
            outerRadius = cellSize * 0.34f,
            innerRadius = cellSize * 0.15f,
            color = BoardStarIcon
        )
    } else if (startColor != null) {
        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = cellSize * 0.37f,
            center = center
        )
        drawStarEmblem(
            center = center,
            outerRadius = cellSize * 0.28f,
            innerRadius = cellSize * 0.13f,
            color = Color.White.copy(alpha = 0.95f)
        )
    }
}

private fun DrawScope.drawHomeBase(
    origin: Offset,
    cell: Float,
    color: PlayerColor,
    startCol: Int,
    startRow: Int,
    gameState: LudoGameState,
    inactiveFill: Color,
    inactiveInner: Color,
    pulseProgress: Float
) {
    val isActive = color in gameState.activeColors
    val isCurrentTurn = isActive && gameState.currentPlayer.color == color
    val palette = color.palette()
    val baseLeft = origin.x + startCol * cell
    val baseTop = origin.y + startRow * cell
    val baseSize = 6f * cell

    // Raised 3D base drop shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(baseLeft + cell * 0.05f, baseTop + cell * 0.10f),
        size = Size(baseSize - cell * 0.05f, baseSize - cell * 0.04f),
        cornerRadius = CornerRadius(cell * 0.45f)
    )

    // Outer sculpted colored yard pedestal
    drawRoundRect(
        brush = if (isActive) {
            Brush.linearGradient(
                colors = listOf(palette.light, palette.base, palette.dark),
                start = Offset(baseLeft, baseTop),
                end = Offset(baseLeft + baseSize, baseTop + baseSize)
            )
        } else {
            Brush.linearGradient(listOf(inactiveFill, inactiveFill.copy(alpha = 0.85f)))
        },
        topLeft = Offset(baseLeft, baseTop),
        size = Size(baseSize, baseSize),
        cornerRadius = CornerRadius(cell * 0.45f)
    )

    // Top edge specular highlight
    drawRoundRect(
        color = Color.White.copy(alpha = if (isActive) 0.28f else 0.12f),
        topLeft = Offset(baseLeft + cell * 0.06f, baseTop + cell * 0.06f),
        size = Size(baseSize - cell * 0.12f, baseSize - cell * 0.12f),
        cornerRadius = CornerRadius(cell * 0.42f),
        style = Stroke(width = cell * 0.05f)
    )

    // Active turn pulsing golden halo around the active player's base
    if (isCurrentTurn) {
        drawRoundRect(
            color = GoldAccent.copy(alpha = 0.72f + 0.28f * pulseProgress),
            topLeft = Offset(baseLeft + cell * 0.08f, baseTop + cell * 0.08f),
            size = Size(baseSize - cell * 0.16f, baseSize - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.40f),
            style = Stroke(width = cell * (0.14f + 0.06f * pulseProgress))
        )
    }

    // Inner recessed yard well
    val inset = cell * 0.90f
    val innerFill = if (isActive) BoardCreamHighlight else inactiveInner
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(baseLeft + inset + cell * 0.04f, baseTop + inset + cell * 0.06f),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f)
    )
    drawRoundRect(
        color = innerFill,
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f)
    )
    drawRoundRect(
        color = if (isActive) palette.dark.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.10f),
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.55f),
        style = Stroke(width = cell * 0.07f)
    )

    // 4 sculpted 3D recessed token sockets
    val slots = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(color)
    slots.forEach { slot ->
        val slotCenter = Offset(origin.x + slot.x * cell, origin.y + slot.y * cell)
        val socketRadius = cell * 0.60f
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isActive) {
                    listOf(palette.base.copy(alpha = 0.28f), palette.light.copy(alpha = 0.14f))
                } else {
                    listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.04f))
                },
                center = Offset(slotCenter.x - socketRadius * 0.15f, slotCenter.y - socketRadius * 0.15f),
                radius = socketRadius * 1.2f
            ),
            radius = socketRadius,
            center = slotCenter
        )
        drawCircle(
            color = if (isActive) palette.base else Color(0xFFA7A093),
            radius = socketRadius,
            center = slotCenter,
            style = Stroke(width = cell * 0.07f)
        )
        drawCircle(
            color = Color.White.copy(alpha = if (isActive) 0.55f else 0.2f),
            radius = socketRadius * 0.85f,
            center = slotCenter,
            style = Stroke(width = cell * 0.03f)
        )
    }
}

private fun DrawScope.drawCenterHomeArea(
    origin: Offset,
    cell: Float,
    activeColors: Set<PlayerColor>,
    inactiveFill: Color
) {
    val left = origin.x + 6f * cell
    val top = origin.y + 6f * cell
    val right = origin.x + 9f * cell
    val bottom = origin.y + 9f * cell
    val cx = origin.x + 7.5f * cell
    val cy = origin.y + 7.5f * cell

    fun triangleBrush(color: PlayerColor, start: Offset, end: Offset): Brush {
        return if (color in activeColors) {
            val pal = color.palette()
            Brush.linearGradient(
                colors = listOf(pal.base, pal.light, pal.dark),
                start = start,
                end = end
            )
        } else {
            Brush.linearGradient(listOf(inactiveFill, inactiveFill.copy(alpha = 0.85f)))
        }
    }

    // Left (Red)
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(cx, cy); lineTo(left, bottom); close() },
        brush = triangleBrush(PlayerColor.RED, Offset(left, cy), Offset(cx, cy))
    )
    // Top (Green)
    drawPath(
        path = Path().apply { moveTo(left, top); lineTo(right, top); lineTo(cx, cy); close() },
        brush = triangleBrush(PlayerColor.GREEN, Offset(cx, top), Offset(cx, cy))
    )
    // Right (Yellow)
    drawPath(
        path = Path().apply { moveTo(right, top); lineTo(right, bottom); lineTo(cx, cy); close() },
        brush = triangleBrush(PlayerColor.YELLOW, Offset(right, cy), Offset(cx, cy))
    )
    // Bottom (Blue)
    drawPath(
        path = Path().apply { moveTo(left, bottom); lineTo(cx, cy); lineTo(right, bottom); close() },
        brush = triangleBrush(PlayerColor.BLUE, Offset(cx, bottom), Offset(cx, cy))
    )

    // Crisp beveled diagonal borders
    drawLine(Color.White.copy(alpha = 0.88f), Offset(left, top), Offset(right, bottom), strokeWidth = cell * 0.065f)
    drawLine(Color.White.copy(alpha = 0.88f), Offset(right, top), Offset(left, bottom), strokeWidth = cell * 0.065f)
    drawRect(
        color = BoardWoodDark,
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = cell * 0.08f)
    )

    // Layered 3D Golden Medallion in center
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = cell * 0.46f,
        center = Offset(cx, cy + cell * 0.04f)
    )
    drawCircle(
        color = BoardWoodDark,
        radius = cell * 0.44f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF0A8), GoldAccent, GoldAccentDark),
            center = Offset(cx - cell * 0.1f, cy - cell * 0.1f),
            radius = cell * 0.45f
        ),
        radius = cell * 0.36f,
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
        val haloRadius = r * (1.30f + 0.34f * pulseProgress)
        drawCircle(
            color = GoldAccent.copy(alpha = 0.90f - 0.35f * pulseProgress),
            radius = haloRadius,
            center = c,
            style = Stroke(width = r * 0.26f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.36f),
            radius = r * 1.24f,
            center = c
        )
    }

    // Dynamic ground drop shadow (shifts further down while hopping)
    val shadowOffset = r * (0.26f + rendered.hopElevation * 0.45f)
    drawCircle(
        color = Color.Black.copy(alpha = 0.40f - rendered.hopElevation * 0.12f),
        radius = r * (1.03f - rendered.hopElevation * 0.14f),
        center = Offset(c.x + r * 0.06f, c.y + shadowOffset)
    )

    // 3D metallic pedestal rim
    drawCircle(
        color = Color(0xFF1F2433).copy(alpha = 0.35f),
        radius = r * 1.03f,
        center = Offset(c.x, c.y + r * 0.11f)
    )
    drawCircle(
        color = palette.dark,
        radius = r,
        center = Offset(c.x, c.y + r * 0.09f)
    )

    // Sculpted glossy dome body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.light, palette.base, palette.dark),
            center = Offset(c.x - r * 0.28f, c.y - r * 0.28f),
            radius = r * 1.45f
        ),
        radius = r * 0.92f,
        center = c
    )

    // Metallic / Ivory collar ring
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = r * 0.58f,
        center = c,
        style = Stroke(width = r * 0.14f)
    )

    // Jewel center cap
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.base, palette.dark),
            center = Offset(c.x - r * 0.08f, c.y - r * 0.08f),
            radius = r * 0.45f
        ),
        radius = r * 0.34f,
        center = c
    )

    // Specular shine highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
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
