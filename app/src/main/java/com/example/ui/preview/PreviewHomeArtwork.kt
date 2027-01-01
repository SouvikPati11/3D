package com.example.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LudoTheme

/**
 * Subtle translucent tilted dice watermarks scattered softly on the cream background.
 */
@Composable
internal fun SubtleDiceWatermarkBackground(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    val tint = if (isDark) Color.White.copy(alpha = 0.045f) else Color(0xFFBFA97B).copy(alpha = 0.16f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun drawGhostDie(cx: Float, cy: Float, d: Float, deg: Float, pips: Int) {
            rotate(degrees = deg, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(cx - d / 2f, cy - d / 2f),
                    size = Size(d, d),
                    cornerRadius = CornerRadius(d * 0.22f, d * 0.22f),
                    style = Stroke(width = d * 0.08f)
                )
                val pr = d * 0.08f
                val off = d * 0.24f
                val pts = when (pips) {
                    4 -> listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                    else -> listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx, cy),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                }
                pts.forEach { drawCircle(tint, radius = pr, center = it) }
            }
        }
        drawGhostDie(w * 0.11f, h * 0.14f, w * 0.14f, -18f, 5)
        drawGhostDie(w * 0.90f, h * 0.13f, w * 0.15f, 16f, 4)
        drawGhostDie(w * 0.14f, h * 0.28f, w * 0.09f, 22f, 4)
        drawGhostDie(w * 0.88f, h * 0.29f, w * 0.10f, -14f, 5)
    }
}

/**
 * Central frameless 3D hero featuring the crowned "Ludo Master 3D" logo above an
 * isometric 3D Ludo board, golden halo, four glossy pawns, and a prominent center die.
 */
@Composable
internal fun HomeCentralHeroArt(modifier: Modifier = Modifier) {
    val isDark = LudoTheme.colors.isDark
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .testTag("redesign_hero_board")
    ) {
        // Crowned glossy "Ludo Master 3D" title emblem
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
        ) {
            CrownEmblem(
                size = 42.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-2).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Ludo",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color(0xFF0A5D2A),
                        modifier = Modifier.offset(x = 0.dp, y = 3.dp)
                    )
                    Text(
                        text = "Ludo",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = Color(0xFFFFCF24)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.offset(y = (-8).dp)
                ) {
                    Text(
                        text = "Master 3D",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp
                        ),
                        color = Color(0xFF084B21),
                        modifier = Modifier.offset(x = 0.dp, y = 2.5.dp)
                    )
                    Text(
                        text = "Master 3D",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (isDark) Color(0xFFEAFCEB) else Color(0xFF14823B)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(0.dp))

        // Isometric 3D Ludo Board + Golden Glow + 4 Pawns + Center 3D Die (no rectangular card!)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val boardW = minOf(w * 0.80f, 300.dp.toPx())
            val boardH = h * 0.62f
            val topY = h * 0.34f

            // Soft golden radial halo beneath board
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD84D).copy(alpha = if (isDark) 0.36f else 0.55f),
                        Color(0xFFFFE57F).copy(alpha = if (isDark) 0.14f else 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(cx, topY + boardH * 0.62f),
                    radius = boardW * 0.62f
                ),
                topLeft = Offset(cx - boardW * 0.60f, topY + boardH * 0.08f),
                size = Size(boardW * 1.20f, boardH * 1.02f)
            )

            // Crisp golden glow ring around board
            drawOval(
                color = Color(0xFFFFD54F).copy(alpha = if (isDark) 0.55f else 0.85f),
                topLeft = Offset(cx - boardW * 0.54f, topY + boardH * 0.18f),
                size = Size(boardW * 1.08f, boardH * 0.78f),
                style = Stroke(width = 4.dp.toPx())
            )

            // Board isometric diamond vertices
            val pTop = Offset(cx, topY - boardH * 0.08f)
            val pRight = Offset(cx + boardW * 0.44f, topY + boardH * 0.40f)
            val pBottom = Offset(cx, topY + boardH * 0.90f)
            val pLeft = Offset(cx - boardW * 0.44f, topY + boardH * 0.40f)
            val rimDepth = 10.dp.toPx()

            // Wooden beveled rim (lower extrusion)
            val rimPath = Path().apply {
                moveTo(pLeft.x, pLeft.y)
                lineTo(pBottom.x, pBottom.y)
                lineTo(pRight.x, pRight.y)
                lineTo(pRight.x, pRight.y + rimDepth)
                lineTo(pBottom.x, pBottom.y + rimDepth)
                lineTo(pLeft.x, pLeft.y + rimDepth)
                close()
            }
            drawPath(
                rimPath,
                Brush.horizontalGradient(
                    listOf(Color(0xFF9E6B24), Color(0xFFD6A044), Color(0xFF8C5B1B))
                )
            )

            // Top board slab (warm ivory)
            val topPath = Path().apply {
                moveTo(pTop.x, pTop.y)
                lineTo(pRight.x, pRight.y)
                lineTo(pBottom.x, pBottom.y)
                lineTo(pLeft.x, pLeft.y)
                close()
            }
            drawPath(topPath, Brush.verticalGradient(listOf(Color(0xFFFFFCF3), Color(0xFFEDE2C7))))

            fun lerp(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            fun boardPt(u: Float, v: Float): Offset {
                val topEdge = lerp(pTop, pRight, u)
                val botEdge = lerp(pLeft, pBottom, u)
                return lerp(topEdge, botEdge, v)
            }
            fun drawQuad(u0: Float, v0: Float, u1: Float, v1: Float, color: Color) {
                val q = Path().apply {
                    val a = boardPt(u0, v0)
                    val b = boardPt(u1, v0)
                    val c = boardPt(u1, v1)
                    val d = boardPt(u0, v1)
                    moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); lineTo(d.x, d.y); close()
                }
                drawPath(q, color)
                drawPath(q, Color(0xFFC9BA9A), style = Stroke(width = 1.dp.toPx()))
            }

            // Classic four colored quadrant homes (Green top-left, Yellow top-right, Red bottom-left, Blue bottom-right)
            drawQuad(0.05f, 0.05f, 0.38f, 0.38f, Color(0xFF28B952))
            drawQuad(0.62f, 0.05f, 0.95f, 0.38f, Color(0xFFFFCB28))
            drawQuad(0.05f, 0.62f, 0.38f, 0.95f, Color(0xFFEA352E))
            drawQuad(0.62f, 0.62f, 0.95f, 0.95f, Color(0xFF2090F0))

            // Home path arms leading to center
            drawQuad(0.41f, 0.14f, 0.59f, 0.42f, Color(0xFF3FD06A))
            drawQuad(0.58f, 0.41f, 0.86f, 0.59f, Color(0xFFFFDB58))
            drawQuad(0.14f, 0.41f, 0.42f, 0.59f, Color(0xFFF65C56))
            drawQuad(0.41f, 0.58f, 0.59f, 0.86f, Color(0xFF4CAEFF))

            // Outer wooden border outline
            drawPath(topPath, Color(0xFFB3822F), style = Stroke(width = 2.6.dp.toPx(), join = StrokeJoin.Round))

            // Back two pawns (Green & Yellow)
            draw3DPawn(
                baseCenter = boardPt(0.24f, 0.25f),
                pawnHeight = 46.dp.toPx(),
                lightColor = Color(0xFF7AF298),
                midColor = Color(0xFF1EB447),
                darkColor = Color(0xFF0A6624)
            )
            draw3DPawn(
                baseCenter = boardPt(0.76f, 0.25f),
                pawnHeight = 46.dp.toPx(),
                lightColor = Color(0xFFFFF08A),
                midColor = Color(0xFFFFC114),
                darkColor = Color(0xFFB57200)
            )

            // Prominent center 3D white isometric die
            drawIsometricDie(
                center = Offset(cx, topY + boardH * 0.31f),
                halfW = 24.dp.toPx(),
                halfH = 14.dp.toPx(),
                height = 28.dp.toPx()
            )

            // Front two pawns (Red & Blue)
            draw3DPawn(
                baseCenter = boardPt(0.23f, 0.72f),
                pawnHeight = 52.dp.toPx(),
                lightColor = Color(0xFFFF8F8A),
                midColor = Color(0xFFEB2D26),
                darkColor = Color(0xFF8C110E)
            )
            draw3DPawn(
                baseCenter = boardPt(0.77f, 0.72f),
                pawnHeight = 52.dp.toPx(),
                lightColor = Color(0xFF8FD0FF),
                midColor = Color(0xFF1D89F2),
                darkColor = Color(0xFF0C4891)
            )
        }
    }
}

private fun DrawScope.draw3DPawn(
    baseCenter: Offset,
    pawnHeight: Float,
    lightColor: Color,
    midColor: Color,
    darkColor: Color
) {
    val baseW = pawnHeight * 0.56f
    val baseH = pawnHeight * 0.22f
    val headR = pawnHeight * 0.22f
    val neckY = baseCenter.y - pawnHeight * 0.56f
    val headCenter = Offset(baseCenter.x, baseCenter.y - pawnHeight * 0.77f)

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(baseCenter.x - baseW * 0.56f, baseCenter.y - baseH * 0.38f),
        size = Size(baseW * 1.12f, baseH * 1.0f)
    )

    // Base rim
    drawOval(
        color = darkColor,
        topLeft = Offset(baseCenter.x - baseW * 0.50f, baseCenter.y - baseH * 0.52f),
        size = Size(baseW, baseH)
    )
    drawOval(
        brush = Brush.horizontalGradient(listOf(lightColor, midColor, darkColor)),
        topLeft = Offset(baseCenter.x - baseW * 0.48f, baseCenter.y - baseH * 0.68f),
        size = Size(baseW * 0.96f, baseH * 0.82f)
    )

    // Tapered body cone
    val body = Path().apply {
        moveTo(baseCenter.x - baseW * 0.36f, baseCenter.y - baseH * 0.22f)
        quadraticTo(baseCenter.x - baseW * 0.24f, neckY + pawnHeight * 0.20f, baseCenter.x - headR * 0.50f, neckY)
        lineTo(baseCenter.x + headR * 0.50f, neckY)
        quadraticTo(baseCenter.x + baseW * 0.24f, neckY + pawnHeight * 0.20f, baseCenter.x + baseW * 0.36f, baseCenter.y - baseH * 0.22f)
        close()
    }
    drawPath(body, Brush.horizontalGradient(listOf(lightColor, midColor, darkColor)))

    // Glossy collar ring
    drawOval(
        brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.8f), midColor, darkColor)),
        topLeft = Offset(baseCenter.x - headR * 0.72f, neckY - headR * 0.22f),
        size = Size(headR * 1.44f, headR * 0.42f)
    )

    // Glossy spherical head
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.92f), lightColor, midColor, darkColor),
            center = Offset(headCenter.x - headR * 0.32f, headCenter.y - headR * 0.34f),
            radius = headR * 1.45f
        ),
        radius = headR,
        center = headCenter
    )
}

private fun DrawScope.drawIsometricDie(center: Offset, halfW: Float, halfH: Float, height: Float) {
    val top = Offset(center.x, center.y - halfH)
    val right = Offset(center.x + halfW, center.y)
    val bottom = Offset(center.x, center.y + halfH)
    val left = Offset(center.x - halfW, center.y)
    val bRight = Offset(right.x, right.y + height)
    val bBottom = Offset(bottom.x, bottom.y + height)
    val bLeft = Offset(left.x, left.y + height)

    // Soft cast shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(center.x - halfW * 1.05f, bBottom.y - halfH * 0.85f),
        size = Size(halfW * 2.1f, halfH * 1.55f)
    )

    // Left face (cool light gray)
    val leftFace = Path().apply {
        moveTo(left.x, left.y); lineTo(bottom.x, bottom.y); lineTo(bBottom.x, bBottom.y); lineTo(bLeft.x, bLeft.y); close()
    }
    drawPath(leftFace, Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFFD5DAE2))))

    // Right face (deeper soft gray)
    val rightFace = Path().apply {
        moveTo(bottom.x, bottom.y); lineTo(right.x, right.y); lineTo(bRight.x, bRight.y); lineTo(bBottom.x, bBottom.y); close()
    }
    drawPath(rightFace, Brush.verticalGradient(listOf(Color(0xFFE0E4EB), Color(0xFFBCC4D1))))

    // Top face (bright glossy white)
    val topFace = Path().apply {
        moveTo(top.x, top.y); lineTo(right.x, right.y); lineTo(bottom.x, bottom.y); lineTo(left.x, left.y); close()
    }
    drawPath(topFace, Brush.verticalGradient(listOf(Color.White, Color(0xFFF5F6F8))))

    val stroke = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
    drawPath(leftFace, Color(0xFFAEB7C4), style = stroke)
    drawPath(rightFace, Color(0xFF9EA8B7), style = stroke)
    drawPath(topFace, Color(0xFFD0D6DF), style = stroke)

    val pipColor = Color(0xFF1D2430)
    // Top face pips (5)
    listOf(
        Offset(center.x, center.y - halfH * 0.45f),
        Offset(center.x - halfW * 0.42f, center.y),
        Offset(center.x, center.y),
        Offset(center.x + halfW * 0.42f, center.y),
        Offset(center.x, center.y + halfH * 0.45f)
    ).forEach { drawOval(pipColor, Offset(it.x - 3.6f, it.y - 2.2f), Size(7.2f, 4.4f)) }

    // Left face pips (3)
    listOf(0.24f to 0.30f, 0.50f to 0.52f, 0.76f to 0.74f).forEach { (u, v) ->
        val px = left.x + (bottom.x - left.x) * u
        val py = left.y + (bottom.y - left.y) * u + height * v
        drawCircle(pipColor, radius = 3.1f, center = Offset(px, py))
    }

    // Right face pips (4)
    listOf(0.26f to 0.28f, 0.74f to 0.28f, 0.26f to 0.72f, 0.74f to 0.72f).forEach { (u, v) ->
        val px = bottom.x + (right.x - bottom.x) * u
        val py = bottom.y + (right.y - bottom.y) * u + height * v
        drawCircle(pipColor, radius = 3.0f, center = Offset(px, py))
    }
}

/**
 * 3D Computer Monitor displaying two tilted glossy white dice — unmistakable "Play Computer".
 */
@Composable
internal fun PlayComputer3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Base shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(w * 0.22f, h * 0.84f),
            size = Size(w * 0.56f, h * 0.12f)
        )
        // Monitor stand neck & oval base
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF8C9BB0), Color(0xFFD5DCE6), Color(0xFF7D8DA3))),
            topLeft = Offset(w * 0.41f, h * 0.69f),
            size = Size(w * 0.18f, h * 0.16f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawOval(
            brush = Brush.verticalGradient(listOf(Color(0xFFE6ECF2), Color(0xFF96A5B8))),
            topLeft = Offset(w * 0.26f, h * 0.78f),
            size = Size(w * 0.48f, h * 0.13f)
        )

        // Outer beveled monitor frame (slightly angled perspective)
        drawRoundRect(
            color = Color(0xFF6B7B90),
            topLeft = Offset(w * 0.08f, h * 0.11f),
            size = Size(w * 0.84f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFF3F7FB), Color(0xFFBAC7D6))),
            topLeft = Offset(w * 0.09f, h * 0.10f),
            size = Size(w * 0.81f, h * 0.59f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        // Glossy blue monitor screen
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color(0xFF0A47A6), Color(0xFF1D80F5), Color(0xFF47B7FF)),
                start = Offset(w * 0.14f, h * 0.15f),
                end = Offset(w * 0.84f, h * 0.63f)
            ),
            topLeft = Offset(w * 0.15f, h * 0.16f),
            size = Size(w * 0.69f, h * 0.47f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Screen diagonal glass reflection
        val shine = Path().apply {
            moveTo(w * 0.16f, h * 0.17f); lineTo(w * 0.54f, h * 0.17f)
            lineTo(w * 0.30f, h * 0.62f); lineTo(w * 0.16f, h * 0.62f); close()
        }
        drawPath(shine, Color.White.copy(alpha = 0.16f))

        // Two tilted 3D white dice inside the computer screen
        fun drawMiniDie(cx: Float, cy: Float, d: Float, deg: Float, fivePips: Boolean) {
            withTransform({ rotate(deg, Offset(cx, cy)) }) {
                drawRoundRect(
                    color = Color(0xFF092A5E).copy(alpha = 0.35f),
                    topLeft = Offset(cx - d / 2f + 2f, cy - d / 2f + 4f),
                    size = Size(d, d),
                    cornerRadius = CornerRadius(d * 0.22f, d * 0.22f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDDE3EC))),
                    topLeft = Offset(cx - d / 2f, cy - d / 2f),
                    size = Size(d, d),
                    cornerRadius = CornerRadius(d * 0.22f, d * 0.22f)
                )
                drawRoundRect(
                    color = Color(0xFFAEB9C9),
                    topLeft = Offset(cx - d / 2f, cy - d / 2f),
                    size = Size(d, d),
                    cornerRadius = CornerRadius(d * 0.22f, d * 0.22f),
                    style = Stroke(width = 1.4f)
                )
                val pr = d * 0.105f
                val off = d * 0.25f
                val pipColor = Color(0xFF1A2230)
                val pts = if (fivePips) {
                    listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx, cy),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                } else {
                    listOf(
                        Offset(cx - off, cy - off), Offset(cx + off, cy - off),
                        Offset(cx - off, cy + off), Offset(cx + off, cy + off)
                    )
                }
                pts.forEach { drawCircle(pipColor, pr, it) }
            }
        }
        drawMiniDie(w * 0.38f, h * 0.42f, w * 0.26f, -14f, fivePips = true)
        drawMiniDie(w * 0.62f, h * 0.37f, w * 0.25f, 16f, fivePips = false)
    }
}

/**
 * Three glossy 3D player tokens (Blue, Green, foreground Red) around a mini Ludo board base.
 */
@Composable
internal fun LocalMultiplayer3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Mini Ludo board oval pad beneath pawns
        drawOval(
            color = Color(0xFFD9CBA8),
            topLeft = Offset(w * 0.06f, h * 0.68f),
            size = Size(w * 0.88f, h * 0.25f)
        )
        drawOval(
            color = Color(0xFFFBF3DD),
            topLeft = Offset(w * 0.09f, h * 0.66f),
            size = Size(w * 0.82f, h * 0.21f)
        )

        // Left Blue pawn
        draw3DPawn(
            baseCenter = Offset(w * 0.25f, h * 0.78f),
            pawnHeight = h * 0.56f,
            lightColor = Color(0xFF8FD0FF),
            midColor = Color(0xFF1A86F0),
            darkColor = Color(0xFF0A438A)
        )
        // Right Green pawn
        draw3DPawn(
            baseCenter = Offset(w * 0.75f, h * 0.78f),
            pawnHeight = h * 0.56f,
            lightColor = Color(0xFF8BF5A4),
            midColor = Color(0xFF1EB447),
            darkColor = Color(0xFF0B6222)
        )
        // Center-front Red pawn (larger foreground focal point)
        draw3DPawn(
            baseCenter = Offset(w * 0.50f, h * 0.86f),
            pawnHeight = h * 0.68f,
            lightColor = Color(0xFFFF9691),
            midColor = Color(0xFFEB2B24),
            darkColor = Color(0xFF8C100C)
        )
    }
}

/**
 * Glossy 3D green coiled snake next to a tilted wooden ladder — unmistakable "Snakes & Ladders".
 */
@Composable
internal fun SnakesAndLadders3DIcon(
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle colorful checkered board tile base
        drawRoundRect(
            color = Color(0xFFF3E7C6),
            topLeft = Offset(w * 0.08f, h * 0.72f),
            size = Size(w * 0.84f, h * 0.19f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawRoundRect(color = Color(0xFF81D4FA), topLeft = Offset(w * 0.12f, h * 0.75f), size = Size(w * 0.24f, h * 0.13f), cornerRadius = CornerRadius(4f, 4f))
        drawRoundRect(color = Color(0xFFFFE082), topLeft = Offset(w * 0.38f, h * 0.75f), size = Size(w * 0.24f, h * 0.13f), cornerRadius = CornerRadius(4f, 4f))
        drawRoundRect(color = Color(0xFFA5D6A7), topLeft = Offset(w * 0.64f, h * 0.75f), size = Size(w * 0.24f, h * 0.13f), cornerRadius = CornerRadius(4f, 4f))

        // Tilted 3D golden wooden ladder (right side)
        withTransform({ rotate(20f, Offset(w * 0.66f, h * 0.48f)) }) {
            val railW = w * 0.075f
            val lLeft = w * 0.52f
            val lRight = w * 0.74f
            val lTop = h * 0.12f
            val lH = h * 0.70f

            // Ladder drop shadow
            drawRoundRect(color = Color.Black.copy(alpha = 0.14f), topLeft = Offset(lLeft + 4f, lTop + 4f), size = Size(railW, lH), cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = Color.Black.copy(alpha = 0.14f), topLeft = Offset(lRight + 4f, lTop + 4f), size = Size(railW, lH), cornerRadius = CornerRadius(8f, 8f))

            // Four rungs
            for (i in 0..3) {
                val ry = lTop + lH * (0.16f + i * 0.22f)
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFCF5C), Color(0xFFD67E00))),
                    topLeft = Offset(lLeft + railW * 0.4f, ry),
                    size = Size(lRight - lLeft, h * 0.068f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            // Left & right wooden rails
            listOf(lLeft, lRight).forEach { rx ->
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFDF7A), Color(0xFFE6910A), Color(0xFFA85C00))),
                    topLeft = Offset(rx, lTop),
                    size = Size(railW, lH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }

        // Glossy 3D green coiled snake (left side)
        val snakePath = Path().apply {
            moveTo(w * 0.28f, h * 0.28f)
            cubicTo(w * 0.12f, h * 0.34f, w * 0.48f, h * 0.50f, w * 0.32f, h * 0.64f)
            cubicTo(w * 0.18f, h * 0.74f, w * 0.16f, h * 0.80f, w * 0.38f, h * 0.80f)
        }
        drawPath(snakePath, Color(0xFF0A5E21), style = Stroke(width = w * 0.17f, cap = StrokeCap.Round))
        drawPath(
            snakePath,
            Brush.linearGradient(listOf(Color(0xFF6EF065), Color(0xFF1EB838), Color(0xFF0C7B28))),
            style = Stroke(width = w * 0.135f, cap = StrokeCap.Round)
        )
        drawPath(
            snakePath,
            Color(0xFFC5FFB2).copy(alpha = 0.6f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )

        // Snake head
        val hx = w * 0.31f
        val hy = h * 0.26f
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xFF8CFF78), Color(0xFF1EB838), Color(0xFF0B6622)),
                center = Offset(hx - w * 0.05f, hy - h * 0.05f),
                radius = w * 0.20f
            ),
            topLeft = Offset(hx - w * 0.14f, hy - h * 0.10f),
            size = Size(w * 0.28f, h * 0.21f)
        )
        // Friendly eyes & red forked tongue
        drawCircle(Color.White, radius = w * 0.042f, center = Offset(hx - w * 0.02f, hy - h * 0.01f))
        drawCircle(Color.White, radius = w * 0.040f, center = Offset(hx + w * 0.08f, hy - h * 0.01f))
        drawCircle(Color(0xFF102010), radius = w * 0.022f, center = Offset(hx - w * 0.01f, hy - h * 0.01f))
        drawCircle(Color(0xFF102010), radius = w * 0.022f, center = Offset(hx + w * 0.09f, hy - h * 0.01f))
        val tongue = Path().apply {
            moveTo(hx + w * 0.12f, hy + h * 0.04f)
            lineTo(hx + w * 0.21f, hy + h * 0.07f)
            lineTo(hx + w * 0.24f, hy + h * 0.03f)
            moveTo(hx + w * 0.21f, hy + h * 0.07f)
            lineTo(hx + w * 0.24f, hy + h * 0.11f)
        }
        drawPath(tongue, Color(0xFFE82B2B), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

/**
 * Compact 3D golden gift box with bright red ribbon & bow for Daily Rewards.
 */
@Composable
internal fun GiftBox3DIcon(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Box body
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFD84D), Color(0xFFF0A202))),
            topLeft = Offset(w * 0.12f, h * 0.38f),
            size = Size(w * 0.76f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
        // Lid
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFE673), Color(0xFFF4B206))),
            topLeft = Offset(w * 0.08f, h * 0.26f),
            size = Size(w * 0.84f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        // Vertical red ribbon
        drawRect(Color(0xFFE62D2D), Offset(w * 0.43f, h * 0.26f), Size(w * 0.14f, h * 0.64f))
        // Red bow loops
        drawOval(Color(0xFFFF4A4A), Offset(w * 0.22f, h * 0.09f), Size(w * 0.28f, h * 0.22f))
        drawOval(Color(0xFFFF4A4A), Offset(w * 0.50f, h * 0.09f), Size(w * 0.28f, h * 0.22f))
        drawCircle(Color(0xFFC91C1C), radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.23f))
    }
}

/**
 * Compact 3D golden trophy cup with subtle green-gold laurel glow for Daily Challenge.
 */
@Composable
internal fun Trophy3DIcon(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Handles
        drawArc(
            color = Color(0xFFD68D00),
            startAngle = 90f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.10f, h * 0.20f), size = Size(w * 0.22f, h * 0.30f),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color(0xFFD68D00),
            startAngle = -90f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.68f, h * 0.20f), size = Size(w * 0.22f, h * 0.30f),
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
        )
        // Cup
        val cup = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            quadraticTo(w * 0.72f, h * 0.60f, w * 0.50f, h * 0.62f)
            quadraticTo(w * 0.28f, h * 0.60f, w * 0.24f, h * 0.14f)
            close()
        }
        drawPath(cup, Brush.horizontalGradient(listOf(Color(0xFFFFEC80), Color(0xFFF6B700), Color(0xFFCC7E00))))
        // Stem & pedestal
        drawRect(Color(0xFFD99000), Offset(w * 0.44f, h * 0.60f), Size(w * 0.12f, h * 0.16f))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFFDF5C), Color(0xFFB56E00))),
            topLeft = Offset(w * 0.28f, h * 0.74f),
            size = Size(w * 0.44f, h * 0.16f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }
}

/**
 * Compact 3D golden VIP shield with crown for Go Premium.
 */
@Composable
internal fun VipShield3DIcon(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.26f)
            lineTo(w * 0.80f, h * 0.68f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.20f, h * 0.68f)
            lineTo(w * 0.14f, h * 0.26f)
            close()
        }
        drawPath(shield, Brush.verticalGradient(listOf(Color(0xFFFFE673), Color(0xFFE69900))))
        drawPath(shield, Color(0xFF9C6400), style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
        // Mini crown accent on top center
        val crown = Path().apply {
            moveTo(w * 0.34f, h * 0.52f)
            lineTo(w * 0.30f, h * 0.32f)
            lineTo(w * 0.42f, h * 0.42f)
            lineTo(w * 0.50f, h * 0.26f)
            lineTo(w * 0.58f, h * 0.42f)
            lineTo(w * 0.70f, h * 0.32f)
            lineTo(w * 0.66f, h * 0.52f)
            close()
        }
        drawPath(crown, Color(0xFF7D4800))
        drawCircle(Color(0xFFE82B2B), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.66f))
    }
}
