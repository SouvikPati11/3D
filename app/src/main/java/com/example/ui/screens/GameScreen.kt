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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.game.GameSettings
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.components.Dice3DView
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.LudoGameButton
import com.example.ui.components.palette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurface
import com.example.ui.theme.TabletopSurfaceElevated
import com.example.viewmodel.MatchUiState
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
    onMatchFinished: (winner: PlayerColor, winnerName: String, turns: Int, captures: Int) -> Unit
) {
    val gameState = uiState.gameState ?: return
    var showRestartConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = gameState.winner == null) {
        if (gameState.isPaused) {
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
    val canHumanRoll = activePlayer.isHuman &&
        gameState.turnPhase == TurnPhase.AWAITING_ROLL &&
        !uiState.isDiceRolling &&
        !gameState.isPaused &&
        gameState.winner == null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TabletopMidnight, TabletopSurface, TabletopMidnight)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // 1. Top Control Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPauseClick,
                        enabled = gameState.winner == null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(TabletopSurfaceElevated)
                            .testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(id = R.string.pause),
                            tint = IvoryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { showRestartConfirm = true },
                        enabled = gameState.winner == null,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(TabletopSurfaceElevated)
                            .testTag("restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(id = R.string.restart),
                            tint = IvoryText
                        )
                    }
                }

                // Active Player Turn Pill
                val turnPillBorder by animateColorAsState(
                    targetValue = activePalette.light,
                    animationSpec = tween(250),
                    label = "turn_pill_border"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(TabletopSurfaceElevated)
                        .border(1.5.dp, turnPillBorder, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("active_turn_badge")
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(activePalette.base)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activePlayer.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TabletopSurfaceElevated)
                        .testTag("sound_toggle_button")
                ) {
                    Icon(
                        imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (settings.soundEnabled) "Mute sound" else "Unmute sound",
                        tint = if (settings.soundEnabled) GoldAccent else MutedSlateText
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Active Players Token Status Strip (Only active players shown!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                gameState.players.forEachIndexed { idx, player ->
                    PlayerTokenHudCard(
                        player = player,
                        isActiveTurn = idx == gameState.currentPlayerIndex,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3. Status / Event Banner
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            ) {
                Text(
                    text = gameState.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                this@Column.AnimatedVisibility(
                    visible = uiState.eventBanner != null,
                    enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GoldAccent)
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = uiState.eventBanner.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TabletopMidnight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 4. Responsive Square 3D Ludo Board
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
                    onTokenTap = onTokenTap,
                    modifier = Modifier.size(boardSide)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Bottom Interactive Dice & Action Dock
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, activePalette.base.copy(alpha = 0.65f)),
                colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                                else -> "Your Turn!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // Consecutive 6s indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "6s Streak:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                            repeat(3) { idx ->
                                val filled = idx < gameState.consecutiveSixes
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (filled) GoldAccent else TabletopCardBorder
                                        )
                                )
                            }
                            Text(
                                text = "• Turn ${gameState.turnCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    LudoGameButton(
                        onClick = onRollDice,
                        enabled = canHumanRoll,
                        containerColor = activePalette.base,
                        contentColor = Color.White,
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
            }
        }
    }

    // Pause Overlay Dialog
    if (gameState.isPaused) {
        AlertDialog(
            onDismissRequest = onResumeFromPause,
            containerColor = TabletopSurfaceElevated,
            title = {
                Text(
                    text = "Game Paused",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingSwitchRow(
                        label = stringResource(id = R.string.sound_effects),
                        description = "Enable dice & board sounds",
                        checked = settings.soundEnabled,
                        onCheckedChange = { onToggleSound() }
                    )
                    SettingSwitchRow(
                        label = stringResource(id = R.string.vibration_feedback),
                        description = "Enable tactile vibration",
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onToggleVibration() }
                    )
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
                        containerColor = TabletopSurface,
                        contentColor = IvoryText,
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
                        Text("Save & Exit to Home", color = GoldAccent)
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Restart Confirmation Dialog
    if (showRestartConfirm) {
        AlertDialog(
            onDismissRequest = { showRestartConfirm = false },
            containerColor = TabletopSurfaceElevated,
            title = {
                Text(
                    text = "Restart Match?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
            },
            text = {
                Text(
                    text = "All tokens will reset to their starting home bases.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSlateText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestartConfirm = false
                        onRestartClick()
                    }
                ) {
                    Text("Restart", color = LudoRedLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestartConfirm = false }) {
                    Text("Cancel", color = GoldAccent)
                }
            }
        )
    }
}

@Composable
private fun PlayerTokenHudCard(
    player: PlayerState,
    isActiveTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = player.color.palette()
    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isActiveTurn) 2.dp else 1.dp,
            color = if (isActiveTurn) GoldAccent else TabletopCardBorder
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isActiveTurn) palette.base.copy(alpha = 0.22f) else TabletopSurfaceElevated
        ),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (player.isHuman) Icons.Filled.Person else Icons.Filled.SmartToy,
                    contentDescription = if (player.isHuman) "Human" else "Bot",
                    tint = palette.light,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (player.isHuman) "You" else player.color.displayName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isActiveTurn) GoldAccent else IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            // 4 Token Status Pips: Hollow = Base, Solid = Active, Gold-Ring = Finished
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                player.tokens.forEach { token ->
                    val bgColor = when {
                        token.isFinished -> GoldAccent
                        token.isOnBoard -> palette.light
                        else -> Color.Transparent
                    }
                    val borderColor = when {
                        token.isFinished -> GoldAccent
                        else -> palette.light.copy(alpha = 0.75f)
                    }
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(1.5.dp, borderColor, CircleShape)
                    )
                }
            }
        }
    }
}
