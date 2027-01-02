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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
import com.example.game.BoardOrientation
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
    val shouldPulse = gameState.winner == null && !gameState.isPaused
    val pulseProgressState = if (shouldPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "token_selection_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_ring"
        )
    } else {
        null
    }
    val reusablePinPath = remember { Path() }
    val reusableStarPath = remember { Path() }
    val reusableChevronPath = remember { Path() }
    val reusableTriPath = remember { Path() }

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

    val activeColors = gameState.activeColors
    val currentTurnColor = gameState.currentPlayer.color
    val orientation = resolveLudoBoardOrientation(gameState)

    BoxWithConstraints(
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

                    val tapOrientation = resolveLudoBoardOrientation(state)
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
                        val pt = tapOrientation.rotateBoardPoint(
                            LudoBoardGeometry.getBoardPoint(token.color, token.id, token.progress)
                        )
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
        // Cached static board layer: only recomputes when board size, activeColors, or themeColors change
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val boardSize = minOf(size.width, size.height)
                    val boardLeft = (size.width - boardSize) / 2f
                    val boardTop = (size.height - boardSize) / 2f
                    val framePad = boardSize * 0.032f
                    val innerSize = boardSize - framePad * 2f
                    val origin = Offset(boardLeft + framePad, boardTop + framePad)
                    val cell = innerSize / LudoBoardGeometry.GRID_SIZE
                    val frameBrush = Brush.linearGradient(
                        colors = listOf(
                            themeColors.boardFrameLight,
                            themeColors.boardFrameMid,
                            themeColors.boardFrameDark
                        ),
                        start = Offset(boardLeft, boardTop),
                        end = Offset(boardLeft + boardSize, boardTop + boardSize)
                    )
                    val inlayBrush = Brush.linearGradient(
                        colors = listOf(
                            themeColors.boardInlayAccent,
                            themeColors.boardInlayAccentDark,
                            themeColors.boardInlayAccent
                        ),
                        start = Offset(boardLeft, boardTop),
                        end = Offset(boardLeft + boardSize, boardTop + boardSize)
                    )
                    val rivetOffset = framePad * 0.56f
                    val rivetRadius = cell * 0.14f
                    val rivets = listOf(
                        Offset(boardLeft + rivetOffset, boardTop + rivetOffset),
                        Offset(boardLeft + boardSize - rivetOffset, boardTop + rivetOffset),
                        Offset(boardLeft + rivetOffset, boardTop + boardSize * 0.986f - rivetOffset),
                        Offset(boardLeft + boardSize - rivetOffset, boardTop + boardSize * 0.986f - rivetOffset)
                    )
                    onDrawBehind {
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
                            brush = frameBrush,
                            topLeft = Offset(boardLeft, boardTop),
                            size = Size(boardSize, boardSize * 0.986f),
                            cornerRadius = CornerRadius(boardSize * 0.056f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.20f),
                            topLeft = Offset(boardLeft + 2f, boardTop + 2f),
                            size = Size(boardSize - 4f, boardSize * 0.986f - 4f),
                            cornerRadius = CornerRadius(boardSize * 0.054f),
                            style = Stroke(width = cell * 0.055f)
                        )
                        drawRoundRect(
                            brush = inlayBrush,
                            topLeft = Offset(boardLeft + framePad * 0.42f, boardTop + framePad * 0.42f),
                            size = Size(boardSize - framePad * 0.84f, boardSize * 0.986f - framePad * 0.84f),
                            cornerRadius = CornerRadius(boardSize * 0.044f),
                            style = Stroke(width = cell * 0.07f)
                        )
                        rivets.forEach { center ->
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
                        LudoBoardGeometry.OUTER_TRACK.forEachIndexed { trackIdx, rawCoord ->
                            val coord = orientation.rotateGridCoord(rawCoord)
                            val cellTopLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell)
                            val startColor = when (trackIdx) {
                                PlayerColor.RED.startTrackIndex -> PlayerColor.RED
                                PlayerColor.GREEN.startTrackIndex -> PlayerColor.GREEN
                                PlayerColor.YELLOW.startTrackIndex -> PlayerColor.YELLOW
                                PlayerColor.BLUE.startTrackIndex -> PlayerColor.BLUE
                                else -> null
                            }
                            val isActiveStart = startColor != null && startColor in activeColors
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
                                orientation = orientation,
                                themeColors = themeColors,
                                starPath = reusableStarPath,
                                chevronPath = reusableChevronPath
                            )
                        }

                        // 4. Stepped-Luminous Home Stretch Lanes
                        LudoBoardGeometry.HOME_STRETCH_COORDS.forEach { (color, coords) ->
                            val isActive = color in activeColors
                            val palette = color.palette()
                            coords.forEachIndexed { idx, rawCoord ->
                                val coord = orientation.rotateGridCoord(rawCoord)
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
                                    orientation = orientation,
                                    themeColors = themeColors,
                                    starPath = reusableStarPath,
                                    chevronPath = reusableChevronPath
                                )
                            }
                        }

                        // 5. Raised 3D Corner Home Bases (rotated dynamically by orientation)
                        drawHomeBase(origin, cell, orientation.topLeft, 0, 0, orientation, activeColors, themeColors)
                        drawHomeBase(origin, cell, orientation.topRight, 9, 0, orientation, activeColors, themeColors)
                        drawHomeBase(origin, cell, orientation.bottomRight, 9, 9, orientation, activeColors, themeColors)
                        drawHomeBase(origin, cell, orientation.bottomLeft, 0, 9, orientation, activeColors, themeColors)

                        // 6. Faceted 3D Pyramid Central 3x3 Finishing Area
                        drawCenterHomeArea(origin, cell, orientation, activeColors, themeColors, reusableTriPath, reusableStarPath)
                    }
                }
        )

        // Lightweight dynamic overlay: active home-base pulse border + tokens + transient effects
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pulseProgress = pulseProgressState?.value ?: 0f
            val boardSize = minOf(size.width, size.height)
            val boardLeft = (size.width - boardSize) / 2f
            val boardTop = (size.height - boardSize) / 2f
            val framePad = boardSize * 0.032f
            val innerSize = boardSize - framePad * 2f
            val origin = Offset(boardLeft + framePad, boardTop + framePad)
            val cell = innerSize / LudoBoardGeometry.GRID_SIZE

            // Active turn pulsing theme accent halo on the active player's home base
            if (currentTurnColor in activeColors) {
                val (startCol, startRow) = orientation.homeBaseOrigin(currentTurnColor)
                val baseLeft = origin.x + startCol * cell
                val baseTop = origin.y + startRow * cell
                val baseSize = 6f * cell
                drawRoundRect(
                    color = themeColors.boardInlayAccent.copy(alpha = 0.78f + 0.22f * pulseProgress),
                    topLeft = Offset(baseLeft + cell * 0.08f, baseTop + cell * 0.08f),
                    size = Size(baseSize - cell * 0.16f, baseSize - cell * 0.16f),
                    cornerRadius = CornerRadius(cell * 0.40f),
                    style = Stroke(width = cell * (0.15f + 0.06f * pulseProgress))
                )
            }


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
                val basePt = orientation.rotateBoardPoint(
                    LudoBoardGeometry.getBoardPoint(token.color, token.id, token.progress)
                )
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
            val rotatedAnimPt = orientation.rotateBoardPoint(animatedToken.point)
            val animCenter = Offset(
                x = origin.x + rotatedAnimPt.x * cell,
                y = origin.y + rotatedAnimPt.y * cell - animatedToken.hopElevation * cell * 0.54f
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
                pulseProgress = pulseProgress,
                reusablePinPath = reusablePinPath
            )
        }

        // 8. Base Deploy Golden Ring Effect
        if (baseDeployEffect != null) {
            val progress = deployAnim.value
            val pt = orientation.rotateBoardPoint(baseDeployEffect.point)
            val center = Offset(
                x = origin.x + pt.x * cell,
                y = origin.y + pt.y * cell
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
            val pt = orientation.rotateBoardPoint(captureBurst.point)
            val burstCenter = Offset(
                x = origin.x + pt.x * cell,
                y = origin.y + pt.y * cell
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
            val pt = orientation.rotateBoardPoint(safeLandingEffect.point)
            val safeCenter = Offset(
                x = origin.x + pt.x * cell,
                y = origin.y + pt.y * cell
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
            val pt = orientation.rotateBoardPoint(homeFinishEffect.point)
            val finishCenter = Offset(
                x = origin.x + pt.x * cell,
                y = origin.y + pt.y * cell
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
                    color = GoldAccent.copy(alpha = alpha),
                    reusablePath = reusableStarPath
                )
            }
        }
        }

        // 12. Responsive Player Labels inside Ludo Home Areas:
        //     - Computer mode: Green "Computer 1" (top), Yellow "Computer 2" (top),
        //                      Blue "Computer 3" (bottom), Red "You" (bottom)
        //     - Local Multiplayer mode: "Player 1".."Player 4" inside corresponding Home Areas
        run {
            val boardSizeDp = minOf(maxWidth, maxHeight)
            val boardLeftDp = (maxWidth - boardSizeDp) / 2f
            val boardTopDp = (maxHeight - boardSizeDp) / 2f
            val framePadDp = boardSizeDp * 0.032f
            val innerSizeDp = boardSizeDp - framePadDp * 2f
            val originXDp = boardLeftDp + framePadDp
            val originYDp = boardTopDp + framePadDp
            val cellDp = innerSizeDp / LudoBoardGeometry.GRID_SIZE
            val labelFontSize = (cellDp.value * 0.45f).coerceIn(8.5f, 14f).sp

            data class HomeAreaLabelSpec(
                val color: PlayerColor,
                val startCol: Int,
                val startRow: Int,
                val placeAtBottom: Boolean,
                val labelText: String
            )

            val homeLabelSpecs: List<HomeAreaLabelSpec> = if (gameState.isLocalMultiplayer) {
                gameState.players.mapIndexed { idx, player ->
                    val (startCol, startRow) = orientation.homeBaseOrigin(player.color)
                    val isTop = orientation.isTopHomeBase(player.color)
                    HomeAreaLabelSpec(
                        color = player.color,
                        startCol = startCol,
                        startRow = startRow,
                        placeAtBottom = !isTop,
                        labelText = "Player ${idx + 1}"
                    )
                }
            } else {
                listOfNotNull(
                    orientation.topLeft.takeIf { c -> gameState.players.any { it.color == c && !it.isHuman } }?.let { c ->
                        val (col, row) = orientation.homeBaseOrigin(c)
                        HomeAreaLabelSpec(c, col, row, placeAtBottom = false, labelText = "Computer 1")
                    },
                    orientation.topRight.takeIf { c -> gameState.players.any { it.color == c && !it.isHuman } }?.let { c ->
                        val (col, row) = orientation.homeBaseOrigin(c)
                        HomeAreaLabelSpec(c, col, row, placeAtBottom = false, labelText = "Computer 2")
                    },
                    orientation.bottomRight.takeIf { c -> gameState.players.any { it.color == c && !it.isHuman } }?.let { c ->
                        val (col, row) = orientation.homeBaseOrigin(c)
                        HomeAreaLabelSpec(c, col, row, placeAtBottom = true, labelText = "Computer 3")
                    },
                    orientation.bottomLeft.takeIf { c -> gameState.players.any { it.color == c && it.isHuman } }?.let { c ->
                        val (col, row) = orientation.homeBaseOrigin(c)
                        HomeAreaLabelSpec(c, col, row, placeAtBottom = true, labelText = "You")
                    }
                )
            }

            homeLabelSpecs.forEach { spec ->
                val isYellow = spec.color == PlayerColor.YELLOW
                val textColor = if (isYellow) com.example.ui.theme.BoardWoodDark else Color.White
                val textShadow = if (isYellow) {
                    Shadow(color = Color.White.copy(alpha = 0.50f), offset = Offset(0f, 1f), blurRadius = 1.5f)
                } else {
                    Shadow(color = com.example.ui.theme.BoardWoodDark.copy(alpha = 0.38f), offset = Offset(0f, 1.5f), blurRadius = 2.5f)
                }
                val bandTopOffset = if (spec.placeAtBottom) {
                    cellDp * (spec.startRow.toFloat() + 5.18f)
                } else {
                    cellDp * (spec.startRow.toFloat() + 0.14f)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(
                            x = originXDp + cellDp * spec.startCol.toFloat(),
                            y = originYDp + bandTopOffset
                        )
                        .size(width = cellDp * 6f, height = cellDp * 0.68f)
                        .testTag("home_area_label_${spec.color.name.lowercase()}")
                ) {
                    Text(
                        text = spec.labelText,
                        style = TextStyle(
                            color = textColor,
                            fontSize = labelFontSize,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.2.sp,
                            shadow = textShadow
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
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

internal fun DrawScope.drawTrackCell(
    topLeft: Offset,
    cellSize: Float,
    fillColor: Color,
    accentLight: Color?,
    accentDark: Color?,
    isStarSafe: Boolean,
    startColor: PlayerColor?,
    homeArrowColor: PlayerColor? = null,
    orientation: BoardOrientation,
    themeColors: LudoExtendedColors,
    starPath: Path,
    chevronPath: Path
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
            color = themeColors.boardStarIcon,
            reusablePath = starPath
        )
    } else if (startColor != null) {
        drawCircle(
            color = Color.White.copy(alpha = 0.24f),
            radius = cellSize * 0.36f,
            center = center
        )
        // Directional start chevron pointing along rotated clockwise path
        val baseAngleDeg = when (startColor) {
            PlayerColor.RED -> 270f
            PlayerColor.GREEN -> 0f
            PlayerColor.YELLOW -> 90f
            PlayerColor.BLUE -> 180f
        }
        drawDirectionalChevron(
            center = center,
            radius = cellSize * 0.24f,
            angleDeg = orientation.rotateAngleDeg(baseAngleDeg),
            color = Color.White.copy(alpha = 0.96f),
            reusablePath = chevronPath
        )
    } else if (homeArrowColor != null) {
        val baseAngleDeg = when (homeArrowColor) {
            PlayerColor.RED -> 270f
            PlayerColor.GREEN -> 0f
            PlayerColor.YELLOW -> 90f
            PlayerColor.BLUE -> 180f
        }
        drawDirectionalChevron(
            center = center,
            radius = cellSize * 0.16f,
            angleDeg = orientation.rotateAngleDeg(baseAngleDeg),
            color = Color.White.copy(alpha = 0.48f),
            reusablePath = chevronPath
        )
    }
}

private fun DrawScope.drawDirectionalChevron(
    center: Offset,
    radius: Float,
    angleDeg: Float,
    color: Color,
    reusablePath: Path
) {
    val rad = angleDeg * (PI / 180.0)
    fun rot(dx: Float, dy: Float): Offset {
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Offset(center.x + dx * c - dy * s, center.y + dx * s + dy * c)
    }
    reusablePath.reset()
    val tip = rot(radius, 0f)
    val topWing = rot(-radius * 0.55f, -radius * 0.85f)
    val innerNotch = rot(-radius * 0.18f, 0f)
    val botWing = rot(-radius * 0.55f, radius * 0.85f)
    reusablePath.moveTo(tip.x, tip.y)
    reusablePath.lineTo(topWing.x, topWing.y)
    reusablePath.lineTo(innerNotch.x, innerNotch.y)
    reusablePath.lineTo(botWing.x, botWing.y)
    reusablePath.close()
    drawPath(path = reusablePath, color = color)
}

internal fun DrawScope.drawHomeBase(
    origin: Offset,
    cell: Float,
    color: PlayerColor,
    startCol: Int,
    startRow: Int,
    orientation: BoardOrientation,
    activeColors: Set<PlayerColor>,
    themeColors: LudoExtendedColors
) {
    val isActive = color in activeColors
    val palette = color.palette()
    val baseLeft = origin.x + startCol * cell
    val baseTop = origin.y + startRow * cell
    val baseSize = 6f * cell
    val inactiveFill = themeColors.inactiveBaseFill
    val inactiveInner = themeColors.inactiveBaseInner

    // Raised 3D base drop shadow
    drawRoundRect(
        color = themeColors.boardRimShadow.copy(alpha = 0.24f),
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



    // Inner recessed pearl-ivory yard tray
    val inset = cell * 0.88f
    val innerFill = if (isActive) themeColors.boardSurfaceHighlight else inactiveInner
    drawRoundRect(
        color = themeColors.boardRimShadow.copy(alpha = 0.18f),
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
        color = if (isActive) palette.dark.copy(alpha = 0.34f) else themeColors.boardRimShadow.copy(alpha = 0.12f),
        topLeft = Offset(baseLeft + inset, baseTop + inset),
        size = Size(baseSize - inset * 2f, baseSize - inset * 2f),
        cornerRadius = CornerRadius(cell * 0.56f),
        style = Stroke(width = cell * 0.075f)
    )

    // 4 sculpted 3D concave token sockets
    val slots = LudoBoardGeometry.HOME_BASE_SLOTS.getValue(color)
    slots.forEach { rawSlot ->
        val slot = orientation.rotateBoardPoint(rawSlot)
        val slotCenter = Offset(origin.x + slot.x * cell, origin.y + slot.y * cell)
        val socketRadius = cell * 0.62f
        // Outer recessed well shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isActive) {
                    listOf(palette.dark.copy(alpha = 0.24f), palette.base.copy(alpha = 0.14f), Color.Transparent)
                } else {
                    listOf(themeColors.boardRimShadow.copy(alpha = 0.14f), themeColors.boardRimShadow.copy(alpha = 0.05f))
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
            color = if (isActive) palette.base.copy(alpha = 0.35f) else themeColors.boardRimShadow.copy(alpha = 0.10f),
            radius = socketRadius * 0.20f,
            center = slotCenter
        )
    }
}

internal fun DrawScope.drawCenterHomeArea(
    origin: Offset,
    cell: Float,
    orientation: BoardOrientation,
    activeColors: Set<PlayerColor>,
    themeColors: LudoExtendedColors,
    triPath: Path,
    starPath: Path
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
        triPath.reset()
        triPath.moveTo(v1.x, v1.y); triPath.lineTo(midEdge.x, midEdge.y); triPath.lineTo(cx, cy); triPath.close()
        drawPath(path = triPath, color = c1)
        triPath.reset()
        triPath.moveTo(midEdge.x, midEdge.y); triPath.lineTo(v2.x, v2.y); triPath.lineTo(cx, cy); triPath.close()
        drawPath(path = triPath, color = c2)
    }

    // 3D faceted pyramid triangles rotated to match each player's home stretch arm
    drawFacetTriangle(orientation.topLeft, Offset(left, top), Offset(left, bottom))
    drawFacetTriangle(orientation.topRight, Offset(left, top), Offset(right, top))
    drawFacetTriangle(orientation.bottomRight, Offset(right, top), Offset(right, bottom))
    drawFacetTriangle(orientation.bottomLeft, Offset(left, bottom), Offset(right, bottom))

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
        color = themeColors.boardRimShadow.copy(alpha = 0.34f),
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
        color = themeColors.boardFrameDark,
        reusablePath = starPath
    )
}

private fun DrawScope.draw3dToken(
    rendered: RenderedToken,
    pulseProgress: Float,
    reusablePinPath: Path
) {
    draw3dLocationPinToken(
        center = rendered.center,
        baseRadius = rendered.baseRadius,
        color = rendered.token.color,
        pulseProgress = pulseProgress,
        isSelectable = rendered.isSelectable,
        isActive = false,
        hopElevation = rendered.hopElevation,
        reusablePinPath = reusablePinPath
    )
}

private fun DrawScope.drawStarEmblem(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    reusablePath: Path
) {
    reusablePath.reset()
    val points = 5
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (i * PI / points) - PI / 2.0
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
    }
    reusablePath.close()
    drawPath(
        path = reusablePath,
        color = color,
        style = Stroke(
            width = outerRadius * 0.15f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
    drawPath(path = reusablePath, color = color)
}
