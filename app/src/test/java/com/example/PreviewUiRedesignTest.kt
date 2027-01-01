package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.ui.preview.PreviewMainScaffold
import com.example.ui.theme.LudoMaster3DTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreviewUiRedesignTest {

    @get:Rule
    val timeoutRule: org.junit.rules.TestRule = MainThreadTimeoutRule(45)

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `bottom navigation switches between Home, Shop, Rewards, and Profile`() {
        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(coinsBalance = 250),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = {},
                    onLocalMultiplayerClick = {},
                    onSnakesAndLaddersClick = {},
                    onResumeMatchClick = {},
                    onResumeSnakesClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onThemeModeChange = {},
                    onPrivacyModeChange = {},
                    onWatchRewardedAd = {},
                    onSelectOrUnlockCosmetic = { _, _ -> },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()

        // Home is shown initially
        composeTestRule.onNodeWithTag("preview_bottom_nav").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()

        // Switch to Shop
        composeTestRule.onNodeWithTag("bottom_nav_shop").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Coin Packs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shop_tab_coins").assertIsDisplayed()

        // Switch to Rewards
        composeTestRule.onNodeWithTag("bottom_nav_rewards").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Daily Login Rewards").assertIsDisplayed()

        // Switch to Profile
        composeTestRule.onNodeWithTag("bottom_nav_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Offline Local Profile • No Login Needed").assertIsDisplayed()

        // Return to Home
        composeTestRule.onNodeWithTag("bottom_nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `home screen triggers all real game modes and displays both resume cards`() {
        var playComputerClicked = false
        var localClicked = false
        var snakesClicked = false
        var resumeLudoClicked = false
        var resumeSnakesClicked = false

        val savedLudo = LudoRulesEngine.createNewGame(
            playerCount = 2,
            humanColor = PlayerColor.RED,
            difficulty = AiDifficulty.MEDIUM
        )
        val savedSnakes = SnakesAndLaddersEngine.createNewGame(
            listOf(PlayerColor.RED to "P1", PlayerColor.GREEN to "P2")
        )

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(coinsBalance = 120),
                    savedGame = savedLudo,
                    savedSnakesGame = savedSnakes,
                    onPlayGameClick = { playComputerClicked = true },
                    onLocalMultiplayerClick = { localClicked = true },
                    onSnakesAndLaddersClick = { snakesClicked = true },
                    onResumeMatchClick = { resumeLudoClicked = true },
                    onResumeSnakesClick = { resumeSnakesClicked = true },
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onThemeModeChange = {},
                    onPrivacyModeChange = {},
                    onWatchRewardedAd = {},
                    onSelectOrUnlockCosmetic = { _, _ -> },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertIsDisplayed()

        composeTestRule.onNodeWithTag("resume_match_card").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("resume_snakes_card").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("local_multiplayer_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("snakes_ladders_button").performScrollTo().performClick()

        assertTrue(resumeLudoClicked)
        assertTrue(resumeSnakesClicked)
        assertTrue(playComputerClicked)
        assertTrue(localClicked)
        assertTrue(snakesClicked)
    }

    @Test
    fun `shop coin packs stay honest previews and board themes call live unlock`() {
        var unlockedThemeId: String? = null
        var unlockedThemeCost: Int? = null
        var watchAdClicked = false

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(coinsBalance = 250),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = {},
                    onLocalMultiplayerClick = {},
                    onSnakesAndLaddersClick = {},
                    onResumeMatchClick = {},
                    onResumeSnakesClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onThemeModeChange = {},
                    onPrivacyModeChange = {},
                    onWatchRewardedAd = { watchAdClicked = true },
                    onSelectOrUnlockCosmetic = { id, cost ->
                        unlockedThemeId = id
                        unlockedThemeCost = cost
                    },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_shop").performClick()
        composeTestRule.waitForIdle()

        // Watch ad triggers real callback
        composeTestRule.onNodeWithTag("shop_watch_ad_button").performScrollTo().performClick()
        assertTrue(watchAdClicked)

        // Coin pack displays honest preview dialog instead of fake purchase
        composeTestRule.onNodeWithTag("shop_coin_pack_starter").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("UI Preview Only").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.waitForIdle()

        // Dice Skins tab renders preview skins
        composeTestRule.onNodeWithTag("shop_tab_dice_skins").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Golden Royal").performScrollTo().assertIsDisplayed()

        // Board Themes tab uses real unlock callback
        composeTestRule.onNodeWithTag("shop_tab_board_themes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_board_theme_royal_emerald").performScrollTo().performClick()
        assertEquals("royal_emerald", unlockedThemeId)
        assertEquals(100, unlockedThemeCost)

        // VIP tab shows preview notice
        composeTestRule.onNodeWithTag("shop_tab_vip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_vip_preview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("VIP Preview Only").assertIsDisplayed()
    }

    @Test
    fun `rewards screen triggers watch ad and mission Go actions with honest previews`() {
        var watchAdClicked = false
        var playComputerClicked = false
        var playSnakesClicked = false

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(
                        coinsBalance = 150,
                        processedMatchIds = setOf("m1"),
                        claimedResultBonusMatchIds = setOf("m1")
                    ),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = { playComputerClicked = true },
                    onLocalMultiplayerClick = {},
                    onSnakesAndLaddersClick = { playSnakesClicked = true },
                    onResumeMatchClick = {},
                    onResumeSnakesClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onThemeModeChange = {},
                    onPrivacyModeChange = {},
                    onWatchRewardedAd = { watchAdClicked = true },
                    onSelectOrUnlockCosmetic = { _, _ -> },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_rewards").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rewards_watch_ad_button").performScrollTo().performClick()
        assertTrue(watchAdClicked)

        // Day 7 special reward shows honest UI preview dialog
        composeTestRule.onNodeWithTag("reward_day_7_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Day 7 Special Reward").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.waitForIdle()

        // Missions route to real modes
        composeTestRule.onNodeWithTag("mission_go_play_ludo").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("mission_go_play_snakes").performScrollTo().performClick()
        assertTrue(playComputerClicked)
        assertTrue(playSnakesClicked)
    }

    @Test
    fun `profile displays real local counts and opens stats dialog and settings`() {
        var toggledSound = false
        var toggledMusic = false
        var toggledVibration = false
        var selectedDifficulty: AiDifficulty? = null
        var selectedTheme: AppThemeMode? = null
        var privacyValue: Boolean? = null

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(
                        coinsBalance = 340,
                        processedMatchIds = setOf("m1", "m2", "m3"),
                        claimedResultBonusMatchIds = setOf("m1", "m2"),
                        unlockedBoardThemes = setOf("classic_wood", "royal_emerald"),
                        isOverAgeLimit = false
                    ),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = {},
                    onLocalMultiplayerClick = {},
                    onSnakesAndLaddersClick = {},
                    onResumeMatchClick = {},
                    onResumeSnakesClick = {},
                    onToggleSound = { toggledSound = true },
                    onToggleMusic = { toggledMusic = true },
                    onToggleVibration = { toggledVibration = true },
                    onQuickDifficultyChange = { selectedDifficulty = it },
                    onThemeModeChange = { selectedTheme = it },
                    onPrivacyModeChange = { privacyValue = it },
                    onWatchRewardedAd = {},
                    onSelectOrUnlockCosmetic = { _, _ -> },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_profile").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("2/4").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_stats_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Local Game Statistics").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Settings via Profile menu
        composeTestRule.onNodeWithTag("profile_settings_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Bottom nav is hidden inside Settings sub-screen
        composeTestRule.onNodeWithTag("preview_bottom_nav").assertDoesNotExist()

        composeTestRule.onNodeWithTag("settings_sound_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_music_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_vibration_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_difficulty_hard").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_theme_dark").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_privacy_switch").performScrollTo().performClick()

        assertTrue(toggledSound)
        assertTrue(toggledMusic)
        assertTrue(toggledVibration)
        assertEquals(AiDifficulty.HARD, selectedDifficulty)
        assertEquals(AppThemeMode.DARK, selectedTheme)
        assertEquals(true, privacyValue)

        // Ensure no fake Delete Account button exists
        composeTestRule.onNodeWithText("Delete Account").assertDoesNotExist()
    }

    @Test
    fun `game modes screen shows only the three real supported modes in dark mode`() {
        var playComputer = false
        var localPlay = false
        var snakes = false

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.DARK) {
                PreviewMainScaffold(
                    settings = GameSettings(themeMode = AppThemeMode.DARK),
                    savedGame = null,
                    savedSnakesGame = null,
                    onPlayGameClick = { playComputer = true },
                    onLocalMultiplayerClick = { localPlay = true },
                    onSnakesAndLaddersClick = { snakes = true },
                    onResumeMatchClick = {},
                    onResumeSnakesClick = {},
                    onToggleSound = {},
                    onToggleMusic = {},
                    onToggleVibration = {},
                    onQuickDifficultyChange = {},
                    onThemeModeChange = {},
                    onPrivacyModeChange = {},
                    onWatchRewardedAd = {},
                    onSelectOrUnlockCosmetic = { _, _ -> },
                    rewardStatusMessage = null,
                    isRewardedAdBusy = false,
                    onButtonTapSound = {},
                    showBannerAd = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_game_modes_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modes_play_computer_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("modes_local_multiplayer_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("modes_snakes_card").performScrollTo().assertIsDisplayed().performClick()

        // Unsupported modes must NOT exist as selectable mode buttons
        composeTestRule.onNodeWithText("Tournament").assertDoesNotExist()
        composeTestRule.onNodeWithText("Online Multiplayer").assertDoesNotExist()
        composeTestRule.onNodeWithText("Private Room").assertDoesNotExist()

        assertTrue(playComputer)
        assertTrue(localPlay)
        assertTrue(snakes)
    }
}
