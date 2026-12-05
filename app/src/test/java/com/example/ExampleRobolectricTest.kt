package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.game.AiDifficulty
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.MatchUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ludo Master 3D", appName)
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
        composeTestRule.onNodeWithTag("play_game_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_players_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("game_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("how_to_play_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_button").assertIsDisplayed()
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
        composeTestRule.onNodeWithTag("dice_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pause_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("restart_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("You (Red)").assertIsDisplayed()
    }
}
