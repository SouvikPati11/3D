package com.example.game

data class GridCoord(val col: Int, val row: Int) {
    fun centerPoint(): BoardPoint = BoardPoint(col + 0.5f, row + 0.5f)
}

data class BoardPoint(val x: Float, val y: Float)

object LudoBoardGeometry {
    const val GRID_SIZE = 15
    const val TRACK_LENGTH = 52
    const val FINISH_PROGRESS = 56

    // 52-cell outer clockwise track starting at Red's start square (col 1, row 6)
    val OUTER_TRACK: List<GridCoord> = listOf(
        // 0..4: Red start arm moving right
        GridCoord(1, 6), GridCoord(2, 6), GridCoord(3, 6), GridCoord(4, 6), GridCoord(5, 6),
        // 5..10: Moving up left side of top arm
        GridCoord(6, 5), GridCoord(6, 4), GridCoord(6, 3), GridCoord(6, 2), GridCoord(6, 1), GridCoord(6, 0),
        // 11: Top center entry before Green home stretch
        GridCoord(7, 0),
        // 12..17: Moving down right side of top arm (Green start at 13)
        GridCoord(8, 0), GridCoord(8, 1), GridCoord(8, 2), GridCoord(8, 3), GridCoord(8, 4), GridCoord(8, 5),
        // 18..23: Moving right top side of right arm
        GridCoord(9, 6), GridCoord(10, 6), GridCoord(11, 6), GridCoord(12, 6), GridCoord(13, 6), GridCoord(14, 6),
        // 24: Right center entry before Yellow home stretch
        GridCoord(14, 7),
        // 25..30: Moving left bottom side of right arm (Yellow start at 26)
        GridCoord(14, 8), GridCoord(13, 8), GridCoord(12, 8), GridCoord(11, 8), GridCoord(10, 8), GridCoord(9, 8),
        // 31..36: Moving down right side of bottom arm
        GridCoord(8, 9), GridCoord(8, 10), GridCoord(8, 11), GridCoord(8, 12), GridCoord(8, 13), GridCoord(8, 14),
        // 37: Bottom center entry before Blue home stretch
        GridCoord(7, 14),
        // 38..43: Moving up left side of bottom arm (Blue start at 39)
        GridCoord(6, 14), GridCoord(6, 13), GridCoord(6, 12), GridCoord(6, 11), GridCoord(6, 10), GridCoord(6, 9),
        // 44..49: Moving left bottom side of left arm
        GridCoord(5, 8), GridCoord(4, 8), GridCoord(3, 8), GridCoord(2, 8), GridCoord(1, 8), GridCoord(0, 8),
        // 50: Left center entry before Red home stretch
        GridCoord(0, 7),
        // 51: Top-left corner square before Red start
        GridCoord(0, 6)
    )

    val START_TRACK_INDICES: Set<Int> = setOf(0, 13, 26, 39)
    val STAR_SAFE_INDICES: Set<Int> = setOf(8, 21, 34, 47)
    val SAFE_TRACK_INDICES: Set<Int> = START_TRACK_INDICES + STAR_SAFE_INDICES

    // 5 colored home-stretch cells for progress 51..55
    val HOME_STRETCH_COORDS: Map<PlayerColor, List<GridCoord>> = mapOf(
        PlayerColor.RED to listOf(
            GridCoord(1, 7), GridCoord(2, 7), GridCoord(3, 7), GridCoord(4, 7), GridCoord(5, 7)
        ),
        PlayerColor.GREEN to listOf(
            GridCoord(7, 1), GridCoord(7, 2), GridCoord(7, 3), GridCoord(7, 4), GridCoord(7, 5)
        ),
        PlayerColor.YELLOW to listOf(
            GridCoord(13, 7), GridCoord(12, 7), GridCoord(11, 7), GridCoord(10, 7), GridCoord(9, 7)
        ),
        PlayerColor.BLUE to listOf(
            GridCoord(7, 13), GridCoord(7, 12), GridCoord(7, 11), GridCoord(7, 10), GridCoord(7, 9)
        )
    )

    // 4 token dock slots inside each 6x6 home yard (15x15 grid coordinates)
    val HOME_BASE_SLOTS: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(2.0f, 2.0f), BoardPoint(4.0f, 2.0f),
            BoardPoint(2.0f, 4.0f), BoardPoint(4.0f, 4.0f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(11.0f, 2.0f), BoardPoint(13.0f, 2.0f),
            BoardPoint(11.0f, 4.0f), BoardPoint(13.0f, 4.0f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(11.0f, 11.0f), BoardPoint(13.0f, 11.0f),
            BoardPoint(11.0f, 13.0f), BoardPoint(13.0f, 13.0f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(2.0f, 11.0f), BoardPoint(4.0f, 11.0f),
            BoardPoint(2.0f, 13.0f), BoardPoint(4.0f, 13.0f)
        )
    )

    // Neat resting positions inside each player's central finishing triangle
    val FINISH_SLOTS: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(6.42f, 7.12f), BoardPoint(6.42f, 7.88f),
            BoardPoint(6.78f, 7.36f), BoardPoint(6.78f, 7.64f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(7.12f, 6.42f), BoardPoint(7.88f, 6.42f),
            BoardPoint(7.36f, 6.78f), BoardPoint(7.64f, 6.78f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(8.58f, 7.12f), BoardPoint(8.58f, 7.88f),
            BoardPoint(8.22f, 7.36f), BoardPoint(8.22f, 7.64f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(7.12f, 8.58f), BoardPoint(7.88f, 8.58f),
            BoardPoint(7.36f, 8.22f), BoardPoint(7.64f, 8.22f)
        )
    )

    fun buildActiveColors(playerCount: Int, humanColor: PlayerColor): List<PlayerColor> {
        return when (playerCount) {
            2 -> listOf(humanColor, humanColor.opposite())
            3 -> {
                val c2 = humanColor.nextClockwise()
                val c3 = c2.nextClockwise()
                listOf(humanColor, c2, c3)
            }
            else -> {
                val c2 = humanColor.nextClockwise()
                val c3 = c2.nextClockwise()
                val c4 = c3.nextClockwise()
                listOf(humanColor, c2, c3, c4)
            }
        }
    }

    fun getTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (color.startTrackIndex + progress) % TRACK_LENGTH
    }

    fun isSafeProgress(color: PlayerColor, progress: Int): Boolean {
        if (progress < 0 || progress >= 51) return true
        val trackIdx = getTrackIndex(color, progress) ?: return true
        return trackIdx in SAFE_TRACK_INDICES
    }

    fun getBoardPoint(color: PlayerColor, tokenId: Int, progress: Int): BoardPoint {
        return when {
            progress < 0 -> HOME_BASE_SLOTS.getValue(color)[tokenId.coerceIn(0, 3)]
            progress in 0..50 -> {
                val idx = getTrackIndex(color, progress)!!
                OUTER_TRACK[idx].centerPoint()
            }
            progress in 51..55 -> {
                HOME_STRETCH_COORDS.getValue(color)[progress - 51].centerPoint()
            }
            else -> FINISH_SLOTS.getValue(color)[tokenId.coerceIn(0, 3)]
        }
    }
}
