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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.game.PlayerColor
import com.example.ui.components.LudoGameButton
import com.example.ui.components.palette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurface
import com.example.ui.theme.TabletopSurfaceElevated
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
    onBackToHome: () -> Unit
) {
    val palette = winnerColor.palette()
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
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TabletopMidnight, TabletopSurface, TabletopMidnight)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("game_result_screen")
    ) {
        // Animated Confetti Overlay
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
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(124.dp)
                    .scale(trophyScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.light, palette.base, palette.dark)
                        )
                    )
                    .border(4.dp, GoldAccent, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Winner Trophy",
                    tint = Color.White,
                    modifier = Modifier.size(64.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "VICTORY!",
                style = MaterialTheme.typography.displayLarge,
                color = GoldAccent,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "$winnerName Wins the Match!",
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Match Summary Stats
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TabletopCardBorder),
                colors = CardDefaults.cardColors(containerColor = TabletopSurfaceElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 12.dp)
                ) {
                    ResultStatItem(label = "Winner", value = winnerColor.displayName, valueColor = palette.light)
                    ResultStatItem(label = "Turns", value = turnsPlayed.toString(), valueColor = GoldAccent)
                    ResultStatItem(label = "Captures", value = capturesMade.toString(), valueColor = IvoryText)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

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

            Spacer(modifier = Modifier.height(12.dp))

            LudoGameButton(
                onClick = onBackToHome,
                containerColor = TabletopSurfaceElevated,
                contentColor = IvoryText,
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
    }
}

@Composable
private fun ResultStatItem(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
    }
}
