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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Brightness4
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.UnityBannerAdBar
import com.example.game.AppThemeMode
import com.example.game.GameSettings
import com.example.game.LudoGameState
import com.example.game.SnakesGameState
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
    val xpFraction = ((completedMatches % 5) / 5f).coerceIn(0.12f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle architectural filigree behind the frameless hero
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
                // 1. Top Bar: Monogram Crest + Coin Wallet + Theme toggle + Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onButtonTapSound()
                                onOpenProfile()
                            }
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("redesign_profile_summary")
                    ) {
                        PlayerAvatarBadge(size = 42.dp, initial = "P")
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Player",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PreviewFonts.Display,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp
                                ),
                                color = themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (completedMatches == 0) "Offline Ready" else "$completedMatches Matches",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontSize = 10.sp
                                ),
                                color = themeColors.textSecondary,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { xpFraction },
                                color = PreviewPalette.GoldTop,
                                trackColor = if (themeColors.isDark) {
                                    PreviewPalette.HairlineBorderDark
                                } else {
                                    PreviewPalette.HairlineBorderLight.copy(alpha = 0.7f)
                                },
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(3.5.dp)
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
                                AppThemeMode.SYSTEM_DEFAULT -> Icons.Outlined.Brightness4
                                AppThemeMode.LIGHT -> Icons.Outlined.LightMode
                                AppThemeMode.DARK -> Icons.Outlined.DarkMode
                            },
                            contentDescription = "Switch theme (${settings.themeMode.displayName})",
                            tint = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest,
                            modifier = Modifier.size(21.dp)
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
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open Settings",
                            tint = themeColors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                // 2 & 3. Frameless Ludo Master 3D Logo + Transparent 3D Ludo Board directly on background
                HomeCentralHeroArt(
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )

                // 4. Primary Game Mode Buttons (Play Computer & Local Multiplayer — integrated 3D cutouts)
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
                        icon = { PlayComputer3DIcon(size = 86.dp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("play_game_button")
                    )

                    GameModeShowcaseCard(
                        label = "Local Multiplayer",
                        topColor = PreviewPalette.ForestLight,
                        bottomColor = PreviewPalette.Forest,
                        borderColor = PreviewPalette.ForestDark,
                        labelColor = Color(0xFFF9F6EE),
                        onClick = {
                            onButtonTapSound()
                            onLocalMultiplayerClick()
                        },
                        icon = { LocalMultiplayer3DIcon(size = 86.dp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("local_multiplayer_button")
                    )
                }

                // 5. Third Main Game Mode Button (Snakes & Ladders — integrated transparent 3D cutout)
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

                // 6. Compact Shortcut Row: tiny aligned icons for Rewards, Challenge, and Premium
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    CompactShortcutIcon(
                        label = "Rewards",
                        badgeCount = 1,
                        onClick = {
                            onButtonTapSound()
                            onOpenRewards()
                        },
                        icon = { GiftBox3DIcon(size = 18.dp) },
                        modifier = Modifier.testTag("rewards_shop_button")
                    )

                    CompactShortcutIcon(
                        label = "Challenge",
                        badgeCount = 0,
                        onClick = {
                            onButtonTapSound()
                            onOpenRewards()
                        },
                        icon = { Trophy3DIcon(size = 18.dp) },
                        modifier = Modifier.testTag("daily_challenge_card")
                    )

                    CompactShortcutIcon(
                        label = "Premium",
                        badgeCount = 0,
                        onClick = {
                            onButtonTapSound()
                            onOpenPremium()
                        },
                        icon = { VipShield3DIcon(size = 18.dp) },
                        modifier = Modifier.testTag("go_premium_button")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
            }

            // 7. Existing Unity Ads Banner cleanly placed above bottom navigation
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
    val cardShape = RoundedCornerShape(18.dp)
    val labelShape = RoundedCornerShape(11.dp)
    val cardBorder = if (themeColors.isDark) {
        PreviewPalette.HairlineBorderDark
    } else {
        PreviewPalette.HairlineBorderLight
    }

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp),
        border = BorderStroke(0.9.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .height(142.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 7.dp, start = 7.dp, end = 7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                icon()
            }

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(labelShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(0.9.dp, borderColor.copy(alpha = 0.8f), labelShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 10.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = PreviewFonts.Sans,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp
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
    val cardShape = RoundedCornerShape(18.dp)
    val buttonShape = RoundedCornerShape(12.dp)
    val cardBorder = if (themeColors.isDark) {
        PreviewPalette.HairlineBorderDark
    } else {
        PreviewPalette.HairlineBorderLight
    }

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp),
        border = BorderStroke(0.9.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            SnakesAndLadders3DIcon(size = 78.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(buttonShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(PreviewPalette.BlueTop, PreviewPalette.BlueBottom)
                        )
                    )
                    .border(0.9.dp, PreviewPalette.BlueBorder.copy(alpha = 0.85f), buttonShape)
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Snakes & Ladders",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PreviewFonts.Sans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = Color(0xFFF9F6EE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Classic Board • Race to 100",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = PreviewFonts.Sans,
                            fontSize = 10.sp,
                            letterSpacing = 0.3.sp
                        ),
                        color = PreviewPalette.GoldHighlight.copy(alpha = 0.90f),
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = PreviewPalette.GoldHighlight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Ultra-compact shortcut micro-chip for secondary actions (Rewards / Challenge / Premium).
 * Visually slim (36dp pill inside a 48dp touch target) so the 3 game modes dominate the hierarchy.
 */
@Composable
private fun CompactShortcutIcon(
    label: String,
    badgeCount: Int,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    val chipBg = if (themeColors.isDark) {
        PreviewPalette.ForestDark.copy(alpha = 0.65f)
    } else {
        themeColors.cardSurface
    }
    val chipBorder = if (themeColors.isDark) {
        PreviewPalette.GoldBorder.copy(alpha = 0.50f)
    } else {
        PreviewPalette.GoldBorder.copy(alpha = 0.40f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(50))
                .background(chipBg)
                .border(0.8.dp, chipBorder, RoundedCornerShape(50))
                .padding(horizontal = 10.dp)
        ) {
            icon()
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = themeColors.textSecondary,
                maxLines = 1
            )
        }

        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 1.dp, y = 2.dp)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(PreviewPalette.CrimsonMuted)
                    .border(1.dp, themeColors.cardSurface, CircleShape)
            ) {
                Text(
                    text = badgeCount.toString(),
                    fontFamily = PreviewFonts.Sans,
                    color = Color.White,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
