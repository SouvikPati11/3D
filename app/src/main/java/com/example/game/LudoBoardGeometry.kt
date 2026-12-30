package com.example.game

data class GridCoord(val col: Int, val row: Int) {
    fun centerPoint(): BoardPoint = BoardPoint(col + 0.5f, row + 0.5f)
}

data class BoardPoint(val x: Float, val y: Float)

/**
 * Pure visual board orientation mapping that places the selected anchor player color
 * at the Bottom-Left corner while preserving the canonical clockwise cycle:
 * - RED selected:    BL=Red,    TL=Green,  TR=Yellow, BR=Blue   (0° CW)
 * - BLUE selected:   BL=Blue,   TL=Red,    TR=Green,  BR=Yellow (90° CW)
 * - YELLOW selected: BL=Yellow, TL=Blue,   TR=Red,    BR=Green  (180° CW)
 * - GREEN selected:  BL=Green,  TL=Yellow, TR=Blue,   BR=Red    (270° CW)
 */
enum class BoardOrientation(
    val anchorBottomLeft: PlayerColor,
    val quarterTurnsClockwise: Int
) {
    RED_BOTTOM_LEFT(PlayerColor.RED, 0),
    BLUE_BOTTOM_LEFT(PlayerColor.BLUE, 1),
    YELLOW_BOTTOM_LEFT(PlayerColor.YELLOW, 2),
    GREEN_BOTTOM_LEFT(PlayerColor.GREEN, 3);

    val bottomLeft: PlayerColor get() = anchorBottomLeft

    val topLeft: PlayerColor
        get() = when (this) {
            RED_BOTTOM_LEFT -> PlayerColor.GREEN
            BLUE_BOTTOM_LEFT -> PlayerColor.RED
            YELLOW_BOTTOM_LEFT -> PlayerColor.BLUE
            GREEN_BOTTOM_LEFT -> PlayerColor.YELLOW
        }

    val topRight: PlayerColor
        get() = when (this) {
            RED_BOTTOM_LEFT -> PlayerColor.YELLOW
            BLUE_BOTTOM_LEFT -> PlayerColor.GREEN
            YELLOW_BOTTOM_LEFT -> PlayerColor.RED
            GREEN_BOTTOM_LEFT -> PlayerColor.BLUE
        }

    val bottomRight: PlayerColor
        get() = when (this) {
            RED_BOTTOM_LEFT -> PlayerColor.BLUE
            BLUE_BOTTOM_LEFT -> PlayerColor.YELLOW
            YELLOW_BOTTOM_LEFT -> PlayerColor.GREEN
            GREEN_BOTTOM_LEFT -> PlayerColor.RED
        }

    fun rotateGridCoord(
        coord: GridCoord,
        gridSize: Int = LudoBoardGeometry.GRID_SIZE
    ): GridCoord {
        val last = gridSize - 1
        return when (quarterTurnsClockwise) {
            1 -> GridCoord(last - coord.row, coord.col)
            2 -> GridCoord(last - coord.col, last - coord.row)
            3 -> GridCoord(coord.row, last - coord.col)
            else -> coord
        }
    }

    fun rotateBoardPoint(
        point: BoardPoint,
        gridSize: Float = LudoBoardGeometry.GRID_SIZE.toFloat()
    ): BoardPoint = when (quarterTurnsClockwise) {
        1 -> BoardPoint(gridSize - point.y, point.x)
        2 -> BoardPoint(gridSize - point.x, gridSize - point.y)
        3 -> BoardPoint(point.y, gridSize - point.x)
        else -> point
    }

    fun homeBaseOrigin(color: PlayerColor): Pair<Int, Int> = when (color) {
        topLeft -> 0 to 0
        topRight -> 9 to 0
        bottomRight -> 9 to 9
        else -> 0 to 9
    }

    fun isTopHomeBase(color: PlayerColor): Boolean =
        color == topLeft || color == topRight

    fun rotateAngleDeg(baseAngleDeg: Float): Float =
        (baseAngleDeg + quarterTurnsClockwise * 90f) % 360f

    companion object {
        fun forBottomLeftColor(color: PlayerColor): BoardOrientation = when (color) {
            PlayerColor.RED -> RED_BOTTOM_LEFT
            PlayerColor.BLUE -> BLUE_BOTTOM_LEFT
            PlayerColor.YELLOW -> YELLOW_BOTTOM_LEFT
            PlayerColor.GREEN -> GREEN_BOTTOM_LEFT
        }
    }
}

object LudoBoardGeometry {
    const val GRID_SIZE = 15
    const val TRACK_LENGTH = 52
    const val FINISH_PROGRESS = 56

    // 52-cell outer clockwise track starting at Red's start square (col 6, row 13 - Bottom-Left home)
    val OUTER_TRACK: List<GridCoord> = listOf(
        // 0..4: Red start arm moving up
        GridCoord(6, 13), GridCoord(6, 12), GridCoord(6, 11), GridCoord(6, 10), GridCoord(6, 9),
        // 5..10: Moving left along bottom side of left arm
        GridCoord(5, 8), GridCoord(4, 8), GridCoord(3, 8), GridCoord(2, 8), GridCoord(1, 8), GridCoord(0, 8),
        // 11: Left center entry before Green home stretch
        GridCoord(0, 7),
        // 12..17: Moving right along top side of left arm (Green start at 13)
        GridCoord(0, 6), GridCoord(1, 6), GridCoord(2, 6), GridCoord(3, 6), GridCoord(4, 6), GridCoord(5, 6),
        // 18..23: Moving up along left side of top arm
        GridCoord(6, 5), GridCoord(6, 4), GridCoord(6, 3), GridCoord(6, 2), GridCoord(6, 1), GridCoord(6, 0),
        // 24: Top center entry before Yellow home stretch
        GridCoord(7, 0),
        // 25..30: Moving down along right side of top arm (Yellow start at 26)
        GridCoord(8, 0), GridCoord(8, 1), GridCoord(8, 2), GridCoord(8, 3), GridCoord(8, 4), GridCoord(8, 5),
        // 31..36: Moving right along top side of right arm
        GridCoord(9, 6), GridCoord(10, 6), GridCoord(11, 6), GridCoord(12, 6), GridCoord(13, 6), GridCoord(14, 6),
        // 37: Right center entry before Blue home stretch
        GridCoord(14, 7),
        // 38..43: Moving left along bottom side of right arm (Blue start at 39)
        GridCoord(14, 8), GridCoord(13, 8), GridCoord(12, 8), GridCoord(11, 8), GridCoord(10, 8), GridCoord(9, 8),
        // 44..49: Moving down along right side of bottom arm
        GridCoord(8, 9), GridCoord(8, 10), GridCoord(8, 11), GridCoord(8, 12), GridCoord(8, 13), GridCoord(8, 14),
        // 50: Bottom center entry before Red home stretch
        GridCoord(7, 14),
        // 51: Bottom-left corner square before Red start
        GridCoord(6, 14)
    )

    val START_TRACK_INDICES: Set<Int> = setOf(0, 13, 26, 39)
    val STAR_SAFE_INDICES: Set<Int> = setOf(8, 21, 34, 47)
    val SAFE_TRACK_INDICES: Set<Int> = START_TRACK_INDICES + STAR_SAFE_INDICES

    // 5 colored home-stretch cells for progress 51..55
    val HOME_STRETCH_COORDS: Map<PlayerColor, List<GridCoord>> = mapOf(
        PlayerColor.RED to listOf(
            GridCoord(7, 13), GridCoord(7, 12), GridCoord(7, 11), GridCoord(7, 10), GridCoord(7, 9)
        ),
        PlayerColor.GREEN to listOf(
            GridCoord(1, 7), GridCoord(2, 7), GridCoord(3, 7), GridCoord(4, 7), GridCoord(5, 7)
        ),
        PlayerColor.YELLOW to listOf(
            GridCoord(7, 1), GridCoord(7, 2), GridCoord(7, 3), GridCoord(7, 4), GridCoord(7, 5)
        ),
        PlayerColor.BLUE to listOf(
            GridCoord(13, 7), GridCoord(12, 7), GridCoord(11, 7), GridCoord(10, 7), GridCoord(9, 7)
        )
    )

    // 4 token dock slots inside each 6x6 home yard (15x15 grid coordinates)
    val HOME_BASE_SLOTS: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(2.0f, 13.0f), BoardPoint(2.0f, 11.0f),
            BoardPoint(4.0f, 13.0f), BoardPoint(4.0f, 11.0f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(2.0f, 4.0f), BoardPoint(2.0f, 2.0f),
            BoardPoint(4.0f, 4.0f), BoardPoint(4.0f, 2.0f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(11.0f, 4.0f), BoardPoint(11.0f, 2.0f),
            BoardPoint(13.0f, 4.0f), BoardPoint(13.0f, 2.0f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(11.0f, 13.0f), BoardPoint(11.0f, 11.0f),
            BoardPoint(13.0f, 13.0f), BoardPoint(13.0f, 11.0f)
        )
    )

    // Neat resting positions inside each player's central finishing triangle (non-overlapping with center crown)
    val FINISH_SLOTS: Map<PlayerColor, List<BoardPoint>> = mapOf(
        PlayerColor.RED to listOf(
            BoardPoint(6.86f, 8.70f), BoardPoint(7.50f, 8.70f),
            BoardPoint(8.14f, 8.70f), BoardPoint(7.50f, 8.28f)
        ),
        PlayerColor.GREEN to listOf(
            BoardPoint(6.30f, 8.14f), BoardPoint(6.30f, 7.50f),
            BoardPoint(6.30f, 6.86f), BoardPoint(6.72f, 7.50f)
        ),
        PlayerColor.YELLOW to listOf(
            BoardPoint(6.86f, 6.30f), BoardPoint(7.50f, 6.30f),
            BoardPoint(8.14f, 6.30f), BoardPoint(7.50f, 6.72f)
        ),
        PlayerColor.BLUE to listOf(
            BoardPoint(8.70f, 8.14f), BoardPoint(8.70f, 7.50f),
            BoardPoint(8.70f, 6.86f), BoardPoint(8.28f, 7.50f)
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
