package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * Custom vector Canvas icon explicitly showing BOTH a wooden two-rail ladder
 * with rungs and a curved S-shaped snake with eyes for Snakes & Ladders.
 */
@Composable
fun SnakesAndLaddersIcon(
    modifier: Modifier = Modifier,
    ladderRailColor: Color = Color(0xFFB46924),
    ladderRungColor: Color = Color(0xFFD99344),
    snakeBodyColor: Color = Color(0xFF1F9D55),
    snakeHighlightColor: Color = Color(0xFFA7F3D0),
    iconDescription: String = "Snakes and Ladders icon"
) {
    Canvas(
        modifier = modifier
            .testTag("snakes_ladders_custom_icon")
            .semantics { contentDescription = iconDescription }
    ) {
        val w = size.width
        val h = size.height

        // 1. Two-rail wooden ladder on the left-to-top-right diagonal
        val rail1Start = Offset(w * 0.18f, h * 0.86f)
        val rail1End = Offset(w * 0.44f, h * 0.14f)
        val rail2Start = Offset(w * 0.40f, h * 0.88f)
        val rail2End = Offset(w * 0.66f, h * 0.16f)

        val rungFractions = floatArrayOf(0.22f, 0.44f, 0.66f, 0.84f)
        rungFractions.forEach { t ->
            val lx = rail1Start.x + (rail1End.x - rail1Start.x) * t
            val ly = rail1Start.y + (rail1End.y - rail1Start.y) * t
            val rx = rail2Start.x + (rail2End.x - rail2Start.x) * t
            val ry = rail2Start.y + (rail2End.y - rail2Start.y) * t
            drawLine(
                color = ladderRungColor,
                start = Offset(lx, ly),
                end = Offset(rx, ry),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round
            )
        }

        drawLine(
            color = ladderRailColor,
            start = rail1Start,
            end = rail1End,
            strokeWidth = w * 0.095f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = ladderRailColor,
            start = rail2Start,
            end = rail2End,
            strokeWidth = w * 0.095f,
            cap = StrokeCap.Round
        )

        // 2. Curved S-shaped snake foregrounding the right/lower side
        val snakePath = Path().apply {
            moveTo(w * 0.68f, h * 0.24f)
            cubicTo(
                w * 0.96f, h * 0.34f,
                w * 0.42f, h * 0.56f,
                w * 0.78f, h * 0.72f
            )
            cubicTo(
                w * 0.92f, h * 0.78f,
                w * 0.76f, h * 0.90f,
                w * 0.56f, h * 0.86f
            )
        }

        // Subtle shadow
        drawPath(
            path = snakePath,
            color = com.example.ui.theme.BoardWoodMid.copy(alpha = 0.20f),
            style = Stroke(width = w * 0.19f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Snake outer body
        drawPath(
            path = snakePath,
            color = snakeBodyColor,
            style = Stroke(width = w * 0.155f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Snake highlight stripe
        drawPath(
            path = snakePath,
            color = snakeHighlightColor.copy(alpha = 0.82f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Snake head + crisp white/dark eyes
        val headCenter = Offset(w * 0.66f, h * 0.22f)
        val headR = w * 0.125f
        drawCircle(
            color = snakeBodyColor,
            radius = headR,
            center = headCenter
        )
        val leftEye = Offset(headCenter.x - headR * 0.35f, headCenter.y - headR * 0.18f)
        val rightEye = Offset(headCenter.x + headR * 0.35f, headCenter.y - headR * 0.18f)
        drawCircle(color = Color.White, radius = headR * 0.32f, center = leftEye)
        drawCircle(color = Color.White, radius = headR * 0.32f, center = rightEye)
        drawCircle(color = com.example.ui.theme.BoardWoodDark, radius = headR * 0.17f, center = leftEye)
        drawCircle(color = com.example.ui.theme.BoardWoodDark, radius = headR * 0.17f, center = rightEye)
    }
}
