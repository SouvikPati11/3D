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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.UnityBannerAdBar
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.SnakesGameState
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme

@Composable
fun RedesignHomeScreen(
    settings: GameSettings,
    savedGame: LudoGameState?,
    savedSnakesGame: SnakesGameState?,
    onPlayGameClick: () -> Unit,
    onLocalMultiplayerClick: () -> Unit,
    onSnakesAndLaddersClick: () -> Unit,
    onResumeMatchClick: () -> Unit,
    onResumeSnakesClick: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenPremium: () -> Unit = onOpenShop,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGameModes: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onButtonTapSound: () -> Unit,
    showBannerAd: Boolean = true,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val completedMatches = settings.processedMatchIds.size
    val xpFraction = ((completedMatches % 5) / 5f).coerceIn(0.10f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle floating watermark dice behind the frameless central hero
        SubtleDiceWatermarkBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Bar: Player summary + Coin Wallet + Theme toggle + Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onButtonTapSound()
                                onOpenProfile()
                            }
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("redesign_profile_summary")
                    ) {
                        PlayerAvatarBadge(size = 44.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (completedMatches == 0) "Offline Ready" else "$completedMatches Matches",
                                style = MaterialTheme.typography.labelSmall,
                                color = themeColors.textSecondary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            LinearProgressIndicator(
                                progress = { xpFraction },
                                color = LudoGreen,
                                trackColor = themeColors.cardBorder.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    CoinWalletPill(
                        coinsBalance = settings.coinsBalance,
                        onClick = {
                            onButtonTapSound()
                            onOpenShop()
                        },
                        modifier = Modifier.testTag("redesign_coins_badge")
                    )

                    IconButton(
                        onClick = {
                            onButtonTapSound()
                            onCycleThemeMode()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("redesign_theme_toggle")
                    ) {
                        Icon(
                            imageVector = when (settings.themeMode) {
                                AppThemeMode.SYSTEM_DEFAULT -> Icons.Filled.Brightness4
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                            },
                            contentDescription = "Switch theme (${settings.themeMode.displayName})",
                            tint = themeColors.accentText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            onButtonTapSound()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("redesign_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open Settings",
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Frameless central 3D Ludo Board + Crowned "Ludo Master 3D" Logo directly on background
                HomeCentralHeroArt(
                    modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                )

                // Primary Game Mode Row (2 large 3D cards: Play Computer & Local Multiplayer)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GameModeShowcaseCard(
                        label = "Play Computer",
                        topColor = PreviewPalette.GoldTop,
                        bottomColor = PreviewPalette.GoldBottom,
                        borderColor = PreviewPalette.GoldBorder,
                        labelColor = PreviewPalette.GoldInk,
                        onClick = {
                            onButtonTapSound()
                            onPlayGameClick()
                        },
                        icon = { PlayComputer3DIcon(size = 76.dp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("play_game_button")
                    )

                    GameModeShowcaseCard(
                        label = "Local Multiplayer",
                        topColor = PreviewPalette.GreenTop,
                        bottomColor = PreviewPalette.GreenBottom,
                        borderColor = PreviewPalette.GreenBorder,
                        labelColor = Color.White,
                        onClick = {
                            onButtonTapSound()
                            onLocalMultiplayerClick()
                        },
                        icon = { LocalMultiplayer3DIcon(size = 76.dp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("local_multiplayer_button")
                    )
                }

                // Third Main Game Mode Card (Snakes & Ladders — prominent wide horizontal 3D card)
                WideSnakesModeCard(
                    onClick = {
                        onButtonTapSound()
                        onSnakesAndLaddersClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("snakes_ladders_button")
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Compact Secondary Actions Row (Daily Rewards + Daily Challenge — intentionally much smaller than main game cards!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactDailyRewardsButton(
                        badgeCount = 1,
                        onClick = {
                            onButtonTapSound()
                            onOpenRewards()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("rewards_shop_button")
                    )

                    CompactDailyChallengeButton(
                        onClick = {
                            onButtonTapSound()
                            onOpenRewards()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_challenge_card")
                    )
                }

                // Compact Go Premium Button (small centered pill — NOT a large promotional banner!)
                CompactGoPremiumButton(
                    onClick = {
                        onButtonTapSound()
                        onOpenPremium()
                    },
                    modifier = Modifier.testTag("go_premium_button")
                )

                Spacer(modifier = Modifier.height(4.dp))
            }

            if (showBannerAd) {
                UnityBannerAdBar()
            }
        }
    }
}

@Composable
private fun GameModeShowcaseCard(
    label: String,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    labelColor: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(16.dp)

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.3.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .height(132.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 5.dp, start = 5.dp, end = 5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                icon()
            }

            // Glossy colored bottom label pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .shadow(2.dp, pillShape)
                    .clip(pillShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(1.2.dp, borderColor, pillShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(15.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
                            )
                        )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun WideSnakesModeCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(16.dp)

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.3.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            SnakesAndLadders3DIcon(size = 72.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .shadow(2.dp, pillShape)
                    .clip(pillShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(PreviewPalette.BlueTop, PreviewPalette.BlueBottom)
                        )
                    )
                    .border(1.2.dp, PreviewPalette.BlueBorder, pillShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Snakes & Ladders",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDailyRewardsButton(
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .shadow(2.dp, shape)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (themeColors.isDark) {
                            listOf(Color(0xFF473612), Color(0xFF2E2208))
                        } else {
                            listOf(Color(0xFFFFF8DF), Color(0xFFFFE599))
                        }
                    )
                )
                .border(1.2.dp, PreviewPalette.GoldBorder.copy(alpha = 0.7f), shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            GiftBox3DIcon(size = 24.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Daily Rewards",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (themeColors.isDark) Color(0xFFFFE082) else Color(0xFF5A3700),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-5).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(LudoRed)
                    .border(1.2.dp, Color.White, CircleShape)
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun CompactDailyChallengeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1F9A3D), Color(0xFF13732B))
                )
            )
            .border(1.2.dp, Color(0xFFD9B22B), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Trophy3DIcon(size = 24.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Challenge",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PreviewPalette.GoldTop
        ) {
            Text(
                text = "Go",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp
                ),
                color = PreviewPalette.GoldInk,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CompactGoPremiumButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF1A7D2E), Color(0xFF28962E), Color(0xFF156E29))
                )
            )
            .border(1.2.dp, PreviewPalette.GoldTop, shape)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
    ) {
        VipShield3DIcon(size = 24.dp)
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = "Go Premium",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = Color(0xFFFFEE9C),
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = PreviewPalette.GoldTop,
            border = BorderStroke(1.dp, PreviewPalette.GoldBorder)
        ) {
            Text(
                text = "Subscribe",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = PreviewPalette.GoldInk,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
