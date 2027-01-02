package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.GoldAccent
import kotlin.math.asin
import kotlin.math.sqrt

internal fun boostTokenTone(color: Color, lift: Float): Color = Color(
    red = (color.red + (1f - color.red) * lift).coerceIn(0f, 1f),
    green = (color.green + (1f - color.green) * lift).coerceIn(0f, 1f),
    blue = (color.blue + (1f - color.blue) * lift).coerceIn(0f, 1f),
    alpha = 1f
)

private fun buildLocationPinPath(
    headCenter: Offset,
    headRadius: Float,
    tipY: Float,
    outPath: Path
): Path {
    val d = (tipY - headCenter.y).coerceAtLeast(headRadius * 1.08f)
    val sinAlpha = (headRadius / d).coerceIn(0.15f, 0.96f)
    val cosAlpha = sqrt((1f - sinAlpha * sinAlpha).coerceAtLeast(0f))
    val alphaDeg = Math.toDegrees(asin(sinAlpha.toDouble())).toFloat()

    val leftTanX = headCenter.x - headRadius * cosAlpha
    val leftTanY = headCenter.y + headRadius * sinAlpha
    val waistY = headCenter.y + d * 0.64f
    val waistHalfW = headRadius * 0.34f
    val arcRect = Rect(
        left = headCenter.x - headRadius,
        top = headCenter.y - headRadius,
        right = headCenter.x + headRadius,
        bottom = headCenter.y + headRadius
    )

    outPath.reset()
    outPath.moveTo(headCenter.x, tipY)
    // Smooth concave left flank sweeping up to left tangent of circular head
    outPath.cubicTo(
        headCenter.x - waistHalfW * 0.42f, tipY - d * 0.14f,
        headCenter.x - headRadius * 0.88f, waistY,
        leftTanX, leftTanY
    )
    // Perfectly round upper dome arc (SW -> W -> N -> E -> SE clockwise)
    outPath.arcTo(
        rect = arcRect,
        startAngleDegrees = 180f - alphaDeg,
        sweepAngleDegrees = 180f + 2f * alphaDeg,
        forceMoveTo = false
    )
    // Smooth concave right flank returning gracefully to the pin tip
    outPath.cubicTo(
        headCenter.x + headRadius * 0.88f, waistY,
        headCenter.x + waistHalfW * 0.42f, tipY - d * 0.14f,
        headCenter.x, tipY
    )
    outPath.close()
    return outPath
}

/**
 * Compact rounded player-color compartment holding the exact shared 3D glossy pin-shaped token,
 * used on the outer side of every Dice Display Area in both Ludo and Snakes & Ladders.
 */
@Composable
fun PlayerPinTokenBadge(
    color: PlayerColor,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 36.dp
) {
    val palette = color.palette()
    val pinPath = remember { Path() }
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(badgeSize)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.light.copy(alpha = if (isActive) 0.34f else 0.22f),
                        palette.base.copy(alpha = if (isActive) 0.46f else 0.30f),
                        palette.dark.copy(alpha = if (isActive) 0.56f else 0.38f)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) GoldAccent.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.32f)
                ),
                shape = shape
            )
            .padding(2.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.34f
            draw3dLocationPinToken(
                center = Offset(size.width * 0.5f, size.height * 0.58f),
                baseRadius = radius,
                color = color,
                pulseProgress = 0f,
                isSelectable = false,
                isActive = false,
                hopElevation = 0f,
                reusablePinPath = pinPath
            )
        }
    }
}

/**
 * Shared premium 3D glossy white/silver location-pin pawn token renderer used identically
 * across both **Ludo** and **Snakes & Ladders** so both modes share the exact same silhouette,
 * materials, highlights, shadows, proportions, and player-color identity.
 */
internal fun DrawScope.draw3dLocationPinToken(
    center: Offset,
    baseRadius: Float,
    color: PlayerColor,
    pulseProgress: Float = 0f,
    isSelectable: Boolean = false,
    isActive: Boolean = false,
    hopElevation: Float = 0f,
    reusablePinPath: Path? = null
) {
    val palette = color.palette()
    val r = baseRadius
    val hop = hopElevation.coerceIn(0f, 1.3f)

    // Balanced proportions anchored cleanly inside each board cell & socket
    val baseCenter = Offset(center.x, center.y + r * 0.30f)
    val baseRx = r * 0.86f
    val baseRy = r * 0.50f
    val baseDepth = r * 0.18f
    val headR = r * 0.68f
    val headCenter = Offset(center.x, center.y - r * 0.56f)
    val tipY = baseCenter.y - r * 0.01f

    // 1. Selectable pulsing golden halo or subtle active-turn ring around circular colored base
    if (isSelectable) {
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
    } else if (isActive) {
        val activeScale = 1.22f
        val activeW = baseRx * 2f * activeScale
        val activeH = (baseRy * 2f + baseDepth) * activeScale
        drawOval(
            color = GoldAccent.copy(alpha = 0.68f),
            topLeft = Offset(baseCenter.x - activeW / 2f, baseCenter.y + baseDepth * 0.35f - activeH / 2f),
            size = Size(activeW, activeH),
            style = Stroke(width = r * 0.14f)
        )
    }

    // 2. Subtle two-layer grounded 3D shadow underneath the token (responds to hop elevation)
    val shadowShiftY = baseDepth + r * (0.14f + hop * 0.50f)
    val outerShadowW = baseRx * (2.34f - hop * 0.22f)
    val outerShadowH = baseRy * (2.28f - hop * 0.18f)
    drawOval(
        color = com.example.ui.theme.BoardWoodMid.copy(alpha = (0.22f - hop * 0.06f).coerceAtLeast(0.06f)),
        topLeft = Offset(baseCenter.x - outerShadowW / 2f + r * 0.07f, baseCenter.y + shadowShiftY - outerShadowH / 2f),
        size = Size(outerShadowW, outerShadowH)
    )
    val coreShadowW = baseRx * (2.02f - hop * 0.26f)
    val coreShadowH = baseRy * (1.88f - hop * 0.22f)
    drawOval(
        color = com.example.ui.theme.BoardWoodDark.copy(alpha = (0.34f - hop * 0.10f).coerceAtLeast(0.10f)),
        topLeft = Offset(baseCenter.x - coreShadowW / 2f + r * 0.04f, baseCenter.y + shadowShiftY * 0.86f - coreShadowH / 2f),
        size = Size(coreShadowW, coreShadowH)
    )

    // 3. Player-colored 3D circular pedestal base
    val darkOutline = palette.dark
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
        color = com.example.ui.theme.BoardWoodDark.copy(alpha = 0.28f),
        topLeft = Offset(baseCenter.x - baseRx * 0.38f, tipY - baseRy * 0.26f),
        size = Size(baseRx * 0.76f, baseRy * 0.56f)
    )

    // 4. Rounded Location-Pin / Pawn-Shaped Upper Body (glossy white / silver finish)
    val pinPath = buildLocationPinPath(
        headCenter = headCenter,
        headRadius = headR,
        tipY = tipY,
        outPath = reusablePinPath ?: Path()
    )

    // Subtle drop shadow directly cast from pin body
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

    // Subtle glossy silver rim shading on lower-right contour for 3D cylindrical volume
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

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(coreHighlight, coreMid, palette.base, deepBase),
            center = Offset(headCenter.x - coreR * 0.30f, headCenter.y - coreR * 0.32f),
            radius = coreR * 1.56f
        ),
        radius = coreR,
        center = headCenter
    )

    drawCircle(
        color = boostTokenTone(palette.light, 0.30f).copy(alpha = 0.36f),
        radius = coreR * 0.84f,
        center = Offset(headCenter.x + coreR * 0.05f, headCenter.y + coreR * 0.06f),
        style = Stroke(width = coreR * 0.09f)
    )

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
