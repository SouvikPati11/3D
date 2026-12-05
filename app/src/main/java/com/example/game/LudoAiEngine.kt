package com.example.game

import kotlin.random.Random

object LudoAiEngine {

    fun chooseToken(
        state: LudoGameState,
        random: Random = Random.Default
    ): Int {
        val validIds = state.validTokenIds
        require(validIds.isNotEmpty()) { "AI cannot choose from empty validTokenIds" }
        if (validIds.size == 1) return validIds.first()

        return when (state.difficulty) {
            AiDifficulty.EASY -> chooseEasy(state, validIds, random)
            AiDifficulty.MEDIUM -> chooseMedium(state, validIds, random)
            AiDifficulty.HARD -> chooseHard(state, validIds)
        }
    }

    private fun chooseEasy(
        state: LudoGameState,
        validIds: List<Int>,
        random: Random
    ): Int {
        // Mostly random valid moves; 25% chance to notice an immediate capture or base exit
        if (random.nextFloat() < 0.25f) {
            val player = state.currentPlayer
            val opportunistic = validIds.firstOrNull { id ->
                val tok = player.tokens.first { it.id == id }
                val dest = if (tok.isInBase) 0 else tok.progress + state.diceValue
                countCapturesAt(state, player.color, dest) > 0 || tok.isInBase
            }
            if (opportunistic != null) return opportunistic
        }
        return validIds[random.nextInt(validIds.size)]
    }

    private fun chooseMedium(
        state: LudoGameState,
        validIds: List<Int>,
        random: Random
    ): Int {
        val player = state.currentPlayer
        var bestId = validIds.first()
        var bestScore = Double.NEGATIVE_INFINITY

        for (id in validIds) {
            val token = player.tokens.first { it.id == id }
            val from = token.progress
            val to = if (from < 0) 0 else from + state.diceValue

            var score = 0.0
            val captures = countCapturesAt(state, player.color, to)
            if (captures > 0) score += 120.0 * captures
            if (to == LudoBoardGeometry.FINISH_PROGRESS) score += 105.0
            if (from < 0) score += 75.0
            if (LudoBoardGeometry.isSafeProgress(player.color, to)) score += 50.0
            if (from in 0..50 && !LudoBoardGeometry.isSafeProgress(player.color, from)) {
                val threatsBefore = countThreatsAt(state, player.color, from)
                if (threatsBefore > 0) score += 35.0
            }
            if (to in 0..50 && !LudoBoardGeometry.isSafeProgress(player.color, to)) {
                val threatsAfter = countThreatsAt(state, player.color, to)
                score -= 42.0 * threatsAfter
            }
            score += to * 0.5
            score += random.nextDouble(-4.0, 4.0)

            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }
        return bestId
    }

    private fun chooseHard(
        state: LudoGameState,
        validIds: List<Int>
    ): Int {
        val player = state.currentPlayer
        var bestId = validIds.first()
        var bestScore = Double.NEGATIVE_INFINITY

        val activeOnBoardCount = player.activeCount

        for (id in validIds) {
            val token = player.tokens.first { it.id == id }
            val from = token.progress
            val to = if (from < 0) 0 else from + state.diceValue

            var score = 0.0

            // 1. Prioritize capturing high-progress opponent tokens
            val capturedVictims = findCapturesAt(state, player.color, to)
            if (capturedVictims.isNotEmpty()) {
                val victimValue = capturedVictims.sumOf { 220.0 + it.progress * 1.6 }
                score += victimValue
            }

            // 2. Exact home finish
            if (to == LudoBoardGeometry.FINISH_PROGRESS) {
                score += 195.0
            }

            // 3. Entering protected home stretch (51..55)
            if (from <= 50 && to in 51..55) {
                score += 135.0
            }

            // 4. Bringing token out from base
            if (from < 0) {
                score += if (activeOnBoardCount < 2) 95.0 else 60.0
            }

            // 5. Threat differential (escape danger vs step into danger)
            val threatBefore = if (from in 0..50) countThreatsAt(state, player.color, from) else 0
            val threatAfter = if (to in 0..50) countThreatsAt(state, player.color, to) else 0

            val progressRiskWeight = 1.0 + (from.coerceAtLeast(0) / 50.0)
            if (threatBefore > 0 && threatAfter == 0) {
                score += 85.0 * progressRiskWeight
            } else if (threatAfter > threatBefore) {
                score -= 95.0 * (threatAfter - threatBefore) * progressRiskWeight
            }

            // 6. Safe cell shelter bonus
            if (to in 0..50 && LudoBoardGeometry.isSafeProgress(player.color, to)) {
                score += 72.0
            }

            // 7. Leaving a safe cell when exposed isn't urgent unless capturing/finishing
            if (from in 0..50 && LudoBoardGeometry.isSafeProgress(player.color, from) &&
                !LudoBoardGeometry.isSafeProgress(player.color, to) &&
                threatAfter > 0 && capturedVictims.isEmpty()
            ) {
                score -= 35.0
            }

            // 8. Chasing opponent tokens (landing 1..5 steps behind a vulnerable opponent)
            if (to in 0..50) {
                score += countTargetsAhead(state, player.color, to) * 28.0
            }

            // 9. Overall forward advancement preference
            score += to * 1.15

            if (score > bestScore) {
                bestScore = score
                bestId = id
            }
        }
        return bestId
    }

    private fun findCapturesAt(
        state: LudoGameState,
        myColor: PlayerColor,
        myTargetProgress: Int
    ): List<TokenState> {
        val trackIdx = LudoBoardGeometry.getTrackIndex(myColor, myTargetProgress) ?: return emptyList()
        if (trackIdx in LudoBoardGeometry.SAFE_TRACK_INDICES) return emptyList()
        return state.players
            .filter { it.color != myColor }
            .flatMap { it.tokens }
            .filter { opp ->
                val oppIdx = LudoBoardGeometry.getTrackIndex(opp.color, opp.progress)
                oppIdx != null && oppIdx == trackIdx
            }
    }

    private fun countCapturesAt(
        state: LudoGameState,
        myColor: PlayerColor,
        myTargetProgress: Int
    ): Int = findCapturesAt(state, myColor, myTargetProgress).size

    private fun countThreatsAt(
        state: LudoGameState,
        myColor: PlayerColor,
        myProgress: Int
    ): Int {
        val myTrackIdx = LudoBoardGeometry.getTrackIndex(myColor, myProgress) ?: return 0
        if (myTrackIdx in LudoBoardGeometry.SAFE_TRACK_INDICES) return 0

        var threats = 0
        for (opp in state.players) {
            if (opp.color == myColor) continue
            for (oppToken in opp.tokens) {
                if (oppToken.progress !in 0..50) continue
                val oppTrackIdx = LudoBoardGeometry.getTrackIndex(opp.color, oppToken.progress) ?: continue
                val dist = (myTrackIdx - oppTrackIdx + LudoBoardGeometry.TRACK_LENGTH) % LudoBoardGeometry.TRACK_LENGTH
                // Opponent can reach my square in 1..6 steps without entering its own home stretch first
                if (dist in 1..6 && oppToken.progress + dist <= 50) {
                    threats++
                }
            }
        }
        return threats
    }

    private fun countTargetsAhead(
        state: LudoGameState,
        myColor: PlayerColor,
        myProgress: Int
    ): Int {
        val myTrackIdx = LudoBoardGeometry.getTrackIndex(myColor, myProgress) ?: return 0
        var targets = 0
        for (opp in state.players) {
            if (opp.color == myColor) continue
            for (oppToken in opp.tokens) {
                if (oppToken.progress !in 0..50) continue
                val oppTrackIdx = LudoBoardGeometry.getTrackIndex(opp.color, oppToken.progress) ?: continue
                if (oppTrackIdx in LudoBoardGeometry.SAFE_TRACK_INDICES) continue
                val dist = (oppTrackIdx - myTrackIdx + LudoBoardGeometry.TRACK_LENGTH) % LudoBoardGeometry.TRACK_LENGTH
                if (dist in 1..6 && myProgress + dist <= 50) {
                    targets++
                }
            }
        }
        return targets
    }
}
