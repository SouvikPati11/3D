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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.components.BoardVerticalSide
import com.example.ui.components.Dice3DView
import com.example.ui.components.LocalLandscapeCornerPane
import com.example.ui.components.LocalSideDiceSlot
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.LudoGameButton
import com.example.ui.components.palette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.MatchUiState
import com.example.viewmodel.TurnHistoryEntry
import kotlinx.coroutines.delay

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
    onSkipTurnWithAd: () -> Unit = {}
) {
    val gameState = uiState.gameState ?: return
    val themeColors = LudoTheme.colors
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showTurnHistory by remember { mutableStateOf(false) }

    BackHandler(enabled = gameState.winner == null) {
        if (showTurnHistory) {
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
        val isLandscapeLocal = gameState.isLocalMultiplayer && maxWidth >= 720.dp && maxWidth > maxHeight
        val isCompactHeight = maxHeight < 680.dp
        val outerMaxWidth = if (isLandscapeLocal) 1120.dp else 620.dp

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

            Spacer(modifier = Modifier.height(if (isCompactHeight) 4.dp else 8.dp))

            // 2. Active Players Token Status Strip ("You" & "Bot" Cards with high-contrast Light & Dark states)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                gameState.players.forEachIndexed { idx, player ->
                    PlayerTokenHudCard(
                        player = player,
                        isLocalMultiplayer = gameState.isLocalMultiplayer,
                        isActiveTurn = idx == gameState.currentPlayerIndex,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_hud_${player.color.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 3. Status Banner + Turn History Trigger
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
                if (isLandscapeLocal) {
                    // Expanded Landscape Local Multiplayer: Left (Green/Red) + Stationary Board + Right (Yellow/Blue)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LocalLandscapeCornerPane(
                            topColor = PlayerColor.GREEN,
                            bottomColor = PlayerColor.RED,
                            gameState = gameState,
                            uiState = uiState,
                            canHumanRoll = canHumanRoll,
                            onRollDice = onRollDice,
                            modifier = Modifier
                                .weight(0.28f)
                                .widthIn(min = 210.dp, max = 270.dp)
                                .padding(vertical = 8.dp)
                        )

                        BoxWithConstraints(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(0.44f)
                                .fillMaxHeight()
                        ) {
                            val boardSide = minOf(maxWidth, maxHeight)
                            LudoBoardCanvas(
                                gameState = gameState,
                                animatedToken = uiState.animatedToken,
                                captureBurst = uiState.captureBurst,
                                baseDeployEffect = uiState.baseDeployEffect,
                                onTokenTap = onTokenTap,
                                modifier = Modifier.size(boardSide)
                            )
                        }

                        LocalLandscapeCornerPane(
                            topColor = PlayerColor.YELLOW,
                            bottomColor = PlayerColor.BLUE,
                            gameState = gameState,
                            uiState = uiState,
                            canHumanRoll = canHumanRoll,
                            onRollDice = onRollDice,
                            modifier = Modifier
                                .weight(0.28f)
                                .widthIn(min = 210.dp, max = 270.dp)
                                .padding(vertical = 8.dp)
                        )
                    }
                } else {
                    // Portrait Local Multiplayer: Fixed-height Top & Bottom dice slots keep the board stationary
                    val sideSlotHeight = if (isCompactHeight) 92.dp else 108.dp
                    val boardGap = if (isCompactHeight) 4.dp else 6.dp

                    LocalSideDiceSlot(
                        slotSide = BoardVerticalSide.TOP,
                        gameState = gameState,
                        uiState = uiState,
                        canHumanRoll = canHumanRoll,
                        onRollDice = onRollDice,
                        slotHeight = sideSlotHeight,
                        compactMode = isCompactHeight
                    )

                    Spacer(modifier = Modifier.height(boardGap))

                    BoxWithConstraints(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        val boardSide = minOf(maxWidth, maxHeight)
                        LudoBoardCanvas(
                            gameState = gameState,
                            animatedToken = uiState.animatedToken,
                            captureBurst = uiState.captureBurst,
                            baseDeployEffect = uiState.baseDeployEffect,
                            onTokenTap = onTokenTap,
                            modifier = Modifier.size(boardSide)
                        )
                    }

                    Spacer(modifier = Modifier.height(boardGap))

                    LocalSideDiceSlot(
                        slotSide = BoardVerticalSide.BOTTOM,
                        gameState = gameState,
                        uiState = uiState,
                        canHumanRoll = canHumanRoll,
                        onRollDice = onRollDice,
                        slotHeight = sideSlotHeight,
                        compactMode = isCompactHeight
                    )
                }
            } else {
                // Computer Ludo: Preserved stationary board + bottom dice & Skip Turn dock
                BoxWithConstraints(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val boardSide = minOf(maxWidth, maxHeight)
                    LudoBoardCanvas(
                        gameState = gameState,
                        animatedToken = uiState.animatedToken,
                        captureBurst = uiState.captureBurst,
                        baseDeployEffect = uiState.baseDeployEffect,
                        onTokenTap = onTokenTap,
                        modifier = Modifier.size(boardSide)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.6.dp, activeUiAccent.copy(alpha = 0.85f)),
                    colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Dice3DView(
                                faceValue = if (uiState.isDiceRolling) uiState.rollingFacePreview else gameState.diceValue,
                                isRolling = uiState.isDiceRolling,
                                canRoll = canHumanRoll,
                                activeColor = activePlayer.color,
                                onRollClick = onRollDice,
                                size = 68.dp
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        gameState.winner != null -> "${activePlayer.name} Wins!"
                                        !activePlayer.isHuman -> "${activePlayer.name} Thinking..."
                                        gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION -> "Pick a Highlighted Token"
                                        uiState.isDiceRolling -> "Rolling Dice..."
                                        gameState.consecutiveSixes > 0 -> "Bonus Roll Ready!"
                                        else -> "Your Turn!"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = themeColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "6s Streak:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeColors.textSecondary
                                    )
                                    repeat(3) { idx ->
                                        val filled = idx < gameState.consecutiveSixes
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (filled) themeColors.accent else themeColors.cardBorder
                                                )
                                        )
                                    }
                                    Text(
                                        text = "• Turn ${gameState.turnCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeColors.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            LudoGameButton(
                                onClick = onRollDice,
                                enabled = canHumanRoll,
                                containerColor = activePalette.base,
                                contentColor = activePalette.onBase,
                                borderColor = activePalette.dark.copy(alpha = 0.7f),
                                modifier = Modifier.testTag("roll_dice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Roll",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        // Computer Ludo exclusive: Optional Skip Turn via Rewarded Ad (max 2 per match)
                        if (gameState.winner == null) {
                            val canSkipTurn = activePlayer.isHuman &&
                                gameState.skipsRemaining > 0 &&
                                !uiState.isDiceRolling &&
                                !gameState.isPaused &&
                                !isRewardedAdBusy &&
                                (gameState.turnPhase == TurnPhase.AWAITING_ROLL ||
                                    gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION)

                            HorizontalDivider(color = themeColors.cardBorder.copy(alpha = 0.7f))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Skips Remaining: ${gameState.skipsRemaining}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (gameState.skipsRemaining > 0) themeColors.accentText else themeColors.textSecondary,
                                    modifier = Modifier.testTag("skip_turn_remaining_text")
                                )

                                LudoGameButton(
                                    onClick = onSkipTurnWithAd,
                                    enabled = canSkipTurn,
                                    containerColor = themeColors.accentMutedBg,
                                    contentColor = themeColors.accentText,
                                    borderColor = themeColors.accentBorder,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("skip_turn_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isRewardedAdBusy) {
                                            "Loading Ad..."
                                        } else {
                                            "Skip Turn — Watch Ad"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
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
private fun PlayerTokenHudCard(
    player: PlayerState,
    isLocalMultiplayer: Boolean,
    isActiveTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val palette = player.color.palette()
    val uiAccent = palette.uiAccent(themeColors.isDark)

    Card(
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveTurn) 5.dp else 2.dp),
        border = BorderStroke(
            width = if (isActiveTurn) 2.2.dp else 1.dp,
            color = if (isActiveTurn) uiAccent else themeColors.cardBorder
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isActiveTurn) {
                palette.selectedTint(themeColors.isDark)
            } else {
                themeColors.cardSurface
            }
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(palette.base)
                        .border(1.dp, palette.dark.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (player.isHuman) Icons.Filled.Person else Icons.Filled.SmartToy,
                        contentDescription = if (player.isHuman) "Human" else "Bot",
                        tint = palette.onBase,
                        modifier = Modifier.size(12.dp)
                    )
                }
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when {
                        isLocalMultiplayer -> player.name
                        player.isHuman -> "You"
                        else -> player.color.displayName
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActiveTurn) FontWeight.ExtraBold else FontWeight.Bold
                    ),
                    color = if (isActiveTurn) uiAccent else themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4 Token Status Pips: Hollow = Base, Solid = Active, Gold = Finished
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                player.tokens.forEach { token ->
                    val bgColor = when {
                        token.isFinished -> GoldAccent
                        token.isOnBoard -> palette.base
                        else -> Color.Transparent
                    }
                    val borderColor = when {
                        token.isFinished -> themeColors.accentBorder
                        else -> uiAccent
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(1.6.dp, borderColor, CircleShape)
                    )
                }
            }
        }
    }
}
