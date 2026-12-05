package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.PlayerColor
import com.example.ui.components.LudoGameButton
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.palette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurface
import com.example.ui.theme.TabletopSurfaceElevated
import com.example.viewmodel.SetupConfig

@Composable
fun GameSetupScreen(
    config: SetupConfig,
    onPlayerCountChange: (Int) -> Unit,
    onDifficultyChange: (AiDifficulty) -> Unit,
    onHumanColorChange: (PlayerColor) -> Unit,
    onStartGame: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TabletopMidnight, TabletopSurface, TabletopMidnight)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = IvoryText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Match Setup",
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                // Live Board Layout Preview Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, TabletopCardBorder),
                    colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        MiniBoardPreview(
                            playerCount = config.playerCount,
                            humanColor = config.humanColor,
                            modifier = Modifier.size(96.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (config.playerCount) {
                                    2 -> "1 vs 1 Opposite Duel"
                                    3 -> "3-Way Classic Match"
                                    else -> "4-Player Full Board"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldAccent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when (config.playerCount) {
                                    2 -> "You play ${config.humanColor.displayName} against 1 Bot in the opposite corner."
                                    3 -> "You play ${config.humanColor.displayName} against 2 Bots across three active corners."
                                    else -> "You play ${config.humanColor.displayName} against 3 Bots around the full board."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlateText
                            )
                        }
                    }
                }

                // 1. Player Count Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Number of Players",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(2, 3, 4).forEach { count ->
                            val selected = config.playerCount == count
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) GoldAccent else TabletopCardBorder
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) GoldAccent.copy(alpha = 0.16f) else TabletopSurfaceElevated
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 64.dp)
                                    .testTag("player_count_${count}")
                                    .clickable { onPlayerCountChange(count) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp, horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "$count Players",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) GoldAccent else IvoryText
                                    )
                                    Text(
                                        text = "1 You + ${count - 1} AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlateText
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Human Color Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your Token Color",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PlayerColor.entries.forEach { color ->
                            val selected = config.humanColor == color
                            val palette = color.palette()
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) GoldAccent else TabletopCardBorder
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) palette.base.copy(alpha = 0.24f) else TabletopSurfaceElevated
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 68.dp)
                                    .testTag("color_option_${color.name.lowercase()}")
                                    .clickable { onHumanColorChange(color) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(palette.light, palette.base, palette.dark)
                                                )
                                            )
                                            .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "${color.displayName} selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = color.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) GoldAccent else IvoryText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. AI Difficulty Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI Difficulty",
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText
                    )
                    AiDifficulty.entries.forEach { diff ->
                        val selected = config.difficulty == diff
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) GoldAccent else TabletopCardBorder
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) GoldAccent.copy(alpha = 0.14f) else TabletopSurfaceElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 58.dp)
                                .testTag("difficulty_${diff.name.lowercase()}")
                                .clickable { onDifficultyChange(diff) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = diff.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) GoldAccent else IvoryText
                                    )
                                    Text(
                                        text = diff.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                }
                                if (selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(GoldAccent)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = TabletopMidnight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom Start Match CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                LudoGameButton(
                    onClick = onStartGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.start_game),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
