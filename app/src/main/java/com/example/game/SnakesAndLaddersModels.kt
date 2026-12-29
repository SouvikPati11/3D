package com.example.game

enum class SnakesTurnPhase {
    AWAITING_ROLL,
    ROLLING_DICE,
    AWAITING_MOVE_DECISION,
    ANIMATING_MOVE,
    GAME_OVER
}

enum class SnakesJumpType {
    NONE,
    LADDER,
    SNAKE
}

data class BoardLink(
    val start: Int,
    val end: Int,
    val type: SnakesJumpType
)

data class SnakesPlayerState(
    val color: PlayerColor,
    val name: String,
    val isHuman: Boolean = false,
    val position: Int = 0 // 0 = off-board start, 1..100 = board squares
) {
    val hasWon: Boolean get() = position == 100
}

data class SnakesGameState(
    val players: List<SnakesPlayerState>,
    val currentPlayerIndex: Int = 0,
    val turnPhase: SnakesTurnPhase = SnakesTurnPhase.AWAITING_ROLL,
    val diceValue: Int = 6,
    val consecutiveSixes: Int = 0,
    val winner: PlayerColor? = null,
    val statusMessage: String = "",
    val turnCount: Int = 1,
    val laddersClimbed: Int = 0,
    val snakesHit: Int = 0,
    val isPaused: Boolean = false,
    val matchId: String = ""
) {
    val currentPlayer: SnakesPlayerState
        get() = players[currentPlayerIndex]
}

data class SnakesMoveOutcome(
    val playerColor: PlayerColor,
    val playerName: String,
    val rolledValue: Int,
    val fromSquare: Int,
    val landedSquare: Int,
    val finalSquare: Int,
    val jumpType: SnakesJumpType,
    val overshootBlocked: Boolean,
    val wonMatch: Boolean,
    val grantsExtraTurn: Boolean,
    val bannerMessage: String
)
