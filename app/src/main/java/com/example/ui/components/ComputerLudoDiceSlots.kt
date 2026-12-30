package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoGameState
import com.example.game.PlayerColor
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
    val corners = resolveLudoCornerColors(gameState, isLocalMultiplayer = false)
    val leftColor = corners.colorAt(slotSide, BoardHorizontalSide.LEFT)
    val rightColor = corners.colorAt(slotSide, BoardHorizontalSide.RIGHT)
    val slotTag = if (slotSide == BoardVerticalSide.TOP) {
        "computer_dice_slot_top"
    } else {
        "computer_dice_slot_bottom"
    }

    CornerDicePairRow(
        slotSide = slotSide,
        leftColor = leftColor,
        rightColor = rightColor,
        gameState = gameState,
        uiState = uiState,
        canHumanRoll = canHumanRoll,
        onRollDice = onRollDice,
        slotHeight = slotHeight,
        compactMode = compactMode,
        isLocalMultiplayer = false,
        rowTag = slotTag,
        modifier = modifier
    )
}

@Composable
fun ComputerLandscapeSidePane(
    topColor: PlayerColor?,
    bottomColor: PlayerColor?,
    horizontalSide: BoardHorizontalSide,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    val topPlayer = topColor?.let { c -> gameState.players.firstOrNull { it.color == c } }
    val bottomPlayer = bottomColor?.let { c -> gameState.players.firstOrNull { it.color == c } }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.End else Alignment.Start,
        modifier = modifier
    ) {
        Box(
            contentAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.TopEnd else Alignment.TopStart,
            modifier = Modifier
                .let {
                    if (topColor != null) it.testTag("computer_landscape_player_${topColor.name.lowercase()}") else it
                }
        ) {
            if (topPlayer != null) {
                key(topPlayer.color) {
                    val isActive = activePlayer.color == topPlayer.color
                    CornerDiceDisplayCard(
                        player = topPlayer,
                        isActive = isActive,
                        isLocalMultiplayer = false,
                        horizontalSide = horizontalSide,
                        gameState = gameState,
                        uiState = uiState,
                        canRoll = canHumanRoll && isActive && topPlayer.isHuman,
                        onRollDice = onRollDice,
                        compactMode = true,
                        modifier = Modifier.widthIn(min = 128.dp, max = 186.dp)
                    )
                }
            }
        }

        Box(
            contentAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.BottomEnd else Alignment.BottomStart,
            modifier = Modifier
                .let {
                    if (bottomColor != null) it.testTag("computer_landscape_player_${bottomColor.name.lowercase()}") else it
                }
        ) {
            if (bottomPlayer != null) {
                key(bottomPlayer.color) {
                    val isActive = activePlayer.color == bottomPlayer.color
                    CornerDiceDisplayCard(
                        player = bottomPlayer,
                        isActive = isActive,
                        isLocalMultiplayer = false,
                        horizontalSide = horizontalSide,
                        gameState = gameState,
                        uiState = uiState,
                        canRoll = canHumanRoll && isActive && bottomPlayer.isHuman,
                        onRollDice = onRollDice,
                        compactMode = true,
                        modifier = Modifier.widthIn(min = 128.dp, max = 186.dp)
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
