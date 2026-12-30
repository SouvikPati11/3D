package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameDataStore
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.ui.screens.GameResultScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GameSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.SetupConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ludo Master 3D", appName)
    }

    @Test
    fun `main activity is declared as exported enabled launcher activity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("com.souvikpatil.ludomaster3d", context.packageName)

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }
        val resolved = context.packageManager.queryIntentActivities(launcherIntent, 0)
        assertEquals(1, resolved.size)
        val activityInfo = resolved.single().activityInfo
        assertEquals("com.example.MainActivity", activityInfo.name)
        assertTrue("MainActivity must be exported", activityInfo.exported)
        assertTrue("MainActivity must be enabled", activityInfo.enabled)
    }

    @Test
    fun `home screen renders all required actions`() {
        composeTestRule.setContent {
            LudoMaster3DTheme {
                HomeScreen(
                    settings = GameSettings(),
                    savedGame = null,
                    onPlayGameClick = {},
                    onSelectPlayersClick = {},
                    onResumeMatchClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onButtonTapSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Play Computer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_players_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("snakes_ladders_custom_icon", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("game_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("how_to_play_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `home screen renders resume match card when saved game exists`() {
        val saved = LudoRulesEngine.createNewGame(
            playerCount = 2,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.HARD
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                HomeScreen(
                    settings = GameSettings(),
                    savedGame = saved,
                    onPlayGameClick = {},
                    onSelectPlayersClick = {},
                    onResumeMatchClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onButtonTapSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("resume_match_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `game screen renders board dice and active player badge`() {
        val initial = LudoRulesEngine.createNewGame(
            playerCount = 3,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = initial),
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
        composeTestRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("roll_dice_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("pause_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("restart_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_turn_badge").assertIsDisplayed()
    }

    @Test
    fun `explicit Light and Dark theme modes toggle LudoTheme colors`() {
        var lightIsDark: Boolean? = null
        var darkIsDark: Boolean? = null

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.LIGHT) {
                lightIsDark = com.example.ui.theme.LudoTheme.colors.isDark
            }
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.DARK) {
                darkIsDark = com.example.ui.theme.LudoTheme.colors.isDark
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(false, lightIsDark)
        assertEquals(true, darkIsDark)
    }

    @Test
    @Config(sdk = [36], qualifiers = "notnight")
    fun `system default theme resolves to Light mode when device is in notnight mode`() {
        var resolvedDark: Boolean? = null
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.SYSTEM_DEFAULT) {
                resolvedDark = com.example.ui.theme.LudoTheme.colors.isDark
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(false, resolvedDark)
    }

    @Test
    @Config(sdk = [36], qualifiers = "night")
    fun `system default theme resolves to Dark mode when device is in night mode`() {
        var resolvedDark: Boolean? = null
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.SYSTEM_DEFAULT) {
                resolvedDark = com.example.ui.theme.LudoTheme.colors.isDark
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(true, resolvedDark)
    }

    @Test
    fun `home settings dialog displays theme options and triggers selection`() {
        var selectedMode: com.example.game.AppThemeMode? = null
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.SYSTEM_DEFAULT) {
                HomeScreen(
                    settings = GameSettings(),
                    savedGame = null,
                    onPlayGameClick = {},
                    onSelectPlayersClick = {},
                    onResumeMatchClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onButtonTapSound = {},
                    onThemeModeChange = { selectedMode = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("theme_option_system_default").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_option_light").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_option_dark").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("theme_option_light").performScrollTo().performClick()
        assertEquals(com.example.game.AppThemeMode.LIGHT, selectedMode)
    }

    @Test
    fun `game screen opens turn history dialog and displays extra turn badge`() {
        val stateWithBonus = LudoRulesEngine.createNewGame(
            playerCount = 2,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        ).copy(consecutiveSixes = 1)
        val history = listOf(
            com.example.viewmodel.TurnHistoryEntry(
                id = 1L,
                turnNumber = 1,
                playerColor = PlayerColor.RED,
                playerName = "You (Red)",
                diceValue = 6,
                summary = "Rolled 6 • Left base • Bonus turn!",
                isExtraTurn = true,
                isBaseExit = true
            )
        )
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = com.example.game.AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(
                        gameState = stateWithBonus,
                        turnHistory = history
                    ),
                    settings = GameSettings(themeMode = com.example.game.AppThemeMode.LIGHT),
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
        composeTestRule.onNodeWithTag("active_turn_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("turn_history_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Turn History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rolled 6 • Left base • Bonus turn!").assertIsDisplayed()
    }

    @Test
    fun `default LudoMaster3DTheme uses Light Mode and DataStore defaults to Light then persists updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = GameDataStore(context)

        val initialSettings = dataStore.settingsFlow.first()
        assertEquals(AppThemeMode.LIGHT, initialSettings.themeMode)

        dataStore.updateThemeMode(AppThemeMode.DARK)
        assertEquals(AppThemeMode.DARK, dataStore.settingsFlow.first().themeMode)

        dataStore.updateThemeMode(AppThemeMode.LIGHT)
        assertEquals(AppThemeMode.LIGHT, dataStore.settingsFlow.first().themeMode)
    }

    @Test
    fun `game setup screen renders token color buttons in Light Mode and supports selection`() {
        var chosenColor: PlayerColor? = null
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameSetupScreen(
                    config = SetupConfig(humanColor = PlayerColor.RED),
                    onPlayerCountChange = {},
                    onDifficultyChange = {},
                    onHumanColorChange = { chosenColor = it },
                    onStartGame = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("color_option_red").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_option_green").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_option_yellow").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("color_option_blue").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("color_option_yellow").performScrollTo().performClick()
        assertEquals(PlayerColor.YELLOW, chosenColor)
        composeTestRule.onNodeWithTag("start_game_button").assertIsDisplayed()
    }

    @Test
    fun `game screen shows You and Bot HUD cards and locks roll button while dice animation runs`() {
        val state = LudoRulesEngine.createNewGame(
            playerCount = 4,
            humanColor = PlayerColor.YELLOW,
            difficulty = AiDifficulty.MEDIUM
        )
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(
                        gameState = state,
                        isDiceRolling = true
                    ),
                    settings = GameSettings(themeMode = AppThemeMode.LIGHT),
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
        composeTestRule.onNodeWithTag("player_hud_yellow").assertDoesNotExist()
        composeTestRule.onNodeWithTag("player_hud_blue").assertDoesNotExist()
        composeTestRule.onNodeWithTag("player_hud_red").assertDoesNotExist()
        composeTestRule.onNodeWithTag("player_hud_green").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dice_area_yellow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_area_blue").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_area_red").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_area_green").assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_turn_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `game screen enables roll button when idle on human turn`() {
        val state = LudoRulesEngine.createNewGame(
            playerCount = 2,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.EASY
        )
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameScreen(
                    uiState = MatchUiState(
                        gameState = state,
                        isDiceRolling = false
                    ),
                    settings = GameSettings(themeMode = AppThemeMode.LIGHT),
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
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("roll_dice_button").assertDoesNotExist()
    }

    @Test
    fun `game result screen displays victory actions in Light Mode`() {
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                GameResultScreen(
                    winnerColor = PlayerColor.YELLOW,
                    winnerName = "You (Yellow)",
                    turnsPlayed = 28,
                    capturesMade = 3,
                    onPlayAgain = {},
                    onBackToHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_result_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_again_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("back_to_home_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `home screen renders all 3 game modes, rewards shop, and bottom banner ad`() {
        composeTestRule.setContent {
            LudoMaster3DTheme {
                HomeScreen(
                    settings = GameSettings(coinsBalance = 150),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = {},
                    onLocalMultiplayerClick = {},
                    onSnakesAndLaddersClick = {},
                    onSelectPlayersClick = {},
                    onResumeMatchClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onButtonTapSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("local_multiplayer_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("snakes_ladders_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("rewards_shop_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertIsDisplayed()
    }

    @Test
    fun `home screen displays resume snakes card alongside ludo resume card`() {
        val savedLudo = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "P1", PlayerColor.YELLOW to "P2")
        )
        val savedSnakes = com.example.game.SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "A", PlayerColor.GREEN to "B")
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                HomeScreen(
                    settings = GameSettings(),
                    savedGame = savedLudo,
                    savedSnakesGame = savedSnakes,
                    onPlayGameClick = {},
                    onSelectPlayersClick = {},
                    onResumeMatchClick = {},
                    onToggleSound = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onButtonTapSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("resume_match_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("resume_snakes_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `local ludo setup screen allows choosing 3 players and starts pass and play match`() {
        var startedSpecs: List<Pair<PlayerColor, String>>? = null
        composeTestRule.setContent {
            LudoMaster3DTheme {
                com.example.ui.screens.LocalLudoSetupScreen(
                    onStartLocalMatch = { startedSpecs = it },
                    onBack = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("local_player_count_3").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_local_ludo_button").performClick()
        assertEquals(3, startedSpecs?.size)
    }

    @Test
    fun `local multiplayer game screen shows player names and excludes banner ad during gameplay`() {
        val localState = LudoRulesEngine.createLocalMultiplayerGame(
            listOf(PlayerColor.RED to "Alice", PlayerColor.YELLOW to "Bob")
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameScreen(
                    uiState = MatchUiState(gameState = localState),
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
        composeTestRule.onNodeWithTag("ludo_board_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_hud_red").assertDoesNotExist()
        composeTestRule.onNodeWithTag("player_hud_yellow").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dice_area_red").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_area_yellow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("active_turn_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertDoesNotExist()
    }

    @Test
    fun `snakes setup and game screen render board, players, and exclude banner ad during gameplay`() {
        val snakesState = com.example.game.SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "Neha", PlayerColor.GREEN to "Rohan")
        )
        composeTestRule.setContent {
            LudoMaster3DTheme {
                com.example.ui.screens.SnakesGameScreen(
                    uiState = com.example.viewmodel.SnakesUiState(gameState = snakesState),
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
        composeTestRule.onNodeWithTag("snakes_board_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("roll_dice_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("snakes_hud_red").assertIsDisplayed()
        composeTestRule.onNodeWithTag("snakes_hud_green").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertDoesNotExist()
    }

    @Test
    fun `result screen shows rewarded ad option, ladders stat, and bottom banner ad`() {
        composeTestRule.setContent {
            LudoMaster3DTheme {
                GameResultScreen(
                    winnerColor = PlayerColor.GREEN,
                    winnerName = "Neha",
                    turnsPlayed = 19,
                    capturesMade = 3,
                    secondaryStatLabel = "Ladders",
                    coinsBalance = 100,
                    onWatchRewardedAd = {},
                    onPlayAgain = {},
                    onBackToHome = {},
                    showBannerAd = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ladders").assertIsDisplayed()
        composeTestRule.onNodeWithTag("watch_rewarded_ad_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertIsDisplayed()
    }

    @Test
    fun `datastore persists music, coins, cosmetic unlock, privacy mode, and snakes match state`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = GameDataStore(context)

        dataStore.updateMusicEnabled(false)
        assertEquals(false, dataStore.settingsFlow.first().musicEnabled)
        dataStore.updateMusicEnabled(true)

        dataStore.updateAgeGate(completed = true, isOverAgeLimit = false)
        val afterPrivacy = dataStore.settingsFlow.first()
        assertEquals(true, afterPrivacy.ageGateCompleted)
        assertEquals(false, afterPrivacy.isOverAgeLimit)

        dataStore.addCoins(120)
        assertTrue(dataStore.settingsFlow.first().coinsBalance >= 120)
        val unlocked = dataStore.unlockAndSelectBoardTheme("royal_emerald", 100)
        assertTrue(unlocked)
        assertTrue("royal_emerald" in dataStore.settingsFlow.first().unlockedBoardThemes)

        val snakesMatch = com.example.game.SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "A", PlayerColor.GREEN to "B")
        ).copy(turnCount = 5)
        dataStore.saveSnakesGameState(snakesMatch)
        val loaded = dataStore.savedSnakesGameFlow.first()
        assertEquals(5, loaded?.turnCount)
        dataStore.clearSavedSnakesGame()
        assertEquals(null, dataStore.savedSnakesGameFlow.first())
        dataStore.clearAllPreferencesForTesting()
    }
}
