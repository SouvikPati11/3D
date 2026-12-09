package com.example

import com.example.data.GameStateJsonCodec
import com.example.game.AiDifficulty
import com.example.game.DiceEvaluation
import com.example.game.LudoAiEngine
import com.example.game.LudoBoardGeometry
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TokenState
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoEngineTest {

    @get:org.junit.Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(15)

    @Test
    fun `two player mode assigns opposite corners`() {
        val state = LudoRulesEngine.createNewGame(
            playerCount = 2,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        assertEquals(2, state.players.size)
        assertEquals(PlayerColor.RED, state.players[0].color)
        assertEquals(PlayerColor.YELLOW, state.players[1].color)
        assertTrue(state.players[0].isHuman)
        assertFalse(state.players[1].isHuman)

        val blueVsGreen = LudoRulesEngine.createNewGame(2, PlayerColor.BLUE, AiDifficulty.EASY)
        assertEquals(listOf(PlayerColor.BLUE, PlayerColor.GREEN), blueVsGreen.players.map { it.color })
    }

    @Test
    fun `three and four player modes create distinct active players`() {
        val three = LudoRulesEngine.createNewGame(3, PlayerColor.GREEN, AiDifficulty.HARD)
        assertEquals(3, three.players.size)
        assertEquals(listOf(PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE), three.players.map { it.color })

        val four = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.HARD)
        assertEquals(4, four.players.size)
        assertEquals(
            listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE),
            four.players.map { it.color }
        )
    }

    @Test
    fun `token in base requires six to deploy`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.EASY)
        val rollFive = LudoRulesEngine.evaluateDiceRoll(state, 5)
        assertTrue(rollFive is DiceEvaluation.NoValidMoves)

        val rollSix = LudoRulesEngine.evaluateDiceRoll(state, 6)
        assertTrue(rollSix is DiceEvaluation.ValidMovesAvailable)
        val next = (rollSix as DiceEvaluation.ValidMovesAvailable).nextState
        assertEquals(listOf(0, 1, 2, 3), next.validTokenIds)

        val moved = LudoRulesEngine.executeMove(next, 0)
        assertEquals(0, moved.nextState.players[0].tokens[0].progress)
        // Rolling 6 gives extra turn
        assertEquals(0, moved.nextState.currentPlayerIndex)
    }

    @Test
    fun `three consecutive sixes forfeits turn`() {
        val base = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.EASY)
            .copy(
                players = listOf(
                    PlayerState(
                        color = PlayerColor.RED,
                        name = "You (Red)",
                        isHuman = true,
                        tokens = listOf(TokenState(0, PlayerColor.RED, 5), TokenState(1, PlayerColor.RED, -1), TokenState(2, PlayerColor.RED, -1), TokenState(3, PlayerColor.RED, -1))
                    ),
                    PlayerState(color = PlayerColor.YELLOW, name = "Bot 1 (Yellow)", isHuman = false)
                ),
                consecutiveSixes = 2
            )

        val eval = LudoRulesEngine.evaluateDiceRoll(base, 6)
        assertTrue(eval is DiceEvaluation.TurnForfeitedTripleSix)
        val next = (eval as DiceEvaluation.TurnForfeitedTripleSix).nextState
        assertEquals(1, next.currentPlayerIndex)
        assertEquals(0, next.consecutiveSixes)
        assertEquals(TurnPhase.AWAITING_ROLL, next.turnPhase)
    }

    @Test
    fun `landing on opponent on non-safe cell captures and grants extra turn`() {
        // Red at progress 4 (track 4), Green at progress 47 (track (13+47)%52 = 8 -> safe),
        // wait let's put Green at track 7 (Green progress = (7-13+52)%52 = 46), Red rolls 3 -> progress 7 (track 7, non-safe)
        val state = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.HARD).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(TokenState(0, PlayerColor.RED, 4), TokenState(1, PlayerColor.RED, -1), TokenState(2, PlayerColor.RED, -1), TokenState(3, PlayerColor.RED, -1))
                ),
                PlayerState(
                    PlayerColor.GREEN, "Bot 1 (Green)", false,
                    listOf(TokenState(0, PlayerColor.GREEN, 46), TokenState(1, PlayerColor.GREEN, -1), TokenState(2, PlayerColor.GREEN, -1), TokenState(3, PlayerColor.GREEN, -1))
                ),
                PlayerState(PlayerColor.YELLOW, "Bot 2 (Yellow)", false),
                PlayerState(PlayerColor.BLUE, "Bot 3 (Blue)", false)
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 3) as DiceEvaluation.ValidMovesAvailable
        val result = LudoRulesEngine.executeMove(eval.nextState, 0)

        assertEquals(1, result.outcome.capturedTokens.size)
        assertEquals(PlayerColor.GREEN, result.outcome.capturedTokens.first().color)
        assertEquals(-1, result.nextState.players[1].tokens[0].progress) // Returned to home base
        assertTrue(result.outcome.grantsExtraTurn)
        assertEquals(0, result.nextState.currentPlayerIndex) // Still Red's turn
    }

    @Test
    fun `safe cells protect opponent tokens from capture`() {
        // Track index 8 is Star Safe. Red progress 8 is track 8.
        // Green progress 47 is (13 + 47) % 52 = 8 (same safe square!).
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(TokenState(0, PlayerColor.RED, 5), TokenState(1, PlayerColor.RED, -1), TokenState(2, PlayerColor.RED, -1), TokenState(3, PlayerColor.RED, -1))
                ),
                PlayerState(
                    PlayerColor.YELLOW, "Bot 1 (Yellow)", false,
                    // Yellow track 8 = (8 - 26 + 52) % 52 = 34
                    listOf(TokenState(0, PlayerColor.YELLOW, 34), TokenState(1, PlayerColor.YELLOW, -1), TokenState(2, PlayerColor.YELLOW, -1), TokenState(3, PlayerColor.YELLOW, -1))
                )
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 3) as DiceEvaluation.ValidMovesAvailable
        val result = LudoRulesEngine.executeMove(eval.nextState, 0)

        assertTrue(result.outcome.capturedTokens.isEmpty())
        assertEquals(34, result.nextState.players[1].tokens[0].progress) // Yellow remains safe
        assertEquals(1, result.nextState.currentPlayerIndex) // Turn passes to Yellow
    }

    @Test
    fun `exact dice required to finish and fourth token triggers win`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(
                        TokenState(0, PlayerColor.RED, 56),
                        TokenState(1, PlayerColor.RED, 56),
                        TokenState(2, PlayerColor.RED, 56),
                        TokenState(3, PlayerColor.RED, 54) // Needs exactly 2 to reach 56
                    )
                ),
                PlayerState(PlayerColor.YELLOW, "Bot 1 (Yellow)", false)
            )
        )

        val rollThree = LudoRulesEngine.evaluateDiceRoll(state, 3)
        assertTrue(rollThree is DiceEvaluation.NoValidMoves)

        val rollTwo = LudoRulesEngine.evaluateDiceRoll(state, 2) as DiceEvaluation.ValidMovesAvailable
        assertEquals(listOf(3), rollTwo.nextState.validTokenIds)

        val winResult = LudoRulesEngine.executeMove(rollTwo.nextState, 3)
        assertTrue(winResult.outcome.reachedHome)
        assertTrue(winResult.outcome.wonMatch)
        assertEquals(PlayerColor.RED, winResult.nextState.winner)
        assertEquals(TurnPhase.GAME_OVER, winResult.nextState.turnPhase)
    }

    @Test
    fun `hard AI prioritizes capturing opponent over random forward move`() {
        // Bot is Green at index 1.
        // Token 0 at progress 10 -> +4 = 14 -> track (13+14)%52 = 27 (non-safe).
        // Red opponent at progress 27 -> track 27!
        // Token 1 at progress 20 -> +4 = 24 -> track 37 (no capture).
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.HARD).copy(
            currentPlayerIndex = 1,
            turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION,
            diceValue = 4,
            validTokenIds = listOf(0, 1),
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(TokenState(0, PlayerColor.RED, 27), TokenState(1, PlayerColor.RED, -1), TokenState(2, PlayerColor.RED, -1), TokenState(3, PlayerColor.RED, -1))
                ),
                PlayerState(
                    PlayerColor.YELLOW, "Bot 1 (Yellow)", false,
                    // Wait: Yellow start is 26, so Yellow progress 1 -> track 27; Yellow progress 48 -> +4=52
                    // Let's set Yellow token 0 at progress 49 (track (26+49)%52 = 23) + 4 = 53 (home stretch),
                    // wait: Red track 27 -> Yellow progress = 1. So Yellow token 0 at progress 0? Wait, 0+4=4 -> track 30.
                    // Let's put Red at track 30 (Red progress 30), Yellow token 0 at progress 0 (track 26) -> +4 = 4 (track 30!).
                    listOf(
                        TokenState(0, PlayerColor.YELLOW, 0),
                        TokenState(1, PlayerColor.YELLOW, 15),
                        TokenState(2, PlayerColor.YELLOW, -1),
                        TokenState(3, PlayerColor.YELLOW, -1)
                    )
                )
            )
        )
        // Put Red at progress 30 (track 30, non-safe)
        val stateWithTarget = state.copy(
            players = listOf(
                state.players[0].copy(
                    tokens = listOf(TokenState(0, PlayerColor.RED, 30), TokenState(1, PlayerColor.RED, -1), TokenState(2, PlayerColor.RED, -1), TokenState(3, PlayerColor.RED, -1))
                ),
                state.players[1]
            )
        )

        val chosen = LudoAiEngine.chooseToken(stateWithTarget, Random(42))
        assertEquals(0, chosen)
    }

    @Test
    fun `easy and medium AI always return a valid token id`() {
        AiDifficulty.entries.forEach { diff ->
            val state = LudoRulesEngine.createNewGame(4, PlayerColor.RED, diff).copy(
                currentPlayerIndex = 1,
                turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION,
                diceValue = 6,
                validTokenIds = listOf(0, 2, 3)
            )
            val chosen = LudoAiEngine.chooseToken(state, Random(7))
            assertTrue(chosen in state.validTokenIds)
        }
    }

    @Test
    fun `board geometry covers 52 unique outer track cells and home stretches`() {
        assertEquals(52, LudoBoardGeometry.OUTER_TRACK.size)
        assertEquals(52, LudoBoardGeometry.OUTER_TRACK.toSet().size)
        PlayerColor.entries.forEach { color ->
            assertEquals(5, LudoBoardGeometry.HOME_STRETCH_COORDS.getValue(color).size)
            assertEquals(4, LudoBoardGeometry.HOME_BASE_SLOTS.getValue(color).size)
            assertEquals(4, LudoBoardGeometry.FINISH_SLOTS.getValue(color).size)
        }
    }

    @Test
    fun `json codec round-trips unfinished game state and recovers mid-animation`() {
        val state = LudoRulesEngine.createNewGame(3, PlayerColor.BLUE, AiDifficulty.HARD).copy(
            currentPlayerIndex = 2,
            turnPhase = TurnPhase.ANIMATING_MOVE,
            diceValue = 6,
            validTokenIds = listOf(1, 3),
            turnCount = 14,
            captureCount = 2
        )
        val encoded = GameStateJsonCodec.encode(state)
        val decoded = GameStateJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(3, decoded!!.players.size)
        assertEquals(TurnPhase.AWAITING_TOKEN_SELECTION, decoded.turnPhase)
        assertEquals(listOf(1, 3), decoded.validTokenIds)
        assertEquals(14, decoded.turnCount)
        assertEquals(2, decoded.captureCount)

        val finished = state.copy(winner = PlayerColor.BLUE, turnPhase = TurnPhase.GAME_OVER)
        assertNull(GameStateJsonCodec.decode(GameStateJsonCodec.encode(finished)))
    }

    @Test
    fun `full simulated matches complete cleanly across all player counts and AI difficulties`() {
        val configs = listOf(
            Triple(2, PlayerColor.RED, AiDifficulty.EASY),
            Triple(3, PlayerColor.GREEN, AiDifficulty.MEDIUM),
            Triple(4, PlayerColor.BLUE, AiDifficulty.HARD)
        )

        configs.forEachIndexed { idx, (count, humanColor, diff) ->
            var state = LudoRulesEngine.createNewGame(count, humanColor, diff)
            val rng = Random(1000 + idx)
            var steps = 0

            while (state.winner == null && steps < 5000) {
                steps++
                val dice = rng.nextInt(1, 7)
                when (val eval = LudoRulesEngine.evaluateDiceRoll(state, dice)) {
                    is DiceEvaluation.NoValidMoves -> state = eval.nextState
                    is DiceEvaluation.TurnForfeitedTripleSix -> state = eval.nextState
                    is DiceEvaluation.ValidMovesAvailable -> {
                        val ready = eval.nextState
                        val chosenId = if (ready.currentPlayer.isHuman) {
                            ready.validTokenIds.first()
                        } else {
                            LudoAiEngine.chooseToken(ready, rng)
                        }
                        assertTrue(chosenId in ready.validTokenIds)
                        state = LudoRulesEngine.executeMove(ready, chosenId).nextState
                    }
                }
            }

            assertNotNull("Match ($count players, $diff) should finish within 5000 steps", state.winner)
            assertEquals(TurnPhase.GAME_OVER, state.turnPhase)
            assertTrue(state.players.any { it.color == state.winner && it.hasWon })
        }
    }

    @Test
    fun `AI player receives extra turn when rolling 6 and bringing token out of base`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM)
            .copy(currentPlayerIndex = 1)
        val rollSix = LudoRulesEngine.evaluateDiceRoll(state, 6) as DiceEvaluation.ValidMovesAvailable
        val chosen = LudoAiEngine.chooseToken(rollSix.nextState, Random(123))
        val moved = LudoRulesEngine.executeMove(rollSix.nextState, chosen)

        assertEquals(-1, moved.outcome.fromProgress)
        assertEquals(0, moved.outcome.toProgress)
        assertTrue(moved.outcome.grantsExtraTurn)
        assertEquals(1, moved.nextState.currentPlayerIndex)
        assertEquals(TurnPhase.AWAITING_ROLL, moved.nextState.turnPhase)
    }

    @Test
    fun `AI player receives extra turn when capturing human token on non-6 roll`() {
        // Human Red token at progress 29 (track 29, non-safe).
        // AI Yellow starts at 26 -> token at progress 0 + roll 3 = progress 3 -> track 29!
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.HARD).copy(
            currentPlayerIndex = 1,
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(
                        TokenState(0, PlayerColor.RED, 29),
                        TokenState(1, PlayerColor.RED, -1),
                        TokenState(2, PlayerColor.RED, -1),
                        TokenState(3, PlayerColor.RED, -1)
                    )
                ),
                PlayerState(
                    PlayerColor.YELLOW, "Bot 1 (Yellow)", false,
                    listOf(
                        TokenState(0, PlayerColor.YELLOW, 0),
                        TokenState(1, PlayerColor.YELLOW, 12),
                        TokenState(2, PlayerColor.YELLOW, -1),
                        TokenState(3, PlayerColor.YELLOW, -1)
                    )
                )
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 3) as DiceEvaluation.ValidMovesAvailable
        val chosen = LudoAiEngine.chooseToken(eval.nextState, Random(99))
        assertEquals(0, chosen)

        val result = LudoRulesEngine.executeMove(eval.nextState, chosen)
        assertEquals(1, result.outcome.capturedTokens.size)
        assertEquals(-1, result.nextState.players[0].tokens[0].progress)
        assertTrue(result.outcome.grantsExtraTurn)
        assertEquals(1, result.nextState.currentPlayerIndex)
        assertEquals(0, result.nextState.consecutiveSixes)
    }

    @Test
    fun `normal non-6 non-capture move passes turn with no extra turn`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(
                        TokenState(0, PlayerColor.RED, 1),
                        TokenState(1, PlayerColor.RED, -1),
                        TokenState(2, PlayerColor.RED, -1),
                        TokenState(3, PlayerColor.RED, -1)
                    )
                ),
                PlayerState(PlayerColor.YELLOW, "Bot 1 (Yellow)", false)
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 4) as DiceEvaluation.ValidMovesAvailable
        val result = LudoRulesEngine.executeMove(eval.nextState, 0)

        assertFalse(result.outcome.grantsExtraTurn)
        assertEquals(5, result.nextState.players[0].tokens[0].progress)
        assertEquals(1, result.nextState.currentPlayerIndex)
        assertEquals(TurnPhase.AWAITING_ROLL, result.nextState.turnPhase)
    }

    @Test
    fun `rolling 6 with no valid forward moves passes turn cleanly`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED, "You (Red)", true,
                    listOf(
                        TokenState(0, PlayerColor.RED, 56),
                        TokenState(1, PlayerColor.RED, 56),
                        TokenState(2, PlayerColor.RED, 56),
                        TokenState(3, PlayerColor.RED, 53)
                    )
                ),
                PlayerState(PlayerColor.YELLOW, "Bot 1 (Yellow)", false)
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 6)
        assertTrue(eval is DiceEvaluation.NoValidMoves)
        val next = (eval as DiceEvaluation.NoValidMoves).nextState
        assertEquals(1, next.currentPlayerIndex)
        assertEquals(0, next.consecutiveSixes)
    }

    @Test
    fun `token path progression covers outer track, home stretch, and finishing point`() {
        PlayerColor.entries.forEach { color ->
            assertEquals(color.startTrackIndex, LudoBoardGeometry.getTrackIndex(color, 0))
            assertEquals((color.startTrackIndex + 50) % 52, LudoBoardGeometry.getTrackIndex(color, 50))
            assertNull(LudoBoardGeometry.getTrackIndex(color, 51))
            assertNull(LudoBoardGeometry.getTrackIndex(color, 56))
            assertEquals(
                LudoBoardGeometry.HOME_STRETCH_COORDS.getValue(color).first().centerPoint(),
                LudoBoardGeometry.getBoardPoint(color, 0, 51)
            )
            assertEquals(
                LudoBoardGeometry.FINISH_SLOTS.getValue(color)[2],
                LudoBoardGeometry.getBoardPoint(color, 2, 56)
            )
        }
    }

    @Test
    fun `default GameSettings uses Light Mode on first launch`() {
        val defaults = com.example.game.GameSettings()
        assertEquals(com.example.game.AppThemeMode.LIGHT, defaults.themeMode)
    }
}
