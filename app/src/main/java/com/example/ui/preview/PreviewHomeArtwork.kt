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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoardCreamHighlight
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LightCardBorder
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LightTabletopBase
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen diagonal tilted classic 15x15 Ludo board watermark texture directly inspired
 * by the reference layout, seamlessly blended into the app's original Cream, Navy, and Gold
 * palette (zero green!). Includes classic corner yards, home-stretch tracks, safe stars,
 * entry arrows, and the central 4-triangle diamond.
 */
@Composable
internal fun SubtleLudoBoardBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val lineColor = if (isDark) GoldAccent.copy(alpha = 0.085f) else LightPrimaryGoldBorder.copy(alpha = 0.145f)
    val yardFill = if (isDark) TabletopCardBorder.copy(alpha = 0.16f) else LightCardBorder.copy(alpha = 0.14f)
    val laneTint = if (isDark) GoldAccent.copy(alpha = 0.065f) else BoardWoodMid.copy(alpha = 0.055f)
    val detailColor = if (isDark) GoldAccent.copy(alpha = 0.13f) else LightInkPrimary.copy(alpha = 0.08f)
    val vignetteColor = if (isDark) TabletopMidnight else LightTabletopBase

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val boardSpan = (maxOf(w, h) * 0.72f).coerceAtLeast(320f)
        val tileGap = boardSpan * 1.08f
        val centerPivot = Offset(w * 0.5f, h * 0.46f)

        rotate(degrees = -24f, pivot = centerPivot) {
            val cols = -1..1
            val rows = -1..1
            for (gy in rows) {
                for (gx in cols) {
                    val left = centerPivot.x - boardSpan / 2f + gx * tileGap
                    val top = centerPivot.y - boardSpan / 2f + gy * tileGap
                    val cell = boardSpan / 15f
                    val strokeW = (cell * 0.055f).coerceAtLeast(0.8f)

                    // Outer board frame
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(left, top),
                        size = Size(boardSpan, boardSpan),
                        cornerRadius = CornerRadius(cell * 0.45f, cell * 0.45f),
                        style = Stroke(width = strokeW * 1.7f)
                    )

                    // Four 6x6 corner yards + recessed slot ring
                    val yardOffsets = listOf(
                        Offset(0f, 0f),
                        Offset(9f, 0f),
                        Offset(0f, 9f),
                        Offset(9f, 9f)
                    )
                    yardOffsets.forEach { yo ->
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

                    // Four home-stretch tinted center lanes (5 cells each)
                    drawRect(color = laneTint, topLeft = Offset(left + 7f * cell, top + 1f * cell), size = Size(cell, 5f * cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 7f * cell, top + 9f * cell), size = Size(cell, 5f * cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 1f * cell, top + 7f * cell), size = Size(5f * cell, cell))
                    drawRect(color = laneTint, topLeft = Offset(left + 9f * cell, top + 7f * cell), size = Size(5f * cell, cell))

                    // Vertical & horizontal cross track grid lines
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

                    // Center 3x3 home finish diamond (X diagonals)
                    val cx = left + 7.5f * cell
                    val cy = top + 7.5f * cell
                    val cLeft = left + 6f * cell
                    val cTop = top + 6f * cell
                    val cSize = 3f * cell
                    drawRect(color = laneTint, topLeft = Offset(cLeft, cTop), size = Size(cSize, cSize))
                    drawRect(color = lineColor, topLeft = Offset(cLeft, cTop), size = Size(cSize, cSize), style = Stroke(width = strokeW * 1.4f))
                    drawLine(detailColor, Offset(cLeft, cTop), Offset(cLeft + cSize, cTop + cSize), strokeWidth = strokeW * 1.1f)
                    drawLine(detailColor, Offset(cLeft + cSize, cTop), Offset(cLeft, cTop + cSize), strokeWidth = strokeW * 1.1f)

                    // Subtle safe-star emblems on classic safe squares
                    val safeCells = listOf(
                        Pair(2, 6), Pair(8, 2), Pair(12, 8), Pair(6, 12),
                        Pair(1, 6), Pair(8, 1), Pair(13, 8), Pair(6, 13)
                    )
                    safeCells.forEach { (sc, sr) ->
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

                    // Subtle directional chevrons pointing into the center home lane
                    val arrowLen = cell * 0.22f
                    // Top arrow pointing down
                    drawLine(detailColor, Offset(cx - arrowLen, top + 0.42f * cell), Offset(cx, top + 0.68f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(cx + arrowLen, top + 0.42f * cell), Offset(cx, top + 0.68f * cell), strokeW * 1.1f, StrokeCap.Round)
                    // Bottom arrow pointing up
                    drawLine(detailColor, Offset(cx - arrowLen, top + 14.58f * cell), Offset(cx, top + 14.32f * cell), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(cx + arrowLen, top + 14.58f * cell), Offset(cx, top + 14.32f * cell), strokeW * 1.1f, StrokeCap.Round)
                    // Left arrow pointing right
                    drawLine(detailColor, Offset(left + 0.42f * cell, cy - arrowLen), Offset(left + 0.68f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 0.42f * cell, cy + arrowLen), Offset(left + 0.68f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    // Right arrow pointing left
                    drawLine(detailColor, Offset(left + 14.58f * cell, cy - arrowLen), Offset(left + 14.32f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                    drawLine(detailColor, Offset(left + 14.58f * cell, cy + arrowLen), Offset(left + 14.32f * cell, cy), strokeW * 1.1f, StrokeCap.Round)
                }
            }
        }

        // Soft radial vignette so central hero board, logo, and buttons stay super crisp
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    vignetteColor.copy(alpha = if (isDark) 0.38f else 0.44f),
                    vignetteColor.copy(alpha = if (isDark) 0.10f else 0.12f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = maxOf(w, h) * 0.56f
            )
        )
    }
}

/**
 * Combined compact 3D Hero directly integrated onto the Home Screen background:
 * - Displays our brand-new frameless transparent studio-rendered luxury 3D Ludo tabletop board
 *   (`img_hero_royal_ludo_cutout.png`) crafted in cream ivory marble, midnight navy lacquer,
 *   and champagne gold bevels with four sculpted pawns and two ivory-gold dice — NO green,
 *   NO card container, NO border.
 * - Compact `Ludo Master 3D` logo sits tightly tucked above the angled board rim.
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
        val artWidth = (maxWidth - 36.dp).coerceIn(256.dp, 344.dp)
        val artShiftX = (-10).dp
        val logoHaloColor = if (themeColors.isDark) {
            TabletopMidnight.copy(alpha = 0.78f)
        } else {
            BoardCreamHighlight.copy(alpha = 0.85f)
        }

        // Warm subtle radial glow & soft grounded shadow directly beneath the floating board
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = artShiftX, y = 4.dp)
                .size(width = artWidth + 24.dp, height = artWidth * 0.56f)
        ) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldAccent.copy(alpha = if (themeColors.isDark) 0.16f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.50f),
                    radius = size.width * 0.52f
                )
            )
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        themeColors.boardRimShadow.copy(alpha = if (themeColors.isDark) 0.62f else 0.34f),
                        themeColors.boardRimShadow.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.72f),
                    radius = size.width * 0.45f
                ),
                topLeft = Offset(size.width * 0.08f, size.height * 0.42f),
                size = Size(size.width * 0.84f, size.height * 0.52f)
            )
        }

        // Unified Hero: Compact Ludo Master 3D Logo + Transparent Luxury 3D Tabletop Artwork
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = artShiftX)
                .fillMaxWidth()
        ) {
            CompactIntegratedLogo(
                haloColor = logoHaloColor,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            )

            StudioAssetImage(
                resId = R.drawable.img_hero_royal_ludo_cutout,
                contentDescription = "Ludo Master 3D luxury cream marble, midnight navy, and antique gold tabletop board with four sculpted pawns and two dice",
                framed = false,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(artWidth)
                    .height(artWidth / 1.788f)
            )
        }

        // Upper-right vertical icon-only shortcut stack (Rewards, Challenge, Premium)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp)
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
 * Play Computer — Brand-new realistic 3D brushed-gold & midnight-navy gaming monitor
 * displaying a Cream/Navy/Crimson/Gold Ludo emblem with a sculpted brass pawn and ivory die
 * (`img_mode_pc_ludo_cutout.png`).
 */
@Composable
internal fun PlayComputer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_pc_ludo_cutout,
        contentDescription = "Play Computer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Local Multiplayer — Brand-new realistic 3D cluster of three heavyweight sculpted chess-grade
 * Ludo pawns in sapphire navy, burgundy crimson, and champagne gold (`img_mode_multi_pawns_cutout.png`).
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_multi_pawns_cutout,
        contentDescription = "Local Multiplayer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Snakes & Ladders — Brand-new realistic 3D dark-walnut ladder with antique-gold rungs
 * and sculpted metallic bronze-navy serpent figurine (`img_mode_snakes_royal_cutout.png`).
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_snakes_royal_cutout,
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
 * Daily Challenge — Realistic 3D brushed warm-gold trophy cup on dark-navy marble
 * plinth (`img_icon_challenge_cutout.png`).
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
 * Go Premium — Realistic 3D brushed-gold royal shield with deep sapphire-navy enamel
 * and embossed gold crown emblem (`img_icon_premium_cutout.png`).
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
