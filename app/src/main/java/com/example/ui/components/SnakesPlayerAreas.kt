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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.game.SnakesGameState
import com.example.game.SnakesPlayerState
import com.example.game.SnakesTurnPhase
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SnakesUiState
import kotlin.math.ceil

data class ResolvedSnakesCorners(
    val topLeft: SnakesPlayerState? = null,
    val topRight: SnakesPlayerState? = null,
    val bottomLeft: SnakesPlayerState? = null,
    val bottomRight: SnakesPlayerState? = null
)

/**
 * Anchors the real human player ("You") at Bottom-Left and matches the exact four
 * player corners used by Ludo:
 * - 2 players: Human Bottom-Left, Opponent Top-Right (diagonal duel).
 * - 3–4 players: Green (Computer 1) Top-Left, Yellow (Computer 2) Top-Right,
 *                Blue (Computer 3) Bottom-Right, Red ("You") Bottom-Left.
 */
fun resolveSnakesCornerPlayers(gameState: SnakesGameState): ResolvedSnakesCorners {
    val byColor = gameState.players.associateBy { it.color }
    if (gameState.players.size == 2) {
        val human = gameState.players.firstOrNull { it.isHuman } ?: gameState.players.firstOrNull()
        val opp = gameState.players.firstOrNull { it.color != human?.color }
        return ResolvedSnakesCorners(
            topRight = opp,
            bottomLeft = human
        )
    }
    return ResolvedSnakesCorners(
        topLeft = byColor[PlayerColor.GREEN],
        topRight = byColor[PlayerColor.YELLOW],
        bottomLeft = byColor[PlayerColor.RED],
        bottomRight = byColor[PlayerColor.BLUE]
    )
}

@Composable
fun SnakesCornerPairRow(
    slotSide: BoardVerticalSide,
    leftPlayer: SnakesPlayerState?,
    rightPlayer: SnakesPlayerState?,
    gameState: SnakesGameState,
    uiState: SnakesUiState,
    canHumanRoll: Boolean,
    slotHeight: Dp,
    compactMode: Boolean,
    onRollDice: () -> Unit,
    onConfirmMove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftCornerTag = if (slotSide == BoardVerticalSide.TOP) {
        "snakes_corner_slot_top_left"
    } else {
        "snakes_corner_slot_bottom_left"
    }
    val rightCornerTag = if (slotSide == BoardVerticalSide.TOP) {
        "snakes_corner_slot_top_right"
    } else {
        "snakes_corner_slot_bottom_right"
    }
    val rowTag = if (slotSide == BoardVerticalSide.TOP) "snakes_corner_row_top" else "snakes_corner_row_bottom"

    BoxWithConstraints(
        contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomCenter else Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .let { if (slotHeight > 0.dp) it.defaultMinSize(minHeight = slotHeight) else it }
            .testTag(rowTag)
    ) {
        val leftMaxWidth = if (leftPlayer?.isHuman == true) {
            (maxWidth * 0.58f).coerceIn(168.dp, 248.dp)
        } else {
            (maxWidth * 0.45f).coerceIn(124.dp, 184.dp)
        }
        val rightMaxWidth = if (rightPlayer?.isHuman == true) {
            (maxWidth * 0.58f).coerceIn(168.dp, 248.dp)
        } else {
            (maxWidth * 0.42f).coerceIn(120.dp, 174.dp)
        }
        val useCompact = compactMode || maxWidth < 395.dp

        Row(
            verticalAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.Bottom else Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomStart else Alignment.TopStart,
                modifier = Modifier
                    .widthIn(max = leftMaxWidth)
                    .testTag(leftCornerTag)
            ) {
                if (leftPlayer != null) {
                    key(leftPlayer.color) {
                        if (leftPlayer.isHuman) {
                            SnakesHumanDicePanel(
                                human = leftPlayer,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                compactMode = useCompact,
                                onRollDice = onRollDice,
                                onConfirmMove = onConfirmMove,
                                modifier = Modifier.wrapContentWidth(Alignment.Start)
                            )
                        } else {
                            SnakesComputerPlayerAreaCard(
                                bot = leftPlayer,
                                isActiveTurn = gameState.currentPlayer.color == leftPlayer.color,
                                horizontalSide = BoardHorizontalSide.LEFT,
                                gameState = gameState,
                                uiState = uiState,
                                compact = useCompact,
                                modifier = Modifier.wrapContentWidth(Alignment.Start)
                            )
                        }
                    }
                }
            }

            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomEnd else Alignment.TopEnd,
                modifier = Modifier
                    .widthIn(max = rightMaxWidth)
                    .testTag(rightCornerTag)
            ) {
                if (rightPlayer != null) {
                    key(rightPlayer.color) {
                        if (rightPlayer.isHuman) {
                            SnakesHumanDicePanel(
                                human = rightPlayer,
                                gameState = gameState,
                                uiState = uiState,
                                canHumanRoll = canHumanRoll,
                                compactMode = useCompact,
                                onRollDice = onRollDice,
                                onConfirmMove = onConfirmMove,
                                modifier = Modifier.wrapContentWidth(Alignment.End)
                            )
                        } else {
                            SnakesComputerPlayerAreaCard(
                                bot = rightPlayer,
                                isActiveTurn = gameState.currentPlayer.color == rightPlayer.color,
                                horizontalSide = BoardHorizontalSide.RIGHT,
                                gameState = gameState,
                                uiState = uiState,
                                compact = useCompact,
                                modifier = Modifier.wrapContentWidth(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SnakesComputerPlayerAreaCard(
    bot: SnakesPlayerState,
    isActiveTurn: Boolean,
    horizontalSide: BoardHorizontalSide = BoardHorizontalSide.RIGHT,
    gameState: SnakesGameState,
    uiState: SnakesUiState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val palette = bot.color.palette()
    val uiAccent = palette.uiAccent(themeColors.isDark)

    val targetTopBg = if (isActiveTurn) {
        palette.selectedTint(themeColors.isDark)
    } else if (themeColors.isDark) {
        themeColors.cardElevated
    } else {
        palette.base.copy(alpha = 0.14f)
    }
    val targetBottomBg = if (isActiveTurn) {
        palette.base.copy(alpha = if (themeColors.isDark) 0.34f else 0.24f)
    } else if (themeColors.isDark) {
        themeColors.cardSurface
    } else {
        palette.dark.copy(alpha = 0.10f)
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "snakes_opponent_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "snakes_opponent_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = if (isActiveTurn) GoldAccent else palette.base.copy(alpha = if (themeColors.isDark) 0.48f else 0.42f),
        animationSpec = tween(220),
        label = "snakes_opponent_card_border"
    )

    val diceBoxSize = if (compact) 50.dp else 56.dp
    val diceSize = if (compact) 36.dp else 42.dp
    val cardWidth = if (compact) 118.dp else 134.dp
    val pinBadgeSize = if (compact) 34.dp else 40.dp
    val boxPadding = if (compact) 2.dp else 3.dp
    val arrowSize = if (compact) 19.dp else 23.dp
    val isRollOwnedByBot = uiState.activeRollOwnerColor == bot.color
    val isBotRolling = isActiveTurn && uiState.isDiceRolling && isRollOwnedByBot
    val isBotResultLocked = isActiveTurn &&
        uiState.isFinalFaceLocked &&
        isRollOwnedByBot &&
        uiState.activeRollResult != null
    val displayedOpponentDice = when {
        isBotResultLocked -> uiState.activeRollResult ?: 1
        isBotRolling -> uiState.rollingFacePreview
        else -> uiState.playerDiceValues[bot.color] ?: 1
    }
    val botLabel = when (bot.color) {
        PlayerColor.GREEN -> "Computer 1"
        PlayerColor.YELLOW -> "Computer 2"
        PlayerColor.BLUE -> "Computer 3"
        else -> bot.color.displayName
    }

    val showOpponentArrow = isActiveTurn &&
        !uiState.isDiceRolling &&
        gameState.turnPhase == SnakesTurnPhase.AWAITING_ROLL &&
        !gameState.isPaused &&
        gameState.winner == null

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.testTag("snakes_hud_${bot.color.name.lowercase()}")
    ) {
        if (horizontalSide == BoardHorizontalSide.RIGHT && showOpponentArrow) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.RIGHT,
                arrowSize = arrowSize,
                tag = "active_opponent_turn_arrow"
            )
        }

        Box(
            modifier = Modifier.drawBehind {
                if (isActiveTurn) {
                    val glowPad = 4.dp.toPx()
                    drawRoundRect(
                        color = GoldAccent.copy(alpha = 0.28f),
                        topLeft = Offset(-glowPad, -glowPad),
                        size = Size(size.width + glowPad * 2f, size.height + glowPad * 2f),
                        cornerRadius = CornerRadius(20.dp.toPx())
                    )
                    drawRoundRect(
                        color = uiAccent.copy(alpha = 0.30f),
                        topLeft = Offset(-glowPad * 0.45f, -glowPad * 0.45f),
                        size = Size(size.width + glowPad * 0.9f, size.height + glowPad * 0.9f),
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveTurn) 8.dp else 4.dp),
                border = BorderStroke(if (isActiveTurn) 2.2.dp else 1.3.dp, borderColor),
                colors = CardDefaults.cardColors(containerColor = if (themeColors.isDark) themeColors.cardSurface else Color.White),
                modifier = Modifier.width(cardWidth)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                        .testTag("snakes_computer_area_${bot.color.name.lowercase()}")
                        .padding(
                            horizontal = if (compact) 6.dp else 8.dp,
                            vertical = if (compact) 4.dp else 5.dp
                        )
                ) {
                    Column(
                        horizontalAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) {
                            Alignment.Start
                        } else {
                            Alignment.End
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(palette.light, palette.base, palette.dark)
                                        )
                                    )
                                    .border(1.dp, palette.dark.copy(alpha = 0.65f), CircleShape)
                            )
                            Text(
                                text = botLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isActiveTurn) FontWeight.ExtraBold else FontWeight.Bold
                                ),
                                color = if (isActiveTurn) uiAccent else themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = themeColors.cardSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = if (bot.position == 0) "Start" else "#${bot.position}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isActiveTurn) uiAccent else themeColors.accentText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (compact) 3.dp else 4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
                        ) {
                            if (horizontalSide == BoardHorizontalSide.LEFT) {
                                PlayerPinTokenBadge(
                                    color = bot.color,
                                    isActive = isActiveTurn,
                                    badgeSize = pinBadgeSize
                                )
                                BeveledDiceDisplayBox(
                                    palette = palette,
                                    isActive = isActiveTurn,
                                    boxPadding = boxPadding,
                                    boxSize = diceBoxSize
                                ) {
                                    Dice3DView(
                                        faceValue = displayedOpponentDice,
                                        isRolling = isBotRolling,
                                        canRoll = false,
                                        activeColor = bot.color,
                                        onRollClick = {},
                                        size = diceSize,
                                        tag = "snakes_computer_dice_${bot.color.name.lowercase()}",
                                        rollId = if (isRollOwnedByBot) uiState.rollId else 0L,
                                        isFinalFaceLocked = isBotResultLocked,
                                        lockedFinalFace = if (isBotResultLocked) uiState.activeRollResult else null
                                    )
                                }
                            } else {
                                BeveledDiceDisplayBox(
                                    palette = palette,
                                    isActive = isActiveTurn,
                                    boxPadding = boxPadding,
                                    boxSize = diceBoxSize
                                ) {
                                    Dice3DView(
                                        faceValue = displayedOpponentDice,
                                        isRolling = isBotRolling,
                                        canRoll = false,
                                        activeColor = bot.color,
                                        onRollClick = {},
                                        size = diceSize,
                                        tag = "snakes_computer_dice_${bot.color.name.lowercase()}",
                                        rollId = if (isRollOwnedByBot) uiState.rollId else 0L,
                                        isFinalFaceLocked = isBotResultLocked,
                                        lockedFinalFace = if (isBotResultLocked) uiState.activeRollResult else null
                                    )
                                }
                                PlayerPinTokenBadge(
                                    color = bot.color,
                                    isActive = isActiveTurn,
                                    badgeSize = pinBadgeSize
                                )
                            }
                        }
                    }
                }
            }
        }

        if (horizontalSide == BoardHorizontalSide.LEFT && showOpponentArrow) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.LEFT,
                arrowSize = arrowSize,
                tag = "active_opponent_turn_arrow"
            )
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
    onConfirmMove: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val humanPalette = human.color.palette()
    val humanAccent = humanPalette.uiAccent(themeColors.isDark)
    val isHumanTurn = gameState.currentPlayer.color == human.color
    val isDecisionActive = isHumanTurn &&
        uiState.isAwaitingMoveDecision &&
        uiState.isHumanDecisionActive &&
        gameState.turnPhase == SnakesTurnPhase.AWAITING_MOVE_DECISION &&
        !gameState.isPaused &&
        gameState.winner == null

    val targetTopBg = if (isHumanTurn) {
        humanPalette.selectedTint(themeColors.isDark)
    } else if (themeColors.isDark) {
        themeColors.cardElevated
    } else {
        humanPalette.base.copy(alpha = 0.14f)
    }
    val targetBottomBg = if (isHumanTurn) {
        humanPalette.base.copy(alpha = if (themeColors.isDark) 0.34f else 0.24f)
    } else if (themeColors.isDark) {
        themeColors.cardSurface
    } else {
        humanPalette.dark.copy(alpha = 0.10f)
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "snakes_human_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "snakes_human_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = when {
            isDecisionActive || isHumanTurn -> GoldAccent
            else -> humanPalette.base.copy(alpha = if (themeColors.isDark) 0.48f else 0.42f)
        },
        animationSpec = tween(220),
        label = "snakes_human_panel_border"
    )

    val diceBoxSize = if (compactMode) 50.dp else 56.dp
    val diceSize = if (compactMode) 36.dp else 42.dp
    val pinBadgeSize = if (compactMode) 34.dp else 40.dp
    val boxPadding = if (compactMode) 2.dp else 3.dp
    val ringSize = diceBoxSize + 10.dp
    val arrowSize = if (compactMode) 19.dp else 23.dp
    val secsLeft = if (isDecisionActive) {
        ceil(uiState.decisionRemainingMs / 1000.0).toInt().coerceIn(1, 3)
    } else {
        0
    }
    val sqLabel = if (human.position == 0) "Start" else "#${human.position}"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.testTag("snakes_hud_${human.color.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier.drawBehind {
                if (isHumanTurn) {
                    val glowPad = 4.dp.toPx()
                    drawRoundRect(
                        color = GoldAccent.copy(alpha = if (isDecisionActive) 0.42f else 0.28f),
                        topLeft = Offset(-glowPad, -glowPad),
                        size = Size(size.width + glowPad * 2f, size.height + glowPad * 2f),
                        cornerRadius = CornerRadius(20.dp.toPx())
                    )
                    drawRoundRect(
                        color = humanAccent.copy(alpha = if (isDecisionActive) 0.45f else 0.30f),
                        topLeft = Offset(-glowPad * 0.45f, -glowPad * 0.45f),
                        size = Size(size.width + glowPad * 0.9f, size.height + glowPad * 0.9f),
                        cornerRadius = CornerRadius(18.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isHumanTurn) 9.dp else 4.dp),
                border = BorderStroke(if (isHumanTurn) 2.2.dp else 1.3.dp, borderColor),
                colors = CardDefaults.cardColors(containerColor = if (themeColors.isDark) themeColors.cardSurface else Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                        .testTag("snakes_human_dice_panel")
                        .padding(
                            horizontal = if (compactMode) 6.dp else 8.dp,
                            vertical = if (compactMode) 4.dp else 5.dp
                        )
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        // Compact human identity header + square badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(humanPalette.light, humanPalette.base, humanPalette.dark)
                                        )
                                    )
                                    .border(1.dp, humanPalette.dark.copy(alpha = 0.72f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "You",
                                    tint = humanPalette.onBase,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                            Text(
                                text = "${human.name} • ${human.color.displayName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = humanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = themeColors.cardSurface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = sqLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isHumanTurn) humanAccent else themeColors.accentText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 4.dp))

                        // Reference-matched horizontal tray: [Pin] [CountdownRing + BeveledDiceDisplayBox]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 5.dp else 7.dp)
                        ) {
                            PlayerPinTokenBadge(
                                color = human.color,
                                isActive = isHumanTurn,
                                badgeSize = pinBadgeSize
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(ringSize)
                            ) {
                                DiceCountdownRing(
                                    isActive = isDecisionActive,
                                    rollId = uiState.decisionRollId,
                                    ringSize = ringSize,
                                    totalMs = uiState.decisionTotalMs,
                                    accentColor = GoldAccent,
                                    tag = "dice_countdown_ring"
                                )

                                val isRollOwnedByHuman = uiState.activeRollOwnerColor == human.color
                                val isHumanRolling = isHumanTurn && uiState.isDiceRolling && isRollOwnedByHuman
                                val isHumanResultLocked = isHumanTurn &&
                                    uiState.isFinalFaceLocked &&
                                    isRollOwnedByHuman &&
                                    uiState.activeRollResult != null
                                val displayedHumanDice = when {
                                    isHumanResultLocked -> uiState.activeRollResult ?: 1
                                    isHumanRolling -> uiState.rollingFacePreview
                                    else -> uiState.playerDiceValues[human.color] ?: 1
                                }
                                BeveledDiceDisplayBox(
                                    palette = humanPalette,
                                    isActive = isHumanTurn,
                                    boxPadding = boxPadding,
                                    boxSize = diceBoxSize
                                ) {
                                    Dice3DView(
                                        faceValue = displayedHumanDice,
                                        isRolling = isHumanRolling,
                                        canRoll = canHumanRoll,
                                        activeColor = human.color,
                                        onRollClick = onRollDice,
                                        size = diceSize,
                                        tag = "dice_button",
                                        rollId = if (isRollOwnedByHuman) uiState.rollId else 0L,
                                        isFinalFaceLocked = isHumanResultLocked,
                                        lockedFinalFace = if (isHumanResultLocked) uiState.activeRollResult else null
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 4.dp))

                        if (isDecisionActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LudoGameButton(
                                    onClick = onConfirmMove,
                                    enabled = true,
                                    containerColor = GoldAccent,
                                    contentColor = Color(0xFF2B1A00),
                                    borderColor = Color(0xFFA66E00),
                                    minHeight = 48.dp,
                                    contentPadding = PaddingValues(
                                        horizontal = if (compactMode) 8.dp else 10.dp,
                                        vertical = 4.dp
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                                        .testTag("snakes_confirm_move_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                        contentDescription = "Move token",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Move",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = "Tap Token (${secsLeft}s)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = humanAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            LudoGameButton(
                                onClick = onRollDice,
                                enabled = canHumanRoll,
                                containerColor = humanPalette.base,
                                contentColor = humanPalette.onBase,
                                borderColor = humanPalette.dark.copy(alpha = 0.85f),
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(
                                    horizontal = if (compactMode) 8.dp else 12.dp,
                                    vertical = 4.dp
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                                    .testTag("roll_dice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = "Roll dice",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when {
                                        uiState.isDiceRolling && isHumanTurn -> "Rolling"
                                        gameState.turnPhase == SnakesTurnPhase.ANIMATING_MOVE && isHumanTurn -> "Moving"
                                        isHumanTurn -> "Roll"
                                        else -> "Wait"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (canHumanRoll) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.LEFT,
                arrowSize = arrowSize,
                tag = "human_turn_arrow"
            )
        }
    }
}
