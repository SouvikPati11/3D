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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight

private data class DiceWatermarkSpec(
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float,
    val angleDeg: Float,
    val pips: Int
)

private val WATERMARK_DICE_SPECS = listOf(
    DiceWatermarkSpec(0.08f, 0.08f, 34f, -22f, 5),
    DiceWatermarkSpec(0.46f, 0.06f, 26f, 16f, 2),
    DiceWatermarkSpec(0.88f, 0.12f, 30f, 24f, 6),
    DiceWatermarkSpec(0.24f, 0.20f, 24f, 12f, 3),
    DiceWatermarkSpec(0.76f, 0.28f, 38f, -18f, 4),
    DiceWatermarkSpec(0.06f, 0.36f, 40f, 19f, 6),
    DiceWatermarkSpec(0.52f, 0.41f, 28f, -15f, 1),
    DiceWatermarkSpec(0.92f, 0.48f, 34f, -24f, 5),
    DiceWatermarkSpec(0.16f, 0.56f, 28f, -14f, 2),
    DiceWatermarkSpec(0.68f, 0.60f, 26f, 22f, 3),
    DiceWatermarkSpec(0.08f, 0.74f, 36f, 15f, 4),
    DiceWatermarkSpec(0.46f, 0.72f, 30f, -20f, 6),
    DiceWatermarkSpec(0.86f, 0.78f, 38f, 18f, 5),
    DiceWatermarkSpec(0.24f, 0.88f, 30f, -17f, 1),
    DiceWatermarkSpec(0.64f, 0.90f, 32f, 21f, 4)
)

/**
 * Full-screen subtle embossed 3D dice watermark layered delicately across the
 * cream light background (or midnight dark background) using low-opacity original tokens.
 */
@Composable
internal fun SubtleDiceWatermarkBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.18f) else BoardWoodMid.copy(alpha = 0.055f)
    val faceTopColor = if (isDark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.36f)
    val faceBottomColor = if (isDark) Color.Transparent else LightCardBorder.copy(alpha = 0.07f)
    val rimColor = if (isDark) TabletopCardBorder.copy(alpha = 0.22f) else LightCardBorder.copy(alpha = 0.24f)
    val pipColor = if (isDark) GoldAccent.copy(alpha = 0.08f) else BoardWoodMid.copy(alpha = 0.095f)
    val pipHighlight = if (isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.30f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        WATERMARK_DICE_SPECS.forEach { spec ->
            val d = spec.sizeDp.dp.toPx()
            val cx = w * spec.xFraction
            val cy = h * spec.yFraction
            val r = CornerRadius(d * 0.22f, d * 0.22f)
            val topLeft = Offset(cx - d / 2f, cy - d / 2f)

            rotate(degrees = spec.angleDeg, pivot = Offset(cx, cy)) {
                // Soft lower-right ambient shadow for subtle embossed 3D lift
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(topLeft.x + d * 0.09f, topLeft.y + d * 0.12f),
                    size = Size(d, d),
                    cornerRadius = r
                )
                // Raised embossed face gradient
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(faceTopColor, faceBottomColor),
                        start = topLeft,
                        end = Offset(topLeft.x + d, topLeft.y + d)
                    ),
                    topLeft = topLeft,
                    size = Size(d, d),
                    cornerRadius = r
                )
                // Delicate beveled edge outline
                drawRoundRect(
                    color = rimColor,
                    topLeft = topLeft,
                    size = Size(d, d),
                    cornerRadius = r,
                    style = Stroke(width = (d * 0.045f).coerceAtLeast(1f))
                )
                // Subtle upper-left specular bevel line
                drawArc(
                    color = pipHighlight,
                    startAngle = 185f,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = Offset(topLeft.x + d * 0.08f, topLeft.y + d * 0.08f),
                    size = Size(d * 0.44f, d * 0.44f),
                    style = Stroke(width = (d * 0.04f).coerceAtLeast(1f), cap = StrokeCap.Round)
                )

                // Softly recessed pips
                val p = d * 0.082f
                val dx = d * 0.24f
                val dy = d * 0.24f
                val pipPositions = when (spec.pips) {
                    1 -> listOf(Offset(cx, cy))
                    2 -> listOf(Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy))
                    3 -> listOf(Offset(cx - dx, cy - dy), Offset(cx, cy), Offset(cx + dx, cy + dy))
                    4 -> listOf(
                        Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                        Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy)
                    )
                    5 -> listOf(
                        Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                        Offset(cx, cy),
                        Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy)
                    )
                    else -> listOf(
                        Offset(cx - dx, cy - dy), Offset(cx + dx, cy - dy),
                        Offset(cx - dx, cy), Offset(cx + dx, cy),
                        Offset(cx - dx, cy + dy), Offset(cx + dx, cy + dy)
                    )
                }
                pipPositions.forEach { pos ->
                    drawCircle(color = pipHighlight, radius = p * 1.15f, center = Offset(pos.x + p * 0.25f, pos.y + p * 0.28f))
                    drawCircle(color = pipColor, radius = p, center = pos)
                }
            }
        }
    }
}

/**
 * Combined compact 3D Hero directly integrated onto the Home Screen background:
 * - Displays our frameless transparent studio-rendered 3D minimalist Ludo tabletop artwork
 *   (`img_hero_tabletop_cutout.png`) with 4 glossy pawns (Red, Blue, Green, Yellow) and two
 *   ivory dice on a clean cream & brushed-gold board — NO gameplay paths, NO numbered cells,
 *   NO labels, NO card container, NO border.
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
        val artWidth = (maxWidth - 46.dp).coerceIn(250.dp, 330.dp)
        val artShiftX = (-14).dp
        val logoHaloColor = if (themeColors.isDark) {
            TabletopMidnight.copy(alpha = 0.72f)
        } else {
            BoardCreamHighlight.copy(alpha = 0.80f)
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
                        GoldAccent.copy(alpha = if (themeColors.isDark) 0.14f else 0.20f),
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
                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
            )

            StudioAssetImage(
                resId = R.drawable.img_hero_tabletop_cutout,
                contentDescription = "Ludo Master 3D minimalist tabletop board with Red, Blue, Green, and Yellow pawns and dice",
                framed = false,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(artWidth)
                    .height(artWidth / 1.676f)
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
 * Play Computer — Realistic 3D gaming monitor displaying a recognizable Ludo board
 * with two warm ivory dice placed naturally in front (`img_icon_computer_cutout.png`).
 */
@Composable
internal fun PlayComputer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_computer_cutout,
        contentDescription = "Play Computer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Local Multiplayer — Four realistic 3D turned-lacquer Ludo pawns (Red, Blue, Yellow, Green)
 * with brushed-brass bases (`img_icon_multiplayer_cutout.png`).
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_multiplayer_cutout,
        contentDescription = "Local Multiplayer",
        framed = false,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

/**
 * Snakes & Ladders — Realistic 3D dark-walnut wooden ladder and sculpted terracotta-bronze
 * snake with no pedestal tile or cartoon facial expression (`img_icon_snakes_cutout.png`).
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_icon_snakes_cutout,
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
