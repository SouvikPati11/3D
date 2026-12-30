package com.example.game

import kotlin.random.Random

data class SnakesExecutionResult(
    val nextState: SnakesGameState,
    val outcome: SnakesMoveOutcome
)

object SnakesAndLaddersEngine {

    const val BOARD_SIZE = 10
    const val WIN_SQUARE = 100

    val LADDERS: List<BoardLink> = listOf(
        BoardLink(4, 25, SnakesJumpType.LADDER),
        BoardLink(13, 46, SnakesJumpType.LADDER),
        BoardLink(33, 49, SnakesJumpType.LADDER),
        BoardLink(42, 63, SnakesJumpType.LADDER),
        BoardLink(50, 69, SnakesJumpType.LADDER),
        BoardLink(62, 81, SnakesJumpType.LADDER),
        BoardLink(74, 92, SnakesJumpType.LADDER)
    )

    val SNAKES: List<BoardLink> = listOf(
        BoardLink(27, 5, SnakesJumpType.SNAKE),
        BoardLink(40, 3, SnakesJumpType.SNAKE),
        BoardLink(43, 18, SnakesJumpType.SNAKE),
        BoardLink(54, 31, SnakesJumpType.SNAKE),
        BoardLink(66, 45, SnakesJumpType.SNAKE),
        BoardLink(76, 58, SnakesJumpType.SNAKE),
        BoardLink(89, 53, SnakesJumpType.SNAKE),
        BoardLink(99, 41, SnakesJumpType.SNAKE)
    )

    val ALL_LINKS_BY_START: Map<Int, BoardLink> =
        (LADDERS + SNAKES).associateBy { it.start }

    fun createNewGame(playerSpecs: List<Pair<PlayerColor, String>>): SnakesGameState {
        val count = playerSpecs.size.coerceIn(2, 4)
        val availableColors = PlayerColor.TURN_ORDER
        val used = mutableSetOf<PlayerColor>()

        val players = (0 until count).map { idx ->
            val raw = playerSpecs.getOrNull(idx)
            val color = raw?.first?.takeIf { it !in used }
                ?: availableColors.first { it !in used }
            used.add(color)
            val isHuman = idx == 0
            val defaultName = if (isHuman) "You" else color.displayName
            val name = raw?.second?.trim().orEmpty().ifBlank { defaultName }
            SnakesPlayerState(
                color = color,
                name = name,
                isHuman = isHuman,
                position = 0
            )
        }

        return SnakesGameState(
            players = players,
            currentPlayerIndex = 0,
            turnPhase = SnakesTurnPhase.AWAITING_ROLL,
            diceValue = 6,
            consecutiveSixes = 0,
            winner = null,
            statusMessage = "${if (players.first().isHuman && players.first().name == "You") "Your" else "${players.first().name}'s"} turn — Roll the dice!",
            turnCount = 1,
            laddersClimbed = 0,
            snakesHit = 0,
            isPaused = false,
            matchId = java.util.UUID.randomUUID().toString()
        )
    }

    fun executeRoll(state: SnakesGameState, rolledValue: Int): SnakesExecutionResult {
        require(state.winner == null && state.turnPhase != SnakesTurnPhase.GAME_OVER) {
            "Cannot roll dice after match has ended"
        }
        require(rolledValue in 1..6) { "Dice value must be between 1 and 6" }
        val activePlayer = state.currentPlayer
        val fromSquare = activePlayer.position
        val candidate = fromSquare + rolledValue

        if (candidate > WIN_SQUARE) {
            val needed = WIN_SQUARE - fromSquare
            val nextIdx = (state.currentPlayerIndex + 1) % state.players.size
            val nextPlayer = state.players[nextIdx]
            val nextLabel = if (nextPlayer.isHuman && nextPlayer.name == "You") "Your" else "${nextPlayer.name}'s"
            val msg = "${activePlayer.name} rolled $rolledValue (needs $needed). $nextLabel turn!"
            val nextState = state.copy(
                currentPlayerIndex = nextIdx,
                turnPhase = SnakesTurnPhase.AWAITING_ROLL,
                diceValue = rolledValue,
                consecutiveSixes = 0,
                statusMessage = msg,
                turnCount = state.turnCount + 1
            )
            return SnakesExecutionResult(
                nextState = nextState,
                outcome = SnakesMoveOutcome(
                    playerColor = activePlayer.color,
                    playerName = activePlayer.name,
                    rolledValue = rolledValue,
                    fromSquare = fromSquare,
                    landedSquare = fromSquare,
                    finalSquare = fromSquare,
                    jumpType = SnakesJumpType.NONE,
                    overshootBlocked = true,
                    wonMatch = false,
                    grantsExtraTurn = false,
                    bannerMessage = "Need exact $needed to reach 100!"
                )
            )
        }

        val link = ALL_LINKS_BY_START[candidate]
        val finalSquare = link?.end ?: candidate
        val jumpType = link?.type ?: SnakesJumpType.NONE
        val wonMatch = finalSquare == WIN_SQUARE
        // Rolling a 6 in Snakes & Ladders does not grant an extra turn.
        val grantsExtraTurn = false

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == state.currentPlayerIndex) p.copy(position = finalSquare) else p
        }

        val nextIdx = if (wonMatch) {
            state.currentPlayerIndex
        } else {
            (state.currentPlayerIndex + 1) % updatedPlayers.size
        }
        val nextConsecutiveSixes = 0

        val bannerMessage = when {
            wonMatch -> "${activePlayer.name} reached 100 and wins!"
            jumpType == SnakesJumpType.LADDER ->
                "${activePlayer.name} climbed ladder $candidate -> $finalSquare!"
            jumpType == SnakesJumpType.SNAKE ->
                "${activePlayer.name} slid down snake $candidate -> $finalSquare!"
            else -> {
                val nextPlayer = updatedPlayers[nextIdx]
                val nextLabel = if (nextPlayer.isHuman && nextPlayer.name == "You") "Your" else "${nextPlayer.name}'s"
                "$nextLabel turn — Roll the dice!"
            }
        }

        val nextState = state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextIdx,
            turnPhase = if (wonMatch) SnakesTurnPhase.GAME_OVER else SnakesTurnPhase.AWAITING_ROLL,
            diceValue = rolledValue,
            consecutiveSixes = nextConsecutiveSixes,
            winner = if (wonMatch) activePlayer.color else null,
            statusMessage = bannerMessage,
            turnCount = if (wonMatch) state.turnCount else state.turnCount + 1,
            laddersClimbed = state.laddersClimbed + if (jumpType == SnakesJumpType.LADDER) 1 else 0,
            snakesHit = state.snakesHit + if (jumpType == SnakesJumpType.SNAKE) 1 else 0
        )

        return SnakesExecutionResult(
            nextState = nextState,
            outcome = SnakesMoveOutcome(
                playerColor = activePlayer.color,
                playerName = activePlayer.name,
                rolledValue = rolledValue,
                fromSquare = fromSquare,
                landedSquare = candidate,
                finalSquare = finalSquare,
                jumpType = jumpType,
                overshootBlocked = false,
                wonMatch = wonMatch,
                grantsExtraTurn = grantsExtraTurn,
                bannerMessage = bannerMessage
            )
        )
    }

    fun rollDice(): Int = Random.nextInt(1, 7)

    /**
     * Converts board square (1..100) into normalized center coordinates (0f..10f, 0f..10f)
     * in boustrophedon zig-zag order starting from bottom-left (square 1) to top-left (square 100).
     * Square 0 represents off-board staging right outside bottom-left.
     */
    fun squareToBoardPoint(square: Int): BoardPoint {
        if (square <= 0) {
            return BoardPoint(0.45f, 9.6f)
        }
        val clamped = square.coerceIn(1, 100)
        val zeroBased = clamped - 1
        val rowFromBottom = zeroBased / BOARD_SIZE // 0..9
        val indexInRow = zeroBased % BOARD_SIZE
        val col = if (rowFromBottom % 2 == 0) {
            indexInRow
        } else {
            (BOARD_SIZE - 1) - indexInRow
        }
        val rowFromTop = (BOARD_SIZE - 1) - rowFromBottom
        return BoardPoint(col + 0.5f, rowFromTop + 0.5f)
    }
}
