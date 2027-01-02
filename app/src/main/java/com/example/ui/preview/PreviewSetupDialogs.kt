package com.example.ui.preview

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.palette
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SetupConfig

internal enum class PreviewSetupPopupType {
    NONE,
    PLAY_COMPUTER,
    LOCAL_MULTIPLAYER,
    SNAKES_AND_LADDERS
}

@Composable
internal fun PreviewSetupPopupHost(
    popupType: PreviewSetupPopupType,
    setupConfig: SetupConfig,
    onPlayerCountChange: (Int) -> Unit,
    onHumanColorChange: (PlayerColor) -> Unit,
    onStartComputerGame: () -> Unit,
    onStartLocalMultiplayerGame: (List<Pair<PlayerColor, String>>) -> Unit,
    onStartSnakesGame: (List<Pair<PlayerColor, String>>) -> Unit,
    onDismiss: () -> Unit,
    onButtonTapSound: () -> Unit
) {
    val isVisible = popupType != PreviewSetupPopupType.NONE
    val lastType = remember { mutableListOf(PreviewSetupPopupType.PLAY_COMPUTER) }
    if (isVisible) {
        lastType[0] = popupType
    }
    val renderType = if (isVisible) popupType else lastType[0]

    BackHandler(enabled = isVisible) {
        onButtonTapSound()
        onDismiss()
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            // Separate sibling scrim so popup semantics/accessibility never merge into it
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(com.example.ui.theme.BoardWoodMid.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onButtonTapSound()
                        onDismiss()
                    }
            )
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .animateEnterExit(
                        enter = scaleIn(tween(200), initialScale = 0.92f),
                        exit = scaleOut(tween(140), targetScale = 0.92f)
                    )
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .heightIn(max = 620.dp)
            ) {
                when (renderType) {
                    PreviewSetupPopupType.PLAY_COMPUTER -> PlayComputerPopupContent(
                        config = setupConfig,
                        onPlayerCountChange = onPlayerCountChange,
                        onHumanColorChange = onHumanColorChange,
                        onStart = {
                            onButtonTapSound()
                            onStartComputerGame()
                        },
                        onClose = {
                            onButtonTapSound()
                            onDismiss()
                        }
                    )

                    PreviewSetupPopupType.LOCAL_MULTIPLAYER -> LocalMultiplayerPopupContent(
                        onStart = { specs ->
                            onButtonTapSound()
                            onStartLocalMultiplayerGame(specs)
                        },
                        onClose = {
                            onButtonTapSound()
                            onDismiss()
                        },
                        onButtonTapSound = onButtonTapSound
                    )

                    PreviewSetupPopupType.SNAKES_AND_LADDERS -> SnakesPopupContent(
                        onStart = { specs ->
                            onButtonTapSound()
                            onStartSnakesGame(specs)
                        },
                        onClose = {
                            onButtonTapSound()
                            onDismiss()
                        },
                        onButtonTapSound = onButtonTapSound
                    )

                    PreviewSetupPopupType.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun PopupCardShell(
    title: String,
    subtitle: String,
    accentBorder: Color,
    headerIcon: @Composable () -> Unit,
    onClose: () -> Unit,
    testTag: String,
    footer: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val themeColors = LudoTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = themeColors.cardSurface,
        shadowElevation = 12.dp,
        border = BorderStroke(1.2.dp, accentBorder.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Keep taps on non-interactive popup areas from dismissing the scrim behind it
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures { /* absorb tap inside card */ }
                    }
            )
            Column(modifier = Modifier.fillMaxWidth()) {
            // Popup header with studio 3D icon, editorial title, and 48dp Close button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (themeColors.isDark) PreviewPalette.ForestDark.copy(alpha = 0.45f)
                        else PreviewPalette.StudioIvory
                    )
                    .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            ) {
                headerIcon()
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = PreviewFonts.Display,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        ),
                        color = themeColors.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                        color = themeColors.textSecondary,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("setup_popup_close_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(themeColors.cardElevated)
                            .border(
                                0.9.dp,
                                if (themeColors.isDark) PreviewPalette.HairlineBorderDark
                                else PreviewPalette.HairlineBorderLight,
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close setup popup",
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Scrollable body
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                content()
            }

            // Primary action button pinned cleanly at popup bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp)
            ) {
                footer()
            }
            }
        }
    }
}

/**
 * Play Computer Setup Popup — intentionally omits AI Difficulty selection completely.
 * Existing internal default AI difficulty in LudoViewModel remains preserved.
 */
@Composable
private fun PlayComputerPopupContent(
    config: SetupConfig,
    onPlayerCountChange: (Int) -> Unit,
    onHumanColorChange: (PlayerColor) -> Unit,
    onStart: () -> Unit,
    onClose: () -> Unit
) {
    val themeColors = LudoTheme.colors
    PopupCardShell(
        title = "Play Computer",
        subtitle = "Choose players and your token color",
        accentBorder = PreviewPalette.GoldBorder,
        headerIcon = { PlayComputer3DIcon(size = 44.dp) },
        onClose = onClose,
        testTag = "play_computer_setup_dialog",
        footer = {
            GlossyActionButton(
                topColor = PreviewPalette.GoldTop,
                bottomColor = PreviewPalette.GoldBottom,
                borderColor = PreviewPalette.GoldBorder,
                contentColor = PreviewPalette.GoldInk,
                height = 52.dp,
                onClick = onStart,
                modifier = Modifier.testTag("popup_start_computer_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Match", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            }
        }
    ) {
        // Compact live mini board preview
        PreviewCardContainer(
            cornerRadius = 16.dp,
            elevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                MiniBoardPreview(
                    playerCount = config.playerCount,
                    humanColor = config.humanColor,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (config.playerCount) {
                            2 -> "1 vs 1 Classic Duel"
                            3 -> "3-Player Match"
                            else -> "4-Player Full Board"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = themeColors.accentText
                    )
                    Text(
                        text = "You play ${config.humanColor.displayName} vs ${config.playerCount - 1} Computer${if (config.playerCount > 2) "s" else ""}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.textSecondary
                    )
                }
            }
        }

        // Player count selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Number of Players",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(2, 3, 4).forEach { count ->
                    val selected = config.playerCount == count
                    PopupOptionCard(
                        selected = selected,
                        title = "$count Players",
                        subtitle = "1 You + ${count - 1} AI",
                        onClick = { onPlayerCountChange(count) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_computer_players_$count")
                    )
                }
            }
        }

        // Token color selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Your Token Color",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PlayerColor.entries.forEach { color ->
                    val selected = config.humanColor == color
                    val palette = color.palette()
                    val uiAccent = palette.uiAccent(themeColors.isDark)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 1.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) uiAccent else themeColors.cardBorder),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) palette.selectedTint(themeColors.isDark) else themeColors.cardElevated
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 64.dp)
                            .clickable { onHumanColorChange(color) }
                            .testTag("popup_color_${color.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(palette.light, palette.base, palette.dark)))
                                    .border(1.5.dp, if (selected) uiAccent else palette.dark.copy(alpha = 0.4f), CircleShape)
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "${color.displayName} selected", tint = palette.onBase, modifier = Modifier.size(15.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = color.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (selected) uiAccent else themeColors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalMultiplayerPopupContent(
    onStart: (List<Pair<PlayerColor, String>>) -> Unit,
    onClose: () -> Unit,
    onButtonTapSound: () -> Unit
) {
    val themeColors = LudoTheme.colors
    var playerCount by remember { mutableIntStateOf(2) }
    val playerNames = remember { mutableStateListOf("Player 1", "Player 2", "Player 3", "Player 4") }
    val activeColors = remember(playerCount) { LudoBoardGeometry.buildActiveColors(playerCount, PlayerColor.RED) }

    PopupCardShell(
        title = "Local Multiplayer",
        subtitle = "Offline Pass & Play on one device",
        accentBorder = PreviewPalette.GreenBorder,
        headerIcon = { LocalMultiplayer3DIcon(size = 44.dp) },
        onClose = onClose,
        testTag = "local_multiplayer_setup_dialog",
        footer = {
            GlossyActionButton(
                topColor = PreviewPalette.GreenTop,
                bottomColor = PreviewPalette.GreenBottom,
                borderColor = PreviewPalette.GreenBorder,
                contentColor = Color.White,
                height = 52.dp,
                onClick = {
                    val specs = activeColors.mapIndexed { idx, color ->
                        color to playerNames[idx].trim().ifBlank { "Player ${idx + 1}" }
                    }
                    onStart(specs)
                },
                modifier = Modifier.testTag("popup_start_local_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Pass & Play", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Select Players",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(2, 3, 4).forEach { count ->
                    PopupOptionCard(
                        selected = playerCount == count,
                        title = "$count Players",
                        subtitle = "Pass & Play",
                        onClick = {
                            onButtonTapSound()
                            playerCount = count
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_local_players_$count")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Player Names",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            activeColors.forEachIndexed { idx, color ->
                val palette = color.palette()
                val uiAccent = palette.uiAccent(themeColors.isDark)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(palette.light, palette.base, palette.dark)))
                            .border(1.5.dp, uiAccent, CircleShape)
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onBase
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedTextField(
                        value = playerNames[idx],
                        onValueChange = { if (it.length <= 16) playerNames[idx] = it },
                        singleLine = true,
                        label = { Text("${color.displayName} Corner") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = uiAccent,
                            unfocusedBorderColor = themeColors.cardBorder,
                            focusedLabelColor = uiAccent,
                            unfocusedLabelColor = themeColors.textSecondary,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_local_name_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun SnakesPopupContent(
    onStart: (List<Pair<PlayerColor, String>>) -> Unit,
    onClose: () -> Unit,
    onButtonTapSound: () -> Unit
) {
    val themeColors = LudoTheme.colors
    var playerCount by remember { mutableIntStateOf(2) }
    val playerNames = remember { mutableStateListOf("You", "Bot 1", "Bot 2", "Bot 3") }
    val activeColors = remember(playerCount) { PlayerColor.TURN_ORDER.take(playerCount) }

    PopupCardShell(
        title = "Snakes & Ladders",
        subtitle = "1 Human vs Computer • Race to 100",
        accentBorder = PreviewPalette.BlueBorder,
        headerIcon = { SnakesAndLadders3DIcon(size = 44.dp) },
        onClose = onClose,
        testTag = "snakes_setup_dialog",
        footer = {
            GlossyActionButton(
                topColor = PreviewPalette.BlueTop,
                bottomColor = PreviewPalette.BlueBottom,
                borderColor = PreviewPalette.BlueBorder,
                contentColor = Color.White,
                height = 52.dp,
                onClick = {
                    val specs = activeColors.mapIndexed { idx, color ->
                        val fallback = if (idx == 0) "You" else "Bot $idx"
                        color to playerNames[idx].trim().ifBlank { fallback }
                    }
                    onStart(specs)
                },
                modifier = Modifier.testTag("popup_start_snakes_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Start Snakes & Ladders", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Number of Players",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(2, 3, 4).forEach { count ->
                    PopupOptionCard(
                        selected = playerCount == count,
                        title = "$count Players",
                        subtitle = if (count == 2) "1 You + 1 AI" else "1 You + ${count - 1} AI",
                        onClick = {
                            onButtonTapSound()
                            playerCount = count
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_snakes_players_$count")
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Players",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textPrimary
            )
            activeColors.forEachIndexed { idx, color ->
                val isHuman = idx == 0
                val palette = color.palette()
                val uiAccent = palette.uiAccent(themeColors.isDark)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(palette.light, palette.base, palette.dark)))
                            .border(1.5.dp, uiAccent, CircleShape)
                    ) {
                        Text(
                            text = if (isHuman) "YOU" else "AI",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.onBase
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedTextField(
                        value = playerNames[idx],
                        onValueChange = { if (it.length <= 16) playerNames[idx] = it },
                        singleLine = true,
                        label = {
                            Text(if (isHuman) "You (${color.displayName})" else "Computer $idx (${color.displayName})")
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = uiAccent,
                            unfocusedBorderColor = themeColors.cardBorder,
                            focusedLabelColor = uiAccent,
                            unfocusedLabelColor = themeColors.textSecondary,
                            focusedTextColor = themeColors.textPrimary,
                            unfocusedTextColor = themeColors.textPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("popup_snakes_name_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupOptionCard(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val unselectedBorder = if (themeColors.isDark) {
        PreviewPalette.HairlineBorderDark
    } else {
        PreviewPalette.HairlineBorderLight
    }
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 1.5.dp else 0.dp),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.9.dp,
            color = if (selected) PreviewPalette.Forest else unselectedBorder
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                if (themeColors.isDark) PreviewPalette.ForestDark.copy(alpha = 0.55f)
                else PreviewPalette.LiveChipLightBg
            } else {
                themeColors.cardElevated
            }
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) {
                    if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest
                } else {
                    themeColors.textPrimary
                },
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                color = themeColors.textSecondary,
                maxLines = 1
            )
        }
    }
}
