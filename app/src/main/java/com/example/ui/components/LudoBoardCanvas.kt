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
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoExtendedColors
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.AnimatedTokenOverride
import com.example.viewmodel.BaseDeployEffect
import com.example.viewmodel.CaptureBurstEffect
import com.example.viewmodel.HomeFinishEffect
import com.example.viewmodel.SafeLandingEffect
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
    baseDeployEffect: BaseDeployEffect? = null,
    safeLandingEffect: SafeLandingEffect? = null,
    homeFinishEffect: HomeFinishEffect? = null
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
            captureAnim.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    val safeAnim = remember { Animatable(0f) }
    LaunchedEffect(safeLandingEffect?.key) {
        if (safeLandingEffect != null) {
            safeAnim.snapTo(0f)
            safeAnim.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
    }

    val homeAnim = remember { Animatable(0f) }
    LaunchedEffect(homeFinishEffect?.key) {
        if (homeFinishEffect != null) {
            homeAnim.snapTo(0f)
            homeAnim.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
    }

    val latestState by rememberUpdatedState(gameState)
    val latestAnimatedToken by rememberUpdatedState(animatedToken)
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
                    if (latestAnimatedToken != null ||
                        !state.currentPlayer.isHuman ||
                        state.turnPhase != TurnPhase.AWAITING_TOKEN_SELECTION ||
                        state.isPaused ||
                        state.winner != null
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
                        !it.isFinished && it.id in state.validTokenIds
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

        // 1. Layered 3D Physical Board Slab, Beveled Wood Frame & Brass Corner Studs
        drawRoundRect(
            color = themeColors.boardRimShadow,
            topLeft = Offset(boardLeft + boardSize * 0.008f, boardTop + boardSize * 0.024f),
            size = Size(boardSize, boardSize),
            cornerRadius = CornerRadius(boardSize * 0.064f)
        )
        drawRoundRect(
            color = themeColors.boardFrameDark.copy(alpha = 0.92f),
            topLeft = Offset(boardLeft, boardTop + boardSize * 0.012f),
            size = Size(boardSize, boardSize * 0.990f),
            cornerRadius = CornerRadius(boardSize * 0.058f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    themeColors.boardFrameLight,
                    themeColors.boardFrameMid,
                    themeColors.boardFrameDark
                ),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardSize, boardSize * 0.986f),
            cornerRadius = CornerRadius(boardSize * 0.056f)
        )
        // Top-left bevel highlight on outer cabinet
        drawRoundRect(
            color = Color.White.copy(alpha = 0.20f),
            topLeft = Offset(boardLeft + 2f, boardTop + 2f),
            size = Size(boardSize - 4f, boardSize * 0.986f - 4f),
            cornerRadius = CornerRadius(boardSize * 0.054f),
            style = Stroke(width = cell * 0.055f)
        )
        // Brushed inner inlay rim matching active board theme
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    themeColors.boardInlayAccent,
                    themeColors.boardInlayAccentDark,
                    themeColors.boardInlayAccent
                ),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft + framePad * 0.42f, boardTop + framePad * 0.42f),
            size = Size(boardSize - framePad * 0.84f, boardSize * 0.986f - framePad * 0.84f),
            cornerRadius = CornerRadius(boardSize * 0.044f),
            style = Stroke(width = cell * 0.07f)
        )

        // Metallic corner rivets on board bezel
        val rivetOffset = framePad * 0.56f
        val rivetRadius = cell * 0.14f
        listOf(
            Offset(boardLeft + rivetOffset, boardTop + rivetOffset),
            Offset(boardLeft + boardSize - rivetOffset, boardTop + rivetOffset),
            Offset(boardLeft + rivetOffset, boardTop + boardSize * 0.986f - rivetOffset),
            Offset(boardLeft + boardSize - rivetOffset, boardTop + boardSize * 0.986f - rivetOffset)
        ).forEach { center ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        themeColors.boardInlayAccent,
                        themeColors.boardInlayAccentDark
                    ),
                    center = Offset(center.x - rivetRadius * 0.25f, center.y - rivetRadius * 0.25f),
                    radius = rivetRadius * 1.4f
                ),
                radius = rivetRadius,
                center = center
            )
        }

        // 2. Recessed Theme-Tinted Playing Surface & Subtle Grout Backdrop
        drawRoundRect(
            color = themeColors.boardSurface,
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f)
        )
        drawRoundRect(
            color = themeColors.boardTileBorder.copy(alpha = 0.55f),
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f),
            style = Stroke(width = cell * 0.06f)
        )

        // 3. 52 Outer Track Tactile Ceramic Tiles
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
                startColor != null -> themeColors.inactiveBaseFill
                isStarSafe -> themeColors.boardStarTint
                trackIdx % 2 == 0 -> themeColors.boardSurfaceHighlight
                else -> themeColors.boardTileAlt
            }

            drawTrackCell(
                topLeft = cellTopLeft,
                cellSize = cell,
                fillColor = fillColor,
                accentLight = if (isActiveStart) startColor.palette().light else null,
                accentDark = if (isActiveStart) startColor.palette().dark else null,
                isStarSafe = isStarSafe,
                startColor = if (isActiveStart) startColor else null,
                themeColors = themeColors
            )
        }

        // 4. Stepped-Luminous Home Stretch Lanes (5 sculpted cells per arm)
        LudoBoardGeometry.HOME_STRETCH_COORDS.forEach { (color, coords) ->
            val isActive = color in gameState.activeColors
            val palette = color.palette()
            coords.forEachIndexed { idx, coord ->
                val fill = when {
                    !isActive -> themeColors.inactiveBaseFill
                    idx == coords.lastIndex -> palette.light
                    idx % 2 == 1 -> palette.base.copy(alpha = 0.90f)
                    else -> palette.base
                }
                drawTrackCell(
                    topLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell),
                    cellSize = cell,
                    fillColor = fill,
                    accentLight = if (isActive) palette.light else null,
                    accentDark = if (isActive) palette.dark else null,
                    isStarSafe = false,
                    startColor = null,
                    homeArrowColor = if (isActive) color else null,
                    themeColors = themeColors
                )
            }
        }

        // 5. Raised 3D Corner Home Bases (6x6 each)
        drawHomeBase(origin, cell, PlayerColor.GREEN, 0, 0, gameState, themeColors, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.YELLOW, 9, 0, gameState, themeColors, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.BLUE, 9, 9, gameState, themeColors, pulseProgress)
        drawHomeBase(origin, cell, PlayerColor.RED, 0, 9, gameState, themeColors, pulseProgress)

        // 6. Faceted 3D Pyramid Central 3x3 Finishing Area
        drawCenterHomeArea(origin, cell, gameState.activeColors, themeColors)

        // 7. Token Placement with Smart Clustering & 3D Glossy Pawn Rendering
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
            animatedToken == null &&
            gameState.winner == null &&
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
                    token.isInBase -> 0.44f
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
                y = origin.y + animatedToken.point.y * cell - animatedToken.hopElevation * cell * 0.54f
            )
            val tokenObj = allTokens.firstOrNull {
                it.color == animatedToken.color && it.id == animatedToken.tokenId
            } ?: TokenState(animatedToken.tokenId, animatedToken.color, 0)
            renderedList.add(
                RenderedToken(
                    token = tokenObj,
                    center = animCenter,
                    baseRadius = cell * (0.42f + animatedToken.hopElevation * 0.09f),
                    isSelectable = false,
                    hopElevation = animatedToken.hopElevation
                )
            )
        }

        val sortedTokens = renderedList.sortedWith(
            compareBy<RenderedToken> { it.isSelectable }
                .thenBy { it.hopElevation > 0f }
                .thenBy { it.center.y }
        )

        sortedTokens.forEach { item ->
            draw3dToken(
                rendered = item,
                pulseProgress = pulseProgress
            )
        }

        // 8. Base Deploy Golden Ring Effect
        if (baseDeployEffect != null) {
            val progress = deployAnim.value
            val center = Offset(
                x = origin.x + baseDeployEffect.point.x * cell,
                y = origin.y + baseDeployEffect.point.y * cell
            )
            val palette = baseDeployEffect.color.palette()
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(
                color = GoldAccent.copy(alpha = alpha * 0.90f),
                radius = cell * (0.45f + progress * 0.80f),
                center = center,
                style = Stroke(width = cell * (0.14f * (1f - progress * 0.45f)))
            )
            drawCircle(
                color = palette.light.copy(alpha = alpha * 0.48f),
                radius = cell * (0.35f + progress * 0.52f),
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
                color = GoldAccent.copy(alpha = alpha * 0.88f),
                radius = cell * (0.55f + progress * 0.70f),
                center = burstCenter,
                style = Stroke(width = cell * 0.14f)
            )
            drawCircle(
                color = captureBurst.capturedColor.palette().light.copy(alpha = alpha * 0.58f),
                radius = cell * (0.36f + progress * 0.36f),
                center = burstCenter
            )
            for (i in 0 until 8) {
                val angle = (2.0 * PI * i / 8.0)
                val dist = cell * (0.45f + progress * 0.72f)
                drawCircle(
                    color = GoldAccent.copy(alpha = alpha),
                    radius = cell * 0.085f,
                    center = Offset(
                        x = burstCenter.x + (cos(angle) * dist).toFloat(),
                        y = burstCenter.y + (sin(angle) * dist).toFloat()
                    )
                )
            }
        }

        // 10. Safe Cell / Home-Stretch Shield Shimmer Effect
        if (safeLandingEffect != null) {
            val progress = safeAnim.value
            val safeCenter = Offset(
                x = origin.x + safeLandingEffect.point.x * cell,
                y = origin.y + safeLandingEffect.point.y * cell
            )
            val alpha = (1f - progress).coerceIn(0f, 1f)
            val ringColor = if (safeLandingEffect.isHomeStretch) {
                safeLandingEffect.color.palette().light
            } else {
                themeColors.boardStarIcon
            }
            drawCircle(
                color = ringColor.copy(alpha = alpha * 0.85f),
                radius = cell * (0.38f + progress * 0.62f),
                center = safeCenter,
                style = Stroke(width = cell * 0.11f)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.42f),
                radius = cell * (0.28f + progress * 0.34f),
                center = safeCenter
            )
        }

        // 11. Token Finished Home Crown Celebration Burst
        if (homeFinishEffect != null) {
            val progress = homeAnim.value
            val finishCenter = Offset(
                x = origin.x + homeFinishEffect.point.x * cell,
                y = origin.y + homeFinishEffect.point.y * cell
            )
            val alpha = (1f - progress * 0.8f).coerceIn(0f, 1f)
            val palette = homeFinishEffect.color.palette()
            drawCircle(
                color = GoldAccent.copy(alpha = alpha * 0.92f),
                radius = cell * (0.42f + progress * 0.95f),
                center = finishCenter,
                style = Stroke(width = cell * 0.14f)
            )
            drawCircle(
                color = palette.light.copy(alpha = alpha * 0.50f),
                radius = cell * (0.34f + progress * 0.56f),
                center = finishCenter
            )
            for (i in 0 until 6) {
                val angle = (2.0 * PI * i / 6.0) + progress * 0.8
                val dist = cell * (0.35f + progress * 0.85f)
                drawStarEmblem(
                    center = Offset(
                        x = finishCenter.x + (cos(angle) * dist).toFloat(),
                        y = finishCenter.y + (sin(angle) * dist).toFloat()
                    ),
                    outerRadius = cell * 0.14f * (1f - progress * 0.35f),
                    innerRadius = cell * 0.06f * (1f - progress * 0.35f),
                    color = GoldAccent.copy(alpha = alpha)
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
    accentLight: Color?,
    accentDark: Color?,
    isStarSafe: Boolean,
    startColor: PlayerColor?,
    homeArrowColor: PlayerColor? = null,
    themeColors: LudoExtendedColors
) {
    val inset = cellSize * 0.032f
    val tileTopLeft = Offset(topLeft.x + inset, topLeft.y + inset)
    val tileSize = Size(cellSize - inset * 2f, cellSize - inset * 2f)
    val radius = CornerRadius(cellSize * 0.14f)

    // Subtle tile drop depth
    drawRoundRect(
        color = (accentDark ?: themeColors.boardTileBorder).copy(alpha = 0.28f),
        topLeft = Offset(tileTopLeft.x, tileTopLeft.y + cellSize * 0.03f),
        size = tileSize,
        cornerRadius = radius
    )

    // Main ceramic tile body
    if (accentLight != null && accentDark != null) {
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(accentLight.copy(alpha = 0.92f), fillColor, accentDark.copy(alpha = 0.92f)),
                start = tileTopLeft,
                end = Offset(tileTopLeft.x + tileSize.width, tileTopLeft.y + tileSize.height)
            ),
            topLeft = tileTopLeft,
            size = tileSize,
            cornerRadius = radius
        )
    } else {
        drawRoundRect(
            color = fillColor,
            topLeft = tileTopLeft,
            size = tileSize,
            cornerRadius = radius
        )
    }

    // Glossy top bevel highlight
    drawRoundRect(
        color = Color.White.copy(alpha = if (accentLight != null) 0.34f else 0.72f),
        topLeft = tileTopLeft,
        size = Size(tileSize.width, tileSize.height * 0.45f),
        cornerRadius = radius
    )

    // Crisp outer tile border
    drawRoundRect(
        color = (accentDark ?: themeColors.boardTileBorder).copy(alpha = if (accentDark != null) 0.55f else 0.85f),
        topLeft = tileTopLeft,
        size = tileSize,
        cornerRadius = radius,
        style = Stroke(width = cellSize * 0.032f)
    )

    val center = Offset(topLeft.x + cellSize / 2f, topLeft.y + cellSize / 2f)
    if (isStarSafe) {
        drawCircle(
            color = themeColors.boardStarIcon.copy(alpha = 0.18f),
            radius = cellSize * 0.36f,
            center = center
        )
        drawCircle(
            color = themeColors.boardStarIcon.copy(alpha = 0.42f),
            radius = cellSize * 0.36f,
            center = center,
            style = Stroke(width = cellSize * 0.032f)
        )
        drawStarEmblem(
            center = center,
            outerRadius = cellSize * 0.30f,
            innerRadius = cellSize * 0.135f,
            color = themeColors.boardStarIcon
        )
    } else if (startColor != null) {
        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = cellSize * 0.36f,
            center = center
        )
        // Directional start chevron pointing along clockwise path
        val angleDeg = when (startColor) {
            PlayerColor.RED -> 270f
            PlayerColor.GREEN -> 0f
            PlayerColor.YELLOW -> 90f
            PlayerColor.BLUE -> 180f
        }
        drawDirectionalChevron(
            center = center,
            radius = cellSize * 0.24f,
            angleDeg = angleDeg,
            color = Color.White.copy(alpha = 0.96f)
        )
    } else if (homeArrowColor != null) {
        val angleDeg = when (homeArrowColor) {
            PlayerColor.RED -> 270f
            PlayerColor.GREEN -> 0f
            PlayerColor.YELLOW -> 90f
            PlayerColor.BLUE -> 180f
        }
        drawDirectionalChevron(
            center = center,
            radius = cellSize * 0.16f,
            angleDeg = angleDeg,
            color = Color.White.copy(alpha = 0.48f)
        )
    }
}

private fun DrawScope.drawDirectionalChevron(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color
) {
    val rad = angleDeg * (PI / 180.0)
    fun rot(dx: Float, dy: Float): Offset {
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Offset(center.x + dx * c - dy * s, center.y + dx * s + dy * c)
    }
    val path = Path().apply {
        val tip = rot(radius, 0f)
        val topWing = rot(-radius * 0.55f, -radius * 0.85f)
        val innerNotch = rot(-radius * 0.18f, 0f)
        val botWing = rot(-radius * 0.55f, radius * 0.85f)
        moveTo(tip.x, tip.y)
        lineTo(topWing.x, topWing.y)
        lineTo(innerNotch.x, innerNotch.y)
        lineTo(botWing.x, botWing.y)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawHomeBase(
    origin: Offset,
    cell: Float,
    color: PlayerColor,
    startCol: Int,
    startRow: Int,
    gameState: LudoGameState,
    themeColors: LudoExtendedColors,
    pulseProgress: Float
) {
    val isActive = color in gameState.activeColors
    val isCurrentTurn = isActive && gameState.currentPlayer.color == color
    val palette = color.palette()
    val baseLeft = origin.x + startCol * cell
    val baseTop = origin.y + startRow * cell
    val baseSize = 6f * cell
    val inactiveFill = themeColors.inactiveBaseFill
    val inactiveInner = themeColors.inactiveBaseInner

    // Raised 3D base drop shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(baseLeft + cell * 0.05f, baseTop + cell * 0.11f),
        size = Size(baseSize - cell * 0.05f, baseSize - cell * 0.04f),
        cornerRadius = CornerRadius(cell * 0.46f)
    )

    // Outer sculpted colored pedestal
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
        cornerRadius = CornerRadius(cell * 0.46f)
    )

    // Top-left rim highlight
    drawRoundRect(
        color = Color.White.copy(alpha = if (isActive) 0.34f else 0.14f),
        topLeft = Offset(baseLeft + cell * 0.06f, baseTop + cell * 0.06f),
        size = Size(baseSize - cell * 0.12f, baseSize - cell * 0.12f),
        cornerRadius = CornerRadius(cell * 0.42f),
        style = Stroke(width = cell * 0.055f)
    )

    // Active turn pulsing theme accent halo
    if (isCurrentTurn) {
        drawRoundRect(
            color = themeColors.boardInlayAccent.copy(alpha = 0.78f + 0.22f * pulseProgress),
            topLeft = Offset(baseLeft + cell * 0.08f, baseTop + cell * 0.08f),
            size = Size(baseSize - cell * 0.16f, baseSize - cell * 0.16f),
            cornerRadius = CornerRadius(cell * 0.40f),
            style = Stroke(width = cell * (0.15f + 0.06f * pulseProgress))
        )
    }

    // Inner recessed pearl-ivory yard tray
    val inset = cell * 0.88f
    val innerFill = if (isActive) themeColors.boardSurfaceHighlight else inactiveInner
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = Offset(baseLeft + inset + cell * 0.04f, baseTop + inset + cell * 0.06f),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.56f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(innerFill, innerFill.copy(alpha = 0.94f)),
            start = Offset(baseLeft + inset, baseTop + inset),
            end = Offset(baseLeft + baseSize - inset, baseTop + baseSize - inset)
        ),
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.56f)
    )
    drawRoundRect(
        color = if (isActive) palette.dark.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.10f),
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.56f),
        style = Stroke(width = cell * 0.075f)
    )

    // 4 sculpted 3D concave token sockets
    val slots = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(color)
    slots.forEach { slot ->
        val slotCenter = Offset(origin.x + slot.x * cell, origin.y + slot.y * cell)
        val socketRadius = cell * 0.62f
        // Outer recessed well shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isActive) {
                    listOf(palette.dark.copy(alpha = 0.24f), palette.base.copy(alpha = 0.14f), Color.Transparent)
                } else {
                    listOf(Color.Black.copy(alpha = 0.12f), Color.Black.copy(alpha = 0.05f))
                },
                center = Offset(slotCenter.x + socketRadius * 0.12f, slotCenter.y + socketRadius * 0.16f),
                radius = socketRadius * 1.1f
            ),
            radius = socketRadius,
            center = slotCenter
        )
        drawCircle(
            color = if (isActive) palette.base else Color(0xFFA7A093),
            radius = socketRadius,
            center = slotCenter,
            style = Stroke(width = cell * 0.075f)
        )
        drawCircle(
            color = Color.White.copy(alpha = if (isActive) 0.68f else 0.25f),
            radius = socketRadius * 0.85f,
            center = slotCenter,
            style = Stroke(width = cell * 0.032f)
        )
        drawCircle(
            color = if (isActive) palette.base.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.08f),
            radius = socketRadius * 0.20f,
            center = slotCenter
        )
    }
}

private fun DrawScope.drawCenterHomeArea(
    origin: Offset,
    cell: Float,
    activeColors: Set<PlayerColor>,
    themeColors: LudoExtendedColors
) {
    val left = origin.x + 6f * cell
    val top = origin.y + 6f * cell
    val right = origin.x + 9f * cell
    val bottom = origin.y + 9f * cell
    val cx = origin.x + 7.5f * cell
    val cy = origin.y + 7.5f * cell
    val inactiveFill = themeColors.inactiveBaseFill

    fun drawFacetTriangle(
        color: PlayerColor,
        v1: Offset,
        v2: Offset
    ) {
        val midEdge = Offset((v1.x + v2.x) / 2f, (v1.y + v2.y) / 2f)
        val c1: Color
        val c2: Color
        if (color in activeColors) {
            val pal = color.palette()
            c1 = pal.light
            c2 = pal.base
        } else {
            c1 = inactiveFill
            c2 = inactiveFill.copy(alpha = 0.84f)
        }
        drawPath(
            path = Path().apply { moveTo(v1.x, v1.y); lineTo(midEdge.x, midEdge.y); lineTo(cx, cy); close() },
            color = c1
        )
        drawPath(
            path = Path().apply { moveTo(midEdge.x, midEdge.y); lineTo(v2.x, v2.y); lineTo(cx, cy); close() },
            color = c2
        )
    }

    // 3D faceted pyramid triangles
    drawFacetTriangle(PlayerColor.GREEN, Offset(left, top), Offset(left, bottom))
    drawFacetTriangle(PlayerColor.YELLOW, Offset(left, top), Offset(right, top))
    drawFacetTriangle(PlayerColor.BLUE, Offset(right, top), Offset(right, bottom))
    drawFacetTriangle(PlayerColor.RED, Offset(left, bottom), Offset(right, bottom))

    // Crisp beveled diagonal cross ribs
    drawLine(Color.White.copy(alpha = 0.90f), Offset(left, top), Offset(right, bottom), strokeWidth = cell * 0.07f)
    drawLine(Color.White.copy(alpha = 0.90f), Offset(right, top), Offset(left, bottom), strokeWidth = cell * 0.07f)
    drawRect(
        color = themeColors.boardFrameDark,
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = cell * 0.09f)
    )

    // Layered 3D Crown Medallion matching active board theme
    drawCircle(
        color = Color.Black.copy(alpha = 0.38f),
        radius = cell * 0.44f,
        center = Offset(cx, cy + cell * 0.05f)
    )
    drawCircle(
        color = themeColors.boardFrameDark,
        radius = cell * 0.42f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, themeColors.boardInlayAccent, themeColors.boardInlayAccentDark),
            center = Offset(cx - cell * 0.10f, cy - cell * 0.10f),
            radius = cell * 0.44f
        ),
        radius = cell * 0.34f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = cell * 0.30f,
        center = Offset(cx, cy),
        style = Stroke(width = cell * 0.03f)
    )
    drawStarEmblem(
        center = Offset(cx, cy),
        outerRadius = cell * 0.21f,
        innerRadius = cell * 0.095f,
        color = themeColors.boardFrameDark
    )
}

private fun boostTokenTone(color: Color, lift: Float): Color = Color(
    red = (color.red + (1f - color.red) * lift).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * lift).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * lift).coerceIn(0f, 1f),
    alpha = 1f
)

private fun buildLocationPinPath(
    headCenter: Offset,
    headRadius: Float,
    tipY: Float
): Path {
    val d = (tipY - headCenter.y).coerceAtLeast(headRadius * 1.08f)
    val sinAlpha = (headRadius / d).coerceIn(0.15f, 0.96f)
    val cosAlpha = kotlin.math.sqrt((1f - sinAlpha * sinAlpha).coerceAtLeast(0f))
    val alphaDeg = Math.toDegrees(kotlin.math.asin(sinAlpha.toDouble())).toFloat()

    val leftTanX = headCenter.x - headRadius * cosAlpha
    val leftTanY = headCenter.y + headRadius * sinAlpha
    val waistY = headCenter.y + d * 0.64f
    val waistHalfW = headRadius * 0.34f
    val arcRect = androidx.compose.ui.geometry.Rect(
        left = headCenter.x - headRadius,
        top = headCenter.y - headRadius,
        right = headCenter.x + headRadius,
        bottom = headCenter.y + headRadius
    )

    return Path().apply {
        moveTo(headCenter.x, tipY)
        // Smooth concave left flank sweeping up to left tangent of circular head
        cubicTo(
            headCenter.x - waistHalfW * 0.42f, tipY - d * 0.14f,
            headCenter.x - headRadius * 0.88f, waistY,
            leftTanX, leftTanY
        )
        // Perfectly round upper dome arc (SW -> W -> N -> E -> SE clockwise)
        arcTo(
            rect = arcRect,
            startAngleDegrees = 180f - alphaDeg,
            sweepAngleDegrees = 180f + 2f * alphaDeg,
            forceMoveTo = false
        )
        // Smooth concave right flank returning gracefully to the pin tip
        cubicTo(
            headCenter.x + headRadius * 0.88f, waistY,
            headCenter.x + waistHalfW * 0.42f, tipY - d * 0.14f,
            headCenter.x, tipY
        )
        close()
    }
}

private fun DrawScope.draw3dToken(
    rendered: RenderedToken,
    pulseProgress: Float
) {
    val palette = rendered.token.color.palette()
    val r = rendered.baseRadius
    val c = rendered.center
    val hop = rendered.hopElevation.coerceIn(0f, 1.3f)

    // Balanced proportions anchored cleanly inside each board cell & home-base socket
    val baseCenter = Offset(c.x, c.y + r * 0.30f)
    val baseRx = r * 0.86f
    val baseRy = r * 0.50f
    val baseDepth = r * 0.18f
    val headR = r * 0.68f
    val headCenter = Offset(c.x, c.y - r * 0.56f)
    val tipY = baseCenter.y - r * 0.01f

    // 1. Selectable pulsing golden halo around the circular colored base
    if (rendered.isSelectable) {
        val haloScale = 1.24f + 0.28f * pulseProgress
        val haloW = baseRx * 2f * haloScale
        val haloH = (baseRy * 2f + baseDepth) * haloScale
        drawOval(
            color = GoldAccent.copy(alpha = 0.96f - 0.32f * pulseProgress),
            topLeft = Offset(baseCenter.x - haloW / 2f, baseCenter.y + baseDepth * 0.35f - haloH / 2f),
            size = Size(haloW, haloH),
            style = Stroke(width = r * 0.20f)
        )
        val innerHaloW = baseRx * 2.18f
        val innerHaloH = (baseRy * 2f + baseDepth) * 1.16f
        drawOval(
            color = Color.White.copy(alpha = 0.50f),
            topLeft = Offset(baseCenter.x - innerHaloW / 2f, baseCenter.y + baseDepth * 0.30f - innerHaloH / 2f),
            size = Size(innerHaloW, innerHaloH)
        )
    }

    // 2. Subtle two-layer grounded 3D shadow underneath the token (responds to hop elevation)
    val shadowShiftY = baseDepth + r * (0.14f + hop * 0.50f)
    val outerShadowW = baseRx * (2.34f - hop * 0.22f)
    val outerShadowH = baseRy * (2.28f - hop * 0.18f)
    drawOval(
        color = Color.Black.copy(alpha = (0.24f - hop * 0.07f).coerceAtLeast(0.06f)),
        topLeft = Offset(baseCenter.x - outerShadowW / 2f + r * 0.07f, baseCenter.y + shadowShiftY - outerShadowH / 2f),
        size = Size(outerShadowW, outerShadowH)
    )
    val coreShadowW = baseRx * (2.02f - hop * 0.26f)
    val coreShadowH = baseRy * (1.88f - hop * 0.22f)
    drawOval(
        color = Color.Black.copy(alpha = (0.40f - hop * 0.12f).coerceAtLeast(0.11f)),
        topLeft = Offset(baseCenter.x - coreShadowW / 2f + r * 0.04f, baseCenter.y + shadowShiftY * 0.86f - coreShadowH / 2f),
        size = Size(coreShadowW, coreShadowH)
    )

    // 3. Player-colored 3D circular pedestal base
    val darkOutline = Color(0xFF0F172A)
    val vibrantBase = boostTokenTone(palette.base, 0.14f)
    val brightBase = boostTokenTone(palette.light, 0.36f)
    val deepBase = palette.dark

    // Lower skirt thickness of circular colored base
    val skirtOutlineTopLeft = Offset(baseCenter.x - baseRx - r * 0.05f, baseCenter.y + baseDepth - baseRy - r * 0.03f)
    val skirtOutlineSize = Size((baseRx + r * 0.05f) * 2f, (baseRy + r * 0.03f) * 2f)
    drawOval(
        color = darkOutline.copy(alpha = 0.82f),
        topLeft = skirtOutlineTopLeft,
        size = skirtOutlineSize
    )
    drawOval(
        brush = Brush.horizontalGradient(
            colors = listOf(deepBase, palette.base, deepBase),
            startX = baseCenter.x - baseRx,
            endX = baseCenter.x + baseRx
        ),
        topLeft = Offset(baseCenter.x - baseRx, baseCenter.y + baseDepth - baseRy),
        size = Size(baseRx * 2f, baseRy * 2f)
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(deepBase, vibrantBase, deepBase),
            startX = baseCenter.x - baseRx,
            endX = baseCenter.x + baseRx
        ),
        topLeft = Offset(baseCenter.x - baseRx, baseCenter.y),
        size = Size(baseRx * 2f, baseDepth)
    )
    // Crisp side edge outlines on cylindrical base skirt
    drawLine(
        color = darkOutline.copy(alpha = 0.78f),
        start = Offset(baseCenter.x - baseRx, baseCenter.y),
        end = Offset(baseCenter.x - baseRx, baseCenter.y + baseDepth),
        strokeWidth = r * 0.06f
    )
    drawLine(
        color = darkOutline.copy(alpha = 0.78f),
        start = Offset(baseCenter.x + baseRx, baseCenter.y),
        end = Offset(baseCenter.x + baseRx, baseCenter.y + baseDepth),
        strokeWidth = r * 0.06f
    )

    // Top glossy surface of circular colored base
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(brightBase, vibrantBase, palette.base, deepBase),
            center = Offset(baseCenter.x - baseRx * 0.25f, baseCenter.y - baseRy * 0.30f),
            radius = baseRx * 1.42f
        ),
        topLeft = Offset(baseCenter.x - baseRx, baseCenter.y - baseRy),
        size = Size(baseRx * 2f, baseRy * 2f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.56f),
        topLeft = Offset(baseCenter.x - baseRx * 0.86f, baseCenter.y - baseRy * 0.82f),
        size = Size(baseRx * 1.72f, baseRy * 1.64f),
        style = Stroke(width = r * 0.045f)
    )
    drawOval(
        color = darkOutline.copy(alpha = 0.76f),
        topLeft = Offset(baseCenter.x - baseRx, baseCenter.y - baseRy),
        size = Size(baseRx * 2f, baseRy * 2f),
        style = Stroke(width = r * 0.065f)
    )

    // Subtle grounded contact shadow right beneath the pin tip on the colored base
    drawOval(
        color = Color.Black.copy(alpha = 0.36f),
        topLeft = Offset(baseCenter.x - baseRx * 0.38f, tipY - baseRy * 0.26f),
        size = Size(baseRx * 0.76f, baseRy * 0.56f)
    )

    // 4. Rounded Location-Pin / Pawn-Shaped Upper Body (glossy white / silver finish)
    val pinPath = buildLocationPinPath(
        headCenter = headCenter,
        headRadius = headR,
        tipY = tipY
    )

    // Subtle drop shadow directly cast from pin body toward lower-right
    drawPath(
        path = pinPath,
        color = darkOutline.copy(alpha = 0.24f),
        style = Stroke(width = r * 0.14f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )

    // Clean glossy metallic white-to-silver body gradient
    drawPath(
        path = pinPath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF6F8FC),
                Color(0xFFDDE4EE),
                Color(0xFFAAB7C8)
            ),
            center = Offset(headCenter.x - headR * 0.34f, headCenter.y - headR * 0.36f),
            radius = headR * 2.55f
        )
    )

    // Subtle glossy silver rim shading on right lower contour for 3D cylindrical volume
    drawPath(
        path = pinPath,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f),
                Color.Transparent,
                Color(0xFF64748B).copy(alpha = 0.34f)
            ),
            start = Offset(headCenter.x - headR * 0.85f, headCenter.y - headR * 0.70f),
            end = Offset(headCenter.x + headR * 0.90f, tipY)
        )
    )

    // Crisp dark contrasting outline around the full location-pin silhouette
    drawPath(
        path = pinPath,
        color = darkOutline.copy(alpha = 0.86f),
        style = Stroke(
            width = r * 0.085f,
            join = StrokeJoin.Round,
            cap = StrokeCap.Round
        )
    )

    // Inner bright porcelain highlight ring along upper-left edge of pin head
    drawArc(
        color = Color.White.copy(alpha = 0.92f),
        startAngle = 195f,
        sweepAngle = 82f,
        useCenter = false,
        topLeft = Offset(headCenter.x - headR * 0.83f, headCenter.y - headR * 0.83f),
        size = Size(headR * 1.66f, headR * 1.66f),
        style = Stroke(width = r * 0.075f, cap = StrokeCap.Round)
    )

    // 5. Prominent Player-Colored Circular Center Dome inside the white/silver pin head
    val coreR = headR * 0.64f
    val coreHighlight = boostTokenTone(palette.light, 0.48f)
    val coreMid = boostTokenTone(palette.base, 0.14f)

    // Outer recessed bevel ring framing the colored center
    drawCircle(
        color = Color(0xFF64748B).copy(alpha = 0.50f),
        radius = coreR + r * 0.06f,
        center = Offset(headCenter.x, headCenter.y + r * 0.015f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = coreR + r * 0.025f,
        center = headCenter
    )

    // Player-colored glossy jewel center
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreHighlight, coreMid, palette.base, deepBase),
            center = Offset(headCenter.x - coreR * 0.30f, headCenter.y - coreR * 0.32f),
            radius = coreR * 1.56f
        ),
        radius = coreR,
        center = headCenter
    )

    // Lower-right subtle bounce light inside colored dome
    drawCircle(
        color = boostTokenTone(palette.light, 0.30f).copy(alpha = 0.36f),
        radius = coreR * 0.84f,
        center = Offset(headCenter.x + coreR * 0.05f, headCenter.y + coreR * 0.06f),
        style = Stroke(width = coreR * 0.09f)
    )

    // Clean contrasting outline around colored center
    drawCircle(
        color = darkOutline.copy(alpha = 0.52f),
        radius = coreR,
        center = headCenter,
        style = Stroke(width = r * 0.05f)
    )

    // Realistic dual glossy specular reflections on the colored center
    drawArc(
        color = Color.White.copy(alpha = 0.82f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(headCenter.x - coreR * 0.74f, headCenter.y - coreR * 0.74f),
        size = Size(coreR * 1.48f, coreR * 1.48f),
        style = Stroke(width = coreR * 0.14f, cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = coreR * 0.24f,
        center = Offset(headCenter.x - coreR * 0.28f, headCenter.y - coreR * 0.30f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.86f),
        radius = coreR * 0.11f,
        center = Offset(headCenter.x - coreR * 0.06f, headCenter.y - coreR * 0.10f)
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
