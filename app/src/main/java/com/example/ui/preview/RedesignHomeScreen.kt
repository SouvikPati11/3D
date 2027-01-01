package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.UnityBannerAdBar
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.SnakesGameState
import com.example.ui.components.SnakesAndLaddersIcon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowDark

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
    val xpFraction = ((completedMatches % 5) / 5f).coerceIn(0.08f, 1f)

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("redesign_profile_summary")
                ) {
                    PlayerAvatarBadge(size = 46.dp)
                    Spacer(modifier = Modifier.width(10.dp))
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
                        Spacer(modifier = Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { xpFraction },
                            color = LudoGreen,
                            trackColor = themeColors.cardBorder.copy(alpha = 0.45f),
                            modifier = Modifier
                                .width(78.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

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

            // Hero Banner Card
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                border = BorderStroke(1.5.dp, themeColors.accentBorder.copy(alpha = 0.6f)),
                colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onButtonTapSound()
                        onOpenGameModes()
                    }
                    .testTag("redesign_hero_banner")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ludo_hero),
                        contentDescription = "Ludo Master 3D board hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        themeColors.heroScrimBottom
                                    )
                                )
                            )
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "3 Modes",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PreviewPalette.GoldTop.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "Play • Enjoy • Win",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = PreviewPalette.GoldInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Carousel Indicator Dots (matches reference layout)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 18.dp, height = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(LudoGreen)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(themeColors.cardBorder)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(themeColors.cardBorder)
                )
            }

            // Resume Saved Ludo Match Card (preserved!)
            if (savedGame != null) {
                PreviewResumeBanner(
                    title = stringResource(id = R.string.resume_game),
                    subtitle = if (savedGame.isLocalMultiplayer) {
                        "Local Pass & Play • ${savedGame.players.size} Players • Turn ${savedGame.turnCount}"
                    } else {
                        "${savedGame.players.size} Players • ${savedGame.difficulty.displayName} AI • Turn ${savedGame.turnCount}"
                    },
                    onClick = {
                        onButtonTapSound()
                        onResumeMatchClick()
                    },
                    modifier = Modifier.testTag("resume_match_card")
                )
            }

            // Resume Saved Snakes & Ladders Card (preserved!)
            if (savedSnakesGame != null) {
                PreviewResumeBanner(
                    title = "Resume Snakes & Ladders",
                    subtitle = "${savedSnakesGame.players.size} Players • Turn ${savedSnakesGame.turnCount} • Leader #${savedSnakesGame.players.maxOf { it.position }}",
                    onClick = {
                        onButtonTapSound()
                        onResumeSnakesClick()
                    },
                    modifier = Modifier.testTag("resume_snakes_card")
                )
            }

            // Primary Action: Play Computer (Gold)
            GlossyActionButton(
                topColor = PreviewPalette.GoldTop,
                bottomColor = PreviewPalette.GoldBottom,
                borderColor = PreviewPalette.GoldBorder,
                contentColor = PreviewPalette.GoldInk,
                onClick = {
                    onButtonTapSound()
                    onPlayGameClick()
                },
                modifier = Modifier.testTag("play_game_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.play_game),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Secondary Action: Local Multiplayer (Fresh Green)
            GlossyActionButton(
                topColor = PreviewPalette.GreenTop,
                bottomColor = PreviewPalette.GreenBottom,
                borderColor = PreviewPalette.GreenBorder,
                contentColor = Color.White,
                onClick = {
                    onButtonTapSound()
                    onLocalMultiplayerClick()
                },
                modifier = Modifier.testTag("local_multiplayer_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Group,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.local_multiplayer),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Snakes & Ladders (Soft Blue)
            GlossyActionButton(
                topColor = PreviewPalette.BlueTop,
                bottomColor = PreviewPalette.BlueBottom,
                borderColor = PreviewPalette.BlueBorder,
                contentColor = Color.White,
                onClick = {
                    onButtonTapSound()
                    onSnakesAndLaddersClick()
                },
                modifier = Modifier.testTag("snakes_ladders_button")
            ) {
                SnakesAndLaddersIcon(
                    modifier = Modifier.size(26.dp),
                    iconDescription = "Snakes and Ladders"
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.snakes_and_ladders),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Daily Rewards Entry (Warm Amber-Gold — stays within warm theme!)
            GlossyActionButton(
                topColor = PreviewPalette.AmberTop,
                bottomColor = PreviewPalette.AmberBottom,
                borderColor = PreviewPalette.AmberBorder,
                contentColor = Color.White,
                badgeCount = 1,
                onClick = {
                    onButtonTapSound()
                    onOpenRewards()
                },
                modifier = Modifier.testTag("rewards_shop_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Daily Rewards",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Daily Challenge Preview Card
            PreviewCardContainer(
                borderColor = themeColors.accentBorder.copy(alpha = 0.55f),
                containerColor = themeColors.cardSurface,
                onClick = {
                    onButtonTapSound()
                    onOpenRewards()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_challenge_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(themeColors.accentMutedBg)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = if (themeColors.isDark) GoldAccent else LudoYellowDark,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Daily Challenge",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            PreviewBadgePill(text = "Preview")
                        }
                        Text(
                            text = "Win 1 Match Today",
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LudoGreen,
                        modifier = Modifier.defaultMinSize(minWidth = 54.dp, minHeight = 36.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Go",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Explore Game Modes Quick Row
            PreviewCardContainer(
                onClick = {
                    onButtonTapSound()
                    onOpenGameModes()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_game_modes_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(LudoGreen.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = null,
                            tint = LudoGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Game Modes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "Computer • Local Pass & Play • Snakes",
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = themeColors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        if (showBannerAd) {
            UnityBannerAdBar()
        }
    }
}

@Composable
private fun PreviewResumeBanner(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    PreviewCardContainer(
        borderColor = themeColors.resumeCardBorder,
        containerColor = themeColors.resumeCardBg,
        elevation = 4.dp,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(LudoGreen)
            ) {
                Icon(
                    imageVector = Icons.Filled.Restore,
                    contentDescription = title,
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = themeColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = themeColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = LudoGreen
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}
