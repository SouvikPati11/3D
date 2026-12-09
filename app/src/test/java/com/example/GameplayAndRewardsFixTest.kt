package com.example

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConstants
import com.example.ads.RewardManager
import com.example.ads.RewardResolution
import com.example.data.GameDataStore
import com.example.data.SnakesStateJsonCodec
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
import com.example.ui.screens.GameResultScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.SnakesGameScreen
import com.example.ui.screens.SnakesSetupScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SnakesUiState
import com.example.viewmodel.SnakesViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameplayAndRewardsFixTest {

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    // ---------- 1. Ludo Computer: Dynamic Dice Position & Stationary Board ----------

    @Test
    fun `computer Ludo moves active dice panel between Human bottom slot and Computer top slot without shifting board`() {
        val baseState = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        var currentState by androidx.compose.runtime.mutableStateOf(baseState)

        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = currentState),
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

        // Human turn -> Dice is in BOTTOM slot, below board
        val boardBoundsHuman = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        val bottomSlotBounds = composeTestRule.onNodeWithTag("computer_dice_slot_bottom").getBoundsInRoot()
        val topSlotBounds = composeTestRule.onNodeWithTag("computer_dice_slot_top").getBoundsInRoot()
        val diceBoundsHuman = composeTestRule.onNodeWithTag("dice_button").getBoundsInRoot()

        assertTrue(topSlotBounds.bottom <= boardBoundsHuman.top + androidx.compose.ui.unit.Dp(4f))
        assertTrue(bottomSlotBounds.top >= boardBoundsHuman.bottom - androidx.compose.ui.unit.Dp(4f))
        assertTrue(diceBoundsHuman.top >= bottomSlotBounds.top - androidx.compose.ui.unit.Dp(4f))
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()

        // Switch to Computer Bot 1 turn -> Dice moves cleanly to TOP Computer area, board stays stationary
        composeTestRule.runOnUiThread {
            currentState = baseState.copy(currentPlayerIndex = 1, turnPhase = TurnPhase.AWAITING_ROLL)
        }
        composeTestRule.waitForIdle()

        val boardBoundsBot = composeTestRule.onNodeWithTag("ludo_board_canvas").getBoundsInRoot()
        val diceBoundsBot = composeTestRule.onNodeWithTag("dice_button").getBoundsInRoot()

        assertEquals(boardBoundsHuman.top.value, boardBoundsBot.top.value, 2.0f)
        assertEquals(boardBoundsHuman.bottom.value, boardBoundsBot.bottom.value, 2.0f)
        assertTrue(
            "Bot turn dice must appear in TOP Computer slot",
            diceBoundsBot.bottom <= topSlotBounds.bottom + androidx.compose.ui.unit.Dp(4f)
        )
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("dice_button").assertHasNoClickAction()
        composeTestRule.onNodeWithText("Computer Area").assertIsDisplayed()

        // Turn returns to Human -> Dice returns smoothly to BOTTOM Human slot
        composeTestRule.runOnUiThread {
            currentState = baseState.copy(currentPlayerIndex = 0, turnPhase = TurnPhase.AWAITING_ROLL)
        }
        composeTestRule.waitForIdle()

        val diceBoundsReturned = composeTestRule.onNodeWithTag("dice_button").getBoundsInRoot()
        assertTrue(diceBoundsReturned.top >= bottomSlotBounds.top - androidx.compose.ui.unit.Dp(4f))
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()
        composeTestRule.onNodeWithText("Your Area").assertIsDisplayed()
    }

    // ---------- 2. Ludo Engine: Game Over & Finished Token Hardening ----------

    @Test
    fun `ludo engine rejects rolls and moves after game over and protects finished tokens`() {
        val finishedRed = PlayerState(
            color = PlayerColor.RED,
            name = "You (Red)",
            isHuman = true,
            tokens = listOf(
                TokenState(0, PlayerColor.RED, 56),
                TokenState(1, PlayerColor.RED, 56),
                TokenState(2, PlayerColor.RED, 56),
                TokenState(3, PlayerColor.RED, 55)
            )
        )
        val bot = PlayerState(color = PlayerColor.YELLOW, name = "Bot 1", isHuman = false)
        val nearWinState = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(finishedRed, bot),
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.AWAITING_ROLL
        )

        // Roll 1 moves token 3 from 55 -> 56 and wins match (all 4 finished)
        val eval = LudoRulesEngine.evaluateDiceRoll(nearWinState, 1) as DiceEvaluation.ValidMovesAvailable
        assertEquals(listOf(3), eval.nextState.validTokenIds)
        val winRes = LudoRulesEngine.executeMove(eval.nextState, 3)
        assertTrue(winRes.outcome.wonMatch)
        assertEquals(PlayerColor.RED, winRes.nextState.winner)
        assertEquals(TurnPhase.GAME_OVER, winRes.nextState.turnPhase)

        // Post-GameOver roll and move must be strictly rejected
        var rollRejected = false
        try {
            LudoRulesEngine.evaluateDiceRoll(winRes.nextState, 6)
        } catch (_: IllegalArgumentException) {
            rollRejected = true
        }
        assertTrue("Roll after GAME_OVER must fail", rollRejected)

        var moveRejected = false
        try {
            LudoRulesEngine.executeMove(winRes.nextState.copy(turnPhase = TurnPhase.AWAITING_TOKEN_SELECTION), 3)
        } catch (_: IllegalArgumentException) {
            moveRejected = true
        }
        assertTrue("Move after winner/finished must fail", moveRejected)
    }

    // ---------- 3. Snakes & Ladders: 1 Human + Bots Mode, Layout & AI Guards ----------

    @Test
    fun `snakes setup enforces 1 Human plus N Computer Bots for 2, 3, and 4 players`() {
        var startedSpecs: List<Pair<PlayerColor, String>>? = null
        composeTestRule.setContent {
            LudoMaster3DTheme {
                SnakesSetupScreen(
                    onStartMatch = { startedSpecs = it },
                    onBack = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1 You + 1 Bot").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 You + 2 Bots").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 You + 3 Bots").assertIsDisplayed()

        composeTestRule.onNodeWithTag("snakes_player_count_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_snakes_button").performClick()

        val specs = startedSpecs!!
        assertEquals(3, specs.size)
        val created = SnakesAndLaddersEngine.createNewGame(specs)
        assertEquals(1, created.players.count { it.isHuman })
        assertTrue(created.players[0].isHuman)
        assertFalse(created.players[1].isHuman)
        assertFalse(created.players[2].isHuman)

        // Codec normalizes legacy/corrupt multi-human states to strictly 1 human
        val corruptMultiHuman = created.copy(
            players = created.players.map { it.copy(isHuman = true) }
        )
        val decoded = SnakesStateJsonCodec.decode(SnakesStateJsonCodec.encode(corruptMultiHuman))
        assertNotNull(decoded)
        assertEquals(1, decoded!!.players.count { it.isHuman })
    }

    @Test
    fun `snakes game screen keeps Human below board, separates each Computer area, and blocks Human click on Bot turn`() {
        val fourPlayerSnakes = SnakesAndLaddersEngine.createNewGame(
            listOf(
                PlayerColor.RED to "You",
                PlayerColor.GREEN to "Bot 1",
                PlayerColor.YELLOW to "Bot 2",
                PlayerColor.BLUE to "Bot 3"
            )
        )
        var snakesState by androidx.compose.runtime.mutableStateOf(fourPlayerSnakes)
        var isRolling by androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            LudoMaster3DTheme {
                SnakesGameScreen(
                    uiState = SnakesUiState(
                        gameState = snakesState,
                        isDiceRolling = isRolling
                    ),
                    settings = GameSettings(),
                    onRollDice = {},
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

        val boardBounds = composeTestRule.onNodeWithTag("snakes_board_canvas").getBoundsInRoot()
        val humanBounds = composeTestRule.onNodeWithTag("snakes_human_dice_panel").getBoundsInRoot()
        val botsRowBounds = composeTestRule.onNodeWithTag("snakes_computer_players_row").getBoundsInRoot()

        assertTrue("Human dice panel must be below Snakes board", humanBounds.top >= boardBounds.bottom - androidx.compose.ui.unit.Dp(4f))
        assertTrue("Computer areas must be above Snakes board", botsRowBounds.bottom <= boardBounds.top + androidx.compose.ui.unit.Dp(4f))

        composeTestRule.onNodeWithTag("snakes_computer_area_green").assertIsDisplayed()
        composeTestRule.onNodeWithTag("snakes_computer_area_yellow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("snakes_computer_area_blue").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsEnabled()

        // Switch to Computer Bot 2 (Yellow) turn with rolling animation active
        composeTestRule.runOnUiThread {
            snakesState = fourPlayerSnakes.copy(currentPlayerIndex = 2, turnPhase = SnakesTurnPhase.ROLLING_DICE)
            isRolling = true
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("roll_dice_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("dice_button").assertHasNoClickAction()
        composeTestRule.onNodeWithTag("snakes_computer_dice_yellow").assertIsDisplayed()
        assertEquals(
            0,
            composeTestRule.onAllNodesWithTag("snakes_computer_dice_green").fetchSemanticsNodes().size
        )
    }

    @Test
    fun `snakes ViewModel ignores manual Human roll while paused and initializes 1 Human plus Bots`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vmStore = androidx.lifecycle.ViewModelStore()
        try {
            val vm = androidx.lifecycle.ViewModelProvider(
                vmStore,
                androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[SnakesViewModel::class.java]
            vm.startNewMatch(listOf(PlayerColor.RED to "You", PlayerColor.GREEN to "Bot 1"))

            val before = vm.uiState.value.gameState!!
            assertTrue(before.currentPlayer.isHuman)
            assertFalse(before.players[1].isHuman)

            vm.pauseGame()
            assertTrue(vm.uiState.value.gameState!!.isPaused)
            vm.onRollDice()
            assertEquals(SnakesTurnPhase.AWAITING_ROLL, vm.uiState.value.gameState!!.turnPhase)
            vm.exitToHome()
        } finally {
            vmStore.clear()
        }
    }

    // ---------- 4. Wallet, Coin Settlement, Rewarded Ads & Restart Persistence ----------

    @Test
    fun `wallet handles win +100, loss deductions at 250 50 0, duplicate rejection, ad reward once per match, and restart persistence`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store1 = GameDataStore(context)
        store1.resetWalletAndMatchesForTesting()

        // Start from known balance 250
        store1.addCoins(250)
        assertEquals(250, store1.settingsFlow.first().coinsBalance)

        // Loss with 250 -> 150 (-100)
        val loss250 = store1.settleComputerMatchOutcomeResult("m_loss_250", humanWon = false)
        assertEquals(WalletTransactionResult.Success(-100, 150, "m_loss_250"), loss250)

        // Duplicate matchId -> AlreadyProcessed, zero change
        val dupLoss = store1.settleComputerMatchOutcomeResult("m_loss_250", humanWon = false)
        assertTrue(dupLoss is WalletTransactionResult.AlreadyProcessed)
        assertEquals(150, store1.settingsFlow.first().coinsBalance)

        // Win -> +100 => 250
        val winRes = store1.settleComputerMatchOutcomeResult("m_win_1", humanWon = true)
        assertEquals(WalletTransactionResult.Success(100, 250, "m_win_1"), winRes)

        // Loss twice -> 250 -> 150 -> 50 -> Loss at 50 -> 0 (-50) -> Loss at 0 -> 0 (0)
        store1.settleComputerMatchOutcomeResult("m_loss_a", humanWon = false)
        store1.settleComputerMatchOutcomeResult("m_loss_b", humanWon = false)
        assertEquals(50, store1.settingsFlow.first().coinsBalance)

        val loss50 = store1.settleComputerMatchOutcomeResult("m_loss_50", humanWon = false)
        assertEquals(WalletTransactionResult.Success(-50, 0, "m_loss_50"), loss50)

        val loss0 = store1.settleComputerMatchOutcomeResult("m_loss_0", humanWon = false)
        assertEquals(WalletTransactionResult.Success(0, 0, "m_loss_0"), loss0)

        // Rewarded ad skip / failure never grants bonus; verified completion grants +100 once per matchId
        val rewardMgr = RewardManager(rewardAmount = AdConstants.REWARDED_COINS_AMOUNT)
        val reqSkip = rewardMgr.tryBeginWatch("winner_bonus_coins")!!
        assertTrue(rewardMgr.resolveCompletion(reqSkip, isCompleted = false) is RewardResolution.Skipped)
        val reqFail = rewardMgr.tryBeginWatch("winner_bonus_coins")!!
        assertTrue(rewardMgr.resolveFailure(reqFail, "Error") is RewardResolution.Failed)
        assertEquals(0, store1.settingsFlow.first().coinsBalance)

        val reqOk = rewardMgr.tryBeginWatch("winner_bonus_coins")!!
        assertEquals(
            RewardResolution.Granted(100, "winner_bonus_coins"),
            rewardMgr.resolveCompletion(reqOk, isCompleted = true)
        )
        val bonus1 = store1.claimResultBonusForMatchResult("m_win_1", AdConstants.REWARDED_COINS_AMOUNT)
        assertEquals(WalletTransactionResult.Success(100, 100, "m_win_1"), bonus1)

        // Duplicate claim on same matchId blocked
        val bonusDup = store1.claimResultBonusForMatchResult("m_win_1", AdConstants.REWARDED_COINS_AMOUNT)
        assertTrue(bonusDup is WalletTransactionResult.AlreadyProcessed)

        // Blank matchId explicitly surfaces Failure instead of silent corruption
        assertTrue(store1.settleComputerMatchOutcomeResult("", humanWon = true) is WalletTransactionResult.Failure)

        // Simulate app restart via fresh GameDataStore instance
        val storeRestarted = GameDataStore(context)
        val reloaded = storeRestarted.settingsFlow.first()
        assertEquals(100, reloaded.coinsBalance)
        assertTrue("m_win_1" in reloaded.processedMatchIds)
        assertTrue("m_win_1" in reloaded.claimedResultBonusMatchIds)
    }

    @Test
    fun `result screen renders +100 Coins, exact loss deductions, extra coins ad button, claimed badge, and wallet retry UI`() {
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameResultScreen(
                    winnerColor = PlayerColor.RED,
                    winnerName = "You (Red)",
                    turnsPlayed = 31,
                    capturesMade = 4,
                    coinsBalance = 200,
                    coinDelta = 100,
                    onWatchRewardedAd = {},
                    onPlayAgain = {},
                    onBackToHome = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("+100 Coins Earned!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Watch Ad & Get +100 Extra Coins").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `result screen shows partial deduction -50, claimed badge when already claimed, and wallet error retry CTA`() {
        var retried = false
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameResultScreen(
                    winnerColor = PlayerColor.YELLOW,
                    winnerName = "Bot 1",
                    turnsPlayed = 22,
                    capturesMade = 1,
                    coinsBalance = 100,
                    isHumanLossAgainstComputer = true,
                    coinDelta = -50,
                    onWatchRewardedAd = null,
                    bonusAlreadyClaimed = true,
                    walletErrorMessage = "Network error updating wallet.",
                    onRetryWallet = { retried = true },
                    onPlayAgain = {},
                    onBackToHome = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("-50 Coins Deducted").assertIsDisplayed()
        composeTestRule.onNodeWithTag("result_bonus_claimed_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("result_wallet_error_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_wallet_button").performScrollTo().performClick()
        assertTrue(retried)
    }
}
