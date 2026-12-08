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
import androidx.compose.material.icons.filled.Group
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.UnityBannerAdBar
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.ui.components.LudoGameButton
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.palette
import com.example.ui.theme.LudoTheme

@Composable
fun LocalLudoSetupScreen(
    onStartLocalMatch: (List<Pair<PlayerColor, String>>) -> Unit,
    onBack: () -> Unit,
    showBannerAd: Boolean = true
) {
    val themeColors = LudoTheme.colors
    var playerCount by remember { mutableIntStateOf(2) }
    val playerNames = remember {
        mutableStateListOf("Player 1", "Player 2", "Player 3", "Player 4")
    }
    val activeColors = remember(playerCount) {
        LudoBoardGeometry.buildActiveColors(playerCount, PlayerColor.RED)
    }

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
        val allowBanner = showBannerAd && maxHeight >= 600.dp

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
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("local_ludo_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = themeColors.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Local Multiplayer Ludo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "Offline Pass & Play on One Device",
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.accentText
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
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
                            playerCount = playerCount,
                            humanColor = PlayerColor.RED,
                            modifier = Modifier.size(92.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = themeColors.accentText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$playerCount Human Players",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = themeColors.accentText
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Take turns rolling the 3D dice and moving tokens around the classic board.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = themeColors.textSecondary
                            )
                        }
                    }
                }

                // Player Count Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select Players",
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.textPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(2, 3, 4).forEach { count ->
                            val selected = playerCount == count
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
                                    .defaultMinSize(minHeight = 60.dp)
                                    .testTag("local_player_count_$count")
                                    .clickable { playerCount = count }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "$count Players",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (selected) themeColors.accentText else themeColors.textPrimary
                                    )
                                    Text(
                                        text = "Pass & Play",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = themeColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Player Names Customization
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Player Names & Colors",
                        style = MaterialTheme.typography.titleMedium,
                        color = themeColors.textPrimary
                    )
                    activeColors.forEachIndexed { idx, color ->
                        val palette = color.palette()
                        val uiAccent = palette.uiAccent(themeColors.isDark)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(palette.light, palette.base, palette.dark)
                                        )
                                    )
                                    .border(2.dp, uiAccent, CircleShape)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onBase
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            OutlinedTextField(
                                value = playerNames[idx],
                                onValueChange = { updated ->
                                    if (updated.length <= 16) {
                                        playerNames[idx] = updated
                                    }
                                },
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
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_player_name_$idx")
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                LudoGameButton(
                    onClick = {
                        val specs = activeColors.mapIndexed { idx, color ->
                            val clean = playerNames[idx].trim().ifBlank { "Player ${idx + 1}" }
                            color to clean
                        }
                        onStartLocalMatch(specs)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_local_ludo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Start Pass & Play",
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
