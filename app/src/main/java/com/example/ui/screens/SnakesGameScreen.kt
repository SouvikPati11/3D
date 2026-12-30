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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.PlayerColor
import com.example.game.SnakesTurnPhase
import com.example.ui.components.BoardHorizontalSide
import com.example.ui.components.BoardVerticalSide
import com.example.ui.components.LudoGameButton
import com.example.ui.components.SnakesBoardCanvas
import com.example.ui.components.SnakesComputerPlayerAreaCard
import com.example.ui.components.SnakesCornerPairRow
import com.example.ui.components.SnakesHumanDicePanel
import com.example.ui.components.TightBoardWithCornerRows
import com.example.ui.components.palette
import com.example.ui.components.resolveSnakesCornerPlayers
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.SnakesAnimatedToken
import com.example.viewmodel.SnakesHistoryEntry
import com.example.viewmodel.SnakesUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.ceil

@Composable
fun SnakesGameScreen(
    uiState: SnakesUiState,
    settings: GameSettings,
    onRollDice: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeFromPause: () -> Unit,
    onRestartClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onExitToHome: () -> Unit,
    onMatchFinished: (winner: PlayerColor, winnerName: String, turns: Int, ladders: Int) -> Unit,
    onConfirmMove: () -> Unit = {},
    animatedTokenFlow: StateFlow<SnakesAnimatedToken?>? = null
) {
    val gameState = uiState.gameState ?: return
    val themeColors = LudoTheme.colors
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    BackHandler(enabled = gameState.winner == null) {
        if (showHistory) {
            showHistory = false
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
            onMatchFinished(winnerColor, winnerName, gameState.turnCount, gameState.laddersClimbed)
        }
    }

    val activePlayer = gameState.currentPlayer
    val activePalette = activePlayer.color.palette()
    val activeUiAccent = activePalette.uiAccent(themeColors.isDark)
    val canHumanRoll = activePlayer.isHuman &&
        gameState.turnPhase == SnakesTurnPhase.AWAITING_ROLL &&
        !uiState.isDiceRolling &&
        !uiState.isAwaitingMoveDecision &&
        !gameState.isPaused &&
        gameState.winner == null
    val isHumanDecisionActive = activePlayer.isHuman &&
        uiState.isAwaitingMoveDecision &&
        uiState.isHumanDecisionActive &&
        gameState.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION &&
        !gameState.isPaused &&
        gameState.winner == null

    val corners = resolveSnakesCornerPlayers(gameState)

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
            // Top Bar (No Banner Ad during active gameplay)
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
                                .testTag("snakes_pause_button")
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
                                .testTag("snakes_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(id = R.string.restart),
                                tint = themeColors.textPrimary
                            )
                        }
                    }
                }

                val turnPillBorder by animateColorAsState(
                    targetValue = activeUiAccent,
                    animationSpec = tween(250),
                    label = "snakes_turn_border"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = themeColors.cardSurface,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.8.dp, turnPillBorder),
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .testTag("snakes_active_turn_badge")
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
                            .testTag("snakes_sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (settings.soundEnabled) "Mute sound" else "Unmute sound",
                            tint = if (settings.soundEnabled) themeColors.accentText else themeColors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 6.dp))

            // Status Banner + Turn History
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 44.dp)
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f)
                ) {
                    val decisionSecsLeft = if (isHumanDecisionActive) {
                        ceil(uiState.decisionRemainingMs / 1000.0).toInt().coerceIn(1, 3)
                    } else {
                        0
                    }
                    val statusBannerText = if (isHumanDecisionActive) {
                        val rolled = uiState.pendingRolledValue ?: gameState.diceValue
                        "Rolled $rolled! Tap your token to move (${decisionSecsLeft}s)"
                    } else {
                        gameState.statusMessage
                    }
                    Text(
                        text = statusBannerText,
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
                        .testTag("snakes_history_button")
                        .clickable { showHistory = true }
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

            Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 6.dp))

            if (isLandscapeWide) {
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val sideGap = 18.dp
                    val maxSideWidth = 228.dp
                    val boardSide = minOf(maxHeight, (maxWidth - 360.dp).coerceAtLeast(220.dp))
                    val sidePaneMaxWidth = ((maxWidth - boardSide - sideGap * 2) / 2f).coerceIn(146.dp, maxSideWidth)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(sideGap, Alignment.CenterHorizontally),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier
                                .height(boardSide)
                                .widthIn(max = sidePaneMaxWidth)
                        ) {
                            Box(
                                contentAlignment = Alignment.TopEnd,
                                modifier = Modifier.testTag("snakes_corner_slot_top_left")
                            ) {
                                corners.topLeft?.let { player ->
                                    androidx.compose.runtime.key(player.color) {
                                        if (player.isHuman) {
                                            SnakesHumanDicePanel(
                                                human = player,
                                                gameState = gameState,
                                                uiState = uiState,
                                                canHumanRoll = canHumanRoll,
                                                compactMode = true,
                                                onRollDice = onRollDice
                                            )
                                        } else {
                                            SnakesComputerPlayerAreaCard(
                                                bot = player,
                                                isActiveTurn = gameState.currentPlayer.color == player.color,
                                                horizontalSide = BoardHorizontalSide.LEFT,
                                                gameState = gameState,
                                                uiState = uiState,
                                                compact = true
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.BottomEnd,
                                modifier = Modifier.testTag("snakes_corner_slot_bottom_left")
                            ) {
                                corners.bottomLeft?.let { player ->
                                    androidx.compose.runtime.key(player.color) {
                                        if (player.isHuman) {
                                            SnakesHumanDicePanel(
                                                human = player,
                                                gameState = gameState,
                                                uiState = uiState,
                                                canHumanRoll = canHumanRoll,
                                                compactMode = true,
                                                onRollDice = onRollDice
                                            )
                                        } else {
                                            SnakesComputerPlayerAreaCard(
                                                bot = player,
                                                isActiveTurn = gameState.currentPlayer.color == player.color,
                                                horizontalSide = BoardHorizontalSide.LEFT,
                                                gameState = gameState,
                                                uiState = uiState,
                                                compact = true
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ObservedSnakesBoardCanvas(
                            gameState = gameState,
                            animatedTokenFlow = animatedTokenFlow,
                            fallbackAnimatedToken = uiState.animatedToken,
                            isHumanDecisionActive = isHumanDecisionActive,
                            onTokenSelect = onConfirmMove,
                            modifier = Modifier.size(boardSide)
                        )

                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.Start,
                            modifier = Modifier
                                .height(boardSide)
                                .widthIn(max = sidePaneMaxWidth)
                        ) {
                            Box(
                                contentAlignment = Alignment.TopStart,
                                modifier = Modifier.testTag("snakes_corner_slot_top_right")
                            ) {
                                corners.topRight?.let { player ->
                                    androidx.compose.runtime.key(player.color) {
                                        if (player.isHuman) {
                                            SnakesHumanDicePanel(
                                                human = player,
                                                gameState = gameState,
                                                uiState = uiState,
                                                canHumanRoll = canHumanRoll,
                                                compactMode = true,
                                                onRollDice = onRollDice
                                            )
                                        } else {
                                            SnakesComputerPlayerAreaCard(
                                                bot = player,
                                                isActiveTurn = gameState.currentPlayer.color == player.color,
                                                horizontalSide = BoardHorizontalSide.RIGHT,
                                                gameState = gameState,
                                                uiState = uiState,
                                                compact = true
                                            )
                                        }
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.BottomStart,
                                modifier = Modifier.testTag("snakes_corner_slot_bottom_right")
                            ) {
                                corners.bottomRight?.let { player ->
                                    androidx.compose.runtime.key(player.color) {
                                        if (player.isHuman) {
                                            SnakesHumanDicePanel(
                                                human = player,
                                                gameState = gameState,
                                                uiState = uiState,
                                                canHumanRoll = canHumanRoll,
                                                compactMode = true,
                                                onRollDice = onRollDice
                                            )
                                        } else {
                                            SnakesComputerPlayerAreaCard(
                                                bot = player,
                                                isActiveTurn = gameState.currentPlayer.color == player.color,
                                                horizontalSide = BoardHorizontalSide.RIGHT,
                                                gameState = gameState,
                                                uiState = uiState,
                                                compact = true
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Portrait: balanced breathing gap between board and corner dice rows
                val boardGap = if (isCompactHeight) 10.dp else 20.dp
                TightBoardWithCornerRows(
                    boardGap = boardGap,
                    minRowWidth = 395.dp,
                    topRow = {
                        SnakesCornerPairRow(
                            slotSide = BoardVerticalSide.TOP,
                            leftPlayer = corners.topLeft,
                            rightPlayer = corners.topRight,
                            gameState = gameState,
                            uiState = uiState,
                            canHumanRoll = canHumanRoll,
                            slotHeight = 0.dp,
                            compactMode = isCompactHeight,
                            onRollDice = onRollDice
                        )
                    },
                    board = {
                        ObservedSnakesBoardCanvas(
                            gameState = gameState,
                            animatedTokenFlow = animatedTokenFlow,
                            fallbackAnimatedToken = uiState.animatedToken,
                            isHumanDecisionActive = isHumanDecisionActive,
                            onTokenSelect = onConfirmMove,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    bottomRow = {
                        SnakesCornerPairRow(
                            slotSide = BoardVerticalSide.BOTTOM,
                            leftPlayer = corners.bottomLeft,
                            rightPlayer = corners.bottomRight,
                            gameState = gameState,
                            uiState = uiState,
                            canHumanRoll = canHumanRoll,
                            slotHeight = 0.dp,
                            compactMode = isCompactHeight,
                            onRollDice = onRollDice
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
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
                            .testTag("snakes_resume_pause_button")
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
                            .testTag("snakes_save_exit_home_button")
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

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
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
                        text = "Roll the dice to begin moving up the board.",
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
                            SnakesHistoryRow(entry = entry)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelLarge,
                        color = themeColors.accentText
                    )
                }
            }
        )
    }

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
                    text = "All players will reset back to Start.",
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
}

@Composable
private fun SnakesHistoryRow(entry: SnakesHistoryEntry) {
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
                color = themeColors.textSecondary
            )
        }
    }
}

@Composable
private fun ObservedSnakesBoardCanvas(
    gameState: com.example.game.SnakesGameState,
    animatedTokenFlow: StateFlow<SnakesAnimatedToken?>?,
    fallbackAnimatedToken: SnakesAnimatedToken?,
    isHumanDecisionActive: Boolean,
    onTokenSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowToken = if (animatedTokenFlow != null) {
        val observed by animatedTokenFlow.collectAsStateWithLifecycle()
        observed
    } else {
        null
    }
    SnakesBoardCanvas(
        gameState = gameState,
        animatedToken = flowToken ?: fallbackAnimatedToken,
        isHumanDecisionActive = isHumanDecisionActive,
        onTokenSelect = onTokenSelect,
        modifier = modifier
    )
}
