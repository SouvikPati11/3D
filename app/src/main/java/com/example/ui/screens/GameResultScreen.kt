package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdConstants
import com.example.ads.UnityBannerAdBar
import com.example.game.PlayerColor
import com.example.ui.components.LudoGameButton
import com.example.ui.components.palette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellowLight
import kotlin.random.Random

private data class ConfettiSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun GameResultScreen(
    winnerColor: PlayerColor,
    winnerName: String,
    turnsPlayed: Int,
    capturesMade: Int,
    onPlayAgain: () -> Unit,
    onBackToHome: () -> Unit,
    secondaryStatLabel: String = "Captures",
    coinsBalance: Int = 0,
    rewardStatusMessage: String? = null,
    onWatchRewardedAd: (() -> Unit)? = null,
    isHumanLossAgainstComputer: Boolean = false,
    coinDelta: Int? = null,
    isRewardedAdBusy: Boolean = false,
    bonusAlreadyClaimed: Boolean = false,
    walletErrorMessage: String? = null,
    onRetryWallet: (() -> Unit)? = null,
    showBannerAd: Boolean = true
) {
    val themeColors = LudoTheme.colors
    val palette = winnerColor.palette()
    val uiAccent = palette.uiAccent(themeColors.isDark)
    val infiniteTransition = rememberInfiniteTransition(label = "victory_celebration")

    val trophyScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_pulse"
    )

    val confettiPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_fall"
    )

    val confettiParticles = remember {
        val colors = listOf(GoldAccent, LudoRedLight, LudoGreenLight, LudoYellowLight, LudoBlueLight)
        List(36) { idx ->
            ConfettiSpec(
                xFraction = Random(idx * 37).nextFloat(),
                yOffset = Random(idx * 91).nextFloat(),
                speed = 0.7f + Random(idx * 17).nextFloat() * 0.6f,
                radius = 6f + Random(idx * 53).nextFloat() * 8f,
                color = colors[idx % colors.size]
            )
        }
    }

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
            .testTag("game_result_screen")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            confettiParticles.forEach { particle ->
                val yNorm = (particle.yOffset + confettiPhase * particle.speed) % 1f
                drawCircle(
                    color = particle.color.copy(alpha = 0.72f),
                    radius = particle.radius,
                    center = Offset(
                        x = particle.xFraction * size.width,
                        y = yNorm * size.height
                    )
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .scale(trophyScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(palette.light, palette.base, palette.dark)
                            )
                        )
                        .border(4.dp, themeColors.accentBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "Winner Trophy",
                        tint = palette.onBase,
                        modifier = Modifier.size(60.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = if (isHumanLossAgainstComputer) "DEFEAT" else "VICTORY!",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isHumanLossAgainstComputer) LudoRedLight else themeColors.accentText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isHumanLossAgainstComputer) {
                        "$winnerName Won This Match"
                    } else {
                        "$winnerName Wins the Match!"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = themeColors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, themeColors.cardBorder),
                    colors = CardDefaults.cardColors(containerColor = themeColors.cardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 12.dp)
                    ) {
                        ResultStatItem(label = "Winner", value = winnerColor.displayName, valueColor = uiAccent)
                        ResultStatItem(label = "Turns", value = turnsPlayed.toString(), valueColor = themeColors.accentText)
                        ResultStatItem(label = secondaryStatLabel, value = capturesMade.toString(), valueColor = themeColors.textPrimary)
                    }
                }

                if (coinDelta != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (coinDelta > 0) LudoGreen.copy(alpha = 0.6f) else themeColors.cardBorder
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (coinDelta > 0) {
                                LudoGreen.copy(alpha = if (themeColors.isDark) 0.16f else 0.10f)
                            } else {
                                themeColors.cardSurface
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_coin_summary")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = when {
                                    coinDelta > 0 -> "+$coinDelta Coins Earned!"
                                    coinDelta < 0 -> "$coinDelta Coins Deducted"
                                    else -> "0 Coins Deducted (Balance Protected)"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (coinDelta > 0) LudoGreen else themeColors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Total Balance: $coinsBalance Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = themeColors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (walletErrorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, LudoRedLight.copy(alpha = 0.75f)),
                        colors = CardDefaults.cardColors(
                            containerColor = LudoRedLight.copy(alpha = if (themeColors.isDark) 0.16f else 0.10f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_wallet_error_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = walletErrorMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = LudoRedLight,
                                textAlign = TextAlign.Center
                            )
                            if (onRetryWallet != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LudoGameButton(
                                    onClick = onRetryWallet,
                                    containerColor = themeColors.cardSurface,
                                    contentColor = themeColors.textPrimary,
                                    borderColor = LudoRedLight,
                                    modifier = Modifier.testTag("retry_wallet_button")
                                ) {
                                    Text(
                                        text = "Retry Wallet Update",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                if (onWatchRewardedAd != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LudoGameButton(
                        onClick = onWatchRewardedAd,
                        enabled = !isRewardedAdBusy,
                        containerColor = LudoGreen,
                        contentColor = Color.White,
                        borderColor = LudoGreen.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("watch_rewarded_ad_button")
                    ) {
                        Icon(imageVector = Icons.Filled.CardGiftcard, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isRewardedAdBusy) {
                                "Loading Rewarded Ad..."
                            } else {
                                "Watch Ad & Get +${AdConstants.REWARDED_COINS_AMOUNT} Extra Coins"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = rewardStatusMessage ?: "Coins Balance: $coinsBalance (unlocks board themes)",
                        style = MaterialTheme.typography.labelMedium,
                        color = themeColors.accentText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                } else if (bonusAlreadyClaimed) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LudoGreen.copy(alpha = 0.5f)),
                        colors = CardDefaults.cardColors(
                            containerColor = LudoGreen.copy(alpha = if (themeColors.isDark) 0.14f else 0.09f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_bonus_claimed_badge")
                    ) {
                        Text(
                            text = "Extra +${AdConstants.REWARDED_COINS_AMOUNT} Coins Claimed • Balance: $coinsBalance Coins",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LudoGreen,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                LudoGameButton(
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("play_again_button")
                ) {
                    Icon(imageVector = Icons.Filled.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.play_again),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LudoGameButton(
                    onClick = onBackToHome,
                    containerColor = themeColors.cardSurface,
                    contentColor = themeColors.textPrimary,
                    borderColor = themeColors.cardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("back_to_home_button")
                ) {
                    Icon(imageVector = Icons.Filled.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.back_to_home),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (showBannerAd) {
                UnityBannerAdBar()
            }
        }
    }
}

@Composable
private fun ResultStatItem(
    label: String,
    value: String,
    valueColor: Color
) {
    val themeColors = LudoTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = themeColors.textSecondary)
    }
}
