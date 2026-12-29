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

data class ResolvedBoardCorners(
    val topLeft: PlayerColor? = null,
    val topRight: PlayerColor? = null,
    val bottomLeft: PlayerColor? = null,
    val bottomRight: PlayerColor? = null
) {
    fun colorAt(vertical: BoardVerticalSide, horizontal: BoardHorizontalSide): PlayerColor? =
        when (vertical) {
            BoardVerticalSide.TOP -> if (horizontal == BoardHorizontalSide.LEFT) topLeft else topRight
            BoardVerticalSide.BOTTOM -> if (horizontal == BoardHorizontalSide.LEFT) bottomLeft else bottomRight
        }
}

/**
 * Maps each Ludo color to its configured Dice Display Area corner around the board:
 * - Red (You / default human): Bottom-Left
 * - Blue: Top-Left
 * - Green: Top-Right
 * - Yellow: Bottom-Right
 */
fun PlayerColor.boardQuadrant(): BoardQuadrantPosition = when (this) {
    PlayerColor.RED -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Bottom-Left"
    )
    PlayerColor.BLUE -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Top-Left"
    )
    PlayerColor.GREEN -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Top-Right"
    )
    PlayerColor.YELLOW -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Bottom-Right"
    )
}

private val CLOCKWISE_COLOR_ORDER = listOf(
    PlayerColor.RED,
    PlayerColor.BLUE,
    PlayerColor.GREEN,
    PlayerColor.YELLOW
)

/**
 * Resolves the 4 independent corner Dice Display Areas around the board.
 *
 * - 4-player Local Multiplayer (and 3-player by color slot): Red Bottom-Left, Blue Top-Left,
 *   Green Top-Right, Yellow Bottom-Right.
 * - 2-player matches: places the opponent diagonally opposite at Top-Right.
 * - Computer Ludo: ALWAYS anchors the real human player ("You") at Bottom-Left, and maps the
 *   remaining opponents clockwise (`RED -> BLUE -> GREEN -> YELLOW`) so when Human is Red,
 *   all 4 corners match the exact requested layout: Blue TL, Green TR, Red BL, Yellow BR.
 */
fun resolveLudoCornerColors(
    gameState: LudoGameState,
    isLocalMultiplayer: Boolean
): ResolvedBoardCorners {
    val present = gameState.players.map { it.color }.toSet()
    if (isLocalMultiplayer) {
        if (gameState.players.size == 2) {
            val first = gameState.players.firstOrNull()?.color
            val second = gameState.players.getOrNull(1)?.color
            return ResolvedBoardCorners(
                topRight = second,
                bottomLeft = first
            )
        }
        return ResolvedBoardCorners(
            topLeft = PlayerColor.BLUE.takeIf { it in present },
            topRight = PlayerColor.GREEN.takeIf { it in present },
            bottomLeft = PlayerColor.RED.takeIf { it in present },
            bottomRight = PlayerColor.YELLOW.takeIf { it in present }
        )
    }

    val human = gameState.players.firstOrNull { it.isHuman } ?: gameState.players.firstOrNull()
        ?: return ResolvedBoardCorners()
    val humanIdx = CLOCKWISE_COLOR_ORDER.indexOf(human.color).coerceAtLeast(0)

    var topLeft: PlayerColor? = null
    var topRight: PlayerColor? = null
    var bottomRight: PlayerColor? = null

    val opponents = gameState.players.filter { it.color != human.color }
    if (opponents.size == 1) {
        topRight = opponents.first().color
    } else {
        opponents.forEach { opponent ->
            val oppIdx = CLOCKWISE_COLOR_ORDER.indexOf(opponent.color).coerceAtLeast(0)
            val offset = (oppIdx - humanIdx + 4) % 4
            when (offset) {
                1 -> topLeft = opponent.color
                2 -> topRight = opponent.color
                3 -> bottomRight = opponent.color
            }
        }
    }

    return ResolvedBoardCorners(
        topLeft = topLeft,
        topRight = topRight,
        bottomLeft = human.color,
        bottomRight = bottomRight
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
    val corners = resolveLudoCornerColors(gameState, isLocalMultiplayer = true)
    val leftColor = corners.colorAt(slotSide, BoardHorizontalSide.LEFT)
    val rightColor = corners.colorAt(slotSide, BoardHorizontalSide.RIGHT)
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
                    if (topColor != null) it.testTag("local_dice_corner_${topColor.name.lowercase()}") else it
                }
        ) {
            if (topPlayer != null) {
                val isActive = activePlayer.color == topPlayer.color
                CornerDiceDisplayCard(
                    player = topPlayer,
                    isActive = isActive,
                    isLocalMultiplayer = true,
                    horizontalSide = horizontalSide,
                    gameState = gameState,
                    uiState = uiState,
                    canRoll = canHumanRoll && isActive,
                    onRollDice = onRollDice,
                    compactMode = true,
                    modifier = Modifier.widthIn(min = 128.dp, max = 186.dp)
                )
            }
        }

        Box(
            contentAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.BottomEnd else Alignment.BottomStart,
            modifier = Modifier
                .let {
                    if (bottomColor != null) it.testTag("local_dice_corner_${bottomColor.name.lowercase()}") else it
                }
        ) {
            if (bottomPlayer != null) {
                val isActive = activePlayer.color == bottomPlayer.color
                CornerDiceDisplayCard(
                    player = bottomPlayer,
                    isActive = isActive,
                    isLocalMultiplayer = true,
                    horizontalSide = horizontalSide,
                    gameState = gameState,
                    uiState = uiState,
                    canRoll = canHumanRoll && isActive,
                    onRollDice = onRollDice,
                    compactMode = true,
                    modifier = Modifier.widthIn(min = 128.dp, max = 186.dp)
                )
            }
        }
    }
}

/**
 * Shared corner pair row that anchors two independent compact Dice Display Areas at opposite
 * corners of the board (Top-Left/Top-Right or Bottom-Left/Bottom-Right) with open space
 * between them so players never appear grouped together in a single row.
 */
@Composable
internal fun CornerDicePairRow(
    slotSide: BoardVerticalSide,
    leftColor: PlayerColor?,
    rightColor: PlayerColor?,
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
    val leftPlayer = leftColor?.let { c -> gameState.players.firstOrNull { it.color == c } }
    val rightPlayer = rightColor?.let { c -> gameState.players.firstOrNull { it.color == c } }

    val leftCornerTag = if (slotSide == BoardVerticalSide.TOP) "corner_slot_top_left" else "corner_slot_bottom_left"
    val rightCornerTag = if (slotSide == BoardVerticalSide.TOP) "corner_slot_top_right" else "corner_slot_bottom_right"

    BoxWithConstraints(
        contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomCenter else Alignment.TopCenter,
        modifier = modifier
            .fillMaxWidth()
            .let { if (slotHeight > 0.dp) it.defaultMinSize(minHeight = slotHeight) else it }
            .testTag(rowTag)
    ) {
        val cornerMaxWidth = (maxWidth * 0.48f).coerceIn(144.dp, 196.dp)
        val useCompactCard = compactMode || maxWidth < 380.dp

        Row(
            verticalAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.Bottom else Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomStart else Alignment.TopStart,
                modifier = Modifier
                    .widthIn(min = 112.dp, max = cornerMaxWidth)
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
                        modifier = Modifier.wrapContentWidth(Alignment.Start)
                    )
                }
            }

            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomEnd else Alignment.TopEnd,
                modifier = Modifier
                    .widthIn(min = 112.dp, max = cornerMaxWidth)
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
                        modifier = Modifier.wrapContentWidth(Alignment.End)
                    )
                }
            }
        }
    }
}

/**
 * Independent, compact, high-depth corner Dice Display Area used around the Ludo board:
 * - Human ("You") anchored at Bottom-Left in Computer Ludo (and Red at Bottom-Left in Local).
 * - Remaining players anchored cleanly at Top-Left, Top-Right, and Bottom-Right.
 *
 * Features larger prominent 3D dice, layered gradient depth, subtle active-turn glow halo,
 * beveled border, animated Yellow3DTurnArrow indicator, and accessible 48.dp touch targets.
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
    val showRollControl = isLocalMultiplayer || player.isHuman

    val targetTopBg = if (isActive) {
        palette.selectedTint(themeColors.isDark)
    } else if (themeColors.isDark) {
        themeColors.cardElevated
    } else {
        Color.White
    }
    val targetBottomBg = if (isActive) {
        palette.base.copy(alpha = if (themeColors.isDark) 0.24f else 0.14f)
    } else {
        themeColors.cardSurface
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "corner_dice_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "corner_dice_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = if (isActive) uiAccent else palette.base.copy(alpha = if (themeColors.isDark) 0.42f else 0.30f),
        animationSpec = tween(220),
        label = "corner_dice_card_border"
    )

    val isThisDiceRolling = isActive && uiState.isDiceRolling
    val displayedFace = when {
        isActive && uiState.isFinalFaceLocked && uiState.activeRollResult != null -> uiState.activeRollResult
        isThisDiceRolling -> uiState.rollingFacePreview
        else -> uiState.playerDiceValues[player.color] ?: gameState.diceValue
    }

    val diceSize = when {
        showRollControl && compactMode -> 48.dp
        showRollControl -> 54.dp
        compactMode -> 46.dp
        else -> 52.dp
    }
    val arrowSize = if (compactMode) 19.dp else 23.dp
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

    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .alpha(if (isActive || !player.hasWon) 1f else 0.72f)
            .drawBehind {
                if (isActive) {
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
            .testTag("dice_area_${player.color.name.lowercase()}")
    ) {
        Card(
            shape = cardShape,
            elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 8.dp else 4.dp),
            border = BorderStroke(if (isActive) 2.2.dp else 1.25.dp, borderColor),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .let { if (isActive) it.testTag(activePanelTag) else it }
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(topBg, bottomBg)
                        )
                    )
                    .padding(horizontal = if (compactMode) 7.dp else 9.dp, vertical = if (compactMode) 5.dp else 6.dp)
            ) {
                Column(
                    horizontalAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) {
                        Alignment.Start
                    } else {
                        Alignment.End
                    }
                ) {
                    // Compact player identity header + inline status pill when needed (no Bot labels)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (player.isHuman && !isLocalMultiplayer) 16.dp else 11.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(palette.light, palette.base, palette.dark)
                                    )
                                )
                                .border(1.dp, palette.dark.copy(alpha = 0.72f), CircleShape)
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
                        if (showRollControl && (!canRoll || (isActive && gameState.consecutiveSixes > 0))) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium
                                ),
                                color = if (player.hasWon) GoldAccent else if (isActive) uiAccent else themeColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (isActive) Modifier.testTag("active_panel_turn_title") else Modifier
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 4.dp))

                    // Snug Dice + Arrow + Roll/Status row (zero wasted middle gap)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                isBonus = isActive && gameState.consecutiveSixes > 0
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
                                isBonus = isActive && gameState.consecutiveSixes > 0
                            )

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
    uiAccent: Color,
    statusText: String,
    hasWon: Boolean,
    onRollDice: () -> Unit,
    rollButtonTag: String,
    compactMode: Boolean,
    isBonus: Boolean
) {
    val themeColors = LudoTheme.colors
    if (showRollControl) {
        LudoGameButton(
            onClick = { if (canRoll) onRollDice() },
            enabled = canRoll,
            containerColor = palette.base,
            contentColor = palette.onBase,
            borderColor = palette.dark.copy(alpha = 0.85f),
            minHeight = 48.dp,
            contentPadding = PaddingValues(
                horizontal = if (compactMode) 6.dp else 10.dp,
                vertical = 6.dp
            ),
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
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isActive) uiAccent.copy(alpha = if (themeColors.isDark) 0.22f else 0.12f)
                    else themeColors.cardSurface.copy(alpha = 0.65f)
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) uiAccent.copy(alpha = 0.55f) else themeColors.cardBorder.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (hasWon) GoldAccent else if (isActive) uiAccent else themeColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
