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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow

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
        // Subtle warm gold filigree watermark behind the frameless hero
        SubtleDiceWatermarkBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                color = themeColors.accent,
                                trackColor = themeColors.cardBorder.copy(alpha = 0.55f),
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
                            tint = if (themeColors.isDark) themeColors.accent else themeColors.accentText,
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

                // 2. Combined Compact 3D Hero (Real Playable LudoBoardCanvas + Integrated Logo)
                //    with Vertical Icon-Only Shortcut Stack (Rewards, Challenge, Premium) at upper-right
                HomeCentralHeroArt(
                    sideActions = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconOnlyShortcutMedallion(
                                description = "Daily Rewards",
                                badgeCount = 1,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenRewards()
                                },
                                icon = { GiftBox3DIcon(size = 21.dp) },
                                modifier = Modifier.testTag("rewards_shop_button")
                            )

                            IconOnlyShortcutMedallion(
                                description = "Daily Challenge",
                                badgeCount = 0,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenRewards()
                                },
                                icon = { Trophy3DIcon(size = 21.dp) },
                                modifier = Modifier.testTag("daily_challenge_card")
                            )

                            IconOnlyShortcutMedallion(
                                description = "Go Premium",
                                badgeCount = 0,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenPremium()
                                },
                                icon = { VipShield3DIcon(size = 21.dp) },
                                modifier = Modifier.testTag("go_premium_button")
                            )
                        }
                    }
                )

                // 3. Two-Row Unified Game Mode Layout:
                //    Row 1: Play Computer & Local Multiplayer side by side
                //    Row 2: Snakes & Ladders centered underneath with balanced dimensions
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GameModeShowcaseCard(
                            label = "Play Computer",
                            topColor = LightPrimaryGold,
                            bottomColor = LudoYellow,
                            borderColor = LightPrimaryGoldBorder,
                            labelColor = LightInkPrimary,
                            onClick = {
                                onButtonTapSound()
                                onPlayGameClick()
                            },
                            icon = { PlayComputer3DIcon(size = 72.dp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("play_game_button")
                        )

                        GameModeShowcaseCard(
                            label = "Local Multiplayer",
                            topColor = LudoBlue,
                            bottomColor = LudoBlueDark,
                            borderColor = LudoBlueDark,
                            labelColor = Color.White,
                            onClick = {
                                onButtonTapSound()
                                onLocalMultiplayerClick()
                            },
                            icon = { LocalMultiplayer3DIcon(size = 72.dp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("local_multiplayer_button")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Spacer(modifier = Modifier.weight(0.24f))
                        GameModeShowcaseCard(
                            label = "Snakes & Ladders",
                            topColor = LudoRed,
                            bottomColor = LudoRedDark,
                            borderColor = LudoRedDark,
                            labelColor = Color.White,
                            onClick = {
                                onButtonTapSound()
                                onSnakesAndLaddersClick()
                            },
                            icon = { SnakesAndLadders3DIcon(size = 72.dp) },
                            modifier = Modifier
                                .weight(0.52f)
                                .testTag("snakes_ladders_button")
                        )
                        Spacer(modifier = Modifier.weight(0.24f))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // 4. Existing Unity Ads Banner cleanly placed above bottom navigation
            if (showBannerAd) {
                UnityBannerAdBar()
            }
        }
    }
}

/**
 * Unified Game Mode Card shared identically by Play Computer, Local Multiplayer,
 * and Snakes & Ladders so all three belong to one crisp, consistent design system.
 */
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
    val labelShape = RoundedCornerShape(12.dp)

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, themeColors.cardBorder),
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
                    .height(38.dp)
                    .clip(labelShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(0.9.dp, borderColor.copy(alpha = 0.85f), labelShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 8.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = PreviewFonts.Sans,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.1.sp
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

/**
 * Icon-only compact 3D shortcut medallion for upper-right vertical stack (Rewards / Challenge / Premium).
 * Contains NO text labels — only the 3D icon inside a sleek elevated circular medallion with a
 * full 48dp accessible touch target and TalkBack contentDescription.
 */
@Composable
private fun IconOnlyShortcutMedallion(
    description: String,
    badgeCount: Int,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .shadow(
                    elevation = 3.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(themeColors.cardSurface, themeColors.cardElevated)
                    )
                )
                .border(
                    width = 1.dp,
                    color = themeColors.accentBorder.copy(alpha = if (themeColors.isDark) 0.55f else 0.45f),
                    shape = CircleShape
                )
        ) {
            icon()
        }

        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(LudoRed)
                    .border(1.2.dp, themeColors.cardSurface, CircleShape)
            ) {
                Text(
                    text = badgeCount.toString(),
                    fontFamily = PreviewFonts.Sans,
                    color = Color.White,
                    fontSize = 8.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
