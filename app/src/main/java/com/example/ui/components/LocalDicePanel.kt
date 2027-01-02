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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
 * Resolves the board orientation from the match configuration so the human player's
 * selected color (or Player 1 in Local Multiplayer) always sits at the Bottom-Left corner.
 */
fun resolveLudoBoardOrientation(gameState: LudoGameState): com.example.game.BoardOrientation {
    val anchorColor = if (gameState.isLocalMultiplayer) {
        gameState.players.firstOrNull()?.color
    } else {
        gameState.players.firstOrNull { it.isHuman }?.color
            ?: gameState.players.firstOrNull()?.color
    } ?: PlayerColor.RED
    return com.example.game.BoardOrientation.forBottomLeftColor(anchorColor)
}

/**
 * Maps each Ludo color to its board Home Area corner for the given [orientation].
 * Defaults to [com.example.game.BoardOrientation.RED_BOTTOM_LEFT].
 */
fun PlayerColor.boardQuadrant(
    orientation: com.example.game.BoardOrientation = com.example.game.BoardOrientation.RED_BOTTOM_LEFT
): BoardQuadrantPosition = when (this) {
    orientation.topLeft -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Top-Left"
    )
    orientation.topRight -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Top-Right"
    )
    orientation.bottomRight -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Bottom-Right"
    )
    else -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Bottom-Left"
    )
}

/**
 * Single source of truth for the four Dice Display Area corner assignments,
 * rotated dynamically so the selected human player (or Player 1 in Local Multiplayer)
 * always appears at the Bottom-Left corner matching the rotated Ludo board:
 * - Red selected:    BL=Red,    TL=Green,  TR=Yellow, BR=Blue
 * - Blue selected:   BL=Blue,   TL=Red,    TR=Green,  BR=Yellow
 * - Yellow selected: BL=Yellow, TL=Blue,   TR=Red,    BR=Green
 * - Green selected:  BL=Green,  TL=Yellow, TR=Blue,   BR=Red
 *
 * Positions remain locked throughout the match regardless of whose turn is active.
 */
fun resolveLudoCornerColors(
    gameState: LudoGameState,
    isLocalMultiplayer: Boolean
): ResolvedBoardCorners {
    val present = gameState.players.map { it.color }.toSet()
    val anchorColor = if (isLocalMultiplayer) {
        gameState.players.firstOrNull()?.color
    } else {
        gameState.players.firstOrNull { it.isHuman }?.color
            ?: gameState.players.firstOrNull()?.color
    } ?: PlayerColor.RED
    val orientation = com.example.game.BoardOrientation.forBottomLeftColor(anchorColor)

    return ResolvedBoardCorners(
        topLeft = orientation.topLeft.takeIf { it in present },
        topRight = orientation.topRight.takeIf { it in present },
        bottomLeft = orientation.bottomLeft.takeIf { it in present },
        bottomRight = orientation.bottomRight.takeIf { it in present }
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
                key(topPlayer.color) {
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
        }

        Box(
            contentAlignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.BottomEnd else Alignment.BottomStart,
            modifier = Modifier
                .let {
                    if (bottomColor != null) it.testTag("local_dice_corner_${bottomColor.name.lowercase()}") else it
                }
        ) {
            if (bottomPlayer != null) {
                key(bottomPlayer.color) {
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
                    key(leftPlayer.color) {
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
            }

            Box(
                contentAlignment = if (slotSide == BoardVerticalSide.TOP) Alignment.BottomEnd else Alignment.TopEnd,
                modifier = Modifier
                    .widthIn(min = 112.dp, max = cornerMaxWidth)
                    .testTag(rightCornerTag)
            ) {
                if (rightPlayer != null) {
                    key(rightPlayer.color) {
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
}

/**
 * Shared beveled rounded-square compartment framing the 3D dice inside every Dice Display Area
 * in both Ludo and Snakes & Ladders, matching the reference tray aesthetic while respecting app theme.
 */
@Composable
internal fun BeveledDiceDisplayBox(
    palette: PlayerPalette,
    isActive: Boolean,
    boxPadding: Dp = 4.dp,
    modifier: Modifier = Modifier,
    boxSize: Dp? = null,
    content: @Composable () -> Unit
) {
    val themeColors = LudoTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val bgTop = when {
        isActive && themeColors.isDark -> Color(0xFF564833)
        isActive -> Color(0xFFFFFCF6)
        themeColors.isDark -> com.example.ui.theme.TabletopSurfaceElevated
        else -> Color(0xFFF6F2F2)
    }
    val bgBottom = when {
        isActive && themeColors.isDark -> Color(0xFF473A28)
        isActive -> Color(0xFFFFF3DC)
        themeColors.isDark -> com.example.ui.theme.TabletopSurface
        else -> Color(0xFFECE5E5)
    }
    val outerBorder = when {
        isActive -> GoldAccent
        themeColors.isDark -> palette.base.copy(alpha = 0.45f)
        else -> palette.dark.copy(alpha = 0.30f)
    }
    val sizedModifier = if (boxSize != null) modifier.size(boxSize) else modifier

    Box(
        contentAlignment = Alignment.Center,
        modifier = sizedModifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom)
                )
            )
            .border(
                BorderStroke(
                    width = if (isActive) 1.8.dp else 1.2.dp,
                    color = outerBorder
                ),
                shape = shape
            )
            .drawBehind {
                // Subtle clean inner rim without bright white corner streaks
                drawRoundRect(
                    color = Color.White.copy(alpha = if (themeColors.isDark) 0.08f else 0.22f),
                    topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                    size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                    cornerRadius = CornerRadius(10.5.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
            .padding(boxPadding)
    ) {
        content()
    }
}

/**
 * Independent, compact, high-depth corner Dice Display Area used around the Ludo board:
 * - Human ("You") / Red anchored at Bottom-Left.
 * - Blue Top-Left, Green Top-Right, Yellow Bottom-Right.
 *
 * Matches the reference tray layout:
 * - Left corners:  `[PlayerPinTokenBadge] [BeveledDiceDisplayBox] ◀`
 * - Right corners: `▶ [BeveledDiceDisplayBox] [PlayerPinTokenBadge]`
 *
 * Keeps all 4 trays visually prominent with golden active border, subtle glow halo,
 * dedicated 3D dice box, inward yellow turn arrow, and accessible 48.dp touch targets.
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

    val targetTopBg = if (isActive) {
        palette.selectedTint(themeColors.isDark)
    } else if (themeColors.isDark) {
        themeColors.cardElevated
    } else {
        palette.base.copy(alpha = 0.14f)
    }
    val targetBottomBg = if (isActive) {
        palette.base.copy(alpha = if (themeColors.isDark) 0.34f else 0.24f)
    } else if (themeColors.isDark) {
        themeColors.cardSurface
    } else {
        palette.dark.copy(alpha = 0.10f)
    }

    val topBg by animateColorAsState(targetTopBg, tween(220), label = "corner_dice_top_bg")
    val bottomBg by animateColorAsState(targetBottomBg, tween(220), label = "corner_dice_bottom_bg")
    val borderColor by animateColorAsState(
        targetValue = if (isActive) GoldAccent else palette.base.copy(alpha = if (themeColors.isDark) 0.48f else 0.42f),
        animationSpec = tween(220),
        label = "corner_dice_card_border"
    )

    val isRollOwnedByThisPlayer = uiState.activeRollOwnerColor == player.color
    val isThisDiceRolling = isActive && uiState.isDiceRolling && isRollOwnedByThisPlayer
    val isThisFinalFaceLocked = isActive &&
        uiState.isFinalFaceLocked &&
        isRollOwnedByThisPlayer &&
        uiState.activeRollResult != null
    val displayedFace = when {
        isThisFinalFaceLocked -> uiState.activeRollResult ?: 1
        isThisDiceRolling -> uiState.rollingFacePreview
        else -> uiState.playerDiceValues[player.color] ?: 1
    }

    val diceBoxSize = if (compactMode) 50.dp else 56.dp
    val diceSize = if (compactMode) 36.dp else 42.dp
    val cardWidth = if (compactMode) 114.dp else 130.dp
    val pinBadgeSize = if (compactMode) 34.dp else 40.dp
    val boxPadding = if (compactMode) 2.dp else 3.dp
    val arrowSize = if (compactMode) 19.dp else 23.dp
    val activePanelTag = if (isLocalMultiplayer) "local_active_dice_panel" else "computer_active_dice_panel"

    val diceTag = if (isLocalMultiplayer) {
        if (isActive) "dice_button" else "dice_${player.color.name.lowercase()}"
    } else {
        if (player.isHuman) "dice_button" else "dice_${player.color.name.lowercase()}"
    }

    val showArrow = canRoll
    val arrowTag = "human_turn_arrow"

    val cardShape = RoundedCornerShape(16.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
            .alpha(if (isActive || !player.hasWon) 1f else 0.72f)
            .testTag("dice_area_${player.color.name.lowercase()}")
    ) {
        if (horizontalSide == BoardHorizontalSide.RIGHT && showArrow) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.RIGHT,
                arrowSize = arrowSize,
                tag = arrowTag
            )
        }

        Box(
            modifier = Modifier
                .drawBehind {
                    if (isActive) {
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
                shape = cardShape,
                elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 8.dp else 4.dp),
                border = BorderStroke(if (isActive) 2.2.dp else 1.3.dp, borderColor),
                colors = CardDefaults.cardColors(containerColor = if (themeColors.isDark) themeColors.cardSurface else Color.White),
                modifier = Modifier
                    .width(cardWidth)
                    .let { if (isActive) it.testTag(activePanelTag) else it }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dice_panel_card_${player.color.name.lowercase()}")
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(topBg, bottomBg)
                            )
                        )
                        .padding(
                            horizontal = if (compactMode) 6.dp else 8.dp,
                            vertical = if (compactMode) 4.dp else 5.dp
                        )
                ) {
                    // Clean reference-matched tray: [Pin][FixedDiceBox] on Left, [FixedDiceBox][Pin] on Right
                    // No player name/Wait text and no extra Roll/Wait button; dice renders only for active player.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(
                            space = if (compactMode) 5.dp else 7.dp,
                            alignment = if (horizontalSide == BoardHorizontalSide.LEFT) Alignment.Start else Alignment.End
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (horizontalSide == BoardHorizontalSide.LEFT) {
                            PlayerPinTokenBadge(
                                color = player.color,
                                isActive = isActive,
                                badgeSize = pinBadgeSize
                            )
                            BeveledDiceDisplayBox(
                                palette = palette,
                                isActive = isActive,
                                boxPadding = boxPadding,
                                boxSize = diceBoxSize,
                                modifier = Modifier
                                    .testTag("dice_display_box_${player.color.name.lowercase()}")
                                    .let {
                                        if (!isActive) {
                                            it.semantics {
                                                contentDescription = "Empty dice box for ${player.color.displayName}"
                                            }
                                        } else {
                                            it
                                        }
                                    }
                            ) {
                                if (isActive) {
                                    Dice3DView(
                                        faceValue = displayedFace,
                                        isRolling = isThisDiceRolling,
                                        canRoll = canRoll,
                                        activeColor = player.color,
                                        onRollClick = onRollDice,
                                        size = diceSize,
                                        tag = diceTag,
                                        rollId = if (isRollOwnedByThisPlayer) uiState.rollId else 0L,
                                        isFinalFaceLocked = isThisFinalFaceLocked,
                                        lockedFinalFace = if (isThisFinalFaceLocked) uiState.activeRollResult else null
                                    )
                                }
                            }
                        } else {
                            BeveledDiceDisplayBox(
                                palette = palette,
                                isActive = isActive,
                                boxPadding = boxPadding,
                                boxSize = diceBoxSize,
                                modifier = Modifier
                                    .testTag("dice_display_box_${player.color.name.lowercase()}")
                                    .let {
                                        if (!isActive) {
                                            it.semantics {
                                                contentDescription = "Empty dice box for ${player.color.displayName}"
                                            }
                                        } else {
                                            it
                                        }
                                    }
                            ) {
                                if (isActive) {
                                    Dice3DView(
                                        faceValue = displayedFace,
                                        isRolling = isThisDiceRolling,
                                        canRoll = canRoll,
                                        activeColor = player.color,
                                        onRollClick = onRollDice,
                                        size = diceSize,
                                        tag = diceTag,
                                        rollId = if (isRollOwnedByThisPlayer) uiState.rollId else 0L,
                                        isFinalFaceLocked = isThisFinalFaceLocked,
                                        lockedFinalFace = if (isThisFinalFaceLocked) uiState.activeRollResult else null
                                    )
                                }
                            }
                            PlayerPinTokenBadge(
                                color = player.color,
                                isActive = isActive,
                                badgeSize = pinBadgeSize
                            )
                        }
                    }
                }
            }
        }

        if (horizontalSide == BoardHorizontalSide.LEFT && showArrow) {
            Yellow3DTurnArrow(
                visible = true,
                direction = ArrowDirection.LEFT,
                arrowSize = arrowSize,
                tag = arrowTag
            )
        }
    }
}
