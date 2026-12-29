package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.PlayerColor
import com.example.game.TurnPhase
import com.example.ui.components.BoardHorizontalSide
import com.example.ui.components.BoardVerticalSide
import com.example.ui.components.ComputerLandscapeSidePane
import com.example.ui.components.ComputerSideDiceSlot
import com.example.ui.components.ComputerSkipTurnBar
import com.example.ui.components.LocalLandscapeCornerPane
import com.example.ui.components.LocalSideDiceSlot
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.LudoGameButton
import com.example.ui.components.TightBoardWithCornerRows
import com.example.ui.components.palette
import com.example.ui.components.resolveLudoCornerColors
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.AnimatedTokenOverride
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.TurnHistoryEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

@Composable
fun GameScreen(
    uiState: MatchUiState,
    settings: GameSettings,
    onRollDice: () -> Unit,
    onTokenTap: (Int) -> Unit,
    onPauseClick: () -> Unit,
    onResumeFromPause: () -> Unit,
    onRestartClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onExitToHome: () -> Unit,
    onMatchFinished: (winner: PlayerColor, winnerName: String, turns: Int, captures: Int) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onToggleMusic: () -> Unit = {},
    isRewardedAdBusy: Boolean = false,
    onSkipTurnWithAd: () -> Unit = {},
    animatedTokenFlow: StateFlow<AnimatedTokenOverride?>? = null
) {
    val gameState = uiState.gameState ?: return
    val themeColors = LudoTheme.colors
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showTurnHistory by remember { mutableStateOf(false) }
    var showSkipTurnConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = gameState.winner == null) {
        if (showSkipTurnConfirm) {
            showSkipTurnConfirm = false
        } else if (showTurnHistory) {
            showTurnHistory = false
        } else if (gameState.isPaused) {
            onResumeFromPause()
        } else {
            onPauseClick()
        }
    }

    LaunchedEffect(gameState.winner) {
        val winnerColor = gameState.winner
        if (winnerColor != null) {
            val winnerName = gameState.players.firstOrNull { it.color == winnerColor }?.name
                ?: winnerColor.displayName
            delay(750L)
            onMatchFinished(winnerColor, winnerName, gameState.turnCount, gameState.captureCount)
        }
    }

    val activePlayer = gameState.currentPlayer
    val activePalette = activePlayer.color.palette()
    val activeUiAccent = activePalette.uiAccent(themeColors.isDark)
    val canHumanRoll = activePlayer.isHuman &&
        gameState.turnPhase == TurnPhase.AWAITING_ROLL &&
        !uiState.isDiceRolling &&
        !gameState.isPaused &&
        gameState.winner == null

    BoxWithConstraints(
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
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isLandscapeWide = maxWidth >= 720.dp && maxWidth > maxHeight
        val isCompactHeight = maxHeight < 680.dp
        val outerMaxWidth = if (isLandscapeWide) 1120.dp else 620.dp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = outerMaxWidth)
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 4.dp else 8.dp)
        ) {
            // 1. Top Control Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = themeColors.cardSurface,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, themeColors.cardBorder)
                    ) {
                        IconButton(
                            onClick = onPauseClick,
                            enabled = gameState.winner == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(id = R.string.pause),
                                tint = themeColors.textPrimary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = themeColors.cardSurface,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, themeColors.cardBorder)
                    ) {
                        IconButton(
                            onClick = { showRestartConfirm = true },
                            enabled = gameState.winner == null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(id = R.string.restart),
                                tint = themeColors.textPrimary
                            )
                        }
                    }
                }

                // Active Player Turn Pill
                val turnPillBorder by animateColorAsState(
                    targetValue = activeUiAccent,
                    animationSpec = tween(250),
                    label = "turn_pill_border"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = themeColors.cardSurface,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.8.dp, turnPillBorder),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .testTag("active_turn_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(activePalette.base)
                                .border(1.dp, activePalette.dark.copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activePlayer.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = themeColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = themeColors.cardSurface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, themeColors.cardBorder)
                ) {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (settings.soundEnabled) "Mute sound" else "Unmute sound",
                            tint = if (settings.soundEnabled) themeColors.accentText else themeColors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))

            // 2. Status Banner + Turn History Trigger
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = gameState.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    this@Row.AnimatedVisibility(
                        visible = uiState.eventBanner != null,
                        enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(themeColors.accent)
                                .border(1.dp, themeColors.accentBorder, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = uiState.eventBanner.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = themeColors.onAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = themeColors.cardSurface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, themeColors.cardBorder),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("turn_history_button")
                        .clickable { showTurnHistory = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = stringResource(id = R.string.turn_history),
                            tint = themeColors.accentText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${uiState.turnHistory.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = themeColors.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (gameState.isLocalMultiplayer) {
                val localCorners = resolveLudoCornerColors(gameState, isLocalMultiplayer = true)
                if (isLandscapeWide) {
                    // Expanded Landscape Local Multiplayer: side panes hug the board's exact corners
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val sideGap = 18.dp
                        val maxSideWidth = 196.dp
                        val boardSide = minOf(maxHeight, (maxWidth - 332.dp).coerceAtLeast(220.dp))
                        val sidePaneMaxWidth = ((maxWidth - boardSide - sideGap * 2) / 2f).coerceIn(136.dp, maxSideWidth)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(sideGap, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            LocalLandscapeCornerPane(
                                topColor = localCorners.topLeft,
                                bottomColor = localCorners.bottomLeft,
                                horizontalSide = BoardHorizontalSide.LEFT,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                modifier = Modifier
                                    .height(boardSide)
                                    .widthIn(max = sidePaneMaxWidth)
                            )

                            ObservedLudoBoardCanvas(
                                gameState = gameState,
                                animatedTokenFlow = animatedTokenFlow,
                                fallbackAnimatedToken = uiState.animatedToken,
                                captureBurst = uiState.captureBurst,
                                baseDeployEffect = uiState.baseDeployEffect,
                                safeLandingEffect = uiState.safeLandingEffect,
                                homeFinishEffect = uiState.homeFinishEffect,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.size(boardSide)
                            )

                            LocalLandscapeCornerPane(
                                topColor = localCorners.topRight,
                                bottomColor = localCorners.bottomRight,
                                horizontalSide = BoardHorizontalSide.RIGHT,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                modifier = Modifier
                                    .height(boardSide)
                                    .widthIn(max = sidePaneMaxWidth)
                            )
                        }
                    }
                } else {
                    // Portrait Local Multiplayer: balanced breathing gap between board and corner dice rows
                    val boardGap = if (isCompactHeight) 10.dp else 20.dp
                    TightBoardWithCornerRows(
                        boardGap = boardGap,
                        minRowWidth = 360.dp,
                        topRow = {
                            LocalSideDiceSlot(
                                slotSide = BoardVerticalSide.TOP,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                slotHeight = 0.dp,
                                compactMode = isCompactHeight
                            )
                        },
                        board = {
                            ObservedLudoBoardCanvas(
                                gameState = gameState,
                                animatedTokenFlow = animatedTokenFlow,
                                fallbackAnimatedToken = uiState.animatedToken,
                                captureBurst = uiState.captureBurst,
                                baseDeployEffect = uiState.baseDeployEffect,
                                safeLandingEffect = uiState.safeLandingEffect,
                                homeFinishEffect = uiState.homeFinishEffect,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        bottomRow = {
                            LocalSideDiceSlot(
                                slotSide = BoardVerticalSide.BOTTOM,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                slotHeight = 0.dp,
                                compactMode = isCompactHeight
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            } else {
                // Individual Player Dice Areas: Every active player keeps their own persistent dice area while board stays stationary
                val canSkipTurn = activePlayer.isHuman &&
                    gameState.skipsRemaining > 0 &&
                    !uiState.isDiceRolling &&
                    !gameState.isPaused &&
                    !isRewardedAdBusy &&
                    gameState.winner == null &&
                    (gameState.turnPhase == TurnPhase.AWAITING_ROLL ||
                        gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION)

                val computerCorners = resolveLudoCornerColors(gameState, isLocalMultiplayer = false)
                if (isLandscapeWide) {
                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val sideGap = 18.dp
                        val maxSideWidth = 196.dp
                        val boardSide = minOf(maxHeight, (maxWidth - 332.dp).coerceAtLeast(220.dp))
                        val sidePaneMaxWidth = ((maxWidth - boardSide - sideGap * 2) / 2f).coerceIn(136.dp, maxSideWidth)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(sideGap, Alignment.CenterHorizontally),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ComputerLandscapeSidePane(
                                topColor = computerCorners.topLeft,
                                bottomColor = computerCorners.bottomLeft,
                                horizontalSide = BoardHorizontalSide.LEFT,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                modifier = Modifier
                                    .height(boardSide)
                                    .widthIn(max = sidePaneMaxWidth)
                            )

                            ObservedLudoBoardCanvas(
                                gameState = gameState,
                                animatedTokenFlow = animatedTokenFlow,
                                fallbackAnimatedToken = uiState.animatedToken,
                                captureBurst = uiState.captureBurst,
                                baseDeployEffect = uiState.baseDeployEffect,
                                safeLandingEffect = uiState.safeLandingEffect,
                                homeFinishEffect = uiState.homeFinishEffect,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.size(boardSide)
                            )

                            ComputerLandscapeSidePane(
                                topColor = computerCorners.topRight,
                                bottomColor = computerCorners.bottomRight,
                                horizontalSide = BoardHorizontalSide.RIGHT,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                modifier = Modifier
                                    .height(boardSide)
                                    .widthIn(max = sidePaneMaxWidth)
                            )
                        }
                    }
                } else {
                    val boardGap = if (isCompactHeight) 10.dp else 20.dp
                    TightBoardWithCornerRows(
                        boardGap = boardGap,
                        minRowWidth = 360.dp,
                        topRow = {
                            ComputerSideDiceSlot(
                                slotSide = BoardVerticalSide.TOP,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                slotHeight = 0.dp,
                                compactMode = isCompactHeight
                            )
                        },
                        board = {
                            ObservedLudoBoardCanvas(
                                gameState = gameState,
                                animatedTokenFlow = animatedTokenFlow,
                                fallbackAnimatedToken = uiState.animatedToken,
                                captureBurst = uiState.captureBurst,
                                baseDeployEffect = uiState.baseDeployEffect,
                                safeLandingEffect = uiState.safeLandingEffect,
                                homeFinishEffect = uiState.homeFinishEffect,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        bottomRow = {
                            ComputerSideDiceSlot(
                                slotSide = BoardVerticalSide.BOTTOM,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                onRollDice = onRollDice,
                                slotHeight = 0.dp,
                                compactMode = isCompactHeight
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                LaunchedEffect(canSkipTurn, gameState.isPaused, gameState.winner) {
                    if (!canSkipTurn || gameState.isPaused || gameState.winner != null) {
                        showSkipTurnConfirm = false
                    }
                }

                if (gameState.winner == null) {
                    Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 6.dp))
                    ComputerSkipTurnBar(
                        skipsRemaining = gameState.skipsRemaining,
                        canSkipTurn = canSkipTurn,
                        isRewardedAdBusy = isRewardedAdBusy,
                        onSkipTurnWithAd = { showSkipTurnConfirm = true }
                    )
                }
            }
        }
    }

    // Pause Overlay Dialog
    if (gameState.isPaused) {
        AlertDialog(
            onDismissRequest = onResumeFromPause,
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    text = "Game Paused",
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    SettingSwitchRow(
                        label = stringResource(id = R.string.sound_effects),
                        description = "Enable dice & board sounds",
                        checked = settings.soundEnabled,
                        onCheckedChange = { onToggleSound() }
                    )
                    SettingSwitchRow(
                        label = stringResource(id = R.string.background_music),
                        description = "Gentle ambient tabletop music",
                        checked = settings.musicEnabled,
                        onCheckedChange = { onToggleMusic() }
                    )
                    SettingSwitchRow(
                        label = stringResource(id = R.string.vibration_feedback),
                        description = "Enable tactile vibration",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onToggleVibration() }
                    )

                    HorizontalDivider(color = themeColors.cardBorder)

                    Text(
                        text = stringResource(id = R.string.theme_appearance),
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.accentText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = settings.themeMode == mode
                            val shortLabel = when (mode) {
                                AppThemeMode.SYSTEM_DEFAULT -> "System"
                                AppThemeMode.LIGHT -> "Light"
                                AppThemeMode.DARK -> "Dark"
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) themeColors.accentMutedBg else themeColors.cardSurface)
                                    .border(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) themeColors.accentBorder else themeColors.cardBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onThemeModeChange(mode) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) themeColors.accentText else themeColors.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LudoGameButton(
                        onClick = onResumeFromPause,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_pause_button")
                    ) {
                        Text("Resume Match", style = MaterialTheme.typography.labelLarge)
                    }
                    LudoGameButton(
                        onClick = {
                            onResumeFromPause()
                            onRestartClick()
                        },
                        containerColor = themeColors.cardSurface,
                        contentColor = themeColors.textPrimary,
                        borderColor = themeColors.cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Restart Match", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = onExitToHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_exit_home_button")
                    ) {
                        Text(
                            text = "Save & Exit to Home",
                            style = MaterialTheme.typography.labelLarge,
                            color = themeColors.accentText
                        )
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Turn History Dialog
    if (showTurnHistory) {
        AlertDialog(
            onDismissRequest = { showTurnHistory = false },
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    text = stringResource(id = R.string.turn_history),
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary
                )
            },
            text = {
                if (uiState.turnHistory.isEmpty()) {
                    Text(
                        text = "Roll the dice to begin recording turn events.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = themeColors.textSecondary
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(uiState.turnHistory, key = { it.id }) { entry ->
                            TurnHistoryRow(entry = entry)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTurnHistory = false }) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = themeColors.accentText
                    )
                }
            }
        )
    }

    // Restart Confirmation Dialog
    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    text = "Restart Match?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary
                )
            },
            text = {
                Text(
                    text = "All tokens will reset to their starting home bases.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = themeColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirm = false
                        onRestartClick()
                    }
                ) {
                    Text(
                        text = "Restart",
                        style = MaterialTheme.typography.labelLarge,
                        color = LudoRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = themeColors.accentText
                    )
                }
            }
        )
    }

    // Skip Turn Confirmation Dialog
    if (showSkipTurnConfirm) {
        AlertDialog(
            onDismissRequest = { showSkipTurnConfirm = false },
            containerColor = themeColors.cardElevated,
            modifier = Modifier.testTag("skip_turn_confirm_dialog"),
            title = {
                Text(
                    text = "Skip Your Turn?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary
                )
            },
            text = {
                val skipNoun = if (gameState.skipsRemaining == 1) "skip" else "skips"
                Text(
                    text = "Watch a short rewarded ad to skip your current turn. You have ${gameState.skipsRemaining} $skipNoun remaining in this match.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = themeColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSkipTurnConfirm = false
                        onSkipTurnWithAd()
                    },
                    modifier = Modifier.testTag("skip_turn_confirm_watch_button")
                ) {
                    Text(
                        text = "Watch Ad & Skip",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = themeColors.accentText
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSkipTurnConfirm = false },
                    modifier = Modifier.testTag("skip_turn_cancel_button")
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = themeColors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun TurnHistoryRow(entry: TurnHistoryEntry) {
    val themeColors = LudoTheme.colors
    val palette = entry.playerColor.palette()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(themeColors.cardSurface)
            .border(1.dp, themeColors.cardBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(palette.base)
        ) {
            Text(
                text = entry.diceValue.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.onBase
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Turn ${entry.turnNumber} • ${entry.playerName}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.isExtraTurn || entry.isCapture) themeColors.accentText else themeColors.textSecondary
            )
        }
    }
}

@Composable
private fun ObservedLudoBoardCanvas(
    gameState: com.example.game.LudoGameState,
    animatedTokenFlow: StateFlow<AnimatedTokenOverride?>?,
    fallbackAnimatedToken: AnimatedTokenOverride?,
    captureBurst: com.example.viewmodel.CaptureBurstEffect?,
    baseDeployEffect: com.example.viewmodel.BaseDeployEffect?,
    safeLandingEffect: com.example.viewmodel.SafeLandingEffect?,
    homeFinishEffect: com.example.viewmodel.HomeFinishEffect?,
    onTokenTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val flowToken = if (animatedTokenFlow != null) {
        val observed by animatedTokenFlow.collectAsStateWithLifecycle()
        observed
    } else {
        null
    }
    LudoBoardCanvas(
        gameState = gameState,
        animatedToken = flowToken ?: fallbackAnimatedToken,
        captureBurst = captureBurst,
        baseDeployEffect = baseDeployEffect,
        safeLandingEffect = safeLandingEffect,
        homeFinishEffect = homeFinishEffect,
        onTokenTap = onTokenTap,
        modifier = modifier
    )
}
