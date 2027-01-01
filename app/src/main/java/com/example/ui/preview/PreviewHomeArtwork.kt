package com.example.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LudoTheme

/**
 * Ultra-subtle architectural geometric grid watermark behind the Home Screen.
 * Replaces cartoonish floating dice drawings with calm luxury tabletop texture.
 */
@Composable
internal fun SubtleDiceWatermarkBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val lineColor = if (isDark) {
        PreviewPalette.GoldHighlight.copy(alpha = 0.045f)
    } else {
        PreviewPalette.GoldBorder.copy(alpha = 0.055f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Refined corner geometric filigree diamond lines
        val r = w * 0.42f
        listOf(
            Offset(0f, h * 0.14f),
            Offset(w, h * 0.30f),
            Offset(w * 0.12f, h * 0.72f)
        ).forEach { center ->
            drawCircle(
                color = lineColor,
                radius = r,
                center = center,
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = lineColor.copy(alpha = lineColor.alpha * 0.6f),
                radius = r * 0.78f,
                center = center,
                style = Stroke(width = 0.9f)
            )
        }
    }
}

/**
 * Frameless editorial hero displaying the luxury Playfair Display wordmark
 * paired with our photorealistic studio-rendered 3D walnut & ivory Ludo board.
 */
@Composable
internal fun HomeCentralHeroArt(modifier: Modifier = Modifier) {
    val themeColors = LudoTheme.colors
    val titleColor = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.ForestDark
    val ruleColor = if (themeColors.isDark) PreviewPalette.GoldBottom.copy(alpha = 0.55f) else PreviewPalette.GoldBorder.copy(alpha = 0.50f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("redesign_hero_board")
    ) {
        // Refined editorial title block with miniature architectural crown emblem
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.dp)
                    .background(ruleColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            CrownEmblem(size = 24.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(1.dp)
                    .background(ruleColor)
            )
        }

        Text(
            text = "LUDO MASTER",
            fontFamily = PreviewFonts.Display,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            letterSpacing = 2.2.sp,
            color = titleColor
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(top = 1.dp, bottom = 8.dp)
        ) {
            Text(
                text = "CLASSIC EDITION",
                fontFamily = PreviewFonts.Sans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 3.2.sp,
                color = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(PreviewPalette.Forest)
                    .border(0.6.dp, PreviewPalette.GoldHighlight.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "3D",
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                    color = PreviewPalette.GoldHighlight
                )
            }
        }

        // Studio-rendered 3D walnut & ivory Ludo board with clean subtle frame
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1.48f)
                .shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
        ) {
            StudioAssetImage(
                resId = R.drawable.img_ludo_hero_3d_1798817325010,
                contentDescription = "Ludo Master 3D walnut and ivory tabletop board",
                cornerRadius = 18.dp,
                contentScale = ContentScale.Crop,
                borderColor = if (themeColors.isDark) {
                    PreviewPalette.GoldBorder.copy(alpha = 0.45f)
                } else {
                    PreviewPalette.GoldBorder.copy(alpha = 0.35f)
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Play Computer — Studio 3D brushed-aluminum & walnut monitor displaying a Ludo board + two ivory dice.
 */
@Composable
internal fun PlayComputer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_computer_3d_1798817327663,
        contentDescription = null,
        cornerRadius = 12.dp,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size)
    )
}

/**
 * Local Multiplayer — Three turned-metal & lacquered Ludo pawns around a walnut mini-board pedestal.
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_multiplayer_3d_1798817328353,
        contentDescription = null,
        cornerRadius = 12.dp,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size)
    )
}

/**
 * Snakes & Ladders — Carved jade-emerald snake & dark walnut wooden ladder over inlaid marble tile.
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    StudioAssetImage(
        resId = R.drawable.img_mode_snakes_3d_1798817327010,
        contentDescription = null,
        cornerRadius = 12.dp,
        contentScale = ContentScale.Crop,
        modifier = modifier.size(size)
    )
}

/**
 * Refined architectural gift-box emblem (subtle brushed gold ribbon over warm ivory box).
 */
@Composable
internal fun GiftBox3DIcon(size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f

        // Box body
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldTop)
            ),
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
        drawRoundRect(
            color = PreviewPalette.GoldBorder,
            topLeft = Offset(w * 0.16f, h * 0.42f),
            size = Size(w * 0.68f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
            style = Stroke(width = stroke)
        )
        // Lid
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFFF6E6AE), PreviewPalette.GoldBottom)
            ),
            topLeft = Offset(w * 0.11f, h * 0.28f),
            size = Size(w * 0.78f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawRoundRect(
            color = PreviewPalette.GoldBorder,
            topLeft = Offset(w * 0.11f, h * 0.28f),
            size = Size(w * 0.78f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = stroke)
        )
        // Deep emerald center satin ribbon
        drawRect(
            color = PreviewPalette.Forest,
            topLeft = Offset(w * 0.43f, h * 0.28f),
            size = Size(w * 0.14f, h * 0.60f)
        )
        // Refined bow loops
        val bow = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.30f, h * 0.08f, w * 0.18f, h * 0.24f, w * 0.50f, h * 0.28f)
            cubicTo(w * 0.82f, h * 0.24f, w * 0.70f, h * 0.08f, w * 0.50f, h * 0.28f)
        }
        drawPath(bow, color = PreviewPalette.Forest, style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Refined brushed-gold championship cup emblem (clean adult geometric silhouette).
 */
@Composable
internal fun Trophy3DIcon(size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.055f

        // Cup handles
        drawArc(
            color = PreviewPalette.GoldHighlight,
            startAngle = 95f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(w * 0.11f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = PreviewPalette.GoldHighlight,
            startAngle = -90f,
            sweepAngle = 175f,
            useCenter = false,
            topLeft = Offset(w * 0.63f, h * 0.20f),
            size = Size(w * 0.26f, h * 0.30f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        // Cup chalice
        val cup = Path().apply {
            moveTo(w * 0.25f, h * 0.16f)
            lineTo(w * 0.75f, h * 0.16f)
            lineTo(w * 0.69f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.66f, w * 0.31f, h * 0.50f)
            close()
        }
        drawPath(
            path = cup,
            brush = Brush.linearGradient(
                listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldTop, PreviewPalette.GoldBottom)
            )
        )
        drawPath(cup, color = PreviewPalette.GoldBorder, style = Stroke(width = w * 0.03f, join = StrokeJoin.Round))
        // Stem + pedestal base
        drawRect(
            color = PreviewPalette.GoldTop,
            topLeft = Offset(w * 0.44f, h * 0.58f),
            size = Size(w * 0.12f, h * 0.17f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(PreviewPalette.GoldBorder, PreviewPalette.GoldHighlight, PreviewPalette.GoldBorder)
            ),
            topLeft = Offset(w * 0.27f, h * 0.74f),
            size = Size(w * 0.46f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    }
}

/**
 * Refined royal shield & crown crest emblem for Go Premium.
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
            brush = Brush.linearGradient(
                listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldTop, PreviewPalette.GoldBottom)
            )
        )
        drawPath(shield, color = PreviewPalette.GoldBorder, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))

        // Inner diamond facet
        val gem = Path().apply {
            moveTo(w * 0.50f, h * 0.30f)
            lineTo(w * 0.65f, h * 0.49f)
            lineTo(w * 0.50f, h * 0.69f)
            lineTo(w * 0.35f, h * 0.49f)
            close()
        }
        drawPath(gem, color = PreviewPalette.Forest)
        drawPath(gem, color = PreviewPalette.GoldHighlight.copy(alpha = 0.8f), style = Stroke(width = w * 0.025f))
    }
}
