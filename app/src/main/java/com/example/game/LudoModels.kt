package com.example.game

enum class PlayerColor(
    val displayName: String,
    val startTrackIndex: Int
) {
    RED("Red", 0),
    GREEN("Green", 13),
    YELLOW("Yellow", 26),
    BLUE("Blue", 39);

    fun opposite(): PlayerColor = when (this) {
        RED -> YELLOW
        GREEN -> BLUE
        YELLOW -> RED
        BLUE -> GREEN
    }

    fun nextClockwise(): PlayerColor = when (this) {
        RED -> BLUE
        BLUE -> YELLOW
        YELLOW -> GREEN
        GREEN -> RED
    }

    companion object {
        /**
         * Canonical normal four-player turn sequence:
         * RED (You / Human) -> BLUE -> YELLOW -> GREEN -> RED.
         */
        val TURN_ORDER: List<PlayerColor> = listOf(RED, BLUE, YELLOW, GREEN)
    }
}

enum class AiDifficulty(
    val displayName: String,
    val description: String
) {
    EASY("Easy", "Casual opponent with mostly random valid moves."),
    MEDIUM("Medium", "Tactical opponent that seeks safe spots and captures."),
    HARD("Hard", "Master strategist that avoids threats and optimizes wins.")
}

enum class TurnPhase {
    AWAITING_ROLL,
    ROLLING_DICE,
    AWAITING_TOKEN_SELECTION,
    ANIMATING_MOVE,
    GAME_OVER
}

data class TokenState(
    val id: Int,
    val color: PlayerColor,
    val progress: Int = -1 // -1 = home base, 0..50 = outer track, 51..55 = home stretch, 56 = finished
) {
    val isInBase: Boolean get() = progress == -1
    val isFinished: Boolean get() = progress == 56
    val isOnBoard: Boolean get() = progress in 0..55
    val isInHomeStretch: Boolean get() = progress in 51..55
}

data class PlayerState(
    val color: PlayerColor,
    val name: String,
    val isHuman: Boolean,
    val tokens: List<TokenState> = List(4) { TokenState(id = it, color = color, progress = -1) }
) {
    val finishedCount: Int get() = tokens.count { it.isFinished }
    val activeCount: Int get() = tokens.count { it.isOnBoard }
    val baseCount: Int get() = tokens.count { it.isInBase }
    val hasWon: Boolean get() = finishedCount == 4
}

enum class AppThemeMode(
    val displayName: String,
    val description: String
) {
    SYSTEM_DEFAULT("System Default", "Automatically match your device Light or Dark mode."),
    LIGHT("Light Mode", "Bright alabaster tabletop with crisp high-contrast cards."),
    DARK("Dark Mode", "Midnight royal tabletop with rich ambient depth.")
}

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val defaultPlayerCount: Int = 4,
    val defaultDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val defaultHumanColor: PlayerColor = PlayerColor.RED,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val coinsBalance: Int = 0,
    val unlockedBoardThemes: Set<String> = setOf("classic_wood"),
    val selectedBoardTheme: String = "classic_wood",
    val ageGateCompleted: Boolean = false,
    val isOverAgeLimit: Boolean = false,
    val processedMatchIds: Set<String> = emptySet(),
    val claimedResultBonusMatchIds: Set<String> = emptySet(),
    val chargedEntryMatchIds: Set<String> = emptySet()
)

data class LudoGameState(
    val players: List<PlayerState>,
    val currentPlayerIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.AWAITING_ROLL,
    val diceValue: Int = 6,
    val consecutiveSixes: Int = 0,
    val validTokenIds: List<Int> = emptyList(),
    val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val isLocalMultiplayer: Boolean = false,
    val winner: PlayerColor? = null,
    val statusMessage: String = "",
    val turnCount: Int = 1,
    val captureCount: Int = 0,
    val isPaused: Boolean = false,
    val matchId: String = "",
    val skipsRemaining: Int = 2
) {
    val currentPlayer: PlayerState
        get() = players[currentPlayerIndex]

    val activeColors: Set<PlayerColor>
        get() = players.map { it.color }.toSet()
}

data class MoveOutcome(
    val playerColor: PlayerColor,
    val tokenId: Int,
    val fromProgress: Int,
    val toProgress: Int,
    val capturedTokens: List<TokenState>,
    val reachedHome: Boolean,
    val wonMatch: Boolean,
    val grantsExtraTurn: Boolean,
    val bannerMessage: String
)
