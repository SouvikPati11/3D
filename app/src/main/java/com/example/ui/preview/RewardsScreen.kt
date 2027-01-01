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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdConstants
import com.example.game.GameSettings
import com.example.ui.theme.LudoTheme

private data class DailyRewardDay(val day: Int, val coins: Int, val isSpecial: Boolean = false)

private data class MissionPreview(
    val id: String,
    val title: String,
    val progressLabel: String,
    val progress: Float,
    val icon: ImageVector,
    val accent: Color,
    val action: MissionTarget
)

private enum class MissionTarget { LUDO_AI, SNAKES }

private data class AchievementPreview(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val unlocked: Boolean
)

private val SEVEN_DAY_REWARDS = listOf(
    DailyRewardDay(1, 50),
    DailyRewardDay(2, 75),
    DailyRewardDay(3, 100),
    DailyRewardDay(4, 150),
    DailyRewardDay(5, 200),
    DailyRewardDay(6, 250),
    DailyRewardDay(7, 500, isSpecial = true)
)

@Composable
fun RewardsScreen(
    settings: GameSettings,
    rewardStatusMessage: String?,
    isRewardedAdBusy: Boolean,
    onBackClick: () -> Unit,
    onOpenShop: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onPlayComputer: () -> Unit,
    onPlaySnakes: () -> Unit,
    onButtonTapSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val themeColors = LudoTheme.colors
    val playedCount = settings.processedMatchIds.size
    val bonusClaimedCount = settings.claimedResultBonusMatchIds.size
    val goldAccent = if (themeColors.isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight
    val forestAccent = if (themeColors.isDark) PreviewPalette.GoldHighlight else PreviewPalette.Forest

    val missions = listOf(
        MissionPreview(
            id = "play_ludo",
            title = "Play 2 Ludo Matches",
            progressLabel = "${playedCount.coerceAtMost(2)} / 2",
            progress = (playedCount.coerceAtMost(2) / 2f),
            icon = Icons.Outlined.EmojiEvents,
            accent = goldAccent,
            action = MissionTarget.LUDO_AI
        ),
        MissionPreview(
            id = "win_match",
            title = "Win 1 Match",
            progressLabel = "${bonusClaimedCount.coerceAtMost(1)} / 1",
            progress = bonusClaimedCount.coerceAtMost(1).toFloat(),
            icon = Icons.Outlined.WorkspacePremium,
            accent = forestAccent,
            action = MissionTarget.LUDO_AI
        ),
        MissionPreview(
            id = "play_snakes",
            title = "Play Snakes & Ladders",
            progressLabel = "0 / 1",
            progress = 0f,
            icon = Icons.Outlined.Casino,
            accent = if (themeColors.isDark) Color(0xFF8AB5AF) else PreviewPalette.BlueTop,
            action = MissionTarget.SNAKES
        )
    )

    val achievements = listOf(
        AchievementPreview("First Match", "Finish your first game", Icons.Outlined.EmojiEvents, goldAccent, playedCount >= 1),
        AchievementPreview("Collector", "Unlock a board theme", Icons.Outlined.StarOutline, PreviewPalette.CrimsonMuted, settings.unlockedBoardThemes.size >= 2),
        AchievementPreview("Champion", "Claim a winner bonus", Icons.Outlined.WorkspacePremium, forestAccent, bonusClaimedCount >= 1),
        AchievementPreview("Safe Player", "Play in offline mode", Icons.Outlined.Shield, if (themeColors.isDark) Color(0xFF8AB5AF) else PreviewPalette.BlueTop, true)
    )

    Column(modifier = modifier.fillMaxSize()) {
        PreviewTopHeader(
            title = "Rewards",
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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Connected real Rewarded Ad Bonus
            PreviewCardContainer(
                borderColor = PreviewPalette.Forest.copy(alpha = 0.55f),
                containerColor = if (themeColors.isDark) PreviewPalette.LiveChipDarkBg else PreviewPalette.LiveChipLightBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(themeColors.cardSurface)
                            .border(0.8.dp, PreviewPalette.GoldBorder.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    ) {
                        GiftBox3DIcon(size = 26.dp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instant Coin Reward",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = if (!rewardStatusMessage.isNullOrBlank()) {
                                rewardStatusMessage
                            } else {
                                "Watch an optional ad for +${AdConstants.REWARDED_COINS_AMOUNT} Coins"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = PreviewFonts.Sans),
                            color = themeColors.textSecondary,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isRewardedAdBusy) themeColors.disabledBg else PreviewPalette.Forest,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 68.dp, minHeight = 40.dp)
                            .clickable(enabled = !isRewardedAdBusy) {
                                onButtonTapSound()
                                onWatchRewardedAd()
                            }
                            .testTag("rewards_watch_ad_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isRewardedAdBusy) "..." else "Claim",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isRewardedAdBusy) themeColors.disabledText else PreviewPalette.GoldHighlight
                            )
                        }
                    }
                }
            }

            // Daily Login Rewards 7-Day Calendar (UI Preview)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Daily Login Rewards",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PreviewFonts.Display,
                            fontWeight = FontWeight.Bold
                        ),
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "Login for 7 days for bonus rewards",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                        color = themeColors.textSecondary
                    )
                }
                PreviewBadgePill(text = "UI Preview")
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SEVEN_DAY_REWARDS.take(4).forEach { reward ->
                    DayRewardTile(
                        reward = reward,
                        onClick = {
                            onButtonTapSound()
                            previewDialog = "Daily Reward Preview" to
                                "Day ${reward.day} (${reward.coins} Coins) is a UI preview only. Persistent daily login streaks are not wired yet, so no coins were added."
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SEVEN_DAY_REWARDS.subList(4, 6).forEach { reward ->
                    DayRewardTile(
                        reward = reward,
                        onClick = {
                            onButtonTapSound()
                            previewDialog = "Daily Reward Preview" to
                                "Day ${reward.day} (${reward.coins} Coins) is a UI preview only. No coins were added."
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Day 7 Special Reward Card (refined milled-gold render, NO cartoon chest)
                PreviewCardContainer(
                    borderColor = PreviewPalette.GoldBorder,
                    containerColor = if (themeColors.isDark) PreviewPalette.PreviewChipDarkBg else PreviewPalette.PreviewChipLightBg,
                    onClick = {
                        onButtonTapSound()
                        previewDialog = "Day 7 Special Reward" to
                            "The Day 7 reserve is a UI preview only. Persistent daily streak tracking will be added in a future update."
                    },
                    modifier = Modifier
                        .weight(2f)
                        .testTag("reward_day_7_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 92.dp)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        CoinPackIllustration(tier = 3, modifier = Modifier.size(width = 64.dp, height = 54.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Day 7",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = PreviewFonts.Display,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = goldAccent
                            )
                            Text(
                                text = "Grand Reserve",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = themeColors.textPrimary
                            )
                            Text(
                                text = "500 Coins",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = PreviewFonts.Sans),
                                color = themeColors.textSecondary
                            )
                        }
                    }
                }
            }

            // Daily Missions
            PreviewCardContainer(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Daily Missions",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PreviewFonts.Display,
                                fontWeight = FontWeight.Bold
                            ),
                            color = themeColors.textPrimary
                        )
                        PreviewBadgePill(text = "Preview")
                    }

                    missions.forEachIndexed { idx, mission ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(mission.accent.copy(alpha = 0.12f))
                                    .border(0.7.dp, mission.accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            ) {
                                Icon(mission.icon, contentDescription = null, tint = mission.accent, modifier = Modifier.size(19.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = mission.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = PreviewFonts.Sans,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = themeColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mission.progressLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = PreviewFonts.Sans,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = themeColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { mission.progress },
                                    color = PreviewPalette.Forest,
                                    trackColor = if (themeColors.isDark) {
                                        PreviewPalette.HairlineBorderDark
                                    } else {
                                        PreviewPalette.HairlineBorderLight.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PreviewPalette.Forest,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 52.dp, minHeight = 36.dp)
                                    .clickable {
                                        onButtonTapSound()
                                        when (mission.action) {
                                            MissionTarget.LUDO_AI -> onPlayComputer()
                                            MissionTarget.SNAKES -> onPlaySnakes()
                                        }
                                    }
                                    .testTag("mission_go_${mission.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "Go",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = PreviewFonts.Sans,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = PreviewPalette.GoldHighlight
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Achievements
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Achievements",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
                PreviewBadgePill(text = "Local Preview")
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                achievements.forEach { ach ->
                    PreviewCardContainer(
                        borderColor = if (ach.unlocked) ach.color.copy(alpha = 0.65f) else null,
                        onClick = {
                            onButtonTapSound()
                            previewDialog = ach.title to "${ach.subtitle}\n\nStatus: ${if (ach.unlocked) "Unlocked (local progress)" else "Locked (preview)"}"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (ach.unlocked) ach.color.copy(alpha = 0.14f)
                                        else themeColors.cardBorder.copy(alpha = 0.2f)
                                    )
                                    .border(
                                        0.9.dp,
                                        if (ach.unlocked) ach.color.copy(alpha = 0.55f) else Color.Transparent,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = ach.icon,
                                    contentDescription = ach.title,
                                    tint = if (ach.unlocked) ach.color else themeColors.disabledText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PreviewFonts.Sans,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = themeColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    previewDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { previewDialog = null },
            containerColor = themeColors.cardElevated,
            title = {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = PreviewFonts.Display,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
            },
            text = {
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = PreviewFonts.Sans),
                    color = themeColors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { previewDialog = null }) {
                    Text(
                        "OK",
                        fontFamily = PreviewFonts.Sans,
                        color = forestAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun DayRewardTile(
    reward: DailyRewardDay,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    PreviewCardContainer(
        borderColor = if (reward.day == 1) PreviewPalette.Forest else null,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 92.dp)
                .padding(horizontal = 4.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Day ${reward.day}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = PreviewFonts.Sans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                ),
                color = themeColors.textSecondary
            )
            CoinEmblem(size = 26.dp)
            if (reward.day == 1) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(PreviewPalette.Forest)
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Preview day 1",
                        tint = PreviewPalette.GoldHighlight,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else {
                Text(
                    text = "${reward.coins}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = PreviewFonts.Sans,
                        fontWeight = FontWeight.Bold
                    ),
                    color = themeColors.textPrimary
                )
            }
        }
    }
}
