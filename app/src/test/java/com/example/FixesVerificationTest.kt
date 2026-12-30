package com.example

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConstants
import com.example.data.GameDataStore
import com.example.data.WalletTransactionResult
import com.example.game.AiDifficulty
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.SnakesTurnPhase
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.components.Dice3DView
import com.example.ui.screens.GameScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SnakesViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FixesVerificationTest {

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

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    // ---------- 1. Computer Match Win Condition (3/4 Players) ----------

    @Test
    fun `three and four player Computer matches continue when Bots finish and end only when Human wins`() {
        val state = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        ).copy(
            currentPlayerIndex = 1,
            players = listOf(
                PlayerState(
                    PlayerColor.RED,
                    "You (Red)",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.RED, 56),
                        TokenState(1, PlayerColor.RED, 56),
                        TokenState(2, PlayerColor.RED, 56),
                        TokenState(3, PlayerColor.RED, 52) // Needs 4 to win
                    )
                ),
                PlayerState(
                    PlayerColor.GREEN,
                    "Bot 1 (Green)",
                    isHuman = false,
                    tokens = listOf(
                        TokenState(0, PlayerColor.GREEN, 56),
                        TokenState(1, PlayerColor.GREEN, 56),
                        TokenState(2, PlayerColor.GREEN, 56),
                        TokenState(3, PlayerColor.GREEN, 50) // Finishes on roll of 6!
                    )
                ),
                PlayerState(
                    PlayerColor.YELLOW,
                    "Bot 2 (Yellow)",
                    isHuman = false,
                    tokens = listOf(
                        TokenState(0, PlayerColor.YELLOW, 56),
                        TokenState(1, PlayerColor.YELLOW, 56),
                        TokenState(2, PlayerColor.YELLOW, 56),
                        TokenState(3, PlayerColor.YELLOW, 54) // Needs 2 to finish
                    )
                ),
                PlayerState(
                    PlayerColor.BLUE,
                    "Bot 3 (Blue)",
                    isHuman = false,
                    tokens = listOf(
                        TokenState(0, PlayerColor.BLUE, 10),
                        TokenState(1, PlayerColor.BLUE, -1),
                        TokenState(2, PlayerColor.BLUE, -1),
                        TokenState(3, PlayerColor.BLUE, -1)
                    )
                )
            )
        )

        // Bot 1 rolls 6 and finishes its 4th token: match MUST continue & advance past Bot 1 (no extra turn!)
        val bot1Eval = LudoRulesEngine.evaluateDiceRoll(state, 6) as DiceEvaluation.ValidMovesAvailable
        val afterBot1 = LudoRulesEngine.executeMove(bot1Eval.nextState, 3)

        assertNull("3/4-player match must NOT end when Bot finishes", afterBot1.nextState.winner)
        assertFalse(afterBot1.outcome.wonMatch)
        assertFalse("Finished Bot must NOT keep extra turn", afterBot1.outcome.grantsExtraTurn)
        assertTrue(afterBot1.nextState.players[1].hasWon)
        assertEquals(TurnPhase.AWAITING_ROLL, afterBot1.nextState.turnPhase)
        assertEquals(2, afterBot1.nextState.currentPlayerIndex) // Bot 2 (Yellow)

        // Bot 2 finishes all 4 tokens -> skips already-finished Bot 1 later too -> moves to Bot 3 (Blue)
        val bot2Eval = LudoRulesEngine.evaluateDiceRoll(afterBot1.nextState, 2) as DiceEvaluation.ValidMovesAvailable
        val afterBot2 = LudoRulesEngine.executeMove(bot2Eval.nextState, 3)
        assertNull(afterBot2.nextState.winner)
        assertTrue(afterBot2.nextState.players[2].hasWon)
        assertEquals(3, afterBot2.nextState.currentPlayerIndex) // Bot 3 (Blue)

        // Bot 3 rolls 3 (moves token 0) -> skips finished Bot 1 & Bot 2? No, next after index 3 is index 0 (Human Red)
        val bot3Eval = LudoRulesEngine.evaluateDiceRoll(afterBot2.nextState, 3) as DiceEvaluation.ValidMovesAvailable
        val afterBot3 = LudoRulesEngine.executeMove(bot3Eval.nextState, 0)
        assertEquals(0, afterBot3.nextState.currentPlayerIndex) // Human Red

        // Human skips turn -> MUST skip finished Bots 1 & 2 and land directly on active Bot 3 (index 3)!
        val afterSkip = LudoRulesEngine.skipHumanTurn(afterBot3.nextState)
        assertEquals(3, afterSkip.currentPlayerIndex)

        // Back to Human: Human rolls 4 and finishes all 4 tokens -> match ENDS now!
        val humanTurnState = afterSkip.copy(currentPlayerIndex = 0, turnPhase = TurnPhase.AWAITING_ROLL)
        val humanEval = LudoRulesEngine.evaluateDiceRoll(humanTurnState, 4) as DiceEvaluation.ValidMovesAvailable
        val humanWin = LudoRulesEngine.executeMove(humanEval.nextState, 3)

        assertTrue(humanWin.outcome.wonMatch)
        assertEquals(PlayerColor.RED, humanWin.nextState.winner)
        assertEquals(TurnPhase.GAME_OVER, humanWin.nextState.turnPhase)
    }

    @Test
    fun `two player Computer match and Local Multiplayer preserve first-to-finish win rule`() {
        val twoPlayer = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.EASY).copy(
            currentPlayerIndex = 1,
            players = listOf(
                PlayerState(PlayerColor.RED, "You (Red)", isHuman = true),
                PlayerState(
                    PlayerColor.YELLOW,
                    "Bot 1 (Yellow)",
                    isHuman = false,
                    tokens = listOf(
                        TokenState(0, PlayerColor.YELLOW, 56),
                        TokenState(1, PlayerColor.YELLOW, 56),
                        TokenState(2, PlayerColor.YELLOW, 56),
                        TokenState(3, PlayerColor.YELLOW, 55)
                    )
                )
            )
        )
        val eval2 = LudoRulesEngine.evaluateDiceRoll(twoPlayer, 1) as DiceEvaluation.ValidMovesAvailable
        val res2 = LudoRulesEngine.executeMove(eval2.nextState, 3)
        assertTrue(res2.outcome.wonMatch)
        assertEquals(PlayerColor.YELLOW, res2.nextState.winner)

        val local4 = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(
                PlayerColor.RED to "P1",
                PlayerColor.GREEN to "P2",
                PlayerColor.YELLOW to "P3",
                PlayerColor.BLUE to "P4"
            )
        ).copy(
            currentPlayerIndex = 1,
            players = listOf(
                PlayerState(PlayerColor.RED, "P1", isHuman = true),
                PlayerState(
                    PlayerColor.GREEN,
                    "P2",
                    isHuman = true,
                    tokens = listOf(
                        TokenState(0, PlayerColor.GREEN, 56),
                        TokenState(1, PlayerColor.GREEN, 56),
                        TokenState(2, PlayerColor.GREEN, 56),
                        TokenState(3, PlayerColor.GREEN, 54)
                    )
                ),
                PlayerState(PlayerColor.YELLOW, "P3", isHuman = true),
                PlayerState(PlayerColor.BLUE, "P4", isHuman = true)
            )
        )
        val evalLocal = LudoRulesEngine.evaluateDiceRoll(local4, 2) as DiceEvaluation.ValidMovesAvailable
        val resLocal = LudoRulesEngine.executeMove(evalLocal.nextState, 3)
        assertTrue(resLocal.outcome.wonMatch)
        assertEquals(PlayerColor.GREEN, resLocal.nextState.winner)
    }

    // ---------- 2. Skip Turn - Watch Ad Confirmation Popup ----------

    @Test
    fun `skip turn button shows confirmation dialog with Cancel and Watch Ad & Skip before starting ad`() {
        val state = LudoRulesEngine.createNewGame(4, PlayerColor.RED, AiDifficulty.MEDIUM)
        var skipAdTriggeredCount = 0

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = state),
                    settings = GameSettings(),
                    onRollDice = {},
                    onTokenTap = {},
                    onPauseClick = {},
                    onResumeFromPause = {},
                    onRestartClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onExitToHome = {},
                    onMatchFinished = { _, _, _, _ -> },
                    onSkipTurnWithAd = { skipAdTriggeredCount++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Tapping button opens popup and MUST NOT start ad yet
        composeTestRule.onNodeWithTag("skip_turn_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, skipAdTriggeredCount)
        composeTestRule.onNodeWithTag("skip_turn_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch Ad & Skip").assertIsDisplayed()

        // Tapping Cancel closes popup without triggering ad
        composeTestRule.onNodeWithTag("skip_turn_cancel_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, skipAdTriggeredCount)
        assertEquals(0, composeTestRule.onAllNodesWithTag("skip_turn_confirm_dialog").fetchSemanticsNodes().size)

        // Re-open and confirm -> triggers ad callback once
        composeTestRule.onNodeWithTag("skip_turn_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("skip_turn_confirm_watch_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, skipAdTriggeredCount)
        assertEquals(0, composeTestRule.onAllNodesWithTag("skip_turn_confirm_dialog").fetchSemanticsNodes().size)
    }

    @Test
    fun `applyVerifiedSkipTurn advances past finished Bots and decrements skips remaining`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vmStore = ViewModelStore()
        try {
            val vm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LudoViewModel::class.java]

            vm.startNewGame(playerCount = 3, humanColor = PlayerColor.RED, difficulty = AiDifficulty.EASY)
            assertEquals(2, vm.matchUiState.value.gameState?.skipsRemaining)

            assertTrue(vm.applyVerifiedSkipTurn())
            val after = vm.matchUiState.value.gameState!!
            assertEquals(1, after.skipsRemaining)
            assertEquals(1, after.currentPlayerIndex)
            assertEquals(TurnPhase.AWAITING_ROLL, after.turnPhase)
            vm.exitMatchToHome()
        } finally {
            vmStore.clear()
        }
    }

    // ---------- 3. Dice Rolling Animation Consistency & State Recovery ----------

    @Test
    fun `Ludo and Snakes ViewModels settle dice preview identically to logic diceValue and recover on pause`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vmStore = ViewModelStore()
        try {
            val ludoVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LudoViewModel::class.java]
            ludoVm.diceRoller = { 6 }
            ludoVm.startNewGame(playerCount = 2, humanColor = PlayerColor.RED, difficulty = AiDifficulty.EASY)
            val initialRollId = ludoVm.matchUiState.value.rollId
            ludoVm.onHumanRollDice()

            awaitMainLooperCondition(timeoutMs = 15_000L) {
                val ui = ludoVm.matchUiState.value
                val gs = ui.gameState
                !ui.isDiceRolling && gs != null && gs.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION
            }
            val settledLudo = ludoVm.matchUiState.value
            assertFalse(settledLudo.isDiceRolling)
            assertEquals(initialRollId + 1L, settledLudo.rollId)
            assertEquals(6, settledLudo.activeRollResult)
            assertTrue(settledLudo.isFinalFaceLocked)
            assertEquals(6, settledLudo.rollingFacePreview)
            assertEquals(6, settledLudo.gameState?.diceValue)
            ludoVm.onHumanTokenSelected(0)
            awaitMainLooperCondition(timeoutMs = 15_000L) {
                val gs = ludoVm.matchUiState.value.gameState
                gs != null && gs.turnPhase == TurnPhase.AWAITING_ROLL
            }

            // Pause & resume recovery while rolling must preserve rollId and NOT replay roll
            ludoVm.diceRoller = { 4 }
            ludoVm.onHumanRollDice()
            ShadowLooper.idleMainLooper()
            val interruptedRollId = ludoVm.matchUiState.value.rollId
            assertEquals(initialRollId + 2L, interruptedRollId)
            ludoVm.pauseGame()
            val pausedLudo = ludoVm.matchUiState.value
            assertFalse(pausedLudo.isDiceRolling)
            assertFalse(pausedLudo.isFinalFaceLocked)
            assertNull(pausedLudo.activeRollResult)
            assertEquals(interruptedRollId, pausedLudo.rollId)
            assertTrue(pausedLudo.gameState?.isPaused == true)
            assertEquals(TurnPhase.AWAITING_ROLL, pausedLudo.gameState?.turnPhase)
            ludoVm.resumeFromPause()
            val resumedLudo = ludoVm.matchUiState.value
            assertFalse(resumedLudo.isDiceRolling)
            assertFalse(resumedLudo.isFinalFaceLocked)
            assertEquals(interruptedRollId, resumedLudo.rollId)
            assertFalse(resumedLudo.gameState?.isPaused == true)
            ludoVm.exitMatchToHome()

            // Snakes & Ladders dice consistency & rollId + background/resume recovery
            val snakesVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[SnakesViewModel::class.java]
            snakesVm.diceRoller = { 5 }
            snakesVm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Bot 1"))
            val snakesInitialRollId = snakesVm.uiState.value.rollId
            snakesVm.onRollDice()

            awaitMainLooperCondition(timeoutMs = 15_000L) {
                val ui = snakesVm.uiState.value
                !ui.isDiceRolling && ui.isAwaitingMoveDecision
            }
            val settledSnakes = snakesVm.uiState.value
            assertFalse(settledSnakes.isDiceRolling)
            assertTrue(settledSnakes.isAwaitingMoveDecision)
            assertEquals(snakesInitialRollId + 1L, settledSnakes.rollId)
            assertEquals(5, settledSnakes.activeRollResult)
            assertTrue(settledSnakes.isFinalFaceLocked)
            assertEquals(5, settledSnakes.rollingFacePreview)
            assertEquals(5, settledSnakes.gameState?.diceValue)
            snakesVm.confirmPendingMove()
            awaitMainLooperCondition(timeoutMs = 15_000L) {
                snakesVm.uiState.value.turnHistory.isNotEmpty()
            }

            snakesVm.onAppBackgrounded()
            assertFalse(snakesVm.uiState.value.isDiceRolling)
            assertFalse(snakesVm.uiState.value.isFinalFaceLocked)
            assertEquals(snakesInitialRollId + 1L, snakesVm.uiState.value.rollId)
            snakesVm.resumeFromPause()
            assertFalse(snakesVm.uiState.value.isDiceRolling)
            assertEquals(snakesInitialRollId + 1L, snakesVm.uiState.value.rollId)
            snakesVm.exitToHome()
        } finally {
            vmStore.clear()
        }
    }

    @Test
    fun `final dice result is generated once, locked before landing, and immune to final-frame flicker`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vmStore = ViewModelStore()
        try {
            val ludoVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LudoViewModel::class.java]
            ludoVm.diceRoller = { 5 }

            // Local Multiplayer emission trace
            ludoVm.startLocalMultiplayerGame(listOf(PlayerColor.RED to "P1", PlayerColor.YELLOW to "P2"))
            val ludoEmissions = mutableListOf<MatchUiState>()
            val ludoCollector = CoroutineScope(Dispatchers.Main.immediate).launch {
                ludoVm.matchUiState.collect { ludoEmissions.add(it) }
            }
            try {
                ludoVm.onHumanRollDice()
                awaitMainLooperCondition(timeoutMs = 15_000L) {
                    val ui = ludoVm.matchUiState.value
                    !ui.isDiceRolling && ui.gameState?.turnPhase != TurnPhase.ROLLING_DICE &&
                        ui.gameState?.turnCount?.let { it >= 1 } == true &&
                        ludoEmissions.any { it.isDiceRolling }
                }
            } finally {
                ludoCollector.cancel()
            }

            val rollingEmissions = ludoEmissions.filter { it.isDiceRolling }
            assertTrue("Expected rolling emissions", rollingEmissions.isNotEmpty())
            assertTrue(
                "Final result must be stored immutably on every rolling frame",
                rollingEmissions.all { it.activeRollResult == 5 }
            )
            val lockIdx = rollingEmissions.indexOfFirst { it.isFinalFaceLocked }
            assertTrue("Final face must lock BEFORE isDiceRolling becomes false", lockIdx >= 0)
            val lockedRollingTail = rollingEmissions.drop(lockIdx)
            assertTrue(
                "Locked final frames must stay locked to 5 with zero preview flicker",
                lockedRollingTail.all { it.isFinalFaceLocked && it.rollingFacePreview == 5 }
            )
            assertEquals(5, ludoVm.matchUiState.value.gameState?.diceValue)
            assertEquals(5, ludoVm.matchUiState.value.rollingFacePreview)
            assertEquals(5, ludoVm.matchUiState.value.playerDiceValues[PlayerColor.RED])
            assertFalse(ludoVm.matchUiState.value.isFinalFaceLocked)
            assertNull(ludoVm.matchUiState.value.activeRollOwnerColor)
            assertNull(ludoVm.matchUiState.value.activeRollResult)
            ludoVm.exitMatchToHome()

            // Snakes & Ladders emission trace
            val snakesVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[SnakesViewModel::class.java]
            snakesVm.diceRoller = { 4 }
            snakesVm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Bot 1"))
            val snakesEmissions = mutableListOf<com.example.viewmodel.SnakesUiState>()
            val snakesCollector = CoroutineScope(Dispatchers.Main.immediate).launch {
                snakesVm.uiState.collect { snakesEmissions.add(it) }
            }
            try {
                snakesVm.onRollDice()
                awaitMainLooperCondition(timeoutMs = 15_000L) {
                    val ui = snakesVm.uiState.value
                    !ui.isDiceRolling && ui.isAwaitingMoveDecision
                }
                snakesVm.confirmPendingMove()
                awaitMainLooperCondition(timeoutMs = 15_000L) {
                    snakesVm.uiState.value.turnHistory.isNotEmpty()
                }
            } finally {
                snakesCollector.cancel()
            }

            val snakesRolling = snakesEmissions.filter { it.isDiceRolling }
            assertTrue(snakesRolling.isNotEmpty())
            assertTrue(snakesRolling.all { it.activeRollResult == 4 })
            val snakesLockIdx = snakesRolling.indexOfFirst { it.isFinalFaceLocked }
            assertTrue("Snakes final face must lock BEFORE isDiceRolling stops", snakesLockIdx >= 0)
            assertTrue(
                "Snakes locked rolling tail must hold 4 without flickering",
                snakesRolling.drop(snakesLockIdx).all { it.isFinalFaceLocked && it.rollingFacePreview == 4 }
            )
            assertEquals(4, snakesVm.uiState.value.gameState?.diceValue)
            assertEquals(4, snakesVm.uiState.value.rollingFacePreview)
            snakesVm.exitToHome()
        } finally {
            vmStore.clear()
        }
    }

    @Test
    fun `Dice3DView completes single continuous roll across recompositions and interrupted stop`() {
        var rolling by mutableStateOf(true)
        var rollId by mutableStateOf(1L)
        var face by mutableStateOf(3)
        var isLocked by mutableStateOf(false)
        var lockedFinalFace by mutableStateOf<Int?>(5)

        composeTestRule.setContent {
            LudoMaster3DTheme {
                Dice3DView(
                    faceValue = face,
                    isRolling = rolling,
                    canRoll = !rolling,
                    activeColor = PlayerColor.RED,
                    onRollClick = {},
                    rollId = rollId,
                    isFinalFaceLocked = isLocked,
                    lockedFinalFace = lockedFinalFace
                )
            }
        }

        // Early/mid previews while unlocked
        for (preview in listOf(2, 6, 1)) {
            composeTestRule.runOnUiThread { face = preview }
            composeTestRule.mainClock.advanceTimeBy(110L)
        }

        // Lock final face to 5; subsequent stale previews (6, 2) must NEVER overwrite 5
        composeTestRule.runOnUiThread {
            isLocked = true
            face = 5
        }
        composeTestRule.mainClock.advanceTimeBy(160L)
        composeTestRule.runOnUiThread { face = 6 }
        composeTestRule.mainClock.advanceTimeBy(160L)
        composeTestRule.runOnUiThread {
            face = 2
            rolling = false
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Roll dice for Red, current face 5").assertIsDisplayed()

        // Second roll interrupted mid-way (e.g. pause/background) unlocks cleanly and finishes without hanging
        composeTestRule.runOnUiThread {
            rollId = 2L
            isLocked = false
            lockedFinalFace = 4
            face = 2
            rolling = true
        }
        composeTestRule.mainClock.advanceTimeBy(260L)
        composeTestRule.runOnUiThread {
            face = 4
            isLocked = false
            rolling = false
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Roll dice for Red, current face 4").assertIsDisplayed()
    }

    // ---------- 4. Automatic 100-Point Match Entry Fee ----------

    @Test
    fun `match entry fee deducts up to 100 silently, never goes negative, and deduplicates per matchId`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = GameDataStore(context)
        store.clearAllPreferencesForTesting()
        store.addCoins(250)

        // Match 1: 250 -> 150 (-100)
        val fee1 = store.chargeMatchEntryFeeResult("entry_match_1")
        assertEquals(WalletTransactionResult.Success(-100, 150, "entry_match_1"), fee1)
        assertEquals(150, store.settingsFlow.first().coinsBalance)

        // Duplicate entry charge on same matchId blocked
        val fee1Dup = store.chargeMatchEntryFeeResult("entry_match_1")
        assertTrue(fee1Dup is WalletTransactionResult.AlreadyProcessed)
        assertEquals(150, store.settingsFlow.first().coinsBalance)

        // Winning paid-entry match 1 awards +200 (250 - 100 entry + 200 win = 350)
        val win1 = store.settleComputerMatchOutcomeResult("entry_match_1", humanWon = true)
        assertEquals(WalletTransactionResult.Success(200, 350, "entry_match_1"), win1)

        // Reset to 40 balance -> partial deduction -40 -> 0 (still allowed)
        store.resetWalletAndMatchesForTesting()
        store.addCoins(40)
        val feePartial = store.chargeMatchEntryFeeResult("entry_match_4")
        assertEquals(WalletTransactionResult.Success(-40, 0, "entry_match_4"), feePartial)
        assertEquals(0, store.settingsFlow.first().coinsBalance)

        // Starting a match with 0 balance succeeds with delta 0 and stays >= 0
        val feeZero = store.chargeMatchEntryFeeResult("entry_match_5")
        assertEquals(WalletTransactionResult.Success(0, 0, "entry_match_5"), feeZero)
        assertEquals(0, store.settingsFlow.first().coinsBalance)
    }

    @Test
    fun `starting Ludo, Local Multiplayer, or Snakes match deducts 100 points silently without popup`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = GameDataStore(app)
        val initDone = CompletableDeferred<Unit>()
        CoroutineScope(Dispatchers.IO).launch {
            store.clearAllPreferencesForTesting()
            store.addCoins(350)
            initDone.complete(Unit)
        }
        awaitMainLooperCondition(timeoutMs = 10_000L) { initDone.isCompleted }

        val vmStore = ViewModelStore()
        try {
            val ludoVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LudoViewModel::class.java]

            awaitMainLooperCondition(timeoutMs = 10_000L) {
                ludoVm.settings.value.coinsBalance == 350
            }

            ludoVm.startNewGame(2, PlayerColor.RED, AiDifficulty.EASY)
            awaitMainLooperCondition(timeoutMs = 10_000L) {
                ludoVm.settings.value.coinsBalance == 250
            }
            assertNull(ludoVm.matchUiState.value.walletErrorMessage)
            assertFalse(ludoVm.matchUiState.value.eventBanner.orEmpty().contains("100"))

            ludoVm.startLocalMultiplayerGame(listOf(PlayerColor.RED to "P1", PlayerColor.YELLOW to "P2"))
            awaitMainLooperCondition(timeoutMs = 10_000L) {
                ludoVm.settings.value.coinsBalance == 150
            }
            assertFalse(ludoVm.matchUiState.value.eventBanner.orEmpty().contains("100"))
            ludoVm.exitMatchToHome()

            val snakesVm = ViewModelProvider(
                vmStore,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[SnakesViewModel::class.java]
            snakesVm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Bot 1"))
            awaitMainLooperCondition(timeoutMs = 10_000L) {
                ludoVm.settings.value.coinsBalance == 50
            }
            assertFalse(snakesVm.uiState.value.eventBanner.orEmpty().contains("100"))
            snakesVm.exitToHome()
        } finally {
            vmStore.clear()
            val cleanupDone = CompletableDeferred<Unit>()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { store.clearAllPreferencesForTesting() }
                cleanupDone.complete(Unit)
            }
            awaitMainLooperCondition(timeoutMs = 10_000L) { cleanupDone.isCompleted }
        }
    }

    // ---------- 5 & 6. Unity Ads ID & Play Store Version Bump ----------

    @Test
    fun `unity ads Game ID and Play Store version update are configured accurately`() {
        assertEquals("800494708", AdConstants.UNITY_GAME_ID)
        assertEquals("BP_Banner_Android", AdConstants.BANNER_PLACEMENT_ID)
        assertEquals("BP_Interstitial_Android", AdConstants.INTERSTITIAL_PLACEMENT_ID)
        assertEquals("BP_Rewarded_Android", AdConstants.REWARDED_PLACEMENT_ID)

        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.0.1", BuildConfig.VERSION_NAME)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0)
        )
        assertEquals(2L, pkgInfo.longVersionCode)
        assertEquals("1.0.1", pkgInfo.versionName)
    }
}
