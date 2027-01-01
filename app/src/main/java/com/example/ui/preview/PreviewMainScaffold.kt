package com.example.ui.preview

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.SnakesGameState
import com.example.ui.screens.HomeModal
import com.example.ui.screens.HomeModalsHost
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SetupConfig

enum class PreviewDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    SHOP("Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    REWARDS("Rewards", Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person),
    SETTINGS("Settings", Icons.Filled.Home, Icons.Outlined.Home),
    GAME_MODES("Game Modes", Icons.Filled.Home, Icons.Outlined.Home)
}

private val BOTTOM_NAV_TABS = listOf(
    PreviewDestination.HOME,
    PreviewDestination.SHOP,
    PreviewDestination.REWARDS,
    PreviewDestination.PROFILE
)

@Composable
fun PreviewMainScaffold(
    settings: GameSettings,
    savedGame: LudoGameState?,
    savedSnakesGame: SnakesGameState?,
    setupConfig: SetupConfig = SetupConfig(),
    onSetupPlayerCountChange: (Int) -> Unit = {},
    onSetupHumanColorChange: (PlayerColor) -> Unit = {},
    onStartComputerGame: () -> Unit = {},
    onStartLocalMultiplayerGame: (List<Pair<PlayerColor, String>>) -> Unit = {},
    onStartSnakesGame: (List<Pair<PlayerColor, String>>) -> Unit = {},
    onPlayGameClick: () -> Unit = {},
    onLocalMultiplayerClick: () -> Unit = {},
    onSnakesAndLaddersClick: () -> Unit = {},
    onResumeMatchClick: () -> Unit,
    onResumeSnakesClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onQuickDifficultyChange: (AiDifficulty) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPrivacyModeChange: (Boolean) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onSelectOrUnlockCosmetic: (String, Int) -> Unit,
    rewardStatusMessage: String?,
    isRewardedAdBusy: Boolean,
    onButtonTapSound: () -> Unit,
    showBannerAd: Boolean = true
) {
    val themeColors = LudoTheme.colors
    var currentDestination by rememberSaveable { mutableStateOf(PreviewDestination.HOME) }
    var previousTab by rememberSaveable { mutableStateOf(PreviewDestination.HOME) }
    var activeModal by rememberSaveable { mutableStateOf(HomeModal.NONE) }
    var activeSetupPopup by rememberSaveable { mutableStateOf(PreviewSetupPopupType.NONE) }
    var openShopToVip by rememberSaveable { mutableStateOf(false) }

    fun navigateToTab(tab: PreviewDestination, toVip: Boolean = false) {
        openShopToVip = (tab == PreviewDestination.SHOP && toVip)
        if (currentDestination != tab) {
            previousTab = tab
            currentDestination = tab
        }
    }

    fun openSubScreen(screen: PreviewDestination) {
        if (currentDestination in BOTTOM_NAV_TABS) {
            previousTab = currentDestination
        }
        currentDestination = screen
    }

    // Proper Android Back button behavior inside preview shell
    BackHandler(enabled = currentDestination != PreviewDestination.HOME) {
        currentDestination = when (currentDestination) {
            PreviewDestination.SETTINGS, PreviewDestination.GAME_MODES -> previousTab
            else -> PreviewDestination.HOME
        }
    }

    val cycleTheme: () -> Unit = {
        val next = when (settings.themeMode) {
            AppThemeMode.LIGHT -> AppThemeMode.DARK
            AppThemeMode.DARK -> AppThemeMode.SYSTEM_DEFAULT
            AppThemeMode.SYSTEM_DEFAULT -> AppThemeMode.LIGHT
        }
        onThemeModeChange(next)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            themeColors.backgroundTop,
                            themeColors.backgroundMiddle,
                            themeColors.backgroundBottom
                        )
                    )
                )
                .statusBarsPadding()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .align(Alignment.TopCenter)
            ) {
                val isBottomNavVisible = currentDestination in BOTTOM_NAV_TABS

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(
                            if (isBottomNavVisible) {
                                Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                            } else {
                                Modifier.navigationBarsPadding()
                            }
                        )
                ) {
                    Crossfade(
                        targetState = currentDestination,
                        animationSpec = tween(durationMillis = 180),
                        label = "preview_screen_transition"
                    ) { dest ->
                        when (dest) {
                            PreviewDestination.HOME -> RedesignHomeScreen(
                                settings = settings,
                                savedGame = savedGame,
                                savedSnakesGame = savedSnakesGame,
                                onPlayGameClick = {
                                    onPlayGameClick()
                                    activeSetupPopup = PreviewSetupPopupType.PLAY_COMPUTER
                                },
                                onLocalMultiplayerClick = {
                                    onLocalMultiplayerClick()
                                    activeSetupPopup = PreviewSetupPopupType.LOCAL_MULTIPLAYER
                                },
                                onSnakesAndLaddersClick = {
                                    onSnakesAndLaddersClick()
                                    activeSetupPopup = PreviewSetupPopupType.SNAKES_AND_LADDERS
                                },
                                onResumeMatchClick = onResumeMatchClick,
                                onResumeSnakesClick = onResumeSnakesClick,
                                onOpenShop = { navigateToTab(PreviewDestination.SHOP, toVip = false) },
                                onOpenRewards = { navigateToTab(PreviewDestination.REWARDS) },
                                onOpenPremium = { navigateToTab(PreviewDestination.SHOP, toVip = true) },
                                onOpenProfile = { navigateToTab(PreviewDestination.PROFILE) },
                                onOpenSettings = { openSubScreen(PreviewDestination.SETTINGS) },
                                onOpenGameModes = { openSubScreen(PreviewDestination.GAME_MODES) },
                                onCycleThemeMode = cycleTheme,
                                onButtonTapSound = onButtonTapSound,
                                showBannerAd = showBannerAd
                            )

                            PreviewDestination.SHOP -> ShopScreen(
                                settings = settings,
                                rewardStatusMessage = rewardStatusMessage,
                                isRewardedAdBusy = isRewardedAdBusy,
                                onBackClick = { navigateToTab(PreviewDestination.HOME) },
                                onWatchRewardedAd = onWatchRewardedAd,
                                onSelectOrUnlockCosmetic = onSelectOrUnlockCosmetic,
                                onButtonTapSound = onButtonTapSound,
                                openVipTab = openShopToVip
                            )

                            PreviewDestination.REWARDS -> RewardsScreen(
                                settings = settings,
                                rewardStatusMessage = rewardStatusMessage,
                                isRewardedAdBusy = isRewardedAdBusy,
                                onBackClick = { navigateToTab(PreviewDestination.HOME) },
                                onOpenShop = { navigateToTab(PreviewDestination.SHOP) },
                                onWatchRewardedAd = onWatchRewardedAd,
                                onPlayComputer = {
                                    onPlayGameClick()
                                    activeSetupPopup = PreviewSetupPopupType.PLAY_COMPUTER
                                },
                                onPlaySnakes = {
                                    onSnakesAndLaddersClick()
                                    activeSetupPopup = PreviewSetupPopupType.SNAKES_AND_LADDERS
                                },
                                onButtonTapSound = onButtonTapSound
                            )

                            PreviewDestination.PROFILE -> ProfileScreen(
                                settings = settings,
                                onBackClick = { navigateToTab(PreviewDestination.HOME) },
                                onOpenShop = { navigateToTab(PreviewDestination.SHOP) },
                                onOpenSettings = { openSubScreen(PreviewDestination.SETTINGS) },
                                onOpenHelp = { activeModal = HomeModal.HOW_TO_PLAY },
                                onOpenAbout = { activeModal = HomeModal.ABOUT },
                                onButtonTapSound = onButtonTapSound
                            )

                            PreviewDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onBackClick = { currentDestination = previousTab },
                                onOpenShop = { navigateToTab(PreviewDestination.SHOP) },
                                onToggleSound = onToggleSound,
                                onToggleMusic = onToggleMusic,
                                onToggleVibration = onToggleVibration,
                                onQuickDifficultyChange = onQuickDifficultyChange,
                                onThemeModeChange = onThemeModeChange,
                                onPrivacyModeChange = onPrivacyModeChange,
                                onOpenHelp = { activeModal = HomeModal.HOW_TO_PLAY },
                                onOpenAbout = { activeModal = HomeModal.ABOUT },
                                onButtonTapSound = onButtonTapSound
                            )

                            PreviewDestination.GAME_MODES -> GameModesScreen(
                                settings = settings,
                                onBackClick = { currentDestination = previousTab },
                                onOpenShop = { navigateToTab(PreviewDestination.SHOP) },
                                onPlayComputer = {
                                    onPlayGameClick()
                                    activeSetupPopup = PreviewSetupPopupType.PLAY_COMPUTER
                                },
                                onLocalMultiplayer = {
                                    onLocalMultiplayerClick()
                                    activeSetupPopup = PreviewSetupPopupType.LOCAL_MULTIPLAYER
                                },
                                onSnakesAndLadders = {
                                    onSnakesAndLaddersClick()
                                    activeSetupPopup = PreviewSetupPopupType.SNAKES_AND_LADDERS
                                },
                                onButtonTapSound = onButtonTapSound
                            )
                        }
                    }
                }

                if (isBottomNavVisible) {
                    PreviewBottomNavBar(
                        selectedDestination = currentDestination,
                        onSelectTab = { tab ->
                            onButtonTapSound()
                            navigateToTab(tab)
                        }
                    )
                }
            }
        }

        // Centered animated Setup Popups for Play Computer (no AI difficulty), Local Multiplayer & Snakes
        PreviewSetupPopupHost(
            popupType = activeSetupPopup,
            setupConfig = setupConfig,
            onPlayerCountChange = onSetupPlayerCountChange,
            onHumanColorChange = onSetupHumanColorChange,
            onStartComputerGame = {
                activeSetupPopup = PreviewSetupPopupType.NONE
                onStartComputerGame()
            },
            onStartLocalMultiplayerGame = { specs ->
                activeSetupPopup = PreviewSetupPopupType.NONE
                onStartLocalMultiplayerGame(specs)
            },
            onStartSnakesGame = { specs ->
                activeSetupPopup = PreviewSetupPopupType.NONE
                onStartSnakesGame(specs)
            },
            onDismiss = { activeSetupPopup = PreviewSetupPopupType.NONE },
            onButtonTapSound = onButtonTapSound
        )
    }

    // Reuse existing How-to-Play and About dialogs without duplicating logic
    HomeModalsHost(
        activeModal = activeModal,
        settings = settings,
        rewardStatusMessage = rewardStatusMessage,
        onDismiss = { activeModal = HomeModal.NONE },
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onToggleVibration = onToggleVibration,
        onQuickDifficultyChange = onQuickDifficultyChange,
        onThemeModeChange = onThemeModeChange,
        onPrivacyModeChange = onPrivacyModeChange,
        onWatchRewardedAd = onWatchRewardedAd,
        onSelectOrUnlockCosmetic = onSelectOrUnlockCosmetic,
        onButtonTapSound = onButtonTapSound,
        isRewardedAdBusy = isRewardedAdBusy
    )
}

@Composable
private fun PreviewBottomNavBar(
    selectedDestination: PreviewDestination,
    onSelectTab: (PreviewDestination) -> Unit
) {
    val themeColors = LudoTheme.colors
    val dividerColor = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight
    Surface(
        color = themeColors.cardSurface,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preview_bottom_nav")
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = dividerColor)
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BOTTOM_NAV_TABS.forEach { tab ->
                    val isSelected = selectedDestination == tab
                    val activePillBg = if (isSelected) {
                        if (themeColors.isDark) PreviewPalette.ForestDark.copy(alpha = 0.72f)
                        else PreviewPalette.LiveChipLightBg
                    } else {
                        Color.Transparent
                    }
                    val activeAccent = if (themeColors.isDark) {
                        PreviewPalette.GoldHighlight
                    } else {
                        PreviewPalette.Forest
                    }
                    val iconTint = if (isSelected) activeAccent else themeColors.textSecondary
                    val textColor = if (isSelected) activeAccent else themeColors.textSecondary

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(activePillBg)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        0.8.dp,
                                        if (themeColors.isDark) PreviewPalette.GoldBorder.copy(alpha = 0.55f)
                                        else PreviewPalette.Forest.copy(alpha = 0.25f),
                                        RoundedCornerShape(12.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("bottom_nav_${tab.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PreviewFonts.Sans,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
