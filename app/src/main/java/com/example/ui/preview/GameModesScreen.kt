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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.game.GameSettings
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
            // Mode 1: Play Computer (Full-width featured card with studio 3D monitor render)
            ModeTileCard(
                title = "Play Computer",
                subtitle = "2–4 Players • Instant Offline Match",
                topColor = PreviewPalette.GoldTop,
                bottomColor = PreviewPalette.GoldBottom,
                borderColor = PreviewPalette.GoldBorder,
                labelColor = PreviewPalette.GoldInk,
                onClick = {
                    onButtonTapSound()
                    onPlayComputer()
                },
                iconContent = { PlayComputer3DIcon(size = 76.dp) },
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
                    topColor = PreviewPalette.ForestLight,
                    bottomColor = PreviewPalette.Forest,
                    borderColor = PreviewPalette.ForestDark,
                    onClick = {
                        onButtonTapSound()
                        onLocalMultiplayer()
                    },
                    iconContent = { LocalMultiplayer3DIcon(size = 82.dp) },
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
                    iconContent = { SnakesAndLadders3DIcon(size = 82.dp) },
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = PreviewFonts.Display,
                            fontWeight = FontWeight.Bold
                        ),
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "All three modes shown above work offline with automatic match save & resume. Online multiplayer, private rooms, and tournaments are not included in this build.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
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
    labelColor: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    PreviewCardContainer(
        cornerRadius = 18.dp,
        borderColor = borderColor.copy(alpha = 0.6f),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 104.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            iconContent()
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
                    color = themeColors.textSecondary
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(0.8.dp, borderColor, RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Start $title",
                    tint = labelColor,
                    modifier = Modifier.size(18.dp)
                )
            }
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
    val themeColors = LudoTheme.colors
    PreviewCardContainer(
        cornerRadius = 18.dp,
        borderColor = borderColor.copy(alpha = 0.55f),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            iconContent()
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = PreviewFonts.Display,
                    fontWeight = FontWeight.Bold
                ),
                color = themeColors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                color = themeColors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bottomColor,
                border = BorderStroke(0.7.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                        .padding(vertical = 7.dp)
                ) {
                    Text(
                        text = "Play",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = PreviewFonts.Sans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = PreviewPalette.GoldHighlight
                    )
                }
            }
        }
    }
}
