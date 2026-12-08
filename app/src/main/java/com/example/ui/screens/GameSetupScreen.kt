package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.UnityBannerAdBar
import com.example.game.AiDifficulty
import com.example.game.PlayerColor
import com.example.ui.components.LudoGameButton
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.palette
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.SetupConfig

@Composable
fun GameSetupScreen(
    config: SetupConfig,
    onPlayerCountChange: (Int) -> Unit,
    onDifficultyChange: (AiDifficulty) -> Unit,
    onHumanColorChange: (PlayerColor) -> Unit,
    onStartGame: () -> Unit,
    onBack: () -> Unit,
    showBannerAd: Boolean = true
) {
    val themeColors = LudoTheme.colors

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        themeColors.backgroundTop,
                        themeColors.backgroundMiddle,
                        themeColors.backgroundBottom
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val allowBanner = showBannerAd && maxHeight >= 620.dp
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
                Surface(
                    shape = CircleShape,
                    color = themeColors.cardSurface,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, themeColors.cardBorder)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = themeColors.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Match Setup",
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary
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
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, themeColors.cardBorder),
                    colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        MiniBoardPreview(
                            playerCount = config.playerCount,
                            humanColor = config.humanColor,
                            modifier = Modifier.size(98.dp)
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
                                color = themeColors.accentText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when (config.playerCount) {
                                    2 -> "You play ${config.humanColor.displayName} against 1 Bot in the opposite corner."
                                    3 -> "You play ${config.humanColor.displayName} against 2 Bots across three active corners."
                                    else -> "You play ${config.humanColor.displayName} against 3 Bots around the full board."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textSecondary
                            )
                        }
                    }
                }

                // 1. Player Count Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Number of Players",
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.textPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(2, 3, 4).forEach { count ->
                            val selected = config.playerCount == count
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 2.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) themeColors.accentBorder else themeColors.cardBorder
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) themeColors.accentMutedBg else themeColors.cardSurface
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
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) themeColors.accentText else themeColors.textPrimary
                                    )
                                    Text(
                                        text = "1 You + ${count - 1} AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Human Color Selector (High-contrast selected & unselected states in Light & Dark mode)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your Token Color",
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.textPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PlayerColor.entries.forEach { color ->
                            val selected = config.humanColor == color
                            val palette = color.palette()
                            val uiAccent = palette.uiAccent(themeColors.isDark)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 5.dp else 2.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.2.dp else 1.dp,
                                    color = if (selected) uiAccent else themeColors.cardBorder
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) {
                                        palette.selectedTint(themeColors.isDark)
                                    } else {
                                        themeColors.cardSurface
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 72.dp)
                                    .testTag("color_option_${color.name.lowercase()}")
                                    .clickable { onHumanColorChange(color) }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(palette.light, palette.base, palette.dark)
                                                )
                                            )
                                            .border(
                                                width = 2.dp,
                                                color = if (selected) uiAccent else palette.dark.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "${color.displayName} selected",
                                                tint = palette.onBase,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = color.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) uiAccent else themeColors.textPrimary,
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
                        color = themeColors.textPrimary
                    )
                    AiDifficulty.entries.forEach { diff ->
                        val selected = config.difficulty == diff
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 2.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) themeColors.accentBorder else themeColors.cardBorder
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) themeColors.accentMutedBg else themeColors.cardSurface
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
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) themeColors.accentText else themeColors.textPrimary
                                    )
                                    Text(
                                        text = diff.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = themeColors.textSecondary
                                    )
                                }
                                if (selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(themeColors.accent)
                                            .border(1.dp, themeColors.accentBorder, CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = themeColors.onAccent,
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

            if (allowBanner) {
                UnityBannerAdBar()
            }
        }
    }
}
