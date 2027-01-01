package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.GameSettings
import com.example.ui.components.SnakesAndLaddersIcon
import com.example.ui.theme.LudoTheme

@Composable
fun GameModesScreen(
    settings: GameSettings,
    onBackClick: () -> Unit,
    onOpenShop: () -> Unit,
    onPlayComputer: () -> Unit,
    onLocalMultiplayer: () -> Unit,
    onSnakesAndLadders: () -> Unit,
    onButtonTapSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Column(modifier = modifier.fillMaxSize()) {
        PreviewTopHeader(
            title = "Game Modes",
            coinsBalance = settings.coinsBalance,
            onBackClick = {
                onButtonTapSound()
                onBackClick()
            },
            onAddCoinsClick = {
                onButtonTapSound()
                onOpenShop()
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Mode 1: Play Computer (Full-width featured card)
            ModeTileCard(
                title = "Play Computer",
                subtitle = "2–4 Players • Easy, Medium & Hard AI",
                topColor = PreviewPalette.GoldTop,
                bottomColor = PreviewPalette.GoldBottom,
                borderColor = PreviewPalette.GoldBorder,
                textColor = PreviewPalette.GoldInk,
                onClick = {
                    onButtonTapSound()
                    onPlayComputer()
                },
                iconContent = {
                    Icon(
                        imageVector = Icons.Filled.SportsEsports,
                        contentDescription = "Play Computer",
                        tint = PreviewPalette.GoldInk,
                        modifier = Modifier.size(42.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("modes_play_computer_card")
            )

            // Row of Mode 2 & Mode 3 (real supported modes only!)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ModeSquareCard(
                    title = "Local Multiplayer",
                    subtitle = "2–4 Players\nPass & Play",
                    topColor = PreviewPalette.GreenTop,
                    bottomColor = PreviewPalette.GreenBottom,
                    borderColor = PreviewPalette.GreenBorder,
                    onClick = {
                        onButtonTapSound()
                        onLocalMultiplayer()
                    },
                    iconContent = {
                        Icon(
                            imageVector = Icons.Filled.Group,
                            contentDescription = "Local Multiplayer",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("modes_local_multiplayer_card")
                )

                ModeSquareCard(
                    title = "Snakes & Ladders",
                    subtitle = "2–4 Players\nClassic 1–100",
                    topColor = PreviewPalette.BlueTop,
                    bottomColor = PreviewPalette.BlueBottom,
                    borderColor = PreviewPalette.BlueBorder,
                    onClick = {
                        onButtonTapSound()
                        onSnakesAndLadders()
                    },
                    iconContent = {
                        SnakesAndLaddersIcon(
                            modifier = Modifier.size(44.dp),
                            iconDescription = "Snakes and Ladders"
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("modes_snakes_card")
                )
            }

            // Honest status note (NO fake Tournament / Online / Private Room buttons!)
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Offline Tabletop Collection",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "All three modes shown above work offline with automatic match save & resume. Online multiplayer, private rooms, and tournaments are not included in this build.",
                        style = MaterialTheme.typography.bodySmall,
                        color = themeColors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ModeTileCard(
    title: String,
    subtitle: String,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .defaultMinSize(minHeight = 112.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(BorderStroke(1.8.dp, borderColor), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(66.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.34f))
        ) {
            iconContent()
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = textColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = textColor.copy(alpha = 0.85f)
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.86f)
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Start $title",
                tint = borderColor,
                modifier = Modifier
                    .padding(8.dp)
                    .size(22.dp)
            )
        }
    }
}

@Composable
private fun ModeSquareCard(
    title: String,
    subtitle: String,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 168.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
            .border(BorderStroke(1.8.dp, borderColor), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.24f))
        ) {
            iconContent()
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.90f),
            textAlign = TextAlign.Center
        )
    }
}
