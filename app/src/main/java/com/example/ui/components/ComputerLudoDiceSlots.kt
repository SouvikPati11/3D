package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoGameState
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.MatchUiState

@Composable
fun ComputerSideDiceSlot(
    slotSide: BoardVerticalSide,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    slotHeight: Dp,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    val isHumanTurn = activePlayer.isHuman
    val isSlotActive = when (slotSide) {
        BoardVerticalSide.BOTTOM -> isHumanTurn
        BoardVerticalSide.TOP -> !isHumanTurn
    }

    val humanPlayer = gameState.players.firstOrNull { it.isHuman }
    val bots = gameState.players.filter { !it.isHuman }

    val horizontalBiasTarget = if (slotSide == BoardVerticalSide.TOP && !isHumanTurn && bots.size > 1) {
        val activeBotIdx = bots.indexOfFirst { it.color == activePlayer.color }.coerceAtLeast(0)
        when {
            bots.size == 2 -> if (activeBotIdx == 0) -1f else 1f
            activeBotIdx == 0 -> -1f
            activeBotIdx == bots.lastIndex -> 1f
            else -> 0f
        }
    } else {
        0f
    }

    val animatedBias by animateFloatAsState(
        targetValue = horizontalBiasTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "computer_dice_horizontal_bias"
    )

    val slotTag = if (slotSide == BoardVerticalSide.TOP) {
        "computer_dice_slot_top"
    } else {
        "computer_dice_slot_bottom"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .testTag(slotTag)
    ) {
        // Inactive waiting strip inside this slot
        AnimatedVisibility(
            visible = !isSlotActive,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120))
        ) {
            if (slotSide == BoardVerticalSide.TOP) {
                ComputerWaitingPlayersRow(players = bots)
            } else if (humanPlayer != null) {
                ComputerWaitingPlayersRow(players = listOf(humanPlayer))
            }
        }

        // Active Dice & Turn Panel inside this slot
        AnimatedVisibility(
            visible = isSlotActive,
            enter = fadeIn(tween(220)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                ) { fullHeight ->
                    if (slotSide == BoardVerticalSide.TOP) -fullHeight / 3 else fullHeight / 3
                } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(tween(120)) +
                slideOutVertically(animationSpec = tween(120)) { fullHeight ->
                    if (slotSide == BoardVerticalSide.TOP) -fullHeight / 4 else fullHeight / 4
                } +
                scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = BiasAlignment(animatedBias, 0f),
                modifier = Modifier.fillMaxWidth()
            ) {
                val widthModifier = if (slotSide == BoardVerticalSide.TOP && bots.size > 1) {
                    Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 420.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
                ActiveComputerModeDicePanel(
                    gameState = gameState,
                    uiState = uiState,
                    canHumanRoll = canHumanRoll && slotSide == BoardVerticalSide.BOTTOM,
                    onRollDice = onRollDice,
                    compactMode = compactMode,
                    modifier = widthModifier
                )
            }
        }
    }
}

@Composable
fun ComputerLandscapeSidePane(
    players: List<PlayerState>,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = modifier.fillMaxHeight()
    ) {
        players.forEach { player ->
            val isActive = player.color == activePlayer.color
            val tag = if (player.isHuman) {
                "computer_dice_slot_bottom"
            } else {
                "computer_landscape_bot_${player.color.name.lowercase()}"
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag)
            ) {
                if (isActive) {
                    ActiveComputerModeDicePanel(
                        gameState = gameState,
                        uiState = uiState,
                        canHumanRoll = canHumanRoll && player.isHuman,
                        onRollDice = onRollDice,
                        compactMode = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    ComputerWaitingPlayersRow(players = listOf(player))
                }
            }
        }
    }
}

@Composable
fun ActiveComputerModeDicePanel(
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val activePlayer = gameState.currentPlayer
    val activePalette = activePlayer.color.palette()
    val activeUiAccent = activePalette.uiAccent(themeColors.isDark)
    val isHuman = activePlayer.isHuman

    val containerColor by animateColorAsState(
        targetValue = activePalette.selectedTint(themeColors.isDark),
        animationSpec = tween(220),
        label = "computer_active_panel_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = activeUiAccent,
        animationSpec = tween(220),
        label = "computer_active_panel_border"
    )

    val diceSize = if (compactMode) 54.dp else 60.dp
    val verticalPad = if (compactMode) 6.dp else 8.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(2.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier.testTag("computer_active_dice_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPad)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(activePalette.light, activePalette.base, activePalette.dark)
                                )
                            )
                            .border(1.dp, activePalette.dark.copy(alpha = 0.65f), CircleShape)
                            .testTag("active_panel_color_indicator")
                    ) {
                        Icon(
                            imageVector = if (isHuman) Icons.Filled.Person else Icons.Filled.SmartToy,
                            contentDescription = if (isHuman) "Human" else "Computer",
                            tint = activePalette.onBase,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isHuman) {
                            "${activePlayer.name} • ${activePlayer.color.displayName}"
                        } else {
                            "${activePlayer.name} (${activePlayer.color.displayName})"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = activeUiAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("active_panel_color_turn_label")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = themeColors.cardSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = if (isHuman) "Your Area" else "Computer Area",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = activeUiAccent,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("active_panel_area_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 5.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val displayedDiceFace = when {
                    uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
                    uiState.isDiceRolling -> uiState.rollingFacePreview
                    else -> gameState.diceValue
                }
                Dice3DView(
                    faceValue = displayedDiceFace,
                    isRolling = uiState.isDiceRolling,
                    canRoll = canHumanRoll,
                    activeColor = activePlayer.color,
                    onRollClick = onRollDice,
                    size = diceSize,
                    tag = "dice_button",
                    rollId = uiState.rollId,
                    isFinalFaceLocked = uiState.isFinalFaceLocked,
                    lockedFinalFace = uiState.activeRollResult
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            gameState.winner != null -> "${activePlayer.name} Wins!"
                            !isHuman && uiState.isDiceRolling -> "${activePlayer.name} Rolling..."
                            !isHuman && gameState.turnPhase == TurnPhase.ANIMATING_MOVE -> "${activePlayer.name} Moving..."
                            !isHuman -> "${activePlayer.name} Thinking..."
                            gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION -> "Pick a Highlighted Token"
                            uiState.isDiceRolling -> "Rolling Dice..."
                            gameState.consecutiveSixes > 0 -> "Bonus Roll Ready!"
                            else -> "Your Turn!"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("active_panel_turn_title")
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "6s:",
                            style = MaterialTheme.typography.labelSmall,
                            color = themeColors.textSecondary
                        )
                        repeat(3) { idx ->
                            val filled = idx < gameState.consecutiveSixes
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) activeUiAccent else themeColors.cardBorder
                                    )
                            )
                        }
                        Text(
                            text = "• Turn ${gameState.turnCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = themeColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                LudoGameButton(
                    onClick = { if (isHuman && canHumanRoll) onRollDice() },
                    enabled = isHuman && canHumanRoll,
                    containerColor = activePalette.base,
                    contentColor = activePalette.onBase,
                    borderColor = activePalette.dark.copy(alpha = 0.8f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("roll_dice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isHuman) "Roll" else "Auto",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ComputerWaitingPlayersRow(
    players: List<PlayerState>,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        players.forEach { player ->
            val palette = player.color.palette()
            val uiAccent = palette.uiAccent(themeColors.isDark)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = themeColors.cardSurface.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, themeColors.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .testTag("waiting_player_indicator_${player.color.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.base)
                            .border(1.dp, palette.dark.copy(alpha = 0.55f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (player.isHuman) Icons.Filled.Person else Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = palette.onBase,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (player.hasWon) "Done" else "Wait",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (player.hasWon) com.example.ui.theme.GoldAccent else uiAccent.copy(alpha = 0.9f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ComputerSkipTurnBar(
    skipsRemaining: Int,
    canSkipTurn: Boolean,
    isRewardedAdBusy: Boolean,
    onSkipTurnWithAd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = themeColors.cardSurface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, themeColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "Skips Remaining: $skipsRemaining",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (skipsRemaining > 0) themeColors.accentText else themeColors.textSecondary,
                modifier = Modifier.testTag("skip_turn_remaining_text")
            )

            LudoGameButton(
                onClick = onSkipTurnWithAd,
                enabled = canSkipTurn,
                containerColor = themeColors.accentMutedBg,
                contentColor = themeColors.accentText,
                borderColor = themeColors.accentBorder,
                minHeight = 38.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .testTag("skip_turn_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isRewardedAdBusy) "Loading Ad..." else "Skip Turn - Watch Ad",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
