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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AiDifficulty
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.draw3dLocationPinToken
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardCreamHighlight
import com.example.ui.theme.BoardWoodDark
import com.example.ui.theme.BoardWoodLight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LightAccentText
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurface

/**
 * Subtle warm filigree circles behind the frameless hero composition.
 * Uses only original gold border accents at ultra-low opacity.
 */
@Composable
internal fun SubtleDiceWatermarkBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val lineColor = if (isDark) {
        GoldAccent.copy(alpha = 0.055f)
    } else {
        LightPrimaryGoldBorder.copy(alpha = 0.065f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val r = w * 0.42f
        listOf(
            Offset(0f, h * 0.14f),
            Offset(w, h * 0.30f),
            Offset(w * 0.14f, h * 0.72f)
        ).forEach { center ->
            drawCircle(
                color = lineColor,
                radius = r,
                center = center,
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = lineColor.copy(alpha = lineColor.alpha * 0.55f),
                radius = r * 0.78f,
                center = center,
                style = Stroke(width = 0.9f)
            )
        }
    }
}

/**
 * Combined compact 3D Hero directly integrated onto the Home Screen background:
 * - Reuses the EXACT playable `com.example.ui.components.LudoBoardCanvas` component
 *   (all 4 Red/Green/Yellow/Blue quadrants, beveled oak frame, brass rivets, ceramic tiles,
 *   3D faceted center finish, and glossy 3D tokens — read-only preview state, paused, no taps).
 * - Compact `Ludo Master 3D` logo overlaps/tucks onto the top edge of the tilted 3D board.
 * - Optional `sideActions` slot renders the icon-only Rewards/Challenge/Premium stack
 *   vertically along the upper-right edge.
 * - ZERO rectangular card container, border, or separate panel around the board.
 */
@Composable
internal fun HomeCentralHeroArt(
    modifier: Modifier = Modifier,
    sideActions: @Composable () -> Unit = {}
) {
    val themeColors = LudoTheme.colors

    // Read-only static preview game state showing all 4 real corners & lively token placement
    val previewBoardState = remember {
        LudoGameState(
            players = listOf(
                PlayerState(
                    color = PlayerColor.RED,
                    name = "Player 1",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.RED, 0),
                        TokenState(1, PlayerColor.RED, -1),
                        TokenState(2, PlayerColor.RED, -1),
                        TokenState(3, PlayerColor.RED, -1)
                    )
                ),
                PlayerState(
                    color = PlayerColor.GREEN,
                    name = "Player 2",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.GREEN, 0),
                        TokenState(1, PlayerColor.GREEN, -1),
                        TokenState(2, PlayerColor.GREEN, -1),
                        TokenState(3, PlayerColor.GREEN, -1)
                    )
                ),
                PlayerState(
                    color = PlayerColor.YELLOW,
                    name = "Player 3",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.YELLOW, 0),
                        TokenState(1, PlayerColor.YELLOW, -1),
                        TokenState(2, PlayerColor.YELLOW, -1),
                        TokenState(3, PlayerColor.YELLOW, -1)
                    )
                ),
                PlayerState(
                    color = PlayerColor.BLUE,
                    name = "Player 4",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.BLUE, 0),
                        TokenState(1, PlayerColor.BLUE, -1),
                        TokenState(2, PlayerColor.BLUE, -1),
                        TokenState(3, PlayerColor.BLUE, -1)
                    )
                )
            ),
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL,
            diceValue = 6,
            difficulty = AiDifficulty.MEDIUM,
            isLocalMultiplayer = true,
            isPaused = true
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("redesign_hero_board")
    ) {
        val boardWidth = (maxWidth - 70.dp).coerceIn(212.dp, 286.dp)
        val heroShiftX = (-22).dp
        val logoHaloColor = if (themeColors.isDark) {
            TabletopMidnight.copy(alpha = 0.72f)
        } else {
            BoardCreamHighlight.copy(alpha = 0.78f)
        }

        // Ambient warm golden spotlight behind the floating board (no rectangular box!)
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = heroShiftX, y = 22.dp)
                .size(width = boardWidth + 30.dp, height = boardWidth * 0.74f)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldAccent.copy(alpha = if (themeColors.isDark) 0.16f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.56f),
                    radius = size.width * 0.54f
                )
            )
            // Soft grounded tabletop shadow beneath the tilted real Ludo board
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeColors.boardRimShadow.copy(alpha = if (themeColors.isDark) 0.65f else 0.44f),
                        themeColors.boardRimShadow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.76f),
                    radius = size.width * 0.46f
                ),
                topLeft = Offset(size.width * 0.06f, size.height * 0.50f),
                size = Size(size.width * 0.88f, size.height * 0.48f)
            )
        }

        // Combined Hero Composition: Actual Playable LudoBoardCanvas tilted in 3D + Compact Logo tucked on top edge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = heroShiftX)
                .width(boardWidth)
        ) {
            // Compact integrated title block sitting directly over the board's top rim
            CompactIntegratedLogo(
                haloColor = logoHaloColor,
                modifier = Modifier.offset(y = 12.dp)
            )

            // Exact existing gameplay LudoBoardCanvas tilted cleanly in 3D perspective
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationX = 27f
                        rotationZ = -4f
                        cameraDistance = 14f * density
                        shadowElevation = 0f
                    }
            ) {
                LudoBoardCanvas(
                    gameState = previewBoardState,
                    animatedToken = null,
                    captureBurst = null,
                    onTokenTap = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Upper-right vertical icon-only shortcut stack (Rewards, Challenge, Premium)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp)
        ) {
            sideActions()
        }
    }
}

@Composable
private fun CompactIntegratedLogo(
    haloColor: Color,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val titleColor = if (themeColors.isDark) IvoryText else LightInkPrimary
    val ruleColor = if (themeColors.isDark) GoldAccent.copy(alpha = 0.65f) else LightPrimaryGoldBorder.copy(alpha = 0.65f)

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
                    .width(20.dp)
                    .height(1.dp)
                    .background(ruleColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            CrownEmblem(size = 22.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .width(20.dp)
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
                            listOf(LightPrimaryGold, LudoYellow)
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
                    color = LightInkPrimary
                )
            }
        }
    }
}

/**
 * Play Computer — Frameless 3D brushed-aluminum & walnut monitor displaying the actual
 * 4-color Ludo board on a deep navy screen + two glossy ivory 3D dice in front.
 * Zero dark-green tint; harmonizes cleanly with the original Cream/Gold/Navy/Blue theme.
 */
@Composable
internal fun PlayComputer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Grounded ambient shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.16f, h * 0.82f),
            size = Size(w * 0.68f, h * 0.14f)
        )

        // Monitor stand neck (brushed silver)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFFB5BDC9), Color(0xFFF3F6FA), Color(0xFF8C96A8))
            ),
            topLeft = Offset(w * 0.42f, h * 0.66f),
            size = Size(w * 0.16f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Monitor wooden base plinth (matches real board wood frame!)
        drawRoundRect(
            brush = Brush.linearGradient(listOf(BoardWoodLight, BoardWoodMid, BoardWoodDark)),
            topLeft = Offset(w * 0.25f, h * 0.79f),
            size = Size(w * 0.50f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = GoldAccent.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.25f, h * 0.79f),
            size = Size(w * 0.50f, h * 0.04f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Monitor outer body bevel (depth thickness)
        val scrLeft = w * 0.10f
        val scrTop = h * 0.11f
        val scrW = w * 0.80f
        val scrH = h * 0.58f
        drawRoundRect(
            color = TabletopMidnight,
            topLeft = Offset(scrLeft + w * 0.02f, scrTop + h * 0.025f),
            size = Size(scrW, scrH),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Metallic outer bezel
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE9EDF4), Color(0xFFB7C0CE), Color(0xFF7B8597)),
                start = Offset(scrLeft, scrTop),
                end = Offset(scrLeft + scrW, scrTop + scrH)
            ),
            topLeft = Offset(scrLeft, scrTop),
            size = Size(scrW, scrH),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Deep navy display screen (NO green!)
        val pad = w * 0.045f
        val dispLeft = scrLeft + pad
        val dispTop = scrTop + pad
        val dispW = scrW - pad * 2f
        val dispH = scrH - pad * 2.2f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(TabletopSurface, TabletopMidnight),
                start = Offset(dispLeft, dispTop),
                end = Offset(dispLeft + dispW, dispTop + dispH)
            ),
            topLeft = Offset(dispLeft, dispTop),
            size = Size(dispW, dispH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Miniature authentic 4-color Ludo board on the monitor screen
        val miniSize = dispH * 0.82f
        val miniLeft = dispLeft + (dispW - miniSize) / 2f
        val miniTop = dispTop + (dispH - miniSize) / 2f
        drawRoundRect(
            color = BoardCream,
            topLeft = Offset(miniLeft, miniTop),
            size = Size(miniSize, miniSize),
            cornerRadius = CornerRadius(miniSize * 0.12f, miniSize * 0.12f)
        )
        val q = miniSize * 0.36f
        val qPad = miniSize * 0.06f
        drawRoundRect(color = LudoGreen, topLeft = Offset(miniLeft + qPad, miniTop + qPad), size = Size(q, q), cornerRadius = CornerRadius(3f, 3f))
        drawRoundRect(color = LudoYellow, topLeft = Offset(miniLeft + miniSize - q - qPad, miniTop + qPad), size = Size(q, q), cornerRadius = CornerRadius(3f, 3f))
        drawRoundRect(color = LudoRed, topLeft = Offset(miniLeft + qPad, miniTop + miniSize - q - qPad), size = Size(q, q), cornerRadius = CornerRadius(3f, 3f))
        drawRoundRect(color = LudoBlue, topLeft = Offset(miniLeft + miniSize - q - qPad, miniTop + miniSize - q - qPad), size = Size(q, q), cornerRadius = CornerRadius(3f, 3f))
        // Inner white dots inside each corner home
        val dotR = q * 0.19f
        listOf(
            Offset(miniLeft + qPad + q / 2f, miniTop + qPad + q / 2f),
            Offset(miniLeft + miniSize - qPad - q / 2f, miniTop + qPad + q / 2f),
            Offset(miniLeft + qPad + q / 2f, miniTop + miniSize - qPad - q / 2f),
            Offset(miniLeft + miniSize - qPad - q / 2f, miniTop + miniSize - qPad - q / 2f)
        ).forEach { c ->
            drawCircle(color = Color.White, radius = dotR, center = c)
        }
        // Center gold star dot
        drawCircle(
            color = LightPrimaryGold,
            radius = miniSize * 0.11f,
            center = Offset(miniLeft + miniSize / 2f, miniTop + miniSize / 2f)
        )

        // Subtle glass sheen across monitor screen
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                start = Offset(dispLeft, dispTop),
                end = Offset(dispLeft + dispW * 0.55f, dispTop + dispH * 0.65f)
            ),
            topLeft = Offset(dispLeft, dispTop),
            size = Size(dispW, dispH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Two realistic ivory 3D dice sitting cleanly on the front base
        fun drawMiniDie(cx: Float, cy: Float, d: Float, tiltDeg: Float, pips: Int) {
            rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
                val tl = Offset(cx - d / 2f, cy - d / 2f)
                val cr = CornerRadius(d * 0.22f, d * 0.22f)
                // Shadow
                drawRoundRect(color = Color.Black.copy(alpha = 0.24f), topLeft = Offset(tl.x + 1f, tl.y + d * 0.12f), size = Size(d, d), cornerRadius = cr)
                // Body
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color.White, BoardCream, Color(0xFFDFD5C2)), start = tl, end = Offset(tl.x + d, tl.y + d)),
                    topLeft = tl,
                    size = Size(d, d),
                    cornerRadius = cr
                )
                drawRoundRect(color = BoardWoodMid.copy(alpha = 0.45f), topLeft = tl, size = Size(d, d), cornerRadius = cr, style = Stroke(width = d * 0.07f))
                val pr = d * 0.11f
                if (pips == 5) {
                    listOf(
                        Offset(cx - d * 0.24f, cy - d * 0.24f),
                        Offset(cx + d * 0.24f, cy - d * 0.24f),
                        Offset(cx, cy),
                        Offset(cx - d * 0.24f, cy + d * 0.24f),
                        Offset(cx + d * 0.24f, cy + d * 0.24f)
                    ).forEach { drawCircle(LightInkPrimary, radius = pr, center = it) }
                } else {
                    listOf(
                        Offset(cx - d * 0.22f, cy - d * 0.22f),
                        Offset(cx, cy),
                        Offset(cx + d * 0.22f, cy + d * 0.22f)
                    ).forEach { drawCircle(LudoRed, radius = pr, center = it) }
                }
            }
        }
        drawMiniDie(w * 0.36f, h * 0.78f, w * 0.21f, -10f, 3)
        drawMiniDie(w * 0.62f, h * 0.76f, w * 0.22f, 9f, 5)
    }
}

/**
 * Local Multiplayer — Frameless cluster of three REAL 3D glossy Ludo pawns reusing
 * the app's exact `draw3dLocationPinToken` renderer (Blue, Yellow, and Red foreground hero).
 * Zero green background, zero square container!
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    val pinPath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle grounded shared shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.10f, h * 0.74f),
            size = Size(w * 0.80f, h * 0.18f)
        )

        // Back-left Blue pawn
        draw3dLocationPinToken(
            center = Offset(w * 0.27f, h * 0.50f),
            baseRadius = w * 0.20f,
            color = PlayerColor.BLUE,
            reusablePinPath = pinPath
        )
        // Back-right Yellow/Gold pawn
        draw3dLocationPinToken(
            center = Offset(w * 0.73f, h * 0.50f),
            baseRadius = w * 0.20f,
            color = PlayerColor.YELLOW,
            reusablePinPath = pinPath
        )
        // Front-center Red pawn (largest for strong 3D depth)
        draw3dLocationPinToken(
            center = Offset(w * 0.50f, h * 0.60f),
            baseRadius = w * 0.24f,
            color = PlayerColor.RED,
            reusablePinPath = pinPath
        )
    }
}

/**
 * Snakes & Ladders — Frameless 3D wooden oak ladder + sculpted S-curved coral-red snake
 * matching the app's own `SnakesBoardCanvas.kt` snake palette (`#D93848` / `#FFB085`) and
 * `BoardWoodLight`/`BoardWoodMid`/`BoardWoodDark` oak wood. NO square pedestal container, ZERO green!
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft grounded shadow directly on card surface (no box/tile!)
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.12f, h * 0.80f),
            size = Size(w * 0.76f, h * 0.14f)
        )

        // 1. 3D Wooden Oak Ladder angled crisply upward-right
        val rail1Start = Offset(w * 0.17f, h * 0.84f)
        val rail1End = Offset(w * 0.43f, h * 0.14f)
        val rail2Start = Offset(w * 0.43f, h * 0.88f)
        val rail2End = Offset(w * 0.69f, h * 0.18f)

        // Shadow under ladder
        drawLine(Color.Black.copy(alpha = 0.14f), rail1Start + Offset(2f, 4f), rail1End + Offset(2f, 4f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)
        drawLine(Color.Black.copy(alpha = 0.14f), rail2Start + Offset(2f, 4f), rail2End + Offset(2f, 4f), strokeWidth = w * 0.095f, cap = StrokeCap.Round)

        // Cylindrical wooden rungs
        floatArrayOf(0.20f, 0.40f, 0.60f, 0.80f).forEach { t ->
            val lx = rail1Start.x + (rail1End.x - rail1Start.x) * t
            val ly = rail1Start.y + (rail1End.y - rail1Start.y) * t
            val rx = rail2Start.x + (rail2End.x - rail2Start.x) * t
            val ry = rail2Start.y + (rail2End.y - rail2Start.y) * t
            drawLine(BoardWoodDark, Offset(lx, ly + 2f), Offset(rx, ry + 2f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
            drawLine(BoardWoodLight, Offset(lx, ly), Offset(rx, ry), strokeWidth = w * 0.070f, cap = StrokeCap.Round)
            drawLine(LudoYellowLight.copy(alpha = 0.55f), Offset(lx, ly - 1.5f), Offset(rx, ry - 1.5f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
        }

        // Beveled wooden rails
        drawLine(BoardWoodDark, rail1Start, rail1End, strokeWidth = w * 0.105f, cap = StrokeCap.Round)
        drawLine(BoardWoodMid, rail1Start, rail1End, strokeWidth = w * 0.080f, cap = StrokeCap.Round)
        drawLine(BoardWoodLight.copy(alpha = 0.85f), rail1Start + Offset(-1.5f, -1f), rail1End + Offset(-1.5f, -1f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)

        drawLine(BoardWoodDark, rail2Start, rail2End, strokeWidth = w * 0.105f, cap = StrokeCap.Round)
        drawLine(BoardWoodMid, rail2Start, rail2End, strokeWidth = w * 0.080f, cap = StrokeCap.Round)
        drawLine(BoardWoodLight.copy(alpha = 0.85f), rail2Start + Offset(-1.5f, -1f), rail2End + Offset(-1.5f, -1f), strokeWidth = w * 0.026f, cap = StrokeCap.Round)

        // 2. Sculpted 3D S-Curved Snake (uses SnakesBoardCanvas.kt coral-red & warm-peach palette!)
        val snakeBody = Color(0xFFD93848)
        val snakeDark = Color(0xFF8C1D28)
        val snakeBelly = Color(0xFFFFB085)

        val snakePath = Path().apply {
            moveTo(w * 0.69f, h * 0.25f)
            cubicTo(
                w * 0.99f, h * 0.34f,
                w * 0.38f, h * 0.54f,
                w * 0.80f, h * 0.70f
            )
            cubicTo(
                w * 0.94f, h * 0.77f,
                w * 0.76f, h * 0.89f,
                w * 0.52f, h * 0.85f
            )
        }

        // Drop shadow
        drawPath(snakePath, color = Color.Black.copy(alpha = 0.22f), style = Stroke(width = w * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Outer shaded contour
        drawPath(snakePath, color = snakeDark, style = Stroke(width = w * 0.165f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Main coral-red body
        drawPath(
            snakePath,
            brush = Brush.linearGradient(
                listOf(Color(0xFFF05564), snakeBody, snakeDark),
                start = Offset(w * 0.45f, h * 0.20f),
                end = Offset(w * 0.90f, h * 0.90f)
            ),
            style = Stroke(width = w * 0.135f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Warm glossy specular belly stripe
        drawPath(snakePath, color = snakeBelly.copy(alpha = 0.72f), style = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Sculpted head + glossy sheen + eyes
        val headCenter = Offset(w * 0.67f, h * 0.23f)
        val headR = w * 0.125f
        drawCircle(color = snakeDark, radius = headR * 1.12f, center = headCenter)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFF8892), snakeBody, snakeDark),
                center = Offset(headCenter.x - headR * 0.28f, headCenter.y - headR * 0.28f),
                radius = headR * 1.35f
            ),
            radius = headR,
            center = headCenter
        )
        val leftEye = Offset(headCenter.x - headR * 0.36f, headCenter.y - headR * 0.16f)
        val rightEye = Offset(headCenter.x + headR * 0.36f, headCenter.y - headR * 0.16f)
        drawCircle(color = Color.White, radius = headR * 0.30f, center = leftEye)
        drawCircle(color = Color.White, radius = headR * 0.30f, center = rightEye)
        drawCircle(color = TabletopMidnight, radius = headR * 0.16f, center = leftEye)
        drawCircle(color = TabletopMidnight, radius = headR * 0.16f, center = rightEye)
        // Subtle glossy dot on snout
        drawCircle(color = Color.White.copy(alpha = 0.55f), radius = headR * 0.13f, center = Offset(headCenter.x - headR * 0.22f, headCenter.y - headR * 0.48f))
    }
}

/**
 * Refined metallic 3D gift-box icon using original Gold & LudoRed satin ribbon (zero green!).
 */
@Composable
internal fun GiftBox3DIcon(size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f

        drawRoundRect(
            brush = Brush.linearGradient(listOf(LudoYellowLight, LightPrimaryGold)),
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
        drawRoundRect(
            color = LightPrimaryGoldBorder,
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(LudoYellowLight, LudoYellow)),
            topLeft = Offset(w * 0.11f, h * 0.28f),
            size = Size(w * 0.78f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = LightPrimaryGoldBorder,
            topLeft = Offset(w * 0.11f, h * 0.28f),
            size = Size(w * 0.78f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = stroke)
        )
        // Traditional Red satin ribbon
        drawRect(
            color = LudoRed,
            topLeft = Offset(w * 0.43f, h * 0.28f),
            size = Size(w * 0.14f, h * 0.60f)
        )
        val bow = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.30f, h * 0.08f, w * 0.18f, h * 0.24f, w * 0.50f, h * 0.28f)
            cubicTo(w * 0.82f, h * 0.24f, w * 0.70f, h * 0.08f, w * 0.50f, h * 0.28f)
        }
        drawPath(bow, color = LudoRed, style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Refined metallic 3D championship cup icon for Daily Challenge.
 */
@Composable
internal fun Trophy3DIcon(size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f

        drawArc(
            color = LightPrimaryGold,
            startAngle = 95f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = LightPrimaryGold,
            startAngle = -90f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(w * 0.63f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val cup = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.75f, h * 0.16f)
            lineTo(w * 0.69f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.66f, w * 0.31f, h * 0.50f)
            close()
        }
        drawPath(
            path = cup,
            brush = Brush.linearGradient(listOf(LudoYellowLight, LightPrimaryGold, LightPrimaryGoldBorder))
        )
        drawPath(cup, color = LightPrimaryGoldBorder, style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
        drawRect(
            color = LightPrimaryGold,
            topLeft = Offset(w * 0.44f, h * 0.58f),
            size = Size(w * 0.12f, h * 0.17f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(LightPrimaryGoldBorder, LudoYellowLight, LightPrimaryGoldBorder)),
            topLeft = Offset(w * 0.27f, h * 0.74f),
            size = Size(w * 0.46f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

/**
 * Refined metallic 3D shield & royal gem emblem for Go Premium (Gold & Royal Blue inlay — zero green!).
 */
@Composable
internal fun VipShield3DIcon(size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.85f, h * 0.22f)
            lineTo(w * 0.80f, h * 0.60f)
            quadraticTo(w * 0.72f, h * 0.80f, w * 0.50f, h * 0.92f)
            quadraticTo(w * 0.28f, h * 0.80f, w * 0.20f, h * 0.60f)
            lineTo(w * 0.15f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.linearGradient(listOf(LudoYellowLight, LightPrimaryGold, LightPrimaryGoldBorder))
        )
        drawPath(shield, color = LightPrimaryGoldBorder, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))

        val gem = Path().apply {
            moveTo(w * 0.50f, h * 0.30f)
            lineTo(w * 0.65f, h * 0.49f)
            lineTo(w * 0.50f, h * 0.69f)
            lineTo(w * 0.35f, h * 0.49f)
            close()
        }
        drawPath(gem, color = LudoBlue)
        drawPath(gem, color = LudoYellowLight.copy(alpha = 0.85f), style = Stroke(width = w * 0.025f))
    }
}
