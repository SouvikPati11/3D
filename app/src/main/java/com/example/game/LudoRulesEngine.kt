package com.example.game

sealed interface DiceEvaluation {
    data class ValidMovesAvailable(
        val nextState: LudoGameState
    ) : DiceEvaluation

    data class TurnForfeitedTripleSix(
        val nextState: LudoGameState,
        val message: String
    ) : DiceEvaluation

    data class NoValidMoves(
        val nextState: LudoGameState,
        val message: String
    ) : DiceEvaluation
}

data class MoveExecutionResult(
    val nextState: LudoGameState,
    val outcome: MoveOutcome
)

object LudoRulesEngine {

    const val MAX_SKIPS_PER_MATCH = 2

    private fun possessiveTurnLabel(player: PlayerState): String =
        if (player.isHuman && player.name == "You") "Your" else "${player.name}'s"

    fun createNewGame(
        playerCount: Int,
        humanColor: PlayerColor,
        difficulty: AiDifficulty
    ): LudoGameState {
        val sanitizedCount = playerCount.coerceIn(2, 4)
        val activeColors = LudoBoardGeometry.buildActiveColors(sanitizedCount, humanColor)
        val players = activeColors.map { color ->
            val isHuman = color == humanColor
            val name = if (isHuman) "You" else color.displayName
            PlayerState(
                color = color,
                name = name,
                isHuman = isHuman
            )
        }
        return LudoGameState(
            players = players,
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL,
            diceValue = 6,
            consecutiveSixes = 0,
            validTokenIds = emptyList(),
            difficulty = difficulty,
            isLocalMultiplayer = false,
            winner = null,
            statusMessage = "${possessiveTurnLabel(players.first())} turn — Roll the dice!",
            turnCount = 1,
            captureCount = 0,
            isPaused = false,
            matchId = java.util.UUID.randomUUID().toString(),
            skipsRemaining = MAX_SKIPS_PER_MATCH
        )
    }

    fun createLocalMultiplayerGame(
        playerSpecs: List<Pair<PlayerColor, String>>
    ): LudoGameState {
        val count = playerSpecs.size.coerceIn(2, 4)
        val firstColor = playerSpecs.firstOrNull()?.first ?: PlayerColor.RED
        val fallbackColors = LudoBoardGeometry.buildActiveColors(count, firstColor)
        val usedColors = mutableSetOf<PlayerColor>()

        val players = (0 until count).map { idx ->
            val rawSpec = playerSpecs.getOrNull(idx)
            val color = rawSpec?.first?.takeIf { it !in usedColors }
                ?: fallbackColors.first { it !in usedColors }
            usedColors.add(color)
            val cleanName = rawSpec?.second?.trim().orEmpty()
                .ifBlank { "Player ${idx + 1}" }
            PlayerState(
                color = color,
                name = cleanName,
                isHuman = true
            )
        }
        return LudoGameState(
            players = players,
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL,
            diceValue = 6,
            consecutiveSixes = 0,
            validTokenIds = emptyList(),
            difficulty = AiDifficulty.MEDIUM,
            isLocalMultiplayer = true,
            winner = null,
            statusMessage = "${possessiveTurnLabel(players.first())} turn — Roll the dice!",
            turnCount = 1,
            captureCount = 0,
            isPaused = false,
            matchId = java.util.UUID.randomUUID().toString(),
            skipsRemaining = 0
        )
    }

    fun nextActivePlayerIndex(players: List<PlayerState>, currentIndex: Int): Int {
        if (players.isEmpty()) return 0
        val size = players.size
        val safeStart = ((currentIndex % size) + size) % size
        for (offset in 1..size) {
            val candidate = (safeStart + offset) % size
            if (!players[candidate].hasWon) {
                return candidate
            }
        }
        return (safeStart + 1) % size
    }

    fun skipHumanTurn(state: LudoGameState): LudoGameState {
        require(!state.isLocalMultiplayer) { "Skip Turn is only supported in Computer Ludo." }
        require(state.winner == null) { "Cannot skip turn after match has finished." }
        val activePlayer = state.currentPlayer
        require(activePlayer.isHuman) { "Skip Turn is only available on the human player's turn." }
        require(state.skipsRemaining > 0) { "No skips remaining for this match." }

        val nextIdx = nextActivePlayerIndex(state.players, state.currentPlayerIndex)
        val nextPlayer = state.players[nextIdx]
        return state.copy(
            currentPlayerIndex = nextIdx,
            turnPhase = TurnPhase.AWAITING_ROLL,
            consecutiveSixes = 0,
            validTokenIds = emptyList(),
            turnCount = state.turnCount + 1,
            skipsRemaining = state.skipsRemaining - 1,
            statusMessage = "${activePlayer.name} skipped turn — ${possessiveTurnLabel(nextPlayer)} turn!"
        )
    }

    fun getValidTokenIds(player: PlayerState, diceValue: Int): List<Int> {
        if (diceValue !in 1..6) return emptyList()
        return player.tokens.filter { token ->
            canTokenMove(token, diceValue)
        }.map { it.id }
    }

    fun canTokenMove(token: TokenState, diceValue: Int): Boolean {
        if (diceValue !in 1..6) return false
        return when {
            token.isFinished -> false
            token.isInBase -> diceValue == 6
            else -> token.progress + diceValue <= LudoBoardGeometry.FINISH_PROGRESS
        }
    }

    fun evaluateDiceRoll(state: LudoGameState, rolledValue: Int): DiceEvaluation {
        require(state.winner == null && state.turnPhase != TurnPhase.GAME_OVER) {
            "Cannot roll dice after match has ended"
        }
        require(rolledValue in 1..6) { "Dice value must be between 1 and 6" }
        val activePlayer = state.currentPlayer
        require(!activePlayer.hasWon) { "Completed player cannot roll dice" }

        // Rule 15: Three consecutive 6s forfeits the turn
        if (rolledValue == 6 && state.consecutiveSixes >= 2) {
            val nextIdx = nextActivePlayerIndex(state.players, state.currentPlayerIndex)
            val nextPlayer = state.players[nextIdx]
            val msg = "Three 6s in a row! ${possessiveTurnLabel(activePlayer)} turn forfeited."
            return DiceEvaluation.TurnForfeitedTripleSix(
                nextState = state.copy(
                    currentPlayerIndex = nextIdx,
                    turnPhase = TurnPhase.AWAITING_ROLL,
                    diceValue = rolledValue,
                    consecutiveSixes = 0,
                    validTokenIds = emptyList(),
                    statusMessage = "$msg ${possessiveTurnLabel(nextPlayer)} turn.",
                    turnCount = state.turnCount + 1
                ),
                message = msg
            )
        }

        val validIds = getValidTokenIds(activePlayer, rolledValue)
        if (validIds.isEmpty()) {
            val nextIdx = nextActivePlayerIndex(state.players, state.currentPlayerIndex)
            val nextPlayer = state.players[nextIdx]
            val msg = "${activePlayer.name} rolled $rolledValue — no valid moves."
            return DiceEvaluation.NoValidMoves(
                nextState = state.copy(
                    currentPlayerIndex = nextIdx,
                    turnPhase = TurnPhase.AWAITING_ROLL,
                    diceValue = rolledValue,
                    consecutiveSixes = 0,
                    validTokenIds = emptyList(),
                    statusMessage = "$msg ${possessiveTurnLabel(nextPlayer)} turn.",
                    turnCount = state.turnCount + 1
                ),
                message = msg
            )
        }

        val newSixCount = if (rolledValue == 6) state.consecutiveSixes + 1 else 0
        val prompt = if (activePlayer.isHuman) {
            "Rolled $rolledValue! Tap a highlighted token."
        } else {
            "${activePlayer.name} rolled $rolledValue..."
        }
        return DiceEvaluation.ValidMovesAvailable(
            nextState = state.copy(
                turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION,
                diceValue = rolledValue,
                consecutiveSixes = newSixCount,
                validTokenIds = validIds,
                statusMessage = prompt
            )
        )
    }

    fun executeMove(state: LudoGameState, tokenId: Int): MoveExecutionResult {
        require(state.winner == null && state.turnPhase != TurnPhase.GAME_OVER) {
            "Cannot move token after match has ended"
        }
        require(tokenId in state.validTokenIds) {
            "Illegal move: token $tokenId is not in validTokenIds=${state.validTokenIds}"
        }
        val activePlayer = state.currentPlayer
        require(!activePlayer.hasWon) { "Completed player cannot move tokens" }
        val movingToken = activePlayer.tokens.first { it.id == tokenId }
        require(!movingToken.isFinished) {
            "Finished token $tokenId cannot move again"
        }
        val fromProgress = movingToken.progress
        val toProgress = if (fromProgress < 0) 0 else fromProgress + state.diceValue

        require(toProgress <= LudoBoardGeometry.FINISH_PROGRESS) {
            "Illegal move: exact dice required to finish"
        }

        // Check captures if landing on outer shared non-safe track square
        val landingTrackIndex = LudoBoardGeometry.getTrackIndex(activePlayer.color, toProgress)
        val canCaptureHere = landingTrackIndex != null && landingTrackIndex !in LudoBoardGeometry.SAFE_TRACK_INDICES

        val capturedTokens = mutableListOf<TokenState>()
        val updatedPlayers = state.players.mapIndexed { playerIdx, player ->
            if (playerIdx == state.currentPlayerIndex) {
                val updatedTokens = player.tokens.map { token ->
                    if (token.id == tokenId) token.copy(progress = toProgress) else token
                }
                player.copy(tokens = updatedTokens)
            } else if (canCaptureHere) {
                val updatedTokens = player.tokens.map { oppToken ->
                    val oppTrack = LudoBoardGeometry.getTrackIndex(oppToken.color, oppToken.progress)
                    if (oppTrack != null && oppTrack == landingTrackIndex) {
                        capturedTokens.add(oppToken)
                        oppToken.copy(progress = -1)
                    } else {
                        oppToken
                    }
                }
                player.copy(tokens = updatedTokens)
            } else {
                player
            }
        }

        val updatedActivePlayer = updatedPlayers[state.currentPlayerIndex]
        val playerJustFinishedAll = updatedActivePlayer.hasWon
        val isMultiPlayerComputerMatch = !state.isLocalMultiplayer && updatedPlayers.size >= 3
        val wonMatch = if (isMultiPlayerComputerMatch) {
            updatedActivePlayer.isHuman && playerJustFinishedAll
        } else {
            playerJustFinishedAll
        }
        val reachedHome = toProgress == LudoBoardGeometry.FINISH_PROGRESS
        val rolledSix = state.diceValue == 6
        val capturedAny = capturedTokens.isNotEmpty()
        // If a player just finished all 4 tokens (e.g., an AI in 3/4-player mode), do not grant another roll
        val grantsExtraTurn = !wonMatch && !playerJustFinishedAll && (rolledSix || capturedAny || reachedHome)

        val nextPlayerIndex = if (grantsExtraTurn || wonMatch) {
            state.currentPlayerIndex
        } else {
            nextActivePlayerIndex(updatedPlayers, state.currentPlayerIndex)
        }

        val nextConsecutiveSixes = if (rolledSix && grantsExtraTurn) state.consecutiveSixes else 0

        val bannerMessage = when {
            wonMatch -> "${activePlayer.name} wins the match!"
            playerJustFinishedAll ->
                "${activePlayer.name} finished! ${possessiveTurnLabel(updatedPlayers[nextPlayerIndex])} turn!"
            capturedAny && rolledSix ->
                "${activePlayer.color.displayName} captured ${capturedTokens.first().color.displayName}! Bonus roll!"
            capturedAny ->
                "${activePlayer.color.displayName} captured ${capturedTokens.first().color.displayName}! Extra turn!"
            reachedHome && rolledSix ->
                "${activePlayer.color.displayName} token reached Home! Bonus roll!"
            reachedHome ->
                "${activePlayer.color.displayName} token reached Home! Extra turn!"
            fromProgress < 0 ->
                "${activePlayer.color.displayName} deployed a token! Roll again!"
            rolledSix ->
                "${activePlayer.name} rolled 6 — Extra turn!"
            else ->
                "${possessiveTurnLabel(updatedPlayers[nextPlayerIndex])} turn — Roll the dice!"
        }

        val nextPhase = if (wonMatch) TurnPhase.GAME_OVER else TurnPhase.AWAITING_ROLL
        val nextState = state.copy(
            players = updatedPlayers,
            currentPlayerIndex = nextPlayerIndex,
            turnPhase = nextPhase,
            consecutiveSixes = nextConsecutiveSixes,
            validTokenIds = emptyList(),
            winner = if (wonMatch) activePlayer.color else null,
            statusMessage = bannerMessage,
            turnCount = if (wonMatch) state.turnCount else state.turnCount + 1,
            captureCount = state.captureCount + capturedTokens.size
        )

        return MoveExecutionResult(
            nextState = nextState,
            outcome = MoveOutcome(
                playerColor = activePlayer.color,
                tokenId = tokenId,
                fromProgress = fromProgress,
                toProgress = toProgress,
                capturedTokens = capturedTokens,
                reachedHome = reachedHome,
                wonMatch = wonMatch,
                grantsExtraTurn = grantsExtraTurn,
                bannerMessage = bannerMessage
            )
        )
    }
}
