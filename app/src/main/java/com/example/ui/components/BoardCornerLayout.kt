package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Measures the top and bottom corner dice rows at their exact natural heights first, then sizes
 * the square game board to fill the remaining vertical space (capped by width) and centers the
 * entire `[Top Row] + boardGap + [Board] + boardGap + [Bottom Row]` cluster vertically.
 *
 * This guarantees:
 * - Zero clipping of dice controls or countdown indicators on compact screens (`320x470`, split screen, large font scale).
 * - Maximum possible board size without wasting space on speculative height reservations.
 * - Consistent tight gap (`boardGap`) between corner dice areas and the board across all aspect ratios.
 */
@Composable
fun TightBoardWithCornerRows(
    boardGap: Dp,
    minRowWidth: Dp,
    topRow: @Composable () -> Unit,
    board: @Composable () -> Unit,
    bottomRow: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            topRow()
            board()
            bottomRow()
        },
        modifier = modifier
    ) { measurables, constraints ->
        val gapPx = boardGap.roundToPx()
        val maxW = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
        val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight else maxW
        val minRowWidthPx = minRowWidth.roundToPx()

        val initialRowWidth = if (maxW > maxH) {
            maxOf(maxH - 180.dp.roundToPx(), minRowWidthPx).coerceAtMost(maxW)
        } else {
            maxW
        }
        val rowConstraints = Constraints(
            minWidth = initialRowWidth,
            maxWidth = initialRowWidth,
            minHeight = 0,
            maxHeight = (maxH / 2).coerceAtLeast(0)
        )

        val topPlaceable = measurables[0].measure(rowConstraints)
        val bottomPlaceable = measurables[2].measure(rowConstraints)

        val availableForBoard = (maxH - topPlaceable.height - bottomPlaceable.height - gapPx * 2)
            .coerceAtLeast(0)
        val boardSide = minOf(maxW, availableForBoard)
        val boardPlaceable = measurables[1].measure(Constraints.fixed(boardSide, boardSide))

        val totalHeight = topPlaceable.height + gapPx + boardPlaceable.height + gapPx + bottomPlaceable.height
        val startY = ((maxH - totalHeight) / 2).coerceAtLeast(0)

        val layoutW = if (constraints.hasBoundedWidth) maxW else maxOf(boardSide, topPlaceable.width, bottomPlaceable.width)
        val layoutH = if (constraints.hasBoundedHeight) maxH else totalHeight

        layout(layoutW, layoutH) {
            val topX = ((layoutW - topPlaceable.width) / 2).coerceAtLeast(0)
            val boardX = ((layoutW - boardPlaceable.width) / 2).coerceAtLeast(0)
            val bottomX = ((layoutW - bottomPlaceable.width) / 2).coerceAtLeast(0)

            topPlaceable.placeRelative(topX, startY)
            val boardY = startY + topPlaceable.height + gapPx
            boardPlaceable.placeRelative(boardX, boardY)
            val bottomY = boardY + boardPlaceable.height + gapPx
            bottomPlaceable.placeRelative(bottomX, bottomY)
        }
    }
}
