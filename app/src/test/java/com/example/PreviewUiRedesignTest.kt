package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.height
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoRulesEngine
import com.example.game.PlayerColor
import com.example.game.SnakesAndLaddersEngine
import com.example.ui.preview.GameModesScreen
import com.example.ui.preview.PreviewMainScaffold
import com.example.ui.theme.LudoMaster3DTheme
import com.example.viewmodel.SetupConfig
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

        composeTestRule.onNodeWithTag("preview_bottom_nav").assertIsDisplayed()
        composeTestRule.onNodeWithTag("redesign_hero_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("bottom_nav_shop").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Coin Packs").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bottom_nav_rewards").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Daily Login Rewards").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bottom_nav_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Offline Local Profile • No Login Needed").assertIsDisplayed()

        composeTestRule.onNodeWithTag("bottom_nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("redesign_hero_board").assertIsDisplayed()
    }

    @Test
    fun `refined home omits resume cards and keeps secondary buttons compact`() {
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
                    showBannerAd = true
                )
            }
        }
        composeTestRule.waitForIdle()

        // No Resume cards on the refined Home Screen
        composeTestRule.onNodeWithTag("resume_match_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("resume_snakes_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("unity_banner_ad_container").assertIsDisplayed()

        // Decorative 3D tabletop hero is shown instead of the live gameplay LudoBoardCanvas
        composeTestRule.onNodeWithTag("redesign_hero_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ludo_board_canvas").assertDoesNotExist()

        // Secondary buttons must be significantly shorter than main game mode cards
        val playBounds = composeTestRule.onNodeWithTag("play_game_button").getUnclippedBoundsInRoot()
        val localBounds = composeTestRule.onNodeWithTag("local_multiplayer_button").getUnclippedBoundsInRoot()
        val snakesBounds = composeTestRule.onNodeWithTag("snakes_ladders_button").getUnclippedBoundsInRoot()
        val rewardsBounds = composeTestRule.onNodeWithTag("rewards_shop_button").getUnclippedBoundsInRoot()
        val challengeBounds = composeTestRule.onNodeWithTag("daily_challenge_card").getUnclippedBoundsInRoot()
        val premiumBounds = composeTestRule.onNodeWithTag("go_premium_button").getUnclippedBoundsInRoot()

        val mainCardHeight = playBounds.height
        val snakesCardHeight = snakesBounds.height
        val dailyRewardsHeight = rewardsBounds.height
        val dailyChallengeHeight = challengeBounds.height
        val goPremiumHeight = premiumBounds.height

        assertTrue("Daily Rewards ($dailyRewardsHeight) must be smaller than Play Computer ($mainCardHeight)", dailyRewardsHeight < mainCardHeight * 0.6f)
        assertTrue("Daily Challenge ($dailyChallengeHeight) must be smaller than Play Computer ($mainCardHeight)", dailyChallengeHeight < mainCardHeight * 0.6f)
        assertTrue("Go Premium ($goPremiumHeight) must be smaller than Snakes card ($snakesCardHeight)", goPremiumHeight < snakesCardHeight * 0.7f)

        // Two-row layout: Row 1 has Play Computer + Local Multiplayer side by side;
        // Row 2 has Snakes & Ladders centered underneath with the same card height.
        assertEquals(playBounds.height, localBounds.height)
        assertEquals(playBounds.height, snakesBounds.height)
        assertEquals(playBounds.top, localBounds.top)
        assertTrue("Snakes & Ladders must sit on the second row below Play Computer", snakesBounds.top > playBounds.bottom)
        assertTrue("Snakes & Ladders must sit horizontally between Play Computer left and Local Multiplayer right", snakesBounds.left > playBounds.left && snakesBounds.right < localBounds.right)

        // Upper-right shortcut icons are stacked vertically without text labels
        assertEquals(rewardsBounds.left, challengeBounds.left)
        assertEquals(challengeBounds.left, premiumBounds.left)
        assertTrue("Rewards must be above Challenge", rewardsBounds.top < challengeBounds.top)
        assertTrue("Challenge must be above Premium", challengeBounds.top < premiumBounds.top)
        composeTestRule.onNodeWithText("Challenge").assertDoesNotExist()
        composeTestRule.onNodeWithText("Premium").assertDoesNotExist()

        // Go Premium opens Shop directly on VIP tab
        composeTestRule.onNodeWithTag("go_premium_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_vip_preview_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `play computer popup omits AI difficulty, closes cleanly, and launches game`() {
        var selectedCount: Int? = null
        var selectedColor: PlayerColor? = null
        var started = false

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(coinsBalance = 100),
                    savedGame = null,
                    savedSnakesGame = null,
                    setupConfig = SetupConfig(playerCount = 4, difficulty = AiDifficulty.MEDIUM, humanColor = PlayerColor.RED),
                    onSetupPlayerCountChange = { selectedCount = it },
                    onSetupHumanColorChange = { selectedColor = it },
                    onStartComputerGame = { started = true },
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

        // Open Play Computer popup
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_computer_setup_dialog").assertIsDisplayed()

        // AI Difficulty MUST NOT appear anywhere in Play Computer popup
        composeTestRule.onNodeWithText("AI Difficulty").assertDoesNotExist()
        composeTestRule.onNodeWithText("Easy").assertDoesNotExist()
        composeTestRule.onNodeWithText("Medium").assertDoesNotExist()
        composeTestRule.onNodeWithText("Hard").assertDoesNotExist()

        // Select options inside popup
        composeTestRule.onNodeWithTag("popup_computer_players_2").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("popup_color_green").performScrollTo().performClick()
        assertEquals(2, selectedCount)
        assertEquals(PlayerColor.GREEN, selectedColor)

        // Close returns to Home Screen
        composeTestRule.onNodeWithTag("setup_popup_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_computer_setup_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithTag("redesign_hero_board").assertIsDisplayed()

        // Re-open and start match
        composeTestRule.onNodeWithTag("play_game_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("popup_start_computer_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(started)
        composeTestRule.onNodeWithTag("play_computer_setup_dialog").assertDoesNotExist()
    }

    @Test
    fun `local multiplayer and snakes popups open over home and start matches`() {
        var localSpecs: List<Pair<PlayerColor, String>>? = null
        var snakesSpecs: List<Pair<PlayerColor, String>>? = null

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.LIGHT) {
                PreviewMainScaffold(
                    settings = GameSettings(coinsBalance = 100),
                    savedGame = null,
                    savedSnakesGame = null,
                    onStartLocalMultiplayerGame = { localSpecs = it },
                    onStartSnakesGame = { snakesSpecs = it },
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

        // Local Multiplayer popup
        composeTestRule.onNodeWithTag("local_multiplayer_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("local_multiplayer_setup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("popup_local_players_3").performClick()
        composeTestRule.onNodeWithTag("popup_start_local_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(3, localSpecs?.size)
        composeTestRule.onNodeWithTag("local_multiplayer_setup_dialog").assertDoesNotExist()

        // Snakes & Ladders popup
        composeTestRule.onNodeWithTag("snakes_ladders_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("snakes_setup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("popup_snakes_players_4").performClick()
        composeTestRule.onNodeWithTag("popup_start_snakes_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(4, snakesSpecs?.size)
        composeTestRule.onNodeWithTag("snakes_setup_dialog").assertDoesNotExist()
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

        composeTestRule.onNodeWithTag("shop_watch_ad_button").performScrollTo().performClick()
        assertTrue(watchAdClicked)

        composeTestRule.onNodeWithTag("shop_coin_pack_starter").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("UI Preview Only").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("shop_tab_dice_skins").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Golden Royal").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("shop_tab_board_themes").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_board_theme_royal_emerald").performScrollTo().performClick()
        assertEquals("royal_emerald", unlockedThemeId)
        assertEquals(100, unlockedThemeCost)

        composeTestRule.onNodeWithTag("shop_tab_vip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shop_vip_preview_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("VIP Preview Only").assertIsDisplayed()
    }

    @Test
    fun `rewards screen triggers watch ad and opens setup popups from mission Go actions`() {
        var watchAdClicked = false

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

        composeTestRule.onNodeWithTag("reward_day_7_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Day 7 Special Reward").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mission_go_play_ludo").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("play_computer_setup_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setup_popup_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mission_go_play_snakes").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("snakes_setup_dialog").assertIsDisplayed()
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

        composeTestRule.onNodeWithTag("profile_settings_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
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

        composeTestRule.onNodeWithText("Delete Account").assertDoesNotExist()
    }

    @Test
    fun `game modes screen shows only the three real supported modes in dark mode`() {
        var playComputer = false
        var localPlay = false
        var snakes = false

        composeTestRule.setContent {
            LudoMaster3DTheme(themeMode = AppThemeMode.DARK) {
                GameModesScreen(
                    settings = GameSettings(themeMode = AppThemeMode.DARK),
                    onBackClick = {},
                    onOpenShop = {},
                    onPlayComputer = { playComputer = true },
                    onLocalMultiplayer = { localPlay = true },
                    onSnakesAndLadders = { snakes = true },
                    onButtonTapSound = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("modes_play_computer_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("modes_local_multiplayer_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("modes_snakes_card").performScrollTo().assertIsDisplayed().performClick()

        composeTestRule.onNodeWithText("Tournament").assertDoesNotExist()
        composeTestRule.onNodeWithText("Online Multiplayer").assertDoesNotExist()
        composeTestRule.onNodeWithText("Private Room").assertDoesNotExist()

        assertTrue(playComputer)
        assertTrue(localPlay)
        assertTrue(snakes)
    }
}
