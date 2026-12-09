package com.example

import com.example.ads.AdConstants
import com.example.ads.InterstitialFrequencyController
import com.example.ads.RewardManager
import com.example.ads.RewardResolution
import com.example.data.GameStateJsonCodec
import com.example.data.SnakesStateJsonCodec
import com.example.game.BoardPoint
import com.example.game.DiceEvaluation
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.game.SnakesJumpType
import com.example.game.SnakesTurnPhase
import com.example.game.TurnPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SnakesAndAdsUnitTest {

    @get:org.junit.Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(15)

    // ---------- Local Multiplayer Ludo Tests ----------

    @Test
    fun `local multiplayer Ludo creates 2, 3, and 4 human players with custom names`() {
        val two = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "Alice", PlayerColor.YELLOW to "Bob")
        )
        assertTrue(two.isLocalMultiplayer)
        assertEquals(2, two.players.size)
        assertTrue(two.players.all { it.isHuman })
        assertEquals(listOf("Alice", "Bob"), two.players.map { it.name })

        val four = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "P1",
                PlayerColor.GREEN to "",
                PlayerColor.YELLOW to "P3",
                PlayerColor.BLUE to "P4"
            )
        )
        assertEquals(4, four.players.size)
        assertEquals("Player 2", four.players[1].name)
        assertTrue(four.players.all { it.isHuman })
    }

    @Test
    fun `local multiplayer Ludo game state round-trips through GameStateJsonCodec`() {
        val state = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "Aarav",
                PlayerColor.GREEN to "Diya",
                PlayerColor.YELLOW to "Kabir"
            )
        ).copy(currentPlayerIndex = 1, turnCount = 9)

        val decoded = GameStateJsonCodec.decode(GameStateJsonCodec.encode(state))
        assertNotNull(decoded)
        assertTrue(decoded!!.isLocalMultiplayer)
        assertEquals(3, decoded.players.size)
        assertTrue(decoded.players.all { it.isHuman })
        assertEquals("Diya", decoded.players[1].name)
        assertEquals(1, decoded.currentPlayerIndex)
    }

    @Test
    fun `full simulated local multiplayer Ludo match completes cleanly`() {
        var state = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "P1", PlayerColor.YELLOW to "P2")
        )
        val rng = Random(2026)
        var steps = 0
        while (state.winner == null && steps < 5000) {
            steps++
            when (val eval = LudoRulesEngine.evaluateDiceRoll(state, rng.nextInt(1, 7))) {
                is DiceEvaluation.NoValidMoves -> state = eval.nextState
                is DiceEvaluation.TurnForfeitedTripleSix -> state = eval.nextState
                is DiceEvaluation.ValidMovesAvailable -> {
                    val ready = eval.nextState
                    state = LudoRulesEngine.executeMove(ready, ready.validTokenIds.first()).nextState
                }
            }
        }
        assertNotNull(state.winner)
        assertEquals(TurnPhase.GAME_OVER, state.turnPhase)
    }

    // ---------- Snakes & Ladders Engine Tests ----------

    @Test
    fun `snakes and ladders zig-zag square coordinates map accurately`() {
        assertEquals(BoardPoint(0.5f, 9.5f), SnakesAndLaddersEngine.squareToBoardPoint(1))
        assertEquals(BoardPoint(9.5f, 9.5f), SnakesAndLaddersEngine.squareToBoardPoint(10))
        assertEquals(BoardPoint(9.5f, 8.5f), SnakesAndLaddersEngine.squareToBoardPoint(11))
        assertEquals(BoardPoint(0.5f, 8.5f), SnakesAndLaddersEngine.squareToBoardPoint(20))
        assertEquals(BoardPoint(0.5f, 0.5f), SnakesAndLaddersEngine.squareToBoardPoint(100))
    }

    @Test
    fun `snakes and ladders ladder climbs upward and snake slides downward`() {
        val state = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "Riya", PlayerColor.GREEN to "Dev")
        )
        // Roll 4 from 0 -> lands on ladder 4 -> climbs to 25
        val climbRes = SnakesAndLaddersEngine.executeRoll(state, 4)
        assertEquals(4, climbRes.outcome.landedSquare)
        assertEquals(25, climbRes.outcome.finalSquare)
        assertEquals(SnakesJumpType.LADDER, climbRes.outcome.jumpType)
        assertEquals(25, climbRes.nextState.players[0].position)
        assertEquals(1, climbRes.nextState.laddersClimbed)
        assertEquals(1, climbRes.nextState.currentPlayerIndex)

        // Move player 2 from square 22 by rolling 5 -> lands on snake 27 -> slides to 5
        val snakeSetup = climbRes.nextState.copy(
            players = listOf(
                climbRes.nextState.players[0],
                climbRes.nextState.players[1].copy(position = 22)
            )
        )
        val slideRes = SnakesAndLaddersEngine.executeRoll(snakeSetup, 5)
        assertEquals(27, slideRes.outcome.landedSquare)
        assertEquals(5, slideRes.outcome.finalSquare)
        assertEquals(SnakesJumpType.SNAKE, slideRes.outcome.jumpType)
        assertEquals(5, slideRes.nextState.players[1].position)
        assertEquals(1, slideRes.nextState.snakesHit)
    }

    @Test
    fun `snakes and ladders requires exact roll to reach 100`() {
        val base = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "A", PlayerColor.BLUE to "B")
        )
        val nearEnd = base.copy(
            players = listOf(
                base.players[0].copy(position = 97),
                base.players[1]
            )
        )

        // Roll 5 -> 102 > 100 -> blocked & passes turn
        val overshoot = SnakesAndLaddersEngine.executeRoll(nearEnd, 5)
        assertTrue(overshoot.outcome.overshootBlocked)
        assertEquals(97, overshoot.nextState.players[0].position)
        assertEquals(1, overshoot.nextState.currentPlayerIndex)
        assertNull(overshoot.nextState.winner)

        // Roll exact 3 -> 100 -> wins match
        val winRes = SnakesAndLaddersEngine.executeRoll(nearEnd, 3)
        assertTrue(winRes.outcome.wonMatch)
        assertEquals(100, winRes.nextState.players[0].position)
        assertEquals(PlayerColor.RED, winRes.nextState.winner)
        assertEquals(SnakesTurnPhase.GAME_OVER, winRes.nextState.turnPhase)
    }

    @Test
    fun `snakes and ladders full simulated match completes and codec round-trips`() {
        var state = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "One", PlayerColor.GREEN to "Two", PlayerColor.YELLOW to "Three")
        )
        val encoded = SnakesStateJsonCodec.encode(state.copy(turnCount = 7))
        val decoded = SnakesStateJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(3, decoded!!.players.size)
        assertEquals(7, decoded.turnCount)

        val rng = Random(999)
        var steps = 0
        while (state.winner == null && steps < 2000) {
            steps++
            state = SnakesAndLaddersEngine.executeRoll(state, rng.nextInt(1, 7)).nextState
        }
        assertNotNull(state.winner)
        assertEquals(SnakesTurnPhase.GAME_OVER, state.turnPhase)
        assertNull(SnakesStateJsonCodec.decode(SnakesStateJsonCodec.encode(state)))
    }

    // ---------- Interstitial Frequency Cap Tests ----------

    @Test
    fun `interstitial controller enforces 2 match cadence, 120s cooldown, and blocks launch or gameplay`() {
        var nowMs = 1_000_000L
        val controller = InterstitialFrequencyController(clockMs = { nowMs })

        // Never on launch / before 2 matches
        assertFalse(controller.canShowInterstitial(isAppLaunch = true))
        assertFalse(controller.canShowInterstitial())

        // Match 1 completed -> still < 2 matches
        controller.onMatchCompleted()
        assertFalse(controller.canShowInterstitial())

        // Match 2 completed -> eligible at natural break, NEVER during gameplay or pause
        controller.onMatchCompleted()
        assertFalse(controller.canShowInterstitial(isGameplayActive = true))
        assertFalse(controller.canShowInterstitial(isMatchPaused = true))
        assertTrue(controller.canShowInterstitial())

        // Mark shown -> resets match counter and sets cooldown timestamp
        controller.onInterstitialShown()
        assertFalse(controller.canShowInterstitial())

        // Even after 2 more matches quickly (< 120s), cooldown blocks it
        controller.onMatchCompleted()
        controller.onMatchCompleted()
        nowMs += 60_000L // only 60s elapsed
        assertFalse(controller.canShowInterstitial())

        // Once 120s+ elapsed, eligible again
        nowMs += AdConstants.INTERSTITIAL_COOLDOWN_MS
        assertTrue(controller.canShowInterstitial())
    }

    // ---------- Rewarded Ad Guard Tests ----------

    @Test
    fun `reward manager grants coins strictly on completion and blocks skips, failures, and duplicates`() {
        val manager = RewardManager(rewardAmount = 100)

        val req1 = manager.tryBeginWatch("result_screen")
        assertNotNull(req1)
        // Double click while ad in progress must be rejected
        assertNull(manager.tryBeginWatch("result_screen"))

        // Skipped ad -> zero reward
        val skipped = manager.resolveCompletion(req1!!, isCompleted = false)
        assertTrue(skipped is RewardResolution.Skipped)

        // Duplicate completion callback for already resolved id -> ignored
        val dup = manager.resolveCompletion(req1, isCompleted = true)
        assertTrue(dup is RewardResolution.DuplicateIgnored)

        // Failure -> zero reward
        val req2 = manager.tryBeginWatch("home_shop")!!
        val failed = manager.resolveFailure(req2, "No fill")
        assertTrue(failed is RewardResolution.Failed)

        // Verified COMPLETED callback -> grants +100 Coins once
        val req3 = manager.tryBeginWatch("result_screen")!!
        val granted = manager.resolveCompletion(req3, isCompleted = true)
        assertEquals(RewardResolution.Granted(100, "result_screen"), granted)
        assertTrue(manager.resolveCompletion(req3, isCompleted = true) is RewardResolution.DuplicateIgnored)
    }
}
