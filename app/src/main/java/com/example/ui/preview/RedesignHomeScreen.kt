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
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurfaceElevated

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

    val headerDivider = if (themeColors.isDark) {
        GoldAccent.copy(alpha = 0.24f)
    } else {
        LightPrimaryGoldBorder.copy(alpha = 0.30f)
    }
    val headerBg = if (themeColors.isDark) {
        themeColors.cardSurface.copy(alpha = 0.88f)
    } else {
        themeColors.cardSurface.copy(alpha = 0.82f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen diagonal tilted classic Ludo board pattern in Cream, Navy & Gold (zero green)
        SubtleLudoBoardBackground()

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Docked full-width header ribbon echoing Reference Image 1 in Cream, Navy & Gold
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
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
                        PlayerAvatarBadge(size = 40.dp, initial = "P")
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
                                    .width(64.dp)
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
                HorizontalDivider(thickness = 1.dp, color = headerDivider)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 2. Frameless Integrated 3D Hero Logo + Angled Ludo Board floating naturally over
                //    the full-screen tilted Ludo board background, with top-right icon-only rail.
                HomeCentralHeroArt(
                    sideActions = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            IconOnlyShortcutMedallion(
                                description = "Daily Rewards",
                                badgeCount = 1,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenRewards()
                                },
                                icon = { GiftBox3DIcon(size = 28.dp) },
                                modifier = Modifier.testTag("rewards_shop_button")
                            )

                            IconOnlyShortcutMedallion(
                                description = "Daily Challenge",
                                badgeCount = 0,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenRewards()
                                },
                                icon = { Trophy3DIcon(size = 28.dp) },
                                modifier = Modifier.testTag("daily_challenge_card")
                            )

                            IconOnlyShortcutMedallion(
                                description = "Go Premium",
                                badgeCount = 0,
                                onClick = {
                                    onButtonTapSound()
                                    onOpenPremium()
                                },
                                icon = { VipShield3DIcon(size = 28.dp) },
                                modifier = Modifier.testTag("go_premium_button")
                            )
                        }
                    }
                )

                // 3. Reference Image 1 Button Arrangement (strictly Cream, Navy, Gold + refined Garnet):
                //    Row 1: Play Computer (Gold) & Local Multiplayer (Royal Navy) side by side
                //    Row 2: Snakes & Ladders (Garnet Crimson) centered underneath with identical height
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            icon = { PlayComputer3DIcon(size = 80.dp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("play_game_button")
                        )

                        GameModeShowcaseCard(
                            label = "Local Multiplayer",
                            topColor = TabletopSurfaceElevated,
                            bottomColor = TabletopMidnight,
                            borderColor = GoldAccent,
                            labelColor = IvoryText,
                            onClick = {
                                onButtonTapSound()
                                onLocalMultiplayerClick()
                            },
                            icon = { LocalMultiplayer3DIcon(size = 80.dp) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("local_multiplayer_button")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Spacer(modifier = Modifier.weight(0.22f))
                        GameModeShowcaseCard(
                            label = "Snakes & Ladders",
                            topColor = LudoRed,
                            bottomColor = LudoRedDark,
                            borderColor = LightPrimaryGoldBorder,
                            labelColor = IvoryText,
                            onClick = {
                                onButtonTapSound()
                                onSnakesAndLaddersClick()
                            },
                            icon = { SnakesAndLadders3DIcon(size = 80.dp) },
                            modifier = Modifier
                                .weight(0.56f)
                                .testTag("snakes_ladders_button")
                        )
                        Spacer(modifier = Modifier.weight(0.22f))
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
    val cardShape = RoundedCornerShape(19.dp)
    val labelShape = RoundedCornerShape(12.dp)
    val frameGold = if (themeColors.isDark) {
        GoldAccent.copy(alpha = 0.58f)
    } else {
        LightPrimaryGoldBorder.copy(alpha = 0.58f)
    }

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(1.3.dp, frameGold),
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
                .background(
                    Brush.verticalGradient(
                        listOf(themeColors.cardSurface, themeColors.cardElevated)
                    )
                )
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
                    .height(39.dp)
                    .clip(labelShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(1.dp, borderColor.copy(alpha = 0.85f), labelShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.2.dp)
                        .padding(horizontal = 8.dp)
                        .background(Color.White.copy(alpha = 0.30f))
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = PreviewFonts.Sans,
                        fontSize = 12.5.sp,
                        lineHeight = 14.sp,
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
                .size(40.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.16f),
                    spotColor = Color.Black.copy(alpha = 0.20f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(themeColors.cardSurface, themeColors.cardElevated)
                    )
                )
                .border(
                    width = 1.2.dp,
                    color = themeColors.accentBorder.copy(alpha = if (themeColors.isDark) 0.65f else 0.55f),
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
