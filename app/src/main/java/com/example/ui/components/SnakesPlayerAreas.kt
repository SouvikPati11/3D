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
 * Anchors the real human player ("You") at Bottom-Left and positions opponents cleanly
 * at the remaining corners around the Snakes & Ladders board:
 * - 2 players: Human Bottom-Left, Opponent Top-Right (diagonal duel).
 * - 3–4 players: Human ("You" / Red) Bottom-Left, Blue Top-Left, Green Top-Right, Yellow Bottom-Right.
 */
fun resolveSnakesCornerPlayers(gameState: SnakesGameState): ResolvedSnakesCorners {
    val human = gameState.players.firstOrNull { it.isHuman } ?: gameState.players.firstOrNull()
        ?: return ResolvedSnakesCorners()
    val opponents = gameState.players.filter { it.color != human.color }
    val clockwiseOrder = listOf(PlayerColor.RED, PlayerColor.BLUE, PlayerColor.GREEN, PlayerColor.YELLOW)
    val humanIdx = clockwiseOrder.indexOf(human.color).coerceAtLeast(0)

    var topLeft: SnakesPlayerState? = null
    var topRight: SnakesPlayerState? = null
    var bottomRight: SnakesPlayerState? = null

    if (opponents.size == 1) {
        topRight = opponents.first()
    } else {
        val sortedOpponents = opponents.sortedBy { opp ->
            val oppIdx = clockwiseOrder.indexOf(opp.color).coerceAtLeast(0)
            (oppIdx - humanIdx + 4) % 4
        }
        sortedOpponents.forEachIndexed { idx, opp ->
            when (idx) {
                0 -> topLeft = opp
                1 -> topRight = opp
                2 -> bottomRight = opp
            }
        }
    }

    return ResolvedSnakesCorners(
        topLeft = topLeft,
        topRight = topRight,
        bottomLeft = human,
        bottomRight = bottomRight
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

            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomEnd else Alignment.TopEnd,
                modifier = Modifier
                    .widthIn(max = rightMaxWidth)
                    .testTag(rightCornerTag)
            ) {
                if (rightPlayer != null) {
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
        Color.White
    }
    val targetBottomBg = if (isActiveTurn) {
        palette.base.copy(alpha = if (themeColors.isDark) 0.24f else 0.14f)
    } else {
        themeColors.cardSurface
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "snakes_opponent_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "snakes_opponent_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = if (isActiveTurn) uiAccent else palette.base.copy(alpha = if (themeColors.isDark) 0.42f else 0.30f),
        animationSpec = tween(220),
        label = "snakes_opponent_card_border"
    )

    val diceSize = if (compact) 44.dp else 50.dp
    val displayedOpponentDice = when {
        isActiveTurn && uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
        isActiveTurn && uiState.isDiceRolling -> uiState.rollingFacePreview
        else -> uiState.playerDiceValues[bot.color] ?: gameState.diceValue
    }

    val statusLabel = when {
        !isActiveTurn -> "Wait"
        gameState.winner == bot.color -> "Won!"
        uiState.isDiceRolling -> "Roll"
        gameState.turnPhase == SnakesTurnPhase.ANIMATING_MOVE -> "Move"
        else -> "Turn"
    }

    Box(
        modifier = modifier
            .drawBehind {
                if (isActiveTurn) {
                    val glowPad = 4.dp.toPx()
                    drawRoundRect(
                        color = uiAccent.copy(alpha = 0.24f),
                        topLeft = Offset(-glowPad, -glowPad),
                        size = Size(size.width + glowPad * 2f, size.height + glowPad * 2f),
                        cornerRadius = CornerRadius(22.dp.toPx())
                    )
                    drawRoundRect(
                        color = GoldAccent.copy(alpha = 0.34f),
                        topLeft = Offset(-glowPad * 0.45f, -glowPad * 0.45f),
                        size = Size(size.width + glowPad * 0.9f, size.height + glowPad * 0.9f),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            .testTag("snakes_hud_${bot.color.name.lowercase()}")
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isActiveTurn) 8.dp else 4.dp),
            border = BorderStroke(if (isActiveTurn) 2.2.dp else 1.25.dp, borderColor),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                    .testTag("snakes_computer_area_${bot.color.name.lowercase()}")
                    .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 5.dp else 6.dp)
            ) {
                Column(
                    horizontalAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) {
                        Alignment.Start
                    } else {
                        Alignment.End
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(palette.light, palette.base, palette.dark)
                                    )
                                )
                                .border(1.dp, palette.dark.copy(alpha = 0.72f), CircleShape)
                        )
                        Text(
                            text = bot.color.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActiveTurn) FontWeight.ExtraBold else FontWeight.Bold
                            ),
                            color = if (isActiveTurn) uiAccent else themeColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(if (compact) 3.dp else 4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (horizontalSide == BoardHorizontalSide.LEFT) {
                            Dice3DView(
                                faceValue = displayedOpponentDice,
                                isRolling = isActiveTurn && uiState.isDiceRolling,
                                canRoll = false,
                                activeColor = bot.color,
                                onRollClick = {},
                                size = diceSize,
                                tag = "snakes_computer_dice_${bot.color.name.lowercase()}",
                                rollId = if (isActiveTurn) uiState.rollId else 0L,
                                isFinalFaceLocked = isActiveTurn && uiState.isFinalFaceLocked,
                                lockedFinalFace = if (isActiveTurn) uiState.activeRollResult else null
                            )
                            SnakesOpponentBadgeColumn(
                                position = bot.position,
                                statusLabel = statusLabel,
                                isActiveTurn = isActiveTurn,
                                uiAccent = uiAccent,
                                borderColor = borderColor,
                                alignEnd = false
                            )
                        } else {
                            SnakesOpponentBadgeColumn(
                                position = bot.position,
                                statusLabel = statusLabel,
                                isActiveTurn = isActiveTurn,
                                uiAccent = uiAccent,
                                borderColor = borderColor,
                                alignEnd = true
                            )
                            Dice3DView(
                                faceValue = displayedOpponentDice,
                                isRolling = isActiveTurn && uiState.isDiceRolling,
                                canRoll = false,
                                activeColor = bot.color,
                                onRollClick = {},
                                size = diceSize,
                                tag = "snakes_computer_dice_${bot.color.name.lowercase()}",
                                rollId = if (isActiveTurn) uiState.rollId else 0L,
                                isFinalFaceLocked = isActiveTurn && uiState.isFinalFaceLocked,
                                lockedFinalFace = if (isActiveTurn) uiState.activeRollResult else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnakesOpponentBadgeColumn(
    position: Int,
    statusLabel: String,
    isActiveTurn: Boolean,
    uiAccent: Color,
    borderColor: Color,
    alignEnd: Boolean
) {
    val themeColors = LudoTheme.colors
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = themeColors.cardSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.65f))
        ) {
            Text(
                text = if (position == 0) "Start" else "#$position",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (isActiveTurn) uiAccent else themeColors.accentText,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isActiveTurn) FontWeight.ExtraBold else FontWeight.SemiBold
            ),
            color = if (isActiveTurn) uiAccent else themeColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        Color.White
    }
    val targetBottomBg = if (isHumanTurn) {
        humanPalette.base.copy(alpha = if (themeColors.isDark) 0.26f else 0.15f)
    } else {
        themeColors.cardSurface
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "snakes_human_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "snakes_human_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = when {
            isDecisionActive -> GoldAccent
            isHumanTurn -> humanAccent
            else -> humanPalette.base.copy(alpha = if (themeColors.isDark) 0.45f else 0.34f)
        },
        animationSpec = tween(220),
        label = "snakes_human_panel_border"
    )

    val diceSize = if (compactMode) 46.dp else 52.dp
    val ringSize = diceSize + 14.dp
    val secsLeft = if (isDecisionActive) {
        ceil(uiState.decisionRemainingMs / 1000.0).toInt().coerceIn(1, 3)
    } else {
        0
    }
    val sqLabel = if (human.position == 0) "Start" else "#${human.position}"

    Box(
        modifier = modifier
            .drawBehind {
                if (isHumanTurn) {
                    val glowColor = if (isDecisionActive) GoldAccent else humanAccent
                    val glowPad = 4.dp.toPx()
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.26f),
                        topLeft = Offset(-glowPad, -glowPad),
                        size = Size(size.width + glowPad * 2f, size.height + glowPad * 2f),
                        cornerRadius = CornerRadius(22.dp.toPx())
                    )
                    drawRoundRect(
                        color = GoldAccent.copy(alpha = if (isDecisionActive) 0.65f else 0.36f),
                        topLeft = Offset(-glowPad * 0.45f, -glowPad * 0.45f),
                        size = Size(size.width + glowPad * 0.9f, size.height + glowPad * 0.9f),
                        cornerRadius = CornerRadius(20.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            .testTag("snakes_hud_${human.color.name.lowercase()}")
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isHumanTurn) 9.dp else 4.dp),
            border = BorderStroke(if (isHumanTurn) 2.2.dp else 1.25.dp, borderColor),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent)
        ) {
            Box(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
                    .testTag("snakes_human_dice_panel")
                    .padding(horizontal = if (compactMode) 7.dp else 9.dp, vertical = if (compactMode) 4.dp else 6.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    // Compact human identity header + square badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.dp)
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
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = "${human.name} • ${human.color.displayName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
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

                    Spacer(modifier = Modifier.height(if (compactMode) 2.dp else 3.dp))

                    // Snug Dice + Countdown Ring + Yellow Arrow + Action button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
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

                            val displayedHumanDice = when {
                                isHumanTurn && uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
                                isHumanTurn && uiState.isDiceRolling -> uiState.rollingFacePreview
                                else -> uiState.playerDiceValues[human.color] ?: gameState.diceValue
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
                        }

                        if (canHumanRoll) {
                            Yellow3DTurnArrow(
                                visible = true,
                                direction = ArrowDirection.LEFT,
                                arrowSize = if (compactMode) 18.dp else 22.dp,
                                tag = "human_turn_arrow"
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (isDecisionActive) {
                                LudoGameButton(
                                    onClick = onConfirmMove,
                                    enabled = true,
                                    containerColor = GoldAccent,
                                    contentColor = Color(0xFF2B1A00),
                                    borderColor = Color(0xFFA66E00),
                                    minHeight = 48.dp,
                                    contentPadding = PaddingValues(
                                        horizontal = if (compactMode) 8.dp else 12.dp,
                                        vertical = 6.dp
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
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
                                        vertical = 6.dp
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("roll_dice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Casino,
                                        contentDescription = "Roll dice",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = if (isHumanTurn) "Roll" else "Wait",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                                if (uiState.isDiceRolling && isHumanTurn) {
                                    Text(
                                        text = "Rolling...",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = humanAccent,
                                        maxLines = 1
                                    )
                                } else if (gameState.turnPhase == SnakesTurnPhase.ANIMATING_MOVE && isHumanTurn) {
                                    Text(
                                        text = "Moving...",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = humanAccent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
