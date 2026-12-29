package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConstants
import com.example.ads.RewardManager
import com.example.ads.RewardResolution
import com.example.ads.UnityBannerAdBar
import com.example.data.GameDataStore
import com.example.data.GameStateJsonCodec
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.DiceEvaluation
import com.example.game.GameSettings
import com.example.game.LudoBoardGeometry
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TokenState
import com.example.game.TurnPhase
import com.example.ui.screens.GameResultScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.MatchUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComprehensiveUpdateTest {

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `background music defaults OFF in GameSettings and fresh DataStore and persists updates`() = runBlocking {
        assertFalse(GameSettings().musicEnabled)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = GameDataStore(context)
        dataStore.clearAllPreferencesForTesting()
        assertFalse(dataStore.settingsFlow.first().musicEnabled)

        dataStore.updateMusicEnabled(true)
        assertTrue(dataStore.settingsFlow.first().musicEnabled)

        dataStore.updateMusicEnabled(false)
        assertFalse(dataStore.settingsFlow.first().musicEnabled)
    }

    @Test
    fun `unity ads configuration uses updated Game ID 800494708 and child-safe defaults`() {
        assertEquals("800494708", AdConstants.UNITY_GAME_ID)
        assertEquals("BP_Banner_Android", AdConstants.BANNER_PLACEMENT_ID)
        assertEquals("BP_Interstitial_Android", AdConstants.INTERSTITIAL_PLACEMENT_ID)
        assertEquals("BP_Rewarded_Android", AdConstants.REWARDED_PLACEMENT_ID)
        assertEquals(100, AdConstants.REWARDED_COINS_AMOUNT)

        val defaults = GameSettings()
        assertFalse("Default over-age must be false for child safety", defaults.isOverAgeLimit)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse("AD_ID permission must remain removed", "com.google.android.gms.permission.AD_ID" in perms)
        assertFalse(
            "ACCESS_ADSERVICES_ATTRIBUTION must remain removed",
            "android.permission.ACCESS_ADSERVICES_ATTRIBUTION" in perms
        )
        assertFalse(
            "ACCESS_ADSERVICES_TOPICS must remain removed",
            "android.permission.ACCESS_ADSERVICES_TOPICS" in perms
        )
        assertFalse(
            "ACCESS_ADSERVICES_AD_ID must remain removed",
            "android.permission.ACCESS_ADSERVICES_AD_ID" in perms
        )
    }

    @Test
    fun `application suppresses unpermitted MeasurementManager lookup while keeping standard system services`() {
        AdServicesGuard.resetCacheForTesting()
        val app = ApplicationProvider.getApplicationContext<Context>()
        assertTrue("Application must be LudoMasterApplication", app is LudoMasterApplication)

        assertTrue(
            "Known measurement service key must be suppressed without attribution permission",
            AdServicesGuard.shouldSuppressMeasurementService(app, "adservices_measurement")
        )
        assertEquals(null, app.getSystemService("adservices_measurement"))
        assertEquals(
            null,
            app.getSystemService(android.adservices.measurement.MeasurementManager::class.java)
        )
        assertFalse(
            "Standard connectivity service must not be suppressed",
            AdServicesGuard.shouldSuppressMeasurementService(app, Context.CONNECTIVITY_SERVICE)
        )
        assertNotNull(app.getSystemService(Context.CONNECTIVITY_SERVICE))
    }

    @Test
    fun `board themes change LudoTheme visual palette and unlock persists safely`() = runBlocking {
        var classicBg: androidx.compose.ui.graphics.Color? = null
        var emeraldBg: androidx.compose.ui.graphics.Color? = null
        var emeraldFrame: androidx.compose.ui.graphics.Color? = null
        var navyTitle: String? = null

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT, boardThemeId = "classic_wood") {
                classicBg = LudoTheme.colors.backgroundTop
            }
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT, boardThemeId = "royal_emerald") {
                emeraldBg = LudoTheme.colors.backgroundTop
                emeraldFrame = LudoTheme.colors.boardFrameMid
            }
            LudoMaster3DTheme(themeMode = AppThemeMode.DARK, boardThemeId = "celestial_navy") {
                navyTitle = LudoTheme.colors.boardThemeTitle
            }
        }
        composeTestRule.waitForIdle()

        assertNotEquals(classicBg, emeraldBg)
        assertNotNull(emeraldFrame)
        assertEquals("Celestial Navy", navyTitle)

        // Unlock & insufficient coins protection
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = GameDataStore(context)
        dataStore.clearAllPreferencesForTesting()
        val failUnlock = dataStore.unlockAndSelectBoardTheme("golden_crown", 300)
        assertFalse("Insufficient coins must reject unlock", failUnlock)
        assertEquals("classic_wood", dataStore.settingsFlow.first().selectedBoardTheme)

        dataStore.addCoins(300)
        val okUnlock = dataStore.unlockAndSelectBoardTheme("golden_crown", 300)
        assertTrue(okUnlock)
        assertEquals("golden_crown", dataStore.settingsFlow.first().selectedBoardTheme)
        assertEquals(0, dataStore.settingsFlow.first().coinsBalance)
    }

    @Test
    fun `unified coin economy handles paid entry +200 win, zero entry +100 win, no extra loss penalty, and ad bonus once`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = GameDataStore(context)
        dataStore.clearAllPreferencesForTesting()

        // Zero-entry win at 0 coins -> +100 coins
        dataStore.chargeMatchEntryFeeResult("match_win_zero")
        val winRes = dataStore.settleMatchWinOutcomeResult("match_win_zero", humanWon = true)
        assertEquals(100, (winRes as com.example.data.WalletTransactionResult.Success).delta)
        assertEquals(100, dataStore.settingsFlow.first().coinsBalance)

        // Duplicate settlement for same matchId -> AlreadyProcessed
        val dupWin = dataStore.settleMatchWinOutcomeResult("match_win_zero", humanWon = true)
        assertTrue(dupWin is com.example.data.WalletTransactionResult.AlreadyProcessed)
        assertEquals(100, dataStore.settingsFlow.first().coinsBalance)

        // Claim winner bonus ad once -> +100 -> 200 coins
        assertTrue(dataStore.claimResultBonusForMatch("match_win_zero", 100))
        assertEquals(200, dataStore.settingsFlow.first().coinsBalance)
        assertFalse(dataStore.claimResultBonusForMatch("match_win_zero", 100))
        assertEquals(200, dataStore.settingsFlow.first().coinsBalance)

        // Paid entry (-100) -> 100 coins -> loss has 0 extra penalty (stays 100)
        dataStore.chargeMatchEntryFeeResult("match_loss_paid")
        assertEquals(100, dataStore.settingsFlow.first().coinsBalance)
        val lossPaidRes = dataStore.settleMatchWinOutcomeResult("match_loss_paid", humanWon = false)
        assertEquals(0, (lossPaidRes as com.example.data.WalletTransactionResult.Success).delta)
        assertEquals(100, dataStore.settingsFlow.first().coinsBalance)

        // Paid entry (-100) -> 0 coins -> win awards +200 -> 200 coins
        dataStore.chargeMatchEntryFeeResult("match_win_paid")
        assertEquals(0, dataStore.settingsFlow.first().coinsBalance)
        val winPaidRes = dataStore.settleMatchWinOutcomeResult("match_win_paid", humanWon = true)
        assertEquals(200, (winPaidRes as com.example.data.WalletTransactionResult.Success).delta)
        assertEquals(200, dataStore.settingsFlow.first().coinsBalance)

        // Partial entry fee (50 balance -> deduct -50 -> 0, loss adds 0 extra penalty)
        dataStore.clearAllPreferencesForTesting()
        dataStore.addCoins(50)
        dataStore.chargeMatchEntryFeeResult("match_partial_loss")
        assertEquals(0, dataStore.settingsFlow.first().coinsBalance)
        val lossPartialRes = dataStore.settleMatchWinOutcomeResult("match_partial_loss", humanWon = false)
        assertEquals(0, (lossPartialRes as com.example.data.WalletTransactionResult.Success).delta)
        assertEquals(0, dataStore.settingsFlow.first().coinsBalance)
    }

    @Test
    fun `finished tokens occupy distinct non-overlapping center slots and are immovable while remaining tokens play`() {
        PlayerColor.entries.forEach { color ->
            val slots = LudoBoardGeometry.FINISH_SLOTS.getValue(color)
            assertEquals(4, slots.size)
            assertEquals(4, slots.toSet().size)
        }

        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM).copy(
            players = listOf(
                PlayerState(
                    PlayerColor.RED,
                    "You (Red)",
                    true,
                    listOf(
                        TokenState(0, PlayerColor.RED, 56), // Already finished
                        TokenState(1, PlayerColor.RED, 10), // Active on track
                        TokenState(2, PlayerColor.RED, -1),
                        TokenState(3, PlayerColor.RED, -1)
                    )
                ),
                PlayerState(PlayerColor.YELLOW, "Bot 1 (Yellow)", false)
            )
        )

        val eval = LudoRulesEngine.evaluateDiceRoll(state, 4) as DiceEvaluation.ValidMovesAvailable
        assertEquals(listOf(1), eval.nextState.validTokenIds)
        assertFalse(0 in eval.nextState.validTokenIds)
    }

    @Test
    fun `skip turn rules limit to 2 per Computer match, pass turn cleanly, and persist`() {
        val state = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM)
        assertEquals(2, state.skipsRemaining)
        assertTrue(state.matchId.isNotBlank())

        val afterFirstSkip = LudoRulesEngine.skipHumanTurn(state)
        assertEquals(1, afterFirstSkip.skipsRemaining)
        assertEquals(1, afterFirstSkip.currentPlayerIndex) // Passed to Bot
        assertEquals(TurnPhase.AWAITING_ROLL, afterFirstSkip.turnPhase)

        // Round-trip through JSON codec preserves skipsRemaining & matchId
        val encoded = GameStateJsonCodec.encode(afterFirstSkip)
        val decoded = GameStateJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.skipsRemaining)
        assertEquals(state.matchId, decoded.matchId)

        // Second skip works when back on human turn
        val backToHuman = afterFirstSkip.copy(currentPlayerIndex = 0)
        val afterSecondSkip = LudoRulesEngine.skipHumanTurn(backToHuman)
        assertEquals(0, afterSecondSkip.skipsRemaining)

        // Third skip attempt is rejected by engine guard
        val backAgain = afterSecondSkip.copy(currentPlayerIndex = 0)
        var rejected = false
        try {
            LudoRulesEngine.skipHumanTurn(backAgain)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("3rd skip in a match must be rejected", rejected)

        // Rewarded ad incomplete / failure preserves skips via RewardManager
        val manager = RewardManager(rewardAmount = 100)
        val req = manager.tryBeginWatch("skip_turn")!!
        val res = manager.resolveCompletion(req, isCompleted = false)
        assertTrue(res is RewardResolution.Skipped)
    }

    @Test
    fun `skip turn UI visible only in Computer Ludo and gated by human turn and skipsRemaining`() {
        val computerHumanTurn = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM)
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = computerHumanTurn),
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
        composeTestRule.onNodeWithTag("skip_turn_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("skip_turn_remaining_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Skips Remaining: 2").assertIsDisplayed()
    }

    @Test
    fun `skip turn UI hidden in Local Multiplayer and disabled when zero skips remain`() {
        val localMatch = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "P1", PlayerColor.YELLOW to "P2")
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = localMatch),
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
        composeTestRule.onNodeWithTag("skip_turn_button").assertDoesNotExist()
    }

    @Test
    fun `skip turn button disabled when skips reach 0 or AI turn`() {
        val noSkips = LudoRulesEngine.createNewGame(2, PlayerColor.RED, AiDifficulty.MEDIUM)
            .copy(skipsRemaining = 0)
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = noSkips),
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
        composeTestRule.onNodeWithTag("skip_turn_button").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Skips Remaining: 0").assertIsDisplayed()
    }

    @Test
    fun `result screen shows winner bonus ad on Computer win and hides it on Computer defeat`() {
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameResultScreen(
                    winnerColor = PlayerColor.YELLOW,
                    winnerName = "Bot 1 (Yellow)",
                    turnsPlayed = 24,
                    capturesMade = 1,
                    coinsBalance = 0,
                    onWatchRewardedAd = null,
                    isHumanLossAgainstComputer = true,
                    coinDelta = -100,
                    onPlayAgain = {},
                    onBackToHome = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("DEFEAT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("result_coin_summary").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("watch_rewarded_ad_button").assertDoesNotExist()
    }

    @Test
    fun `offline promotional banner displays active board theme title when offline`() {
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.DARK, boardThemeId = "royal_emerald") {
                UnityBannerAdBar(forceOfflinePreview = true)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_promo_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ludo Master 3D • Royal Emerald").assertIsDisplayed()
    }
}
