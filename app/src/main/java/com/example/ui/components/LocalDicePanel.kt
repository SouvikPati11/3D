package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TurnPhase
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.MatchUiState

enum class BoardVerticalSide { TOP, BOTTOM }
enum class BoardHorizontalSide { LEFT, RIGHT }

data class BoardQuadrantPosition(
    val verticalSide: BoardVerticalSide,
    val horizontalSide: BoardHorizontalSide,
    val quadrantLabel: String
)

/**
 * Maps each Ludo color to its assigned corner Dice Display Area around the board:
 * - Red: Top-Left
 * - Green: Top-Right
 * - Blue: Bottom-Left
 * - Yellow: Bottom-Right
 */
fun PlayerColor.boardQuadrant(): BoardQuadrantPosition = when (this) {
    PlayerColor.RED -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Top-Left"
    )
    PlayerColor.GREEN -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Top-Right"
    )
    PlayerColor.BLUE -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Bottom-Left"
    )
    PlayerColor.YELLOW -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Bottom-Right"
    )
}

@Composable
fun LocalSideDiceSlot(
    slotSide: BoardVerticalSide,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    slotHeight: Dp,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val leftColor = if (slotSide == BoardVerticalSide.TOP) PlayerColor.RED else PlayerColor.BLUE
    val rightColor = if (slotSide == BoardVerticalSide.TOP) PlayerColor.GREEN else PlayerColor.YELLOW
    val slotTag = if (slotSide == BoardVerticalSide.TOP) "local_dice_slot_top" else "local_dice_slot_bottom"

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
        isLocalMultiplayer = true,
        rowTag = slotTag,
        modifier = modifier
    )
}

@Composable
fun LocalLandscapeCornerPane(
    topColor: PlayerColor,
    bottomColor: PlayerColor,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    val topPlayer = gameState.players.firstOrNull { it.color == topColor }
    val bottomPlayer = gameState.players.firstOrNull { it.color == bottomColor }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxHeight()
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("local_dice_corner_${topColor.name.lowercase()}")
        ) {
            if (topPlayer != null) {
                val isActive = activePlayer.color == topColor
                CornerDiceDisplayCard(
                    player = topPlayer,
                    isActive = isActive,
                    isLocalMultiplayer = true,
                    horizontalSide = topColor.boardQuadrant().horizontalSide,
                    gameState = gameState,
                    uiState = uiState,
                    canRoll = canHumanRoll && isActive,
                    onRollDice = onRollDice,
                    compactMode = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("local_dice_corner_${bottomColor.name.lowercase()}")
        ) {
            if (bottomPlayer != null) {
                val isActive = activePlayer.color == bottomColor
                CornerDiceDisplayCard(
                    player = bottomPlayer,
                    isActive = isActive,
                    isLocalMultiplayer = true,
                    horizontalSide = bottomColor.boardQuadrant().horizontalSide,
                    gameState = gameState,
                    uiState = uiState,
                    canRoll = canHumanRoll && isActive,
                    onRollDice = onRollDice,
                    compactMode = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Shared corner pair row that anchors two independent Dice Display Areas at opposite
 * corners of the board (Top-Left/Top-Right or Bottom-Left/Bottom-Right) with open
 * space between them so players never appear grouped together in a single row.
 */
@Composable
internal fun CornerDicePairRow(
    slotSide: BoardVerticalSide,
    leftColor: PlayerColor,
    rightColor: PlayerColor,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canHumanRoll: Boolean,
    onRollDice: () -> Unit,
    slotHeight: Dp,
    compactMode: Boolean,
    isLocalMultiplayer: Boolean,
    rowTag: String,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    val leftPlayer = gameState.players.firstOrNull { it.color == leftColor }
    val rightPlayer = gameState.players.firstOrNull { it.color == rightColor }

    val leftCornerTag = if (slotSide == BoardVerticalSide.TOP) "corner_slot_top_left" else "corner_slot_bottom_left"
    val rightCornerTag = if (slotSide == BoardVerticalSide.TOP) "corner_slot_top_right" else "corner_slot_bottom_right"

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .testTag(rowTag)
    ) {
        val cornerMaxWidth = (maxWidth * 0.45f).coerceIn(132.dp, 188.dp)
        val useCompactCard = compactMode || maxWidth < 390.dp

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomStart else Alignment.TopStart,
                modifier = Modifier
                    .widthIn(min = 128.dp, max = cornerMaxWidth)
                    .fillMaxHeight()
                    .testTag(leftCornerTag)
            ) {
                if (leftPlayer != null) {
                    val isActive = activePlayer.color == leftPlayer.color
                    CornerDiceDisplayCard(
                        player = leftPlayer,
                        isActive = isActive,
                        isLocalMultiplayer = isLocalMultiplayer,
                        horizontalSide = BoardHorizontalSide.LEFT,
                        gameState = gameState,
                        uiState = uiState,
                        canRoll = canHumanRoll && isActive,
                        onRollDice = onRollDice,
                        compactMode = useCompactCard,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomEnd else Alignment.TopEnd,
                modifier = Modifier
                    .widthIn(min = 128.dp, max = cornerMaxWidth)
                    .fillMaxHeight()
                    .testTag(rightCornerTag)
            ) {
                if (rightPlayer != null) {
                    val isActive = activePlayer.color == rightPlayer.color
                    CornerDiceDisplayCard(
                        player = rightPlayer,
                        isActive = isActive,
                        isLocalMultiplayer = isLocalMultiplayer,
                        horizontalSide = BoardHorizontalSide.RIGHT,
                        gameState = gameState,
                        uiState = uiState,
                        canRoll = canHumanRoll && isActive,
                        onRollDice = onRollDice,
                        compactMode = useCompactCard,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Independent corner Dice Display Area used for all 4 Ludo corners:
 * - Red: Top-Left
 * - Green: Top-Right
 * - Blue: Bottom-Left
 * - Yellow: Bottom-Right
 *
 * Preserves continuous one-direction Dice3DView spin, final-face locking,
 * conditional Yellow3DTurnArrow indicator, and accessible 48.dp touch targets.
 */
@Composable
fun CornerDiceDisplayCard(
    player: PlayerState,
    isActive: Boolean,
    isLocalMultiplayer: Boolean,
    horizontalSide: BoardHorizontalSide,
    gameState: LudoGameState,
    uiState: MatchUiState,
    canRoll: Boolean,
    onRollDice: () -> Unit,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val palette = player.color.palette()
    val uiAccent = palette.uiAccent(themeColors.isDark)

    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            palette.selectedTint(themeColors.isDark)
        } else {
            themeColors.cardSurface.copy(alpha = 0.90f)
        },
        animationSpec = tween(220),
        label = "corner_dice_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) uiAccent else themeColors.cardBorder,
        animationSpec = tween(220),
        label = "corner_dice_card_border"
    )

    val isThisDiceRolling = isActive && uiState.isDiceRolling
    val displayedFace = when {
        isActive && uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
        isThisDiceRolling -> uiState.rollingFacePreview
        else -> uiState.playerDiceValues[player.color] ?: gameState.diceValue
    }

    val diceSize = if (compactMode) 44.dp else 50.dp
    val arrowSize = if (compactMode) 18.dp else 22.dp
    val activePanelTag = if (isLocalMultiplayer) "local_active_dice_panel" else "computer_active_dice_panel"

    val diceTag = if (isLocalMultiplayer) {
        if (isActive) "dice_button" else "dice_${player.color.name.lowercase()}"
    } else {
        if (player.isHuman) "dice_button" else "dice_${player.color.name.lowercase()}"
    }

    val rollButtonTag = if (isLocalMultiplayer) {
        if (isActive) "roll_dice_button" else "roll_dice_button_${player.color.name.lowercase()}"
    } else {
        if (player.isHuman) "roll_dice_button" else "roll_dice_button_${player.color.name.lowercase()}"
    }

    val headerLabel = when {
        isLocalMultiplayer -> player.name
        player.isHuman -> "You • ${player.color.displayName}"
        else -> player.color.displayName
    }

    val statusText = when {
        gameState.winner != null && gameState.winner == player.color -> "Winner!"
        player.hasWon -> "Done"
        !isActive -> "Wait"
        isThisDiceRolling -> "Rolling..."
        gameState.turnPhase == TurnPhase.ANIMATING_MOVE -> "Moving..."
        gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION -> "Pick a Token"
        gameState.consecutiveSixes > 0 -> "Bonus Roll!"
        player.isHuman -> "Your Turn!"
        else -> "Playing..."
    }

    val showRollControl = isLocalMultiplayer || player.isHuman

    Box(
        modifier = modifier
            .alpha(if (isActive || !player.hasWon) 1f else 0.72f)
            .testTag("dice_area_${player.color.name.lowercase()}")
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 6.dp else 2.dp),
            border = BorderStroke(if (isActive) 2.2.dp else 1.dp, borderColor),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            modifier = Modifier
                .fillMaxWidth()
                .let { if (isActive) it.testTag(activePanelTag) else it }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (compactMode) 7.dp else 9.dp, vertical = if (compactMode) 5.dp else 7.dp)
            ) {
                // Header: Player color dot + concise label (no Bot labels)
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
                                .size(if (player.isHuman && !isLocalMultiplayer) 15.dp else 11.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(palette.light, palette.base, palette.dark)
                                    )
                                )
                                .border(1.dp, palette.dark.copy(alpha = 0.65f), CircleShape)
                                .let { if (isActive) it.testTag("active_panel_color_indicator") else it }
                        ) {
                            if (player.isHuman && !isLocalMultiplayer) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "You",
                                    tint = palette.onBase,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold
                            ),
                            color = if (isActive) uiAccent else themeColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (isActive) Modifier.testTag("active_panel_color_turn_label") else Modifier
                        )
                    }

                    if (showRollControl && (!canRoll || (isActive && gameState.consecutiveSixes > 0))) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (player.hasWon) GoldAccent else if (isActive) uiAccent else themeColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (isActive) Modifier.testTag("active_panel_turn_title") else Modifier
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compactMode) 4.dp else 5.dp))

                // Body: Dice + conditional yellow 3D turn arrow + Roll trigger (mirrored per side)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (horizontalSide == BoardHorizontalSide.LEFT) {
                        DiceWithOptionalArrow(
                            displayedFace = displayedFace,
                            isThisDiceRolling = isThisDiceRolling,
                            canRoll = canRoll,
                            color = player.color,
                            onRollDice = onRollDice,
                            diceSize = diceSize,
                            diceTag = diceTag,
                            rollId = if (isActive) uiState.rollId else 0L,
                            isFinalFaceLocked = isActive && uiState.isFinalFaceLocked,
                            lockedFinalFace = if (isActive) uiState.activeRollResult else null,
                            arrowOnRight = true,
                            arrowSize = arrowSize
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        CornerActionOrStatus(
                            showRollControl = showRollControl,
                            canRoll = canRoll,
                            isActive = isActive,
                            palette = palette,
                            uiAccent = uiAccent,
                            statusText = statusText,
                            hasWon = player.hasWon,
                            onRollDice = onRollDice,
                            rollButtonTag = rollButtonTag,
                            compactMode = compactMode,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        CornerActionOrStatus(
                            showRollControl = showRollControl,
                            canRoll = canRoll,
                            isActive = isActive,
                            palette = palette,
                            uiAccent = uiAccent,
                            statusText = statusText,
                            hasWon = player.hasWon,
                            onRollDice = onRollDice,
                            rollButtonTag = rollButtonTag,
                            compactMode = compactMode,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        DiceWithOptionalArrow(
                            displayedFace = displayedFace,
                            isThisDiceRolling = isThisDiceRolling,
                            canRoll = canRoll,
                            color = player.color,
                            onRollDice = onRollDice,
                            diceSize = diceSize,
                            diceTag = diceTag,
                            rollId = if (isActive) uiState.rollId else 0L,
                            isFinalFaceLocked = isActive && uiState.isFinalFaceLocked,
                            lockedFinalFace = if (isActive) uiState.activeRollResult else null,
                            arrowOnRight = false,
                            arrowSize = arrowSize
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiceWithOptionalArrow(
    displayedFace: Int,
    isThisDiceRolling: Boolean,
    canRoll: Boolean,
    color: PlayerColor,
    onRollDice: () -> Unit,
    diceSize: Dp,
    diceTag: String,
    rollId: Long,
    isFinalFaceLocked: Boolean,
    lockedFinalFace: Int?,
    arrowOnRight: Boolean,
    arrowSize: Dp
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!arrowOnRight && canRoll) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.RIGHT,
                arrowSize = arrowSize,
                tag = "human_turn_arrow"
            )
            Spacer(modifier = Modifier.width(2.dp))
        }
        Dice3DView(
            faceValue = displayedFace,
            isRolling = isThisDiceRolling,
            canRoll = canRoll,
            activeColor = color,
            onRollClick = onRollDice,
            size = diceSize,
            tag = diceTag,
            rollId = rollId,
            isFinalFaceLocked = isFinalFaceLocked,
            lockedFinalFace = lockedFinalFace
        )
        if (arrowOnRight && canRoll) {
            Spacer(modifier = Modifier.width(2.dp))
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.LEFT,
                arrowSize = arrowSize,
                tag = "human_turn_arrow"
            )
        }
    }
}

@Composable
private fun CornerActionOrStatus(
    showRollControl: Boolean,
    canRoll: Boolean,
    isActive: Boolean,
    palette: PlayerPalette,
    uiAccent: androidx.compose.ui.graphics.Color,
    statusText: String,
    hasWon: Boolean,
    onRollDice: () -> Unit,
    rollButtonTag: String,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (showRollControl) {
            LudoGameButton(
                onClick = { if (canRoll) onRollDice() },
                enabled = canRoll,
                containerColor = palette.base,
                contentColor = palette.onBase,
                borderColor = palette.dark.copy(alpha = 0.8f),
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = if (compactMode) 6.dp else 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag(rollButtonTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.Casino,
                    contentDescription = "Roll dice",
                    modifier = Modifier.size(16.dp)
                )
                if (!compactMode) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Roll",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium
                    ),
                    color = if (hasWon) GoldAccent else if (isActive) uiAccent else themeColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
