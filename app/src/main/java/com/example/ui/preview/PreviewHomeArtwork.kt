package com.example.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BoardOrientation
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.ui.components.draw3dLocationPinToken
import com.example.ui.components.drawCenterHomeArea
import com.example.ui.components.drawHomeBase
import com.example.ui.components.drawTrackCell
import com.example.ui.components.palette
import com.example.ui.theme.BoardCreamHighlight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LightCardBorder
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LightTabletopBase
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen diagonal tilted classic 15x15 Ludo board watermark texture rendered strictly
 * in the app's original two brand colors: Cream and Royal Gold (zero black / near-black!).
 */
@Composable
internal fun SubtleLudoBoardBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val lineColor = if (isDark) GoldAccent.copy(alpha = 0.09f) else LightPrimaryGoldBorder.copy(alpha = 0.16f)
    val yardFill = if (isDark) TabletopCardBorder.copy(alpha = 0.14f) else LightCardBorder.copy(alpha = 0.14f)
    val laneTint = if (isDark) GoldAccent.copy(alpha = 0.06f) else LightPrimaryGold.copy(alpha = 0.08f)
    val detailColor = if (isDark) GoldAccent.copy(alpha = 0.12f) else BoardWoodMid.copy(alpha = 0.08f)
    val vignetteColor = if (isDark) TabletopMidnight else LightTabletopBase

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val boardSpan = (maxOf(w, h) * 0.72f).coerceAtLeast(320f)
        val tileGap = boardSpan * 1.08f
        val centerPivot = Offset(w * 0.5f, h * 0.46f)

        rotate(degrees = -24f, pivot = centerPivot) {
            for (gy in -1..1) {
                for (gx in -1..1) {
                    val left = centerPivot.x - boardSpan / 2f + gx * tileGap
                    val top = centerPivot.y - boardSpan / 2f + gy * tileGap
                    val cell = boardSpan / 15f
                    val strokeW = (cell * 0.055f).coerceAtLeast(0.8f)

                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(left, top),
                        size = Size(boardSpan, boardSpan),
                        cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
                        style = Stroke(width = strokeW * 1.7f)
                    )

                    listOf(
                        Offset(0f, 0f),
                        Offset(9f, 0f),
                        Offset(0f, 9f),
                        Offset(9f, 9f)
                    ).forEach { yo ->
                        val yl = left + yo.x * cell
                        val yt = top + yo.y * cell
                        val ys = 6f * cell
                        drawRoundRect(
                            color = yardFill,
                            topLeft = Offset(yl + cell * 0.15f, yt + cell * 0.15f),
                            size = Size(ys - cell * 0.30f, ys - cell * 0.30f),
                            cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
                        )
                        drawRoundRect(
                            color = lineColor,
                            topLeft = Offset(yl + cell * 0.9f, yt + cell * 0.9f),
                            size = Size(4.2f * cell, 4.2f * cell),
                            cornerRadius = CornerRadius(cell * 0.4f, cell * 0.4f),
                            style = Stroke(width = strokeW * 1.2f)
                        )
                        listOf(
                            Offset(1.9f, 1.9f), Offset(4.1f, 1.9f),
                            Offset(1.9f, 4.1f), Offset(4.1f, 4.1f)
                        ).forEach { slot ->
                            drawCircle(
                                color = lineColor,
                                radius = cell * 0.44f,
                                center = Offset(yl + slot.x * cell, yt + slot.y * cell),
                                style = Stroke(width = strokeW * 1.1f)
                            )
                        }
                    }

                    drawRect(color = laneTint, topLeft = Offset(left + 7f * cell, top + 1f * cell), size = Size(cell, 5f * cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 7f * cell, top + 9f * cell), size = Size(cell, 5f * cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 1f * cell, top + 7f * cell), size = Size(5f * cell, cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 9f * cell, top + 7f * cell), size = Size(5f * cell, cell))

                    for (i in 0..3) {
                        val vx = left + (6 + i) * cell
                        drawLine(lineColor, Offset(vx, top), Offset(vx, top + 6 * cell), strokeWidth = strokeW)
                        drawLine(lineColor, Offset(vx, top + 9 * cell), Offset(vx, top + 15 * cell), strokeWidth = strokeW)
                        val hy = top + (6 + i) * cell
                        drawLine(lineColor, Offset(left, hy), Offset(left + 6 * cell, hy), strokeWidth = strokeW)
                        drawLine(lineColor, Offset(left + 9 * cell, hy), Offset(left + 15 * cell, hy), strokeWidth = strokeW)
                    }
                    for (i in 1..5) {
                        val hyTop = top + i * cell
                        val hyBot = top + (9 + i) * cell
                        drawLine(lineColor, Offset(left + 6 * cell, hyTop), Offset(left + 9 * cell, hyTop), strokeWidth = strokeW)
                        drawLine(lineColor, Offset(left + 6 * cell, hyBot), Offset(left + 9 * cell, hyBot), strokeWidth = strokeW)
                        val vxLeft = left + i * cell
                        val vxRight = left + (9 + i) * cell
                        drawLine(lineColor, Offset(vxLeft, top + 6 * cell), Offset(vxLeft, top + 9 * cell), strokeWidth = strokeW)
                        drawLine(lineColor, Offset(vxRight, top + 6 * cell), Offset(vxRight, top + 9 * cell), strokeWidth = strokeW)
                    }

                    val cx = left + 7.5f * cell
                    val cy = top + 7.5f * cell
                    val cLeft = left + 6f * cell
                    val cTop = top + 6f * cell
                    val cSize = 3f * cell
                    drawRect(color = laneTint, topLeft = Offset(cLeft, cTop), size = Size(cSize, cSize))
                    drawRect(color = lineColor, topLeft = Offset(cLeft, cTop), size = Size(cSize, cSize), style = Stroke(width = strokeW * 1.4f))
                    drawLine(detailColor, Offset(cLeft, cTop), Offset(cLeft + cSize, cTop + cSize), strokeWidth = strokeW * 1.1f)
                    drawLine(detailColor, Offset(cLeft + cSize, cTop), Offset(cLeft, cTop + cSize), strokeWidth = strokeW * 1.1f)

                    listOf(
                        Pair(2, 6), Pair(8, 2), Pair(12, 8), Pair(6, 12),
                        Pair(1, 6), Pair(8, 1), Pair(13, 8), Pair(6, 13)
                    ).forEach { (sc, sr) ->
                        val sx = left + (sc + 0.5f) * cell
                        val sy = top + (sr + 0.5f) * cell
                        val starPath = Path().apply {
                            val outer = cell * 0.28f
                            val inner = outer * 0.44f
                            for (p in 0 until 10) {
                                val r = if (p % 2 == 0) outer else inner
                                val a = (-90.0 + p * 36.0) * PI / 180.0
                                val px = sx + (r * cos(a)).toFloat()
                                val py = sy + (r * sin(a)).toFloat()
                                if (p == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(starPath, color = detailColor, style = Stroke(width = strokeW * 0.95f, join = StrokeJoin.Round))
                    }

                    val arrowLen = cell * 0.22f
                    drawLine(detailColor, Offset(cx - arrowLen, top + 0.42f * cell), Offset(cx, top + 0.68f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(cx + arrowLen, top + 0.42f * cell), Offset(cx, top + 0.68f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(cx - arrowLen, top + 14.58f * cell), Offset(cx, top + 14.32f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(cx + arrowLen, top + 14.58f * cell), Offset(cx, top + 14.32f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 0.42f * cell, cy - arrowLen), Offset(left + 0.68f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 0.42f * cell, cy + arrowLen), Offset(left + 0.68f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 14.58f * cell, cy - arrowLen), Offset(left + 14.32f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 14.58f * cell, cy + arrowLen), Offset(left + 14.32f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                }
            }
        }

        // Soft radial cream vignette seamlessly melting the watermark behind the hero board & logo
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    vignetteColor.copy(alpha = if (isDark) 0.56f else 0.72f),
                    vignetteColor.copy(alpha = if (isDark) 0.24f else 0.34f),
                    vignetteColor.copy(alpha = if (isDark) 0.08f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(w * 0.46f, h * 0.31f),
                radius = maxOf(w, h) * 0.48f
            )
        )
    }
}

/**
 * Combined compact 3D Hero directly integrated onto the Home Screen background:
 * - Renders the app's ACTUAL existing Ludo game board (`drawTrackCell`, `drawHomeBase`,
 *   `drawCenterHomeArea`, and `draw3dLocationPinToken` straight from `LudoBoardCanvas.kt` &
 *   `Token3DRenderer.kt`) tilted gently in 3D tabletop perspective directly on the Cream
 *   background — NO separate generated/chess board, NO card, NO box, NO `ludo_board_canvas` tag!
 * - Compact `LUDO MASTER 3D` logo sits cleanly above the angled board rim.
 * - Optional `sideActions` slot renders the icon-only vertical Rewards/Challenge/Premium stack
 *   along the upper-right edge.
 */
@Composable
internal fun HomeCentralHeroArt(
    modifier: Modifier = Modifier,
    sideActions: @Composable () -> Unit = {}
) {
    val themeColors = LudoTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("redesign_hero_board")
    ) {
        val boardDim = (maxWidth - 118.dp).coerceIn(190.dp, 250.dp)
        val artShiftX = (-14).dp
        val logoHaloColor = if (themeColors.isDark) {
            TabletopMidnight.copy(alpha = 0.72f)
        } else {
            BoardCreamHighlight.copy(alpha = 0.90f)
        }

        // Soft warm ambient pool that unites the inlaid board with the cream background lighting
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = artShiftX, y = 4.dp)
                .size(width = boardDim + 96.dp, height = boardDim * 0.86f)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeColors.backgroundTop.copy(alpha = if (themeColors.isDark) 0.42f else 0.84f),
                        themeColors.accent.copy(alpha = if (themeColors.isDark) 0.12f else 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.52f),
                    radius = size.width * 0.48f
                )
            )
        }

        // Unified Hero: Compact LUDO MASTER 3D Logo + Actual Existing Ludo Board inlaid naturally
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = artShiftX)
                .fillMaxWidth()
        ) {
            CompactIntegratedLogo(
                haloColor = logoHaloColor,
                modifier = Modifier.padding(top = 4.dp, bottom = 0.dp)
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(boardDim * 0.82f)
            ) {
                // Perspective-matched soft ambient shadow sharing the exact 3D board transform
                Canvas(
                    modifier = Modifier
                        .size(boardDim + 18.dp)
                        .graphicsLayer {
                            rotationX = 38f
                            rotationZ = -18f
                            translationY = 10f * density
                            cameraDistance = 16f * density
                        }
                ) {
                    val pad = size.width * 0.01f
                    drawRoundRect(
                        color = themeColors.boardRimShadow.copy(alpha = if (themeColors.isDark) 0.24f else 0.11f),
                        topLeft = Offset(pad, pad + size.height * 0.025f),
                        size = Size(size.width - pad * 2f, size.height - pad * 2f),
                        cornerRadius = CornerRadius(size.width * 0.09f)
                    )
                    drawRoundRect(
                        color = themeColors.boardRimShadow.copy(alpha = if (themeColors.isDark) 0.20f else 0.09f),
                        topLeft = Offset(pad + size.width * 0.02f, pad + size.height * 0.042f),
                        size = Size(size.width - pad * 2f - size.width * 0.04f, size.height - pad * 2f - size.height * 0.02f),
                        cornerRadius = CornerRadius(size.width * 0.08f)
                    )
                }

                ActualExistingLudoBoard3D(
                    modifier = Modifier
                        .size(boardDim)
                        .graphicsLayer {
                            rotationX = 38f
                            rotationZ = -18f
                            cameraDistance = 16f * density
                        }
                )
            }
        }

        // Upper-right vertical icon-only shortcut stack (Rewards, Challenge, Premium)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp)
        ) {
            sideActions()
        }
    }
}

/**
 * Renders the app's exact real Ludo gameplay board (52 outer ceramic tiles, safe stars,
 * 4 corner bases, 4 home-stretch lanes, faceted 3x3 center home area, and real 3D glossy
 * Ludo pawns from `Token3DRenderer`) nestled seamlessly inside a sunlit cream-and-gold
 * recessed inlay rim matching the Home Screen background lighting and shadows.
 */
@Composable
private fun ActualExistingLudoBoard3D(
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val orientation = remember { BoardOrientation.forBottomLeftColor(PlayerColor.RED) }
    val activeColors = remember { PlayerColor.entries.toSet() }
    val starPath = remember { Path() }
    val chevronPath = remember { Path() }
    val triPath = remember { Path() }
    val pinPath = remember { Path() }

    Canvas(modifier = modifier) {
        val boardSize = minOf(size.width, size.height)
        val boardLeft = (size.width - boardSize) / 2f
        val boardTop = (size.height - boardSize) / 2f
        val framePad = boardSize * 0.028f
        val innerSize = boardSize - framePad * 2f
        val origin = Offset(boardLeft + framePad, boardTop + framePad)
        val cell = innerSize / LudoBoardGeometry.GRID_SIZE

        // Integrated satin cream & antique-gold recessed bevel (blends organically with tabletop!)
        val outerFrameTop = if (themeColors.isDark) themeColors.cardElevated else themeColors.boardSurfaceHighlight
        val outerFrameBottom = if (themeColors.isDark) themeColors.cardSurface else themeColors.backgroundMiddle
        val outerBorderTint = if (themeColors.isDark) {
            themeColors.accentBorder.copy(alpha = 0.55f)
        } else {
            LightPrimaryGoldBorder.copy(alpha = 0.52f)
        }

        drawRoundRect(
            color = outerBorderTint.copy(alpha = if (themeColors.isDark) 0.42f else 0.28f),
            topLeft = Offset(boardLeft, boardTop + boardSize * 0.020f),
            size = Size(boardSize, boardSize * 0.990f),
            cornerRadius = CornerRadius(boardSize * 0.058f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(outerFrameTop, outerFrameBottom, outerFrameTop),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft, boardTop),
            size = Size(boardSize, boardSize * 0.992f),
            cornerRadius = CornerRadius(boardSize * 0.056f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    themeColors.boardInlayAccent.copy(alpha = 0.85f),
                    themeColors.boardInlayAccentDark.copy(alpha = 0.65f),
                    themeColors.boardInlayAccent.copy(alpha = 0.85f)
                ),
                start = Offset(boardLeft, boardTop),
                end = Offset(boardLeft + boardSize, boardTop + boardSize)
            ),
            topLeft = Offset(boardLeft + framePad * 0.36f, boardTop + framePad * 0.36f),
            size = Size(boardSize - framePad * 0.72f, boardSize * 0.992f - framePad * 0.72f),
            cornerRadius = CornerRadius(boardSize * 0.044f),
            style = Stroke(width = cell * 0.065f)
        )

        // Cream playing surface unified with Home Screen sunlit tone
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    themeColors.boardSurfaceHighlight,
                    themeColors.boardSurface,
                    themeColors.boardTileAlt
                ),
                start = origin,
                end = Offset(origin.x + innerSize, origin.y + innerSize)
            ),
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f)
        )
        drawRoundRect(
            color = themeColors.boardTileBorder.copy(alpha = 0.45f),
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f),
            style = Stroke(width = cell * 0.05f)
        )

        // Exact 52 outer ceramic tiles
        LudoBoardGeometry.OUTER_TRACK.forEachIndexed { trackIdx, rawCoord ->
            val coord = orientation.rotateGridCoord(rawCoord)
            val startColor = when (trackIdx) {
                PlayerColor.RED.startTrackIndex -> PlayerColor.RED
                PlayerColor.GREEN.startTrackIndex -> PlayerColor.GREEN
                PlayerColor.YELLOW.startTrackIndex -> PlayerColor.YELLOW
                PlayerColor.BLUE.startTrackIndex -> PlayerColor.BLUE
                else -> null
            }
            val isStarSafe = trackIdx in LudoBoardGeometry.STAR_SAFE_INDICES
            val fillColor = when {
                startColor != null -> startColor.palette().base
                isStarSafe -> themeColors.boardStarTint
                trackIdx % 2 == 0 -> themeColors.boardSurfaceHighlight
                else -> themeColors.boardTileAlt
            }
            drawTrackCell(
                topLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell),
                cellSize = cell,
                fillColor = fillColor,
                accentLight = startColor?.palette()?.light,
                accentDark = startColor?.palette()?.dark,
                isStarSafe = isStarSafe,
                startColor = startColor,
                orientation = orientation,
                themeColors = themeColors,
                starPath = starPath,
                chevronPath = chevronPath
            )
        }

        // Exact 4 colored home-stretch lanes
        LudoBoardGeometry.HOME_STRETCH_COORDS.forEach { (color, coords) ->
            val palette = color.palette()
            coords.forEachIndexed { idx, rawCoord ->
                val coord = orientation.rotateGridCoord(rawCoord)
                val fill = when {
                    idx == coords.lastIndex -> palette.light
                    idx % 2 == 1 -> palette.base.copy(alpha = 0.90f)
                    else -> palette.base
                }
                drawTrackCell(
                    topLeft = Offset(origin.x + coord.col * cell, origin.y + coord.row * cell),
                    cellSize = cell,
                    fillColor = fill,
                    accentLight = palette.light,
                    accentDark = palette.dark,
                    isStarSafe = false,
                    startColor = null,
                    homeArrowColor = color,
                    orientation = orientation,
                    themeColors = themeColors,
                    starPath = starPath,
                    chevronPath = chevronPath
                )
            }
        }

        // Exact 4 corner home bases
        drawHomeBase(origin, cell, orientation.topLeft, 0, 0, orientation, activeColors, themeColors)
        drawHomeBase(origin, cell, orientation.topRight, 9, 0, orientation, activeColors, themeColors)
        drawHomeBase(origin, cell, orientation.bottomRight, 9, 9, orientation, activeColors, themeColors)
        drawHomeBase(origin, cell, orientation.bottomLeft, 0, 9, orientation, activeColors, themeColors)

        // Exact faceted 3x3 center finishing pyramid
        drawCenterHomeArea(origin, cell, orientation, activeColors, themeColors, triPath, starPath)

        // Subtle showcase set of real glossy 3D Ludo pawns on their starting corner squares
        val showcaseSpots = listOf(
            PlayerColor.GREEN to Offset(origin.x + 2.0f * cell, origin.y + 2.0f * cell),
            PlayerColor.YELLOW to Offset(origin.x + 13.0f * cell, origin.y + 2.0f * cell),
            PlayerColor.RED to Offset(origin.x + 2.0f * cell, origin.y + 13.0f * cell),
            PlayerColor.BLUE to Offset(origin.x + 13.0f * cell, origin.y + 13.0f * cell)
        )
        showcaseSpots.forEach { (playerColor, pos) ->
            draw3dLocationPinToken(
                center = pos,
                baseRadius = cell * 0.62f,
                color = playerColor,
                reusablePinPath = pinPath
            )
        }

        // Subtle sunlit ambient wash matching Home Screen top-left illumination
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (themeColors.isDark) 0.06f else 0.16f),
                    Color.Transparent
                ),
                center = Offset(origin.x + innerSize * 0.24f, origin.y + innerSize * 0.18f),
                radius = innerSize * 0.92f
            ),
            topLeft = origin,
            size = Size(innerSize, innerSize),
            cornerRadius = CornerRadius(boardSize * 0.025f)
        )
    }
}

@Composable
private fun CompactIntegratedLogo(
    haloColor: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val titleColor = if (themeColors.isDark) IvoryText else BoardWoodMid
    val ruleColor = if (themeColors.isDark) GoldAccent.copy(alpha = 0.65f) else LightPrimaryGoldBorder.copy(alpha = 0.72f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.dp)
                    .background(ruleColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            CrownEmblem(size = 22.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(1.dp)
                    .background(ruleColor)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = "LUDO MASTER",
                style = TextStyle(
                    fontFamily = PreviewFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = 1.4.sp,
                    color = titleColor,
                    shadow = Shadow(
                        color = haloColor,
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f
                    )
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(LudoYellowLight, LightPrimaryGold, LudoYellow)
                        )
                    )
                    .border(
                        0.9.dp,
                        LightPrimaryGoldBorder,
                        RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "3D",
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = BoardWoodMid
                )
            }
        }
    }
}

/**
 * Play Computer — Brand-new bright champagne-gold & pearl-cream modern desktop computer
 * displaying a classic 4-color cream Ludo board with two ivory dice and a red Ludo pawn
 * (`img_icon_pc_bright_cutout.png`). Zero black, zero dark screen, zero chess pieces!
 */
@Composable
internal fun PlayComputer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_pc_bright_cutout,
        contentDescription = "Play Computer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Local Multiplayer — Brand-new realistic 3D diamond cluster of four classic glossy
 * rounded-conical Ludo player tokens (Red, Blue, Yellow, Green) with brushed champagne-gold
 * rims (`img_icon_multi_bright_cutout.png`). Zero chess pieces, zero cartoon faces, zero black!
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_multi_bright_cutout,
        contentDescription = "Local Multiplayer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Snakes & Ladders — Brand-new realistic 3D honey-oak wooden ladder with brushed gold rungs
 * and a crimson-terracotta & cream-gold patterned snake (`img_icon_snakes_bright_cutout.png`).
 * Zero cartoon eyes, zero black/dark bronze, zero pedestal tile!
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_snakes_bright_cutout,
        contentDescription = "Snakes and Ladders",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Daily Rewards — Realistic 3D matte cream gift box with gold trim and crimson satin
 * ribbon bow (`img_icon_rewards_cutout.png`).
 */
@Composable
internal fun GiftBox3DIcon(size: Dp = 26.dp, modifier: Modifier = Modifier) {
    StudioAssetImage(
        resId = R.drawable.img_icon_rewards_cutout,
        contentDescription = null,
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Daily Challenge — Realistic 3D brushed warm-gold trophy cup (`img_icon_challenge_cutout.png`).
 */
@Composable
internal fun Trophy3DIcon(size: Dp = 26.dp, modifier: Modifier = Modifier) {
    StudioAssetImage(
        resId = R.drawable.img_icon_challenge_cutout,
        contentDescription = null,
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Go Premium — Realistic 3D brushed-gold royal crown shield (`img_icon_premium_cutout.png`).
 */
@Composable
internal fun VipShield3DIcon(size: Dp = 26.dp, modifier: Modifier = Modifier) {
    StudioAssetImage(
        resId = R.drawable.img_icon_premium_cutout,
        contentDescription = null,
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
