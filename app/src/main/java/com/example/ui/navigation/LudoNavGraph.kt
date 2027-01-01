package com.example.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ads.UnityAdsManager
import com.example.game.PlayerColor
import com.example.ui.screens.AgeGateDialog
import com.example.ui.screens.GameResultScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GameSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalLudoSetupScreen
import com.example.ui.preview.PreviewMainScaffold
import com.example.ui.screens.SnakesGameScreen
import com.example.ui.screens.SnakesSetupScreen
import com.example.ui.screens.SplashScreen
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.SnakesViewModel

enum class ResultGameMode {
    LUDO_AI,
    LUDO_LOCAL,
    SNAKES_AND_LADDERS
}

// Toggle to false to instantly revert to the original HomeScreen without deleting any code.
internal const val ENABLE_UI_REDESIGN_PREVIEW = true

object LudoRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val SETUP = "setup"
    const val LOCAL_LUDO_SETUP = "local_ludo_setup"
    const val GAME = "game"
    const val SNAKES_SETUP = "snakes_setup"
    const val SNAKES_GAME = "snakes_game"
    const val RESULT =
        "result/{mode}/{color}/{name}/{turns}/{secondary}?matchId={matchId}&humanWon={humanWon}&coinDelta={coinDelta}"

    fun resultRoute(
        mode: ResultGameMode,
        color: PlayerColor,
        name: String,
        turns: Int,
        secondaryStat: Int,
        matchId: String = "",
        humanWon: Boolean = false,
        coinDelta: Int = Int.MIN_VALUE
    ): String {
        val encodedName = Uri.encode(name)
        val encodedMatchId = Uri.encode(matchId)
        return "result/${mode.name}/${color.name}/$encodedName/$turns/$secondaryStat" +
            "?matchId=$encodedMatchId&humanWon=$humanWon&coinDelta=$coinDelta"
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun LudoNavGraph(
    viewModel: LudoViewModel,
    snakesViewModel: SnakesViewModel = viewModel(),
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedGame by viewModel.savedGame.collectAsStateWithLifecycle()
    val savedSnakesGame by snakesViewModel.savedSnakesGame.collectAsStateWithLifecycle()
    val setupConfig by viewModel.setupConfig.collectAsStateWithLifecycle()
    val adsUiState by UnityAdsManager.adsUiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = LudoRoutes.SPLASH
    ) {
        composable(LudoRoutes.SPLASH) {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate(LudoRoutes.HOME) {
                        popUpTo(LudoRoutes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(LudoRoutes.HOME) {
            if (!settings.ageGateCompleted) {
                AgeGateDialog(
                    onSelectChildSafe = { viewModel.saveAgeGatePrivacyChoice(isOverAgeLimit = false) },
                    onSelectOverAge = { viewModel.saveAgeGatePrivacyChoice(isOverAgeLimit = true) }
                )
            }

            if (ENABLE_UI_REDESIGN_PREVIEW) {
                PreviewMainScaffold(
                    settings = settings,
                    savedGame = savedGame,
                    savedSnakesGame = savedSnakesGame,
                    setupConfig = setupConfig,
                    onSetupPlayerCountChange = { viewModel.updateSetupPlayerCount(it) },
                    onSetupHumanColorChange = { viewModel.updateSetupHumanColor(it) },
                    onStartComputerGame = {
                        viewModel.startNewGame()
                        navController.navigate(LudoRoutes.GAME) { launchSingleTop = true }
                    },
                    onStartLocalMultiplayerGame = { specs ->
                        viewModel.startLocalMultiplayerGame(specs)
                        navController.navigate(LudoRoutes.GAME) { launchSingleTop = true }
                    },
                    onStartSnakesGame = { specs ->
                        snakesViewModel.startNewMatch(specs)
                        navController.navigate(LudoRoutes.SNAKES_GAME) { launchSingleTop = true }
                    },
                    onResumeMatchClick = {
                        if (viewModel.resumeSavedGame()) {
                            navController.navigate(LudoRoutes.GAME) { launchSingleTop = true }
                        }
                    },
                    onResumeSnakesClick = {
                        if (snakesViewModel.resumeSavedMatch()) {
                            navController.navigate(LudoRoutes.SNAKES_GAME) { launchSingleTop = true }
                        }
                    },
                    onToggleSound = { viewModel.toggleSound() },
                    onToggleMusic = { viewModel.toggleMusic() },
                    onToggleVibration = { viewModel.toggleVibration() },
                    onQuickDifficultyChange = { viewModel.updateDefaultDifficulty(it) },
                    onThemeModeChange = { viewModel.updateThemeMode(it) },
                    onPrivacyModeChange = { viewModel.saveAgeGatePrivacyChoice(isOverAgeLimit = it) },
                    onWatchRewardedAd = {
                        viewModel.watchRewardedAd(
                            activity = activity,
                            contextTag = "home_rewards_shop",
                            onStatusMessage = {}
                        )
                    },
                    onSelectOrUnlockCosmetic = { id, cost ->
                        viewModel.unlockOrSelectBoardTheme(id, cost)
                    },
                    rewardStatusMessage = adsUiState.statusNotice,
                    isRewardedAdBusy = adsUiState.isShowingFullscreenAd || adsUiState.isRewardedLoading,
                    onButtonTapSound = { viewModel.soundPlayer.playButtonClick() }
                )
            } else {
                HomeScreen(
                    settings = settings,
                    savedGame = savedGame,
                    savedSnakesGame = savedSnakesGame,
                    onPlayGameClick = {
                        navController.navigate(LudoRoutes.SETUP) { launchSingleTop = true }
                    },
                    onLocalMultiplayerClick = {
                        navController.navigate(LudoRoutes.LOCAL_LUDO_SETUP) { launchSingleTop = true }
                    },
                    onSnakesAndLaddersClick = {
                        navController.navigate(LudoRoutes.SNAKES_SETUP) { launchSingleTop = true }
                    },
                    onSelectPlayersClick = {
                        navController.navigate(LudoRoutes.SETUP) { launchSingleTop = true }
                    },
                    onResumeMatchClick = {
                        if (viewModel.resumeSavedGame()) {
                            navController.navigate(LudoRoutes.GAME) { launchSingleTop = true }
                        }
                    },
                    onResumeSnakesClick = {
                        if (snakesViewModel.resumeSavedMatch()) {
                            navController.navigate(LudoRoutes.SNAKES_GAME) { launchSingleTop = true }
                        }
                    },
                    onToggleSound = { viewModel.toggleSound() },
                    onToggleMusic = { viewModel.toggleMusic() },
                    onToggleVibration = { viewModel.toggleVibration() },
                    onQuickDifficultyChange = { viewModel.updateDefaultDifficulty(it) },
                    onThemeModeChange = { viewModel.updateThemeMode(it) },
                    onPrivacyModeChange = { viewModel.saveAgeGatePrivacyChoice(isOverAgeLimit = it) },
                    onWatchRewardedAd = {
                        viewModel.watchRewardedAd(
                            activity = activity,
                            contextTag = "home_rewards_shop",
                            onStatusMessage = {}
                        )
                    },
                    onSelectOrUnlockCosmetic = { id, cost ->
                        viewModel.unlockOrSelectBoardTheme(id, cost)
                    },
                    rewardStatusMessage = adsUiState.statusNotice,
                    isRewardedAdBusy = adsUiState.isShowingFullscreenAd || adsUiState.isRewardedLoading,
                    onButtonTapSound = { viewModel.soundPlayer.playButtonClick() }
                )
            }
        }

        composable(LudoRoutes.SETUP) {
            GameSetupScreen(
                config = setupConfig,
                onPlayerCountChange = { viewModel.updateSetupPlayerCount(it) },
                onDifficultyChange = { viewModel.updateSetupDifficulty(it) },
                onHumanColorChange = { viewModel.updateSetupHumanColor(it) },
                onStartGame = {
                    viewModel.startNewGame()
                    navController.navigate(LudoRoutes.GAME) {
                        popUpTo(LudoRoutes.SETUP) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    viewModel.soundPlayer.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable(LudoRoutes.LOCAL_LUDO_SETUP) {
            LocalLudoSetupScreen(
                onStartLocalMatch = { specs ->
                    viewModel.startLocalMultiplayerGame(specs)
                    navController.navigate(LudoRoutes.GAME) {
                        popUpTo(LudoRoutes.LOCAL_LUDO_SETUP) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    viewModel.soundPlayer.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable(LudoRoutes.GAME) {
            val matchUiState by viewModel.matchUiState.collectAsStateWithLifecycle()
            val isLocal = matchUiState.gameState?.isLocalMultiplayer == true
            GameScreen(
                uiState = matchUiState,
                animatedTokenFlow = viewModel.animatedTokenFlow,
                settings = settings,
                onRollDice = { viewModel.onHumanRollDice() },
                onTokenTap = { tokenId -> viewModel.onHumanTokenSelected(tokenId) },
                onPauseClick = { viewModel.pauseGame() },
                onResumeFromPause = { viewModel.resumeFromPause() },
                onRestartClick = { viewModel.restartCurrentMatch() },
                onToggleSound = { viewModel.toggleSound() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleVibration = { viewModel.toggleVibration() },
                onThemeModeChange = { viewModel.updateThemeMode(it) },
                isRewardedAdBusy = adsUiState.isShowingFullscreenAd || adsUiState.isRewardedLoading,
                onSkipTurnWithAd = { viewModel.skipHumanTurnWithAd(activity) },
                onExitToHome = {
                    viewModel.exitMatchToHome()
                    navController.popBackStack(LudoRoutes.HOME, inclusive = false)
                },
                onMatchFinished = { winnerColor, winnerName, turns, captures ->
                    val mode = if (isLocal) ResultGameMode.LUDO_LOCAL else ResultGameMode.LUDO_AI
                    val currentState = matchUiState.gameState
                    val matchId = currentState?.matchId?.takeIf { it.isNotBlank() }
                        ?: matchUiState.lastCompletedMatchId
                    val humanWon = if (!isLocal) {
                        currentState?.players?.any { it.isHuman && it.color == winnerColor }
                            ?: matchUiState.lastHumanWon
                    } else {
                        false
                    }
                    val coinDelta = if (!isLocal) {
                        matchUiState.lastSettledCoinDelta ?: Int.MIN_VALUE
                    } else {
                        Int.MIN_VALUE
                    }
                    navController.navigate(
                        LudoRoutes.resultRoute(
                            mode = mode,
                            color = winnerColor,
                            name = winnerName,
                            turns = turns,
                            secondaryStat = captures,
                            matchId = matchId,
                            humanWon = humanWon,
                            coinDelta = coinDelta
                        )
                    ) {
                        popUpTo(LudoRoutes.GAME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(LudoRoutes.SNAKES_SETUP) {
            SnakesSetupScreen(
                onStartMatch = { specs ->
                    snakesViewModel.startNewMatch(specs)
                    navController.navigate(LudoRoutes.SNAKES_GAME) {
                        popUpTo(LudoRoutes.SNAKES_SETUP) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onBack = {
                    viewModel.soundPlayer.playButtonClick()
                    navController.popBackStack()
                }
            )
        }

        composable(LudoRoutes.SNAKES_GAME) {
            val snakesUiState by snakesViewModel.uiState.collectAsStateWithLifecycle()
            SnakesGameScreen(
                uiState = snakesUiState,
                animatedTokenFlow = snakesViewModel.animatedTokenFlow,
                settings = settings,
                onRollDice = { snakesViewModel.onRollDice() },
                onConfirmMove = { snakesViewModel.confirmPendingMove() },
                onPauseClick = { snakesViewModel.pauseGame() },
                onResumeFromPause = { snakesViewModel.resumeFromPause() },
                onRestartClick = { snakesViewModel.restartCurrentMatch() },
                onToggleSound = { viewModel.toggleSound() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleVibration = { viewModel.toggleVibration() },
                onThemeModeChange = { viewModel.updateThemeMode(it) },
                onExitToHome = {
                    snakesViewModel.exitToHome()
                    navController.popBackStack(LudoRoutes.HOME, inclusive = false)
                },
                onMatchFinished = { winnerColor, winnerName, turns, ladders ->
                    val snakesState = snakesUiState.gameState
                    val snakesMatchId = snakesState?.matchId?.takeIf { it.isNotBlank() }
                        ?: snakesUiState.lastCompletedMatchId
                    val snakesHumanWon = snakesState?.players?.any {
                        it.isHuman && it.color == winnerColor
                    } ?: snakesUiState.lastHumanWon
                    val snakesCoinDelta = snakesUiState.lastSettledCoinDelta ?: Int.MIN_VALUE
                    navController.navigate(
                        LudoRoutes.resultRoute(
                            mode = ResultGameMode.SNAKES_AND_LADDERS,
                            color = winnerColor,
                            name = winnerName,
                            turns = turns,
                            secondaryStat = ladders,
                            matchId = snakesMatchId,
                            humanWon = snakesHumanWon,
                            coinDelta = snakesCoinDelta
                        )
                    ) {
                        popUpTo(LudoRoutes.SNAKES_GAME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = LudoRoutes.RESULT,
            arguments = listOf(
                navArgument("mode") { type = NavType.StringType },
                navArgument("color") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
                navArgument("turns") { type = NavType.IntType },
                navArgument("secondary") { type = NavType.IntType },
                navArgument("matchId") { type = NavType.StringType; defaultValue = "" },
                navArgument("humanWon") { type = NavType.BoolType; defaultValue = false },
                navArgument("coinDelta") { type = NavType.IntType; defaultValue = Int.MIN_VALUE }
            )
        ) { backStackEntry ->
            val modeStr = backStackEntry.arguments?.getString("mode") ?: ResultGameMode.LUDO_AI.name
            val mode = runCatching { ResultGameMode.valueOf(modeStr) }.getOrDefault(ResultGameMode.LUDO_AI)
            val colorStr = backStackEntry.arguments?.getString("color") ?: PlayerColor.RED.name
            val winnerColor = runCatching { PlayerColor.valueOf(colorStr) }.getOrDefault(PlayerColor.RED)
            val winnerName = backStackEntry.arguments?.getString("name") ?: winnerColor.displayName
            val turns = backStackEntry.arguments?.getInt("turns") ?: 0
            val secondaryStat = backStackEntry.arguments?.getInt("secondary") ?: 0
            val matchId = backStackEntry.arguments?.getString("matchId").orEmpty()
            val humanWon = backStackEntry.arguments?.getBoolean("humanWon") ?: false
            val rawCoinDelta = backStackEntry.arguments?.getInt("coinDelta") ?: Int.MIN_VALUE
            val coinDeltaArg = rawCoinDelta.takeIf { it != Int.MIN_VALUE }

            LaunchedEffect(matchId) {
                UnityAdsManager.clearStatusNotice()
            }

            val isSnakesMode = mode == ResultGameMode.SNAKES_AND_LADDERS
            val matchUiState by viewModel.matchUiState.collectAsStateWithLifecycle()
            val snakesUiState by snakesViewModel.uiState.collectAsStateWithLifecycle()
            val isMatchTrackedInLudoVm = !isSnakesMode && matchId.isNotBlank() && (
                matchId == matchUiState.lastCompletedMatchId ||
                    matchId == matchUiState.pendingSettlementMatchId ||
                    matchId == matchUiState.pendingBonusMatchId
                )
            val isMatchTrackedInSnakesVm = isSnakesMode && matchId.isNotBlank() && (
                matchId == snakesUiState.lastCompletedMatchId ||
                    matchId == snakesUiState.pendingSettlementMatchId ||
                    matchId == snakesUiState.pendingBonusMatchId
                )
            val resolvedCoinDelta = when {
                isMatchTrackedInSnakesVm && snakesUiState.lastSettledCoinDelta != null ->
                    snakesUiState.lastSettledCoinDelta
                isMatchTrackedInLudoVm && matchUiState.lastSettledCoinDelta != null ->
                    matchUiState.lastSettledCoinDelta
                else -> coinDeltaArg
            }
            val resolvedWalletError = when {
                isMatchTrackedInSnakesVm -> snakesUiState.walletErrorMessage
                isMatchTrackedInLudoVm -> matchUiState.walletErrorMessage
                else -> null
            }

            val isComputerLoss = (mode == ResultGameMode.LUDO_AI || mode == ResultGameMode.SNAKES_AND_LADDERS) && !humanWon
            val alreadyClaimed = matchId.isNotBlank() && matchId in settings.claimedResultBonusMatchIds
            val canWatchResultBonus = matchId.isNotBlank() && humanWon && !alreadyClaimed

            GameResultScreen(
                winnerColor = winnerColor,
                winnerName = winnerName,
                turnsPlayed = turns,
                capturesMade = secondaryStat,
                secondaryStatLabel = if (isSnakesMode) "Ladders" else "Captures",
                coinsBalance = settings.coinsBalance,
                rewardStatusMessage = adsUiState.statusNotice,
                onWatchRewardedAd = if (canWatchResultBonus) {
                    {
                        if (isSnakesMode) {
                            snakesViewModel.watchWinnerBonusAd(
                                activity = activity,
                                matchId = matchId,
                                claimedBonusIds = settings.claimedResultBonusMatchIds
                            )
                        } else {
                            viewModel.watchWinnerBonusAd(activity = activity, matchId = matchId)
                        }
                    }
                } else {
                    null
                },
                isHumanLossAgainstComputer = isComputerLoss,
                coinDelta = resolvedCoinDelta,
                isRewardedAdBusy = adsUiState.isShowingFullscreenAd || adsUiState.isRewardedLoading,
                bonusAlreadyClaimed = alreadyClaimed,
                walletErrorMessage = resolvedWalletError,
                onRetryWallet = if (resolvedWalletError != null) {
                    {
                        if (isSnakesMode) {
                            snakesViewModel.retryPendingWalletTransactions()
                        } else {
                            viewModel.retryPendingWalletTransactions()
                        }
                    }
                } else {
                    null
                },
                onPlayAgain = {
                    viewModel.maybeShowInterstitialAtBreak(activity) {
                        when (mode) {
                            ResultGameMode.LUDO_AI -> {
                                viewModel.startNewGame()
                                navController.navigate(LudoRoutes.GAME) {
                                    popUpTo(LudoRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                            ResultGameMode.LUDO_LOCAL -> {
                                viewModel.replayLastLocalMatch()
                                navController.navigate(LudoRoutes.GAME) {
                                    popUpTo(LudoRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                            ResultGameMode.SNAKES_AND_LADDERS -> {
                                snakesViewModel.replayLastMatch()
                                navController.navigate(LudoRoutes.SNAKES_GAME) {
                                    popUpTo(LudoRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                },
                onBackToHome = {
                    viewModel.soundPlayer.playButtonClick()
                    viewModel.maybeShowInterstitialAtBreak(activity) {
                        navController.popBackStack(LudoRoutes.HOME, inclusive = false)
                    }
                }
            )
        }
    }
}
