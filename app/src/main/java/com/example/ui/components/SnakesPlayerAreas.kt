package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.SnakesGameState
import com.example.game.SnakesPlayerState
import com.example.game.SnakesTurnPhase
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SnakesUiState

@Composable
fun SnakesComputerPlayersRow(
    bots: List<SnakesPlayerState>,
    gameState: SnakesGameState,
    uiState: SnakesUiState,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("snakes_computer_players_row")
    ) {
        bots.forEach { bot ->
            val isBotTurn = gameState.currentPlayer.color == bot.color
            SnakesComputerPlayerAreaCard(
                bot = bot,
                isActiveTurn = isBotTurn,
                gameState = gameState,
                uiState = uiState,
                compact = compactMode || bots.size >= 3,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun SnakesComputerPlayerAreaCard(
    bot: SnakesPlayerState,
    isActiveTurn: Boolean,
    gameState: SnakesGameState,
    uiState: SnakesUiState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val palette = bot.color.palette()
    val uiAccent = palette.uiAccent(themeColors.isDark)

    val bgColor by animateColorAsState(
        targetValue = if (isActiveTurn) {
            palette.selectedTint(themeColors.isDark)
        } else {
            themeColors.cardSurface
        },
        animationSpec = tween(220),
        label = "snakes_bot_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActiveTurn) uiAccent else themeColors.cardBorder,
        animationSpec = tween(220),
        label = "snakes_bot_card_border"
    )

    val diceSize = if (compact) 40.dp else 48.dp

    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveTurn) 5.dp else 2.dp),
        border = BorderStroke(if (isActiveTurn) 2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = modifier
            .testTag("snakes_hud_${bot.color.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("snakes_computer_area_${bot.color.name.lowercase()}")
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.base)
                            .border(1.dp, palette.dark.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = "Computer",
                            tint = palette.onBase,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = bot.name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isActiveTurn) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = if (isActiveTurn) uiAccent else themeColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = themeColors.cardSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (bot.position == 0) "Start" else "#${bot.position}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isActiveTurn) uiAccent else themeColors.accentText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = when {
                            !isActiveTurn -> "Wait"
                            gameState.winner == bot.color -> "Won!"
                            uiState.isDiceRolling -> "Rolling"
                            gameState.turnPhase == SnakesTurnPhase.ANIMATING_MOVE -> "Moving"
                            else -> "Bot Turn"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isActiveTurn) themeColors.textPrimary else themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isActiveTurn) {
                Spacer(modifier = Modifier.width(6.dp))
                val displayedBotDice = when {
                    uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
                    uiState.isDiceRolling -> uiState.rollingFacePreview
                    else -> gameState.diceValue
                }
                Dice3DView(
                    faceValue = displayedBotDice,
                    isRolling = uiState.isDiceRolling,
                    canRoll = false,
                    activeColor = bot.color,
                    onRollClick = {},
                    size = diceSize,
                    tag = "snakes_computer_dice_${bot.color.name.lowercase()}",
                    rollId = uiState.rollId,
                    isFinalFaceLocked = uiState.isFinalFaceLocked,
                    lockedFinalFace = uiState.activeRollResult
                )
            }
        }
    }
}

@Composable
fun SnakesHumanDicePanel(
    human: SnakesPlayerState,
    gameState: SnakesGameState,
    uiState: SnakesUiState,
    canHumanRoll: Boolean,
    compactMode: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val humanPalette = human.color.palette()
    val humanAccent = humanPalette.uiAccent(themeColors.isDark)
    val isHumanTurn = gameState.currentPlayer.color == human.color
    val activePlayer = gameState.currentPlayer

    val containerColor by animateColorAsState(
        targetValue = if (isHumanTurn) {
            humanPalette.selectedTint(themeColors.isDark)
        } else {
            themeColors.cardSurface
        },
        animationSpec = tween(220),
        label = "snakes_human_panel_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHumanTurn) humanAccent else themeColors.cardBorder,
        animationSpec = tween(220),
        label = "snakes_human_panel_border"
    )

    val diceSize = if (compactMode) 56.dp else 64.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHumanTurn) 6.dp else 3.dp),
        border = BorderStroke(if (isHumanTurn) 2.dp else 1.2.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("snakes_hud_${human.color.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("snakes_human_dice_panel")
                .padding(horizontal = 14.dp, vertical = if (compactMode) 8.dp else 10.dp)
        ) {
            val displayedHumanDice = when {
                isHumanTurn && uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
                isHumanTurn && uiState.isDiceRolling -> uiState.rollingFacePreview
                else -> gameState.diceValue
            }
            Dice3DView(
                faceValue = displayedHumanDice,
                isRolling = isHumanTurn && uiState.isDiceRolling,
                canRoll = canHumanRoll,
                activeColor = human.color,
                onRollClick = onRollDice,
                size = diceSize,
                tag = "dice_button",
                rollId = if (isHumanTurn) uiState.rollId else 0L,
                isFinalFaceLocked = isHumanTurn && uiState.isFinalFaceLocked,
                lockedFinalFace = if (isHumanTurn) uiState.activeRollResult else null
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(humanPalette.light, humanPalette.base, humanPalette.dark)
                                )
                            )
                            .border(1.dp, humanPalette.dark.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = "Human",
                            tint = humanPalette.onBase,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${human.name} (${human.color.displayName})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = humanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = when {
                        gameState.winner != null -> "${activePlayer.name} Wins!"
                        !isHumanTurn -> "${activePlayer.name} Playing..."
                        uiState.isDiceRolling -> "Rolling Dice..."
                        gameState.turnPhase == SnakesTurnPhase.ANIMATING_MOVE -> "Moving Token..."
                        else -> "Your Turn!"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = themeColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val needExact = (100 - human.position).coerceAtLeast(0)
                val sqLabel = if (human.position == 0) "Start" else "#${human.position}/100"
                Text(
                    text = "Square $sqLabel • $needExact to go",
                    style = MaterialTheme.typography.labelSmall,
                    color = themeColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            LudoGameButton(
                onClick = onRollDice,
                enabled = canHumanRoll,
                containerColor = humanPalette.base,
                contentColor = humanPalette.onBase,
                borderColor = humanPalette.dark.copy(alpha = 0.75f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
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
                    text = if (isHumanTurn) "Roll" else "Wait",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
