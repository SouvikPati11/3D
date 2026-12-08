package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.UnityBannerAdBar
import com.example.game.AiDifficulty
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.SnakesGameState
import com.example.ui.components.LudoGameButton
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowDark

@Composable
fun HomeScreen(
    settings: GameSettings,
    savedGame: LudoGameState?,
    onPlayGameClick: () -> Unit,
    onSelectPlayersClick: () -> Unit,
    onResumeMatchClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onQuickDifficultyChange: (AiDifficulty) -> Unit,
    onButtonTapSound: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    savedSnakesGame: SnakesGameState? = null,
    onLocalMultiplayerClick: () -> Unit = {},
    onSnakesAndLaddersClick: () -> Unit = {},
    onResumeSnakesClick: () -> Unit = {},
    onToggleMusic: () -> Unit = {},
    onPrivacyModeChange: (Boolean) -> Unit = {},
    onWatchRewardedAd: () -> Unit = {},
    onSelectOrUnlockCosmetic: (String, Int) -> Unit = { _, _ -> },
    rewardStatusMessage: String? = null,
    showBannerAd: Boolean = true
) {
    var activeModal by remember { mutableStateOf(HomeModal.NONE) }
    val themeColors = LudoTheme.colors

    Box(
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Hero Tabletop Card
                Card(
                    shape = RoundedCornerShape(26.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    border = BorderStroke(1.2.dp, themeColors.accentBorder.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ludo_hero),
                            contentDescription = "Ludo Master 3D luxury tabletop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            themeColors.heroScrimBottom
                                        )
                                    )
                                )
                        )

                        // Top-left Coins Balance Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .clickable {
                                    onButtonTapSound()
                                    activeModal = HomeModal.REWARDS_SHOP
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("coins_balance_badge")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins balance",
                                tint = GoldAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${settings.coinsBalance} Coins",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryText
                            )
                        }

                        // Top-right Theme Mode Pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .clickable {
                                    onButtonTapSound()
                                    activeModal = HomeModal.GAME_SETTINGS
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = when (settings.themeMode) {
                                    AppThemeMode.SYSTEM_DEFAULT -> Icons.Filled.Brightness4
                                    AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                                },
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = settings.themeMode.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = IvoryText
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(LudoRed, LudoGreen, Color(0xFFF0B400), LudoBlue).forEach { color ->
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = MaterialTheme.typography.headlineLarge,
                                color = IvoryText
                            )
                            Text(
                                text = stringResource(id = R.string.offline_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Resume Saved Ludo Match Card
                if (savedGame != null) {
                    ResumeMatchBannerCard(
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
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Resume Saved Snakes & Ladders Match Card
                if (savedSnakesGame != null) {
                    ResumeMatchBannerCard(
                        title = "Resume Snakes & Ladders",
                        subtitle = "${savedSnakesGame.players.size} Players • Turn ${savedSnakesGame.turnCount} • Leader #${savedSnakesGame.players.maxOf { it.position }}",
                        onClick = {
                            onButtonTapSound()
                            onResumeSnakesClick()
                        },
                        modifier = Modifier.testTag("resume_snakes_card")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Game Mode 1: Play vs AI (Primary CTA)
                LudoGameButton(
                    onClick = {
                        onButtonTapSound()
                        onPlayGameClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("play_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SmartToy,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.play_game),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Game Mode 2: Local Multiplayer Ludo (Pass & Play)
                HomeMenuRowCard(
                    title = stringResource(id = R.string.local_multiplayer),
                    subtitle = "2, 3, or 4 Players • Ludo Pass & Play",
                    icon = Icons.Filled.Group,
                    accentColor = LudoBlue,
                    onClick = {
                        onButtonTapSound()
                        onLocalMultiplayerClick()
                    },
                    modifier = Modifier.testTag("local_multiplayer_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Game Mode 3: Snakes & Ladders
                HomeMenuRowCard(
                    title = stringResource(id = R.string.snakes_and_ladders),
                    subtitle = "2–4 Players • Classic 1–100 Adventure",
                    icon = Icons.Filled.Stairs,
                    accentColor = LudoGreen,
                    onClick = {
                        onButtonTapSound()
                        onSnakesAndLaddersClick()
                    },
                    modifier = Modifier.testTag("snakes_ladders_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // AI Match Setup Quick Row
                HomeMenuRowCard(
                    title = stringResource(id = R.string.select_players),
                    subtitle = "${settings.defaultPlayerCount} Players • ${settings.defaultDifficulty.displayName} AI • Color Picker",
                    icon = Icons.Filled.PlayArrow,
                    accentColor = themeColors.accentText,
                    onClick = {
                        onButtonTapSound()
                        onSelectPlayersClick()
                    },
                    modifier = Modifier.testTag("select_players_button")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Utility Grid Row 1
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HomeMenuGridTile(
                        title = stringResource(id = R.string.game_settings),
                        subtitle = "${
                            when (settings.themeMode) {
                                AppThemeMode.SYSTEM_DEFAULT -> "Auto"
                                AppThemeMode.LIGHT -> "Light"
                                AppThemeMode.DARK -> "Dark"
                            }
                        } • ${if (settings.isOverAgeLimit) "13+" else "Child-Safe"}",
                        icon = Icons.Filled.Settings,
                        accentColor = themeColors.accentText,
                        onClick = {
                            onButtonTapSound()
                            activeModal = HomeModal.GAME_SETTINGS
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_settings_button")
                    )
                    HomeMenuGridTile(
                        title = stringResource(id = R.string.sound_settings),
                        subtitle = "SFX ${if (settings.soundEnabled) "On" else "Off"} • Music ${if (settings.musicEnabled) "On" else "Off"}",
                        icon = if (settings.soundEnabled || settings.musicEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        accentColor = LudoGreen,
                        onClick = {
                            onButtonTapSound()
                            activeModal = HomeModal.SOUND_SETTINGS
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sound_settings_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Utility Grid Row 2
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HomeMenuGridTile(
                        title = stringResource(id = R.string.how_to_play),
                        subtitle = "Ludo & Snakes Rules",
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        accentColor = if (themeColors.isDark) GoldAccent else LudoYellowDark,
                        onClick = {
                            onButtonTapSound()
                            activeModal = HomeModal.HOW_TO_PLAY
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("how_to_play_button")
                    )
                    HomeMenuGridTile(
                        title = stringResource(id = R.string.about),
                        subtitle = "v1.0.0 • Privacy",
                        icon = Icons.Filled.Info,
                        accentColor = LudoRed,
                        onClick = {
                            onButtonTapSound()
                            activeModal = HomeModal.ABOUT
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("about_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Coins & Cosmetic Rewards Center Row
                HomeMenuRowCard(
                    title = stringResource(id = R.string.rewards_shop),
                    subtitle = "${settings.coinsBalance} Coins • Watch optional ad for +100 Coins",
                    icon = Icons.Filled.CardGiftcard,
                    accentColor = if (themeColors.isDark) GoldAccent else LudoYellowDark,
                    onClick = {
                        onButtonTapSound()
                        activeModal = HomeModal.REWARDS_SHOP
                    },
                    modifier = Modifier.testTag("rewards_shop_button")
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            if (showBannerAd) {
                UnityBannerAdBar()
            }
        }
    }

    HomeModalsHost(
        activeModal = activeModal,
        settings = settings,
        rewardStatusMessage = rewardStatusMessage,
        onDismiss = { activeModal = HomeModal.NONE },
        onToggleSound = onToggleSound,
        onToggleMusic = onToggleMusic,
        onToggleVibration = onToggleVibration,
        onQuickDifficultyChange = onQuickDifficultyChange,
        onThemeModeChange = onThemeModeChange,
        onPrivacyModeChange = onPrivacyModeChange,
        onWatchRewardedAd = onWatchRewardedAd,
        onSelectOrUnlockCosmetic = onSelectOrUnlockCosmetic,
        onButtonTapSound = onButtonTapSound
    )
}

@Composable
private fun ResumeMatchBannerCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.6.dp, themeColors.resumeCardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.resumeCardBg),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LudoGreen)
            ) {
                Icon(
                    imageVector = Icons.Filled.Restore,
                    contentDescription = title,
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = themeColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = themeColors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = LudoGreen,
                shadowElevation = 2.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Continue",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Resume",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMenuRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = if (themeColors.isDark) 0.20f else 0.14f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = themeColors.textPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary)
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = themeColors.textSecondary
            )
        }
    }
}

@Composable
private fun HomeMenuGridTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 92.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = if (themeColors.isDark) 0.20f else 0.14f))
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = themeColors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary)
        }
    }
}
