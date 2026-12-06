package com.example.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.game.PlayerColor
import com.example.ui.screens.GameResultScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GameSetupScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SplashScreen
import com.example.viewmodel.LudoViewModel

object LudoRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val SETUP = "setup"
    const val GAME = "game"
    const val RESULT = "result/{color}/{name}/{turns}/{captures}"

    fun resultRoute(
        color: PlayerColor,
        name: String,
        turns: Int,
        captures: Int
    ): String {
        val encodedName = Uri.encode(name)
        return "result/${color.name}/$encodedName/$turns/$captures"
    }
}

@Composable
fun LudoNavGraph(
    viewModel: LudoViewModel,
    navController: NavHostController = rememberNavController()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedGame by viewModel.savedGame.collectAsStateWithLifecycle()
    val setupConfig by viewModel.setupConfig.collectAsStateWithLifecycle()
    val matchUiState by viewModel.matchUiState.collectAsStateWithLifecycle()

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
            HomeScreen(
                settings = settings,
                savedGame = savedGame,
                onPlayGameClick = {
                    navController.navigate(LudoRoutes.SETUP) {
                        launchSingleTop = true
                    }
                },
                onSelectPlayersClick = {
                    navController.navigate(LudoRoutes.SETUP) {
                        launchSingleTop = true
                    }
                },
                onResumeMatchClick = {
                    if (viewModel.resumeSavedGame()) {
                        navController.navigate(LudoRoutes.GAME) {
                            launchSingleTop = true
                        }
                    }
                },
                onToggleSound = { viewModel.toggleSound() },
                onToggleVibration = { viewModel.toggleVibration() },
                onQuickDifficultyChange = { viewModel.updateDefaultDifficulty(it) },
                onThemeModeChange = { viewModel.updateThemeMode(it) },
                onButtonTapSound = { viewModel.soundPlayer.playButtonClick() }
            )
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

        composable(LudoRoutes.GAME) {
            GameScreen(
                uiState = matchUiState,
                settings = settings,
                onRollDice = { viewModel.onHumanRollDice() },
                onTokenTap = { tokenId -> viewModel.onHumanTokenSelected(tokenId) },
                onPauseClick = { viewModel.pauseGame() },
                onResumeFromPause = { viewModel.resumeFromPause() },
                onRestartClick = { viewModel.restartCurrentMatch() },
                onToggleSound = { viewModel.toggleSound() },
                onToggleVibration = { viewModel.toggleVibration() },
                onThemeModeChange = { viewModel.updateThemeMode(it) },
                onExitToHome = {
                    viewModel.exitMatchToHome()
                    navController.popBackStack(LudoRoutes.HOME, inclusive = false)
                },
                onMatchFinished = { winnerColor, winnerName, turns, captures ->
                    navController.navigate(
                        LudoRoutes.resultRoute(winnerColor, winnerName, turns, captures)
                    ) {
                        popUpTo(LudoRoutes.GAME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = LudoRoutes.RESULT,
            arguments = listOf(
                navArgument("color") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
                navArgument("turns") { type = NavType.IntType },
                navArgument("captures") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val colorStr = backStackEntry.arguments?.getString("color") ?: PlayerColor.RED.name
            val winnerColor = runCatching { PlayerColor.valueOf(colorStr) }.getOrDefault(PlayerColor.RED)
            val winnerName = backStackEntry.arguments?.getString("name") ?: winnerColor.displayName
            val turns = backStackEntry.arguments?.getInt("turns") ?: 0
            val captures = backStackEntry.arguments?.getInt("captures") ?: 0

            GameResultScreen(
                winnerColor = winnerColor,
                winnerName = winnerName,
                turnsPlayed = turns,
                capturesMade = captures,
                onPlayAgain = {
                    viewModel.startNewGame()
                    navController.navigate(LudoRoutes.GAME) {
                        popUpTo(LudoRoutes.HOME) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onBackToHome = {
                    viewModel.soundPlayer.playButtonClick()
                    navController.popBackStack(LudoRoutes.HOME, inclusive = false)
                }
            )
        }
    }
}
