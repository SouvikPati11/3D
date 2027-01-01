package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight

// Shared glossy 3D button palettes harmonized with Ludo Master 3D's warm theme
internal object PreviewPalette {
    val GoldTop = Color(0xFFFFD84D)
    val GoldBottom = Color(0xFFF3A60A)
    val GoldBorder = Color(0xFFC58200)
    val GoldInk = Color(0xFF1F2737)

    val GreenTop = Color(0xFF39CE63)
    val GreenBottom = Color(0xFF17923A)
    val GreenBorder = Color(0xFF0E6427)

    val BlueTop = Color(0xFF47B7FF)
    val BlueBottom = Color(0xFF1477E8)
    val BlueBorder = Color(0xFF0B4E9C)

    val AmberTop = Color(0xFFFFA834)
    val AmberBottom = Color(0xFFE06D10)
    val AmberBorder = Color(0xFFA64B05)

    val PreviewChipLightBg = Color(0xFFFFF4D6)
    val PreviewChipLightBorder = Color(0xFFE0B85A)
    val PreviewChipDarkBg = Color(0xFF33270B)
    val PreviewChipDarkBorder = Color(0xFF8C6B20)
}

@Composable
internal fun PreviewTopHeader(
    title: String,
    coinsBalance: Int,
    onBackClick: () -> Unit,
    onAddCoinsClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .testTag("preview_back_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(themeColors.cardSurface)
                    .border(1.dp, themeColors.cardBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = themeColors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = themeColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (trailingAction != null) {
            trailingAction()
        } else {
            CoinWalletPill(
                coinsBalance = coinsBalance,
                onClick = onAddCoinsClick,
                modifier = Modifier.testTag("preview_header_coin_pill")
            )
        }
    }
}

@Composable
internal fun CoinWalletPill(
    coinsBalance: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LudoTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(2.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(themeColors.cardSurface)
            .border(1.2.dp, themeColors.accentBorder.copy(alpha = 0.65f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
    ) {
        CoinEmblem(size = 24.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = formatCompactCoins(coinsBalance),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = themeColors.textPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(PreviewPalette.GreenTop, PreviewPalette.GreenBottom)
                    )
                )
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add coins",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

internal fun formatCompactCoins(value: Int): String {
    return "%,d".format(value.coerceAtLeast(0))
}

@Composable
internal fun PreviewBadgePill(
    text: String,
    modifier: Modifier = Modifier
) {
    val isDark = LudoTheme.colors.isDark
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isDark) PreviewPalette.PreviewChipDarkBg else PreviewPalette.PreviewChipLightBg,
        border = BorderStroke(
            1.dp,
            if (isDark) PreviewPalette.PreviewChipDarkBorder else PreviewPalette.PreviewChipLightBorder
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) LudoYellowLight else LudoYellowDark,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun GlossyActionButton(
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    badgeCount: Int? = null,
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val effectiveTop = if (enabled) topColor else LudoTheme.colors.disabledBg
    val effectiveBottom = if (enabled) bottomColor else LudoTheme.colors.disabledBg
    val effectiveBorder = if (enabled) borderColor else LudoTheme.colors.cardBorder

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .shadow(elevation = if (enabled) 5.dp else 0.dp, shape = shape)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(effectiveTop, effectiveBottom)))
                .border(BorderStroke(1.8.dp, effectiveBorder), shape)
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            // Subtle glossy top highlight
            if (enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(height * 0.44f)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 18.dp),
                content = {
                    val textColor = if (enabled) contentColor else LudoTheme.colors.disabledText
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides textColor
                    ) {
                        content()
                    }
                }
            )
        }

        if (badgeCount != null && badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(LudoRed)
                    .border(1.5.dp, Color.White, CircleShape)
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
internal fun PreviewCardContainer(
    modifier: Modifier = Modifier,
    elevation: Dp = 3.dp,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeColors = LudoTheme.colors
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        shape = RoundedCornerShape(cornerRadius),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = BorderStroke(1.2.dp, borderColor ?: themeColors.cardBorder),
        colors = CardDefaults.cardColors(containerColor = containerColor ?: themeColors.cardSurface),
        modifier = cardModifier
    ) {
        content()
    }
}

@Composable
internal fun CoinEmblem(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = LudoYellowDark, radius = r, center = c)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFEE8A), Color(0xFFF5B700), Color(0xFFD68D00)),
                center = Offset(c.x - r * 0.25f, c.y - r * 0.25f),
                radius = r * 1.25f
            ),
            radius = r * 0.88f,
            center = c
        )
        drawCircle(
            color = Color(0xFFC07B00),
            radius = r * 0.66f,
            center = c,
            style = Stroke(width = r * 0.10f)
        )
        // Small embossed star/shine line
        drawLine(
            color = Color(0xFFFFF8D1).copy(alpha = 0.85f),
            start = Offset(c.x - r * 0.26f, c.y - r * 0.34f),
            end = Offset(c.x + r * 0.06f, c.y - r * 0.44f),
            strokeWidth = r * 0.13f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun CoinPackIllustration(
    tier: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 88.dp, height = 68.dp)) {
        val w = size.width
        val h = size.height

        fun drawCoinDisc(cx: Float, cy: Float, rx: Float, ry: Float) {
            drawOval(
                color = Color(0xFFC27C00),
                topLeft = Offset(cx - rx, cy - ry + 4f),
                size = Size(rx * 2f, ry * 2f)
            )
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFEC82), Color(0xFFF4B100))),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2f, ry * 2f)
            )
        }

        if (tier <= 1) {
            // Coin stacks
            val stackCount = if (tier == 0) 2 else 3
            val startX = if (tier == 0) w * 0.36f else w * 0.28f
            val step = if (tier == 0) w * 0.28f else w * 0.22f
            for (s in 0 until stackCount) {
                val cx = startX + s * step
                val layers = if (s == 1 && tier == 1) 5 else if (s == 0) 3 else 4
                for (i in 0 until layers) {
                    drawCoinDisc(cx, h * 0.78f - i * 8.5f, 18f, 8.5f)
                }
            }
            // Extra foreground coin
            drawCoinDisc(w * 0.62f, h * 0.80f, 14f, 7f)
        } else {
            // Treasure chest overflowing with gold
            val bodyTop = h * 0.38f
            val bodyLeft = w * 0.14f
            val bodyW = w * 0.72f
            val bodyH = h * 0.50f

            // Glow halo behind open chest
            if (tier >= 3) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE56D).copy(alpha = 0.65f), Color.Transparent)
                    ),
                    radius = w * 0.44f,
                    center = Offset(w * 0.5f, h * 0.44f)
                )
            }

            // Lid
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF9C5B23), Color(0xFF6B3910))),
                topLeft = Offset(bodyLeft - 3f, h * 0.16f),
                size = Size(bodyW + 6f, h * 0.28f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Overflowing gold coins
            for (i in 0..4) {
                drawCoinDisc(w * (0.28f + i * 0.11f), h * 0.39f - (if (i == 2) 6f else 2f), 11f, 6f)
            }
            // Chest body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFB36B2A), Color(0xFF703B11))),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(12f, 12f)
            )
            // Gold straps
            drawRect(
                color = Color(0xFFF6BE23),
                topLeft = Offset(bodyLeft + 10f, bodyTop),
                size = Size(8f, bodyH)
            )
            drawRect(
                color = Color(0xFFF6BE23),
                topLeft = Offset(bodyLeft + bodyW - 18f, bodyTop),
                size = Size(8f, bodyH)
            )
            // Center clasp
            drawRoundRect(
                color = Color(0xFFFFDF6B),
                topLeft = Offset(w * 0.5f - 8f, bodyTop + 10f),
                size = Size(16f, 16f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = Color(0xFF8C5A00),
                topLeft = Offset(w * 0.5f - 8f, bodyTop + 10f),
                size = Size(16f, 16f),
                cornerRadius = CornerRadius(4f, 4f),
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
internal fun PlayerAvatarBadge(
    size: Dp = 56.dp,
    showLaurel: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val outerR = w * (if (showLaurel) 0.40f else 0.48f)

            if (showLaurel) {
                // Warm golden laurel ring around avatar
                drawCircle(
                    color = LudoYellow,
                    radius = w * 0.46f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.065f)
                )
                drawArc(
                    color = LudoYellowLight,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.46f, cy - w * 0.46f),
                    size = Size(w * 0.92f, w * 0.92f),
                    style = Stroke(width = w * 0.03f, cap = StrokeCap.Round)
                )
            }

            // Friendly sky-blue circular backdrop
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFD7EEFF), Color(0xFFA7D3FB))),
                radius = outerR,
                center = Offset(cx, cy)
            )
            // Shoulders
            drawArc(
                color = LudoGreen,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - outerR * 0.72f, cy + outerR * 0.24f),
                size = Size(outerR * 1.44f, outerR * 1.2f)
            )
            // Head
            drawCircle(
                color = Color(0xFFFAD3B0),
                radius = outerR * 0.40f,
                center = Offset(cx, cy - outerR * 0.06f)
            )
            // Hair cap
            drawArc(
                color = Color(0xFF4A2E1A),
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(cx - outerR * 0.42f, cy - outerR * 0.49f),
                size = Size(outerR * 0.84f, outerR * 0.56f)
            )
            // Eyes & smile
            drawCircle(color = Color(0xFF2B1B10), radius = outerR * 0.06f, center = Offset(cx - outerR * 0.14f, cy - outerR * 0.04f))
            drawCircle(color = Color(0xFF2B1B10), radius = outerR * 0.06f, center = Offset(cx + outerR * 0.14f, cy - outerR * 0.04f))
            drawArc(
                color = Color(0xFF8C4A2F),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(cx - outerR * 0.12f, cy + outerR * 0.03f),
                size = Size(outerR * 0.24f, outerR * 0.16f),
                style = Stroke(width = outerR * 0.055f, cap = StrokeCap.Round)
            )
            // Ring border
            drawCircle(
                color = if (showLaurel) LudoYellowDark else LudoGreenDark.copy(alpha = 0.35f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.035f)
            )
        }
    }
}

@Composable
internal fun DiceSkinIllustration(
    bodyTop: Color,
    bodyBottom: Color,
    pipColor: Color,
    borderColor: Color,
    size: Dp = 54.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.08f
        val d = w - pad * 2f
        val cr = d * 0.22f
        drawRoundRect(
            color = borderColor.copy(alpha = 0.3f),
            topLeft = Offset(pad, pad + d * 0.06f),
            size = Size(d, d),
            cornerRadius = CornerRadius(cr, cr)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(bodyTop, bodyBottom)),
            topLeft = Offset(pad, pad),
            size = Size(d, d),
            cornerRadius = CornerRadius(cr, cr)
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(pad, pad),
            size = Size(d, d),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = d * 0.05f)
        )
        val p = d * 0.095f
        val c1 = pad + d * 0.28f
        val c2 = pad + d * 0.50f
        val c3 = pad + d * 0.72f
        listOf(
            Offset(c1, c1), Offset(c3, c1),
            Offset(c2, c2),
            Offset(c1, c3), Offset(c3, c3)
        ).forEach { pos ->
            drawCircle(color = pipColor, radius = p, center = pos)
        }
    }
}

@Composable
internal fun CrownEmblem(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.30f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.92f, h * 0.30f)
            lineTo(w * 0.86f, h * 0.76f)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE56B), Color(0xFFEFA100))))
        drawPath(path, LudoYellowDark, style = Stroke(width = w * 0.04f))
        drawRoundRect(
            color = LudoYellowDark,
            topLeft = Offset(w * 0.14f, h * 0.72f),
            size = Size(w * 0.72f, h * 0.12f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(color = LudoRed, radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.62f))
        drawCircle(color = LudoBlue, radius = w * 0.042f, center = Offset(w * 0.30f, h * 0.64f))
        drawCircle(color = LudoGreenLight, radius = w * 0.042f, center = Offset(w * 0.70f, h * 0.64f))
    }
}
