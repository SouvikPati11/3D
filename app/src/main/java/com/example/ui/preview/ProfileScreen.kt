package com.example.ui.preview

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.game.GameSettings
import com.example.ui.theme.LudoTheme

@Composable
fun ProfileScreen(
    settings: GameSettings,
    onBackClick: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onButtonTapSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStatsDialog by remember { mutableStateOf(false) }
    val themeColors = LudoTheme.colors
    val totalGames = settings.processedMatchIds.size
    val unlockedThemes = settings.unlockedBoardThemes.size
    val bonusClaims = settings.claimedResultBonusMatchIds.size
    val bonusRatePercent = if (totalGames > 0) ((bonusClaims * 100) / totalGames).coerceIn(0, 100) else null
    val level = (totalGames / 5) + 1
    val xpWithinLevel = totalGames % 5
    val goldAccent = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
    val forestAccent = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest
    val slateAccent = if (themeColors.isDark) Color(0xFF8AB5AF) else PreviewPalette.BlueTop
    val dividerColor = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight

    Column(modifier = modifier.fillMaxSize()) {
        PreviewTopHeader(
            title = "Profile",
            coinsBalance = settings.coinsBalance,
            onBackClick = {
                onButtonTapSound()
                onBackClick()
            },
            onAddCoinsClick = {
                onButtonTapSound()
                onOpenShop()
            },
            trailingAction = {
                IconButton(
                    onClick = {
                        onButtonTapSound()
                        onOpenSettings()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_settings_icon")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = themeColors.textPrimary
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Engraved Monogram Crest + Level Card (Offline local profile — no login required)
            PreviewCardContainer(
                borderColor = PreviewPalette.GoldBorder.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    PlayerAvatarBadge(size = 80.dp, showLaurel = true, initial = "P")
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Player",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = "Offline Local Profile • No Login Needed",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                            color = themeColors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PreviewPalette.Forest
                            ) {
                                Text(
                                    text = "Level $level",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = PreviewFonts.Sans,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = PreviewPalette.GoldHighlight,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            PreviewBadgePill(text = "Local XP")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (xpWithinLevel / 5f).coerceIn(0.08f, 1f) },
                            color = PreviewPalette.GoldTop,
                            trackColor = dividerColor.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$xpWithinLevel / 5 matches to next level",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PreviewFonts.Sans,
                                fontSize = 10.5.sp
                            ),
                            color = themeColors.textSecondary
                        )
                    }
                }
            }

            // Stats Row (uses real local persisted counts)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProfileStatTile(
                    icon = Icons.Outlined.EmojiEvents,
                    iconColor = goldAccent,
                    value = bonusClaims.toString(),
                    label = "Bonus Wins",
                    modifier = Modifier.weight(1f)
                )
                ProfileStatTile(
                    icon = Icons.Outlined.SportsEsports,
                    iconColor = forestAccent,
                    value = totalGames.toString(),
                    label = "Total Games",
                    modifier = Modifier.weight(1f)
                )
                ProfileStatTile(
                    icon = Icons.Outlined.GridView,
                    iconColor = slateAccent,
                    value = "$unlockedThemes/4",
                    label = "Themes",
                    modifier = Modifier.weight(1f)
                )
            }

            // Compact Win Rate Summary Card
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Bonus Win Rate",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = bonusRatePercent?.let { "$it%" } ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Sans,
                                fontWeight = FontWeight.Bold
                            ),
                            color = goldAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (bonusRatePercent ?: 0) / 100f },
                        color = PreviewPalette.Forest,
                        trackColor = dividerColor.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = if (totalGames == 0) {
                            "Complete a match to begin recording local performance."
                        } else {
                            "Based on $bonusClaims claimed bonus wins across $totalGames completed matches."
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                        color = themeColors.textSecondary
                    )
                }
            }

            // Profile Action Menu
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ProfileMenuRow(
                        icon = Icons.Outlined.MonetizationOn,
                        iconColor = goldAccent,
                        title = "My Wallet",
                        trailingText = formatCompactCoins(settings.coinsBalance),
                        onClick = {
                            onButtonTapSound()
                            onOpenShop()
                        },
                        modifier = Modifier.testTag("profile_wallet_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    ProfileMenuRow(
                        icon = Icons.Outlined.BarChart,
                        iconColor = slateAccent,
                        title = "Game Statistics",
                        onClick = {
                            onButtonTapSound()
                            showStatsDialog = true
                        },
                        modifier = Modifier.testTag("profile_stats_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    ProfileMenuRow(
                        icon = Icons.Outlined.Settings,
                        iconColor = forestAccent,
                        title = "Settings",
                        onClick = {
                            onButtonTapSound()
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("profile_settings_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        iconColor = goldAccent,
                        title = "Help & Support",
                        onClick = {
                            onButtonTapSound()
                            onOpenHelp()
                        },
                        modifier = Modifier.testTag("profile_help_row")
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = dividerColor)
                    ProfileMenuRow(
                        icon = Icons.Outlined.Info,
                        iconColor = PreviewPalette.CrimsonMuted,
                        title = "About App",
                        trailingText = "v${BuildConfig.VERSION_NAME}",
                        onClick = {
                            onButtonTapSound()
                            onOpenAbout()
                        },
                        modifier = Modifier.testTag("profile_about_row")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showStatsDialog) {
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    text = "Local Game Statistics",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Recorded Completed Matches: $totalGames", fontFamily = PreviewFonts.Sans, color = themeColors.textPrimary)
                    Text("• Claimed Winner Bonuses: $bonusClaims", fontFamily = PreviewFonts.Sans, color = themeColors.textPrimary)
                    Text("• Coins Balance: ${formatCompactCoins(settings.coinsBalance)}", fontFamily = PreviewFonts.Sans, color = themeColors.textPrimary)
                    Text("• Board Themes Unlocked: $unlockedThemes of 4", fontFamily = PreviewFonts.Sans, color = themeColors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Note: Detailed Win Streak and lifetime Total Wins tracking are not stored in the current local schema yet.",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
                        color = themeColors.textSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }) {
                    Text("Close", fontFamily = PreviewFonts.Sans, color = forestAccent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ProfileStatTile(
    icon: ImageVector,
    iconColor: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    PreviewCardContainer(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = PreviewFonts.Display,
                    fontWeight = FontWeight.Bold
                ),
                color = themeColors.textPrimary,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontSize = 10.5.sp
                ),
                color = themeColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(iconColor.copy(alpha = 0.12f))
                .border(0.6.dp, iconColor.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = PreviewFonts.Sans,
                fontWeight = FontWeight.SemiBold
            ),
            color = themeColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.Bold
                ),
                color = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = themeColors.textSecondary
        )
    }
}
