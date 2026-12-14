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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.LudoGameState
import com.example.game.PlayerColor
import com.example.game.PlayerState
import com.example.game.TurnPhase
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
 * Maps each Ludo color to its fixed physical corner on the static 15x15 Ludo board:
 * - Red: Bottom-Left
 * - Green: Top-Left
 * - Yellow: Top-Right
 * - Blue: Bottom-Right
 */
fun PlayerColor.boardQuadrant(): BoardQuadrantPosition = when (this) {
    PlayerColor.RED -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.BOTTOM,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Bottom-Left"
    )
    PlayerColor.GREEN -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.LEFT,
        quadrantLabel = "Top-Left"
    )
    PlayerColor.YELLOW -> BoardQuadrantPosition(
        verticalSide = BoardVerticalSide.TOP,
        horizontalSide = BoardHorizontalSide.RIGHT,
        quadrantLabel = "Top-Right"
    )
    PlayerColor.BLUE -> BoardQuadrantPosition(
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
    val activePlayer = gameState.currentPlayer
    val activeQuadrant = activePlayer.color.boardQuadrant()
    val isSlotActive = activeQuadrant.verticalSide == slotSide
    val sidePlayers = gameState.players.filter { it.color.boardQuadrant().verticalSide == slotSide }
    val slotTag = if (slotSide == BoardVerticalSide.TOP) "local_dice_slot_top" else "local_dice_slot_bottom"

    val horizontalBiasTarget = when {
        gameState.players.size <= 2 -> 0f
        activeQuadrant.horizontalSide == BoardHorizontalSide.LEFT -> -1f
        else -> 1f
    }
    val animatedBias by animateFloatAsState(
        targetValue = horizontalBiasTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dice_panel_horizontal_bias"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(slotHeight)
            .testTag(slotTag)
    ) {
        AnimatedVisibility(
            visible = !isSlotActive && sidePlayers.isNotEmpty(),
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120))
        ) {
            WaitingSideIndicatorBar(
                sidePlayers = sidePlayers
            )
        }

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
                val widthModifier = if (gameState.players.size <= 2) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth(0.93f)
                        .widthIn(max = 420.dp)
                }
                ActiveLocalDiceRollPanel(
                    gameState = gameState,
                    uiState = uiState,
                    canHumanRoll = canHumanRoll && isSlotActive,
                    onRollDice = onRollDice,
                    compactMode = compactMode,
                    modifier = widthModifier
                )
            }
        }
    }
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
                if (activePlayer.color == topColor) {
                    ActiveLocalDiceRollPanel(
                        gameState = gameState,
                        uiState = uiState,
                        canHumanRoll = canHumanRoll,
                        onRollDice = onRollDice,
                        compactMode = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    WaitingSideIndicatorBar(
                        sidePlayers = listOf(topPlayer)
                    )
                }
            }
        }

        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("local_dice_corner_${bottomColor.name.lowercase()}")
        ) {
            if (bottomPlayer != null) {
                if (activePlayer.color == bottomColor) {
                    ActiveLocalDiceRollPanel(
                        gameState = gameState,
                        uiState = uiState,
                        canHumanRoll = canHumanRoll,
                        onRollDice = onRollDice,
                        compactMode = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    WaitingSideIndicatorBar(
                        sidePlayers = listOf(bottomPlayer)
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveLocalDiceRollPanel(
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
    val quadrant = activePlayer.color.boardQuadrant()

    val containerColor by animateColorAsState(
        targetValue = activePalette.selectedTint(themeColors.isDark),
        animationSpec = tween(220),
        label = "active_dice_panel_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = activeUiAccent,
        animationSpec = tween(220),
        label = "active_dice_panel_border"
    )

    val diceSize = if (compactMode) 52.dp else 58.dp
    val verticalPad = if (compactMode) 6.dp else 8.dp

    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(2.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier.testTag("local_active_dice_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = verticalPad)
        ) {
            // Active Color + Quadrant Strip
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
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(activePalette.light, activePalette.base, activePalette.dark)
                                )
                            )
                            .border(1.2.dp, activePalette.dark.copy(alpha = 0.65f), CircleShape)
                            .testTag("active_panel_color_indicator")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${activePlayer.color.displayName} Player's Turn",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = activeUiAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("active_panel_color_turn_label")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = themeColors.cardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = quadrant.quadrantLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = activeUiAccent,
                        maxLines = 1,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                            .testTag("active_panel_quadrant_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compactMode) 3.dp else 5.dp))

            // Main Dice + Turn Details + Roll CTA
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
                    rollId = uiState.rollId,
                    isFinalFaceLocked = uiState.isFinalFaceLocked,
                    lockedFinalFace = uiState.activeRollResult
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            gameState.winner != null -> "${activePlayer.name} Wins!"
                            gameState.turnPhase == TurnPhase.AWAITING_TOKEN_SELECTION -> "Pick a Highlighted Token"
                            uiState.isDiceRolling -> "Rolling Dice..."
                            gameState.consecutiveSixes > 0 -> "Bonus Roll Ready!"
                            else -> "${activePlayer.name}'s Turn!"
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
                    onClick = onRollDice,
                    enabled = canHumanRoll,
                    containerColor = activePalette.base,
                    contentColor = activePalette.onBase,
                    borderColor = activePalette.dark.copy(alpha = 0.8f),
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
                        text = "Roll",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitingSideIndicatorBar(
    sidePlayers: List<PlayerState>,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val singlePlayerOnSide = sidePlayers.size == 1
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        sidePlayers.forEach { player ->
            val palette = player.color.palette()
            val quadrant = player.color.boardQuadrant()
            val uiAccent = palette.uiAccent(themeColors.isDark)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = themeColors.cardSurface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, themeColors.cardBorder),
                modifier = Modifier
                    .weight(1f)
                    .testTag("waiting_player_indicator_${player.color.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(palette.base)
                            .border(1.dp, palette.dark.copy(alpha = 0.55f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (singlePlayerOnSide) {
                            "${player.name} (${quadrant.quadrantLabel})"
                        } else {
                            player.name
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = themeColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Waiting",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = uiAccent.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
