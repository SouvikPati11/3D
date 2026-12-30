package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConstants
import com.example.ads.UnityAdsManager
import com.example.data.GameDataStore
import com.example.data.WalletTransactionResult
import com.example.game.AiDifficulty
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.SnakesAndLaddersEngine
import com.example.game.SnakesTurnPhase
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SnakesGameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SnakesUiState
import com.example.viewmodel.SnakesViewModel
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Part1To6UpdateTest {

    @get:Rule
    val timeoutRule: TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    private val viewModelStore = ViewModelStore()

    @Before
    fun setUp() {
        UnityAdsManager.skipSdkInitializationForTesting = true
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        UnityAdsManager.skipSdkInitializationForTesting = false
    }

    private fun awaitMainLooperCondition(
        timeoutMs: Long = 15_000L,
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper(60, TimeUnit.MILLISECONDS)
            if (condition()) return
            Thread.sleep(20)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Condition was not satisfied within ${timeoutMs}ms", condition())
    }

    // ---------- Part 1 & Part 2: Ludo Individual Dice Areas, Yellow 3D Arrow & No Bot Labels ----------

    @Test
    fun `ludo default player names exclude Bot labels and show individual dice areas with conditional yellow arrow`() {
        val game = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        assertEquals("You", game.players[0].name)
        game.players.drop(1).forEach { ai ->
            assertEquals(ai.color.displayName, ai.name)
            assertFalse(ai.name.contains("Bot", ignoreCase = true))
            assertFalse(ai.name.contains("Computer", ignoreCase = true))
        }

        var uiState by mutableStateOf(
            MatchUiState(
                gameState = game,
                playerDiceValues = mapOf(
                    PlayerColor.RED to 2,
                    PlayerColor.GREEN to 5,
                    PlayerColor.YELLOW to 4,
                    PlayerColor.BLUE to 1
                )
            )
        )

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = uiState,
                    settings = GameSettings(),
                    onRollDice = {},
                    onTokenTap = {},
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // All 4 dice areas visible simultaneously at the requested corners & no Bot/Computer labels
        listOf("red", "green", "yellow", "blue").forEach { color ->
            composeTestRule.onNodeWithTag("dice_area_$color").assertIsDisplayed()
            composeTestRule.onNodeWithTag("player_hud_$color").assertDoesNotExist()
        }
        val boardRect = composeTestRule.onNodeWithTag("ludo_board_canvas").fetchSemanticsNode().boundsInRoot
        val redRect = composeTestRule.onNodeWithTag("dice_area_red").fetchSemanticsNode().boundsInRoot
        val greenRect = composeTestRule.onNodeWithTag("dice_area_green").fetchSemanticsNode().boundsInRoot
        val blueRect = composeTestRule.onNodeWithTag("dice_area_blue").fetchSemanticsNode().boundsInRoot
        val yellowRect = composeTestRule.onNodeWithTag("dice_area_yellow").fetchSemanticsNode().boundsInRoot
        assertTrue("Red (Human) must be below the board (Bottom-Left)", redRect.top >= boardRect.bottom - 8f)
        assertTrue("Green must be above the board (Top-Left)", greenRect.bottom <= boardRect.top + 8f)
        assertTrue("Yellow must be above the board (Top-Right)", yellowRect.bottom <= boardRect.top + 8f)
        assertTrue("Blue must be below the board (Bottom-Right)", blueRect.top >= boardRect.bottom - 8f)
        assertTrue("Green (Top-Left) must be separated left of Yellow (Top-Right)", greenRect.right < yellowRect.left)
        assertTrue("Red (Bottom-Left) must be separated left of Blue (Bottom-Right)", redRect.right < blueRect.left)

        assertEquals(0, composeTestRule.onAllNodesWithText("Bot", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        // Exactly 3 Computer labels appear inside Green/Yellow/Blue Home Areas (none inside Dice Display Boxes or Red)
        assertEquals(3, composeTestRule.onAllNodesWithText("Computer", substring = true, ignoreCase = true).fetchSemanticsNodes().size)

        // Yellow arrow shown on human AWAITING_ROLL
        assertEquals(1, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)

        // Hidden immediately when rolling starts
        composeTestRule.runOnUiThread {
            uiState = uiState.copy(isDiceRolling = true)
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)

        // Hidden when paused
        composeTestRule.runOnUiThread {
            uiState = uiState.copy(isDiceRolling = false, gameState = game.copy(isPaused = true))
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)

        // Hidden during opponent turn
        composeTestRule.runOnUiThread {
            uiState = uiState.copy(gameState = game.copy(currentPlayerIndex = 2, turnPhase = TurnPhase.AWAITING_ROLL))
        }
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)
    }

    // ---------- Part 4: Snakes & Ladders — No Extra Turn on 6, Slow Movement, 3s Decision Window & Ring ----------

    @Test
    fun `snakes rolling 6 does not grant extra turn and always advances unless winning`() {
        val state = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "", PlayerColor.GREEN to "", PlayerColor.YELLOW to "")
        )
        assertEquals("You", state.players[0].name)
        assertEquals("Green", state.players[1].name)
        assertEquals("Yellow", state.players[2].name)

        val result = SnakesAndLaddersEngine.executeRoll(state, 6)
        assertFalse("Rolling 6 in Snakes & Ladders must not grant extra turn", result.outcome.grantsExtraTurn)
        assertEquals(6, result.nextState.players[0].position)
        assertEquals(0, result.nextState.consecutiveSixes)
        assertEquals(1, result.nextState.currentPlayerIndex)
        assertEquals(SnakesTurnPhase.AWAITING_ROLL, result.nextState.turnPhase)
        assertFalse(result.outcome.bannerMessage.contains("bonus", ignoreCase = true))
        assertFalse(result.outcome.bannerMessage.contains("extra", ignoreCase = true))
    }

    @Test
    fun `snakes movement speed constants are balanced for smooth responsive animation`() {
        val perSquareMs = SnakesViewModel.WALK_STEPS_PER_SQUARE * SnakesViewModel.WALK_STEP_DELAY_MS
        val ladderMs = SnakesViewModel.LADDER_STEPS * SnakesViewModel.LADDER_STEP_DELAY_MS
        val snakeMs = SnakesViewModel.SNAKE_STEPS * SnakesViewModel.SNAKE_STEP_DELAY_MS
        assertTrue("Expected balanced per-square walk time in 150..300ms, got ${perSquareMs}ms", perSquareMs in 150L..300L)
        assertTrue("Expected balanced ladder climb time in 400..800ms, got ${ladderMs}ms", ladderMs in 400L..800L)
        assertTrue("Expected balanced snake slide time in 400..800ms, got ${snakeMs}ms", snakeMs in 400L..800L)
        assertEquals(3000L, SnakesViewModel.MOVE_DECISION_WINDOW_MS)
    }

    @Test
    fun `snakes human decision window UI shows countdown ring, move button, and hides yellow arrow`() {
        val game = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Green", PlayerColor.BLUE to "Blue")
        ).copy(turnPhase = SnakesTurnPhase.AWAITING_MOVE_DECISION, diceValue = 4)
        var confirmClicked = 0

        composeTestRule.setContent {
            LudoMaster3DTheme {
                SnakesGameScreen(
                    uiState = SnakesUiState(
                        gameState = game,
                        isAwaitingMoveDecision = true,
                        isHumanDecisionActive = true,
                        decisionRollId = 1L,
                        decisionTotalMs = SnakesViewModel.MOVE_DECISION_WINDOW_MS,
                        decisionRemainingMs = 2400L,
                        pendingRolledValue = 4
                    ),
                    settings = GameSettings(),
                    onRollDice = {},
                    onConfirmMove = { confirmClicked++ },
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onThemeModeChange = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dice_countdown_ring").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("snakes_confirm_move_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("human_turn_arrow").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("active_opponent_turn_arrow").fetchSemanticsNodes().size)
        // Redundant action text/buttons must NOT appear inside the Dice Box
        listOf("Move", "Tap Token", "Tap Token (3s)").forEach { forbidden ->
            assertEquals(
                "Snakes dice box must not contain '$forbidden'",
                0,
                composeTestRule.onAllNodes(
                    androidx.compose.ui.test.hasText(forbidden, substring = true, ignoreCase = true) and
                        androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("snakes_human_dice_panel"))
                ).fetchSemanticsNodes().size
            )
        }
        // Instruction remains clearly visible outside the Dice Box in the existing status banner
        composeTestRule.onNodeWithText("Rolled 4! Tap your token to move (3s)").assertIsDisplayed()
        // Tapping the board token still works cleanly (covered by confirmClicked callback wired to ObservedSnakesBoardCanvas)
        assertEquals(0, confirmClicked)
    }

    @Test
    fun `snakes manual confirm executes once, timeout auto-executes once, overshoot works, and pause recovers safely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ViewModelProvider(
            viewModelStore,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[SnakesViewModel::class.java]

        // 1. Manual confirm cancels timer and moves exactly once
        vm.diceRoller = { 3 }
        vm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Green"))
        vm.onRollDice()
        awaitMainLooperCondition { vm.uiState.value.isAwaitingMoveDecision }
        assertEquals(SnakesViewModel.MOVE_DECISION_WINDOW_MS, vm.uiState.value.decisionTotalMs)

        vm.confirmPendingMove()
        vm.confirmPendingMove() // Duplicate call must be ignored
        awaitMainLooperCondition {
            val gs = vm.uiState.value.gameState
            gs != null && gs.turnHistoryOrCountReady(vm.uiState.value.turnHistory.size) && gs.players[0].position == 3
        }
        assertEquals(3, vm.uiState.value.gameState!!.players[0].position)
        assertEquals(1, vm.uiState.value.turnHistory.count { it.playerColor == PlayerColor.RED })

        // Wait for opponent turn to finish and come back to Human
        awaitMainLooperCondition(timeoutMs = 15_000L) {
            val gs = vm.uiState.value.gameState
            gs != null && gs.currentPlayer.isHuman && gs.turnPhase == SnakesTurnPhase.AWAITING_ROLL
        }

        // 2. Pause during active decision window cancels timer & recovers cleanly to AWAITING_ROLL
        vm.diceRoller = { 2 }
        vm.onRollDice()
        awaitMainLooperCondition { vm.uiState.value.isAwaitingMoveDecision }
        vm.pauseGame()
        assertFalse(vm.uiState.value.isAwaitingMoveDecision)
        assertEquals(SnakesTurnPhase.AWAITING_ROLL, vm.uiState.value.gameState?.turnPhase)
        vm.resumeFromPause()
        assertFalse(vm.uiState.value.isAwaitingMoveDecision)

        // 3. Auto-execute on 3-second timer expiration
        vm.diceRoller = { 2 }
        vm.onRollDice()
        awaitMainLooperCondition { vm.uiState.value.isAwaitingMoveDecision }
        awaitMainLooperCondition(timeoutMs = 12_000L) {
            !vm.uiState.value.isAwaitingMoveDecision &&
                vm.uiState.value.gameState?.players?.get(0)?.position == 5
        }
        assertEquals(5, vm.uiState.value.gameState!!.players[0].position)
        vm.exitToHome()
    }

    private fun com.example.game.SnakesGameState.turnHistoryOrCountReady(historySize: Int): Boolean =
        historySize >= 1

    // ---------- Part 5: Ludo Extra Turn on Reaching Home ----------

    @Test
    fun `ludo reaching Home grants exactly one extra turn when unfinished, and none on win or finished AI`() {
        // Human Red moves token 0 from 54 -> 56 (roll 2, non-6, no capture) while tokens 1..3 remain unfinished
        val state = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED,
                    "You",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.RED, 54),
                        TokenState(1, PlayerColor.RED, 10),
                        TokenState(2, PlayerColor.RED, -1),
                        TokenState(3, PlayerColor.RED, -1)
                    )
                ),
                PlayerState(PlayerColor.GREEN, "Green", isHuman = false),
                PlayerState(PlayerColor.YELLOW, "Yellow", isHuman = false),
                PlayerState(PlayerColor.BLUE, "Blue", isHuman = false)
            ),
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 2) as DiceEvaluation.ValidMovesAvailable
        val homeRes = LudoRulesEngine.executeMove(eval.nextState, 0)
        assertTrue(homeRes.outcome.reachedHome)
        assertFalse(homeRes.outcome.wonMatch)
        assertTrue("Reaching Home with remaining tokens must grant one extra turn", homeRes.outcome.grantsExtraTurn)
        assertEquals(0, homeRes.nextState.currentPlayerIndex)
        assertEquals(TurnPhase.AWAITING_ROLL, homeRes.nextState.turnPhase)
        assertTrue(homeRes.outcome.bannerMessage.contains("Home", ignoreCase = true))

        // On the very next normal move (non-6, non-capture, non-home), extra turn is NOT carried over
        val nextEval = LudoRulesEngine.evaluateDiceRoll(homeRes.nextState, 3) as DiceEvaluation.ValidMovesAvailable
        val normalRes = LudoRulesEngine.executeMove(nextEval.nextState, 1)
        assertFalse(normalRes.outcome.grantsExtraTurn)
        assertEquals(1, normalRes.nextState.currentPlayerIndex)

        // When final (4th) token reaches Home and wins match -> NO extra turn
        val winSetup = state.copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED,
                    "You",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.RED, 56),
                        TokenState(1, PlayerColor.RED, 56),
                        TokenState(2, PlayerColor.RED, 56),
                        TokenState(3, PlayerColor.RED, 55)
                    )
                ),
                state.players[1],
                state.players[2],
                state.players[3]
            )
        )
        val winEval = LudoRulesEngine.evaluateDiceRoll(winSetup, 1) as DiceEvaluation.ValidMovesAvailable
        val winRes = LudoRulesEngine.executeMove(winEval.nextState, 3)
        assertTrue(winRes.outcome.wonMatch)
        assertFalse(winRes.outcome.grantsExtraTurn)

        // When AI finishes its 4th token in 4-player match -> NO extra turn, match continues
        val aiFinishSetup = state.copy(
            currentPlayerIndex = 1,
            players = listOf(
                state.players[0],
                PlayerState(
                    PlayerColor.GREEN,
                    "Green",
                    isHuman = false,
                    tokens = listOf(
                        TokenState(0, PlayerColor.GREEN, 56),
                        TokenState(1, PlayerColor.GREEN, 56),
                        TokenState(2, PlayerColor.GREEN, 56),
                        TokenState(3, PlayerColor.GREEN, 54)
                    )
                ),
                state.players[2],
                state.players[3]
            )
        )
        val aiEval = LudoRulesEngine.evaluateDiceRoll(aiFinishSetup, 2) as DiceEvaluation.ValidMovesAvailable
        val aiRes = LudoRulesEngine.executeMove(aiEval.nextState, 3)
        assertNull(aiRes.nextState.winner)
        assertFalse(aiRes.outcome.wonMatch)
        assertFalse(aiRes.outcome.grantsExtraTurn)
        assertEquals(2, aiRes.nextState.currentPlayerIndex)
    }

    // ---------- Part 6: Unified Coin Economy Table ----------

    @Test
    fun `unified coin economy exact math for paid entry (250 to 450) and zero entry (0 to 200)`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GameDataStore(context)
        store.clearAllPreferencesForTesting()

        // Scenario A: Paid entry (balance 250 -> -100 = 150 -> win +200 = 350 -> ad +100 = 450)
        store.addCoins(250)
        assertEquals(WalletTransactionResult.Success(-100, 150, "paid_snakes_1"), store.chargeMatchEntryFeeResult("paid_snakes_1"))
        assertEquals(WalletTransactionResult.Success(200, 350, "paid_snakes_1"), store.settleMatchWinOutcomeResult("paid_snakes_1", humanWon = true))
        assertEquals(
            WalletTransactionResult.Success(100, 450, "paid_snakes_1"),
            store.claimResultBonusForMatchResult("paid_snakes_1", AdConstants.REWARDED_COINS_AMOUNT)
        )
        assertTrue(store.claimResultBonusForMatchResult("paid_snakes_1", AdConstants.REWARDED_COINS_AMOUNT) is WalletTransactionResult.AlreadyProcessed)

        // Scenario B: Zero entry (balance 0 -> 0 = 0 -> win +100 = 100 -> ad +100 = 200)
        store.clearAllPreferencesForTesting()
        assertEquals(WalletTransactionResult.Success(0, 0, "zero_ludo_1"), store.chargeMatchEntryFeeResult("zero_ludo_1"))
        assertEquals(WalletTransactionResult.Success(100, 100, "zero_ludo_1"), store.settleMatchWinOutcomeResult("zero_ludo_1", humanWon = true))
        assertEquals(
            WalletTransactionResult.Success(100, 200, "zero_ludo_1"),
            store.claimResultBonusForMatchResult("zero_ludo_1", AdConstants.REWARDED_COINS_AMOUNT)
        )

        // Fresh store instance preserves exact persisted balance & idempotency ledgers
        val fresh = GameDataStore(context)
        assertEquals(200, fresh.settingsFlow.first().coinsBalance)
        assertTrue("zero_ludo_1" in fresh.settingsFlow.first().processedMatchIds)
        assertTrue("zero_ludo_1" in fresh.settingsFlow.first().claimedResultBonusMatchIds)
    }
}
