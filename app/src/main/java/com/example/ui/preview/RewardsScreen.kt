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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdConstants
import com.example.game.GameSettings
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowDark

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

    val missions = listOf(
        MissionPreview(
            id = "play_ludo",
            title = "Play 2 Ludo Matches",
            progressLabel = "${playedCount.coerceAtMost(2)} / 2",
            progress = (playedCount.coerceAtMost(2) / 2f),
            icon = Icons.Filled.EmojiEvents,
            accent = if (themeColors.isDark) GoldAccent else LudoYellowDark,
            action = MissionTarget.LUDO_AI
        ),
        MissionPreview(
            id = "win_match",
            title = "Win 1 Match",
            progressLabel = "${bonusClaimedCount.coerceAtMost(1)} / 1",
            progress = bonusClaimedCount.coerceAtMost(1).toFloat(),
            icon = Icons.Filled.WorkspacePremium,
            accent = LudoGreen,
            action = MissionTarget.LUDO_AI
        ),
        MissionPreview(
            id = "play_snakes",
            title = "Play Snakes & Ladders",
            progressLabel = "0 / 1",
            progress = 0f,
            icon = Icons.Filled.Casino,
            accent = LudoBlue,
            action = MissionTarget.SNAKES
        )
    )

    val achievements = listOf(
        AchievementPreview("First Match", "Finish your first game", Icons.Filled.EmojiEvents, LudoYellowDark, playedCount >= 1),
        AchievementPreview("Collector", "Unlock a board theme", Icons.Filled.Star, LudoRed, settings.unlockedBoardThemes.size >= 2),
        AchievementPreview("Champion", "Claim a winner bonus", Icons.Filled.WorkspacePremium, LudoGreen, bonusClaimedCount >= 1),
        AchievementPreview("Safe Player", "Play in offline mode", Icons.Filled.Shield, LudoBlue, true)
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
                borderColor = LudoGreen,
                containerColor = themeColors.resumeCardBg,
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
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LudoRed.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            tint = LudoRed,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instant Coin Reward",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = themeColors.textPrimary
                        )
                        Text(
                            text = if (!rewardStatusMessage.isNullOrBlank()) {
                                rewardStatusMessage
                            } else {
                                "Watch an optional ad for +${AdConstants.REWARDED_COINS_AMOUNT} Coins"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.textSecondary,
                            maxLines = 2
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isRewardedAdBusy) themeColors.disabledBg else LudoGreen,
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = if (isRewardedAdBusy) "..." else "Claim",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isRewardedAdBusy) themeColors.disabledText else Color.White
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = themeColors.textPrimary
                    )
                    Text(
                        text = "Login for 7 days for bonus rewards",
                        style = MaterialTheme.typography.labelSmall,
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
                // Day 7 Special Reward Card (spans 2 columns)
                PreviewCardContainer(
                    borderColor = PreviewPalette.GoldBorder,
                    containerColor = if (themeColors.isDark) Color(0xFF33260A) else Color(0xFFFFF4CC),
                    onClick = {
                        onButtonTapSound()
                        previewDialog = "Day 7 Special Reward" to
                            "The Day 7 chest is a UI preview only. Persistent daily streak tracking will be added in a future update."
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
                            .defaultMinSize(minHeight = 90.dp)
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        CoinPackIllustration(tier = 3, modifier = Modifier.size(width = 62.dp, height = 50.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Day 7",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (themeColors.isDark) GoldAccent else LudoYellowDark
                            )
                            Text(
                                text = "Special Chest",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = themeColors.textPrimary
                            )
                            Text(
                                text = "500 Coins",
                                style = MaterialTheme.typography.labelSmall,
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = themeColors.textPrimary
                        )
                        PreviewBadgePill(text = "Preview")
                    }

                    missions.forEachIndexed { idx, mission ->
                        if (idx > 0) {
                            HorizontalDivider(color = themeColors.cardBorder.copy(alpha = 0.55f))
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
                                    .background(mission.accent.copy(alpha = 0.14f))
                            ) {
                                Icon(mission.icon, contentDescription = null, tint = mission.accent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = mission.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = themeColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = mission.progressLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = themeColors.textSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { mission.progress },
                                    color = LudoGreen,
                                    trackColor = themeColors.cardBorder.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LudoGreen,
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
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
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
                        borderColor = if (ach.unlocked) ach.color.copy(alpha = 0.7f) else themeColors.cardBorder,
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
                                        if (ach.unlocked) ach.color.copy(alpha = 0.18f)
                                        else themeColors.cardBorder.copy(alpha = 0.25f)
                                    )
                            ) {
                                Icon(
                                    imageVector = ach.icon,
                                    contentDescription = ach.title,
                                    tint = if (ach.unlocked) ach.color else themeColors.disabledText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = ach.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
            title = { Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = themeColors.textPrimary) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = themeColors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { previewDialog = null }) {
                    Text("OK", color = LudoGreen, fontWeight = FontWeight.Bold)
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
        borderColor = if (reward.day == 1) LudoGreen else themeColors.cardBorder,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 90.dp)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Day ${reward.day}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = themeColors.textSecondary
            )
            CoinEmblem(size = 28.dp)
            if (reward.day == 1) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(PreviewPalette.GreenTop, PreviewPalette.GreenBottom)))
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Preview day 1", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            } else {
                Text(
                    text = "${reward.coins}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = themeColors.textPrimary
                )
            }
        }
    }
}
