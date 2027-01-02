package com.example.ui.preview

import androidx.annotation.DrawableRes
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardTileAlt
import com.example.ui.theme.BoardWoodMid
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldAccentDark
import com.example.ui.theme.LightAccentText
import com.example.ui.theme.LightCardBorder
import com.example.ui.theme.LightGoldContainer
import com.example.ui.theme.LightInkPrimary
import com.example.ui.theme.LightPrimaryGold
import com.example.ui.theme.LightPrimaryGoldBorder
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoTheme
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.TabletopCardBorder
import com.example.ui.theme.TabletopMidnight
import com.example.ui.theme.TabletopSurfaceElevated

/**
 * Refined editorial typography scoped strictly to the UI redesign preview.
 * Pairs Playfair Display (classic tabletop serif) with Plus Jakarta Sans (clean geometric UI).
 */
internal object PreviewFonts {
    val Display = FontFamily(Font(R.font.playfair_display))
    val Sans = FontFamily(Font(R.font.plus_jakarta_sans))
}

/**
 * Maps preview UI tokens directly onto the original production palette defined in
 * `com.example.ui.theme.Color` and `LudoTheme.colors` (Warm Cream, Gold, Navy Ink,
 * Royal Blue, and Traditional Red — zero newly introduced green chrome).
 */
internal object PreviewPalette {
    // Original Primary Navy / Ink (replaces newly introduced forest green chrome)
    val ForestLight = TabletopSurfaceElevated
    val Forest = LightInkPrimary
    val ForestDark = TabletopMidnight

    // Original Gold Accent tokens
    val GoldHighlight = LudoYellowLight
    val GoldTop = LightPrimaryGold
    val GoldBottom = LudoYellow
    val GoldBorder = LightPrimaryGoldBorder
    val GoldInk = LightInkPrimary
    val GoldTextLight = LightAccentText
    val GoldTextDark = GoldAccent

    // Original Secondary Mode Accent (Royal Blue — matches original HomeScreen Local Multiplayer)
    val GreenTop = LudoBlue
    val GreenBottom = LudoBlueDark
    val GreenBorder = LudoBlueDark

    // Original Third Mode Accent (Traditional Red — matches Color.kt LudoRed, zero green)
    val BlueTop = LudoRed
    val BlueBottom = LudoRedDark
    val BlueBorder = LudoRedDark

    // Original Cream / Board Surface tokens
    val StudioIvory = BoardCream
    val StudioFrameLight = BoardTileAlt
    val StudioFrameDark = TabletopSurfaceElevated

    // Original Neutral / Alert / Wood accents
    val CrimsonMuted = LudoRed
    val Walnut = BoardWoodMid

    val PreviewChipLightBg = LightGoldContainer
    val PreviewChipLightBorder = LightPrimaryGoldBorder
    val PreviewChipDarkBg = TabletopSurfaceElevated
    val PreviewChipDarkBorder = GoldAccentDark

    val LiveChipLightBg = LightGoldContainer
    val LiveChipLightBorder = LightPrimaryGoldBorder
    val LiveChipDarkBg = TabletopSurfaceElevated
    val LiveChipDarkBorder = GoldAccentDark

    val HairlineBorderLight = LightCardBorder
    val HairlineBorderDark = TabletopCardBorder
}

@Composable
internal fun StudioAssetImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    cornerRadius: Dp = 14.dp,
    borderColor: Color? = null,
    framed: Boolean = true
) {
    val themeColors = LudoTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }

    val effectiveModifier = if (framed) {
        modifier
            .clip(shape)
            .background(PreviewPalette.StudioIvory)
            .border(
                width = 0.8.dp,
                color = borderColor ?: if (themeColors.isDark) {
                    PreviewPalette.StudioFrameDark
                } else {
                    PreviewPalette.StudioFrameLight
                },
                shape = shape
            )
    } else {
        modifier
    }

    Box(modifier = effectiveModifier) {
        AsyncImage(
            model = resId,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
        )
    }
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
    val hairline = if (themeColors.isDark) PreviewPalette.HairlineBorderDark else PreviewPalette.HairlineBorderLight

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
                    .border(0.9.dp, hairline, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = themeColors.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = PreviewFonts.Display,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            ),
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
    val hairline = if (themeColors.isDark) PreviewPalette.PreviewChipDarkBorder else PreviewPalette.GoldBorder.copy(alpha = 0.42f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(1.5.dp, RoundedCornerShape(50), ambientColor = Color.Black.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(50))
            .background(themeColors.cardSurface)
            .border(0.9.dp, hairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 7.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
    ) {
        CoinEmblem(size = 20.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = formatCompactCoins(coinsBalance),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = PreviewFonts.Sans,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.1.sp
            ),
            color = themeColors.textPrimary,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(PreviewPalette.GoldTop, PreviewPalette.GoldBottom)
                    )
                )
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add coins",
                tint = PreviewPalette.GoldInk,
                modifier = Modifier.size(14.dp)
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
        shape = RoundedCornerShape(6.dp),
        color = if (isDark) PreviewPalette.PreviewChipDarkBg else PreviewPalette.PreviewChipLightBg,
        border = BorderStroke(
            0.8.dp,
            if (isDark) PreviewPalette.PreviewChipDarkBorder else PreviewPalette.PreviewChipLightBorder
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = PreviewFonts.Sans,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
                fontSize = 10.sp
            ),
            color = if (isDark) PreviewPalette.GoldTextDark else PreviewPalette.GoldTextLight,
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
    height: Dp = 52.dp,
    badgeCount: Int? = null,
    content: @Composable RowScope.() -> Unit
) {
    // Satin luxury tabletop button — refined bevel & subtle hairline border, no plastic glare bubble
    val shape = RoundedCornerShape(14.dp)
    val effectiveTop = if (enabled) topColor else LudoTheme.colors.disabledBg
    val effectiveBottom = if (enabled) bottomColor else LudoTheme.colors.disabledBg
    val effectiveBorder = if (enabled) borderColor else LudoTheme.colors.cardBorder

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .shadow(
                    elevation = if (enabled) 2.5.dp else 0.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.14f),
                    spotColor = Color.Black.copy(alpha = 0.18f)
                )
                .clip(shape)
                .background(Brush.verticalGradient(listOf(effectiveTop, effectiveBottom)))
                .border(BorderStroke(1.dp, effectiveBorder.copy(alpha = 0.85f)), shape)
                .clickable(enabled = enabled, onClick = onClick)
        ) {
            // Very subtle top rim highlight for crafted material depth
            if (enabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(1.dp)
                        .padding(horizontal = 12.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                val textColor = if (enabled) contentColor else LudoTheme.colors.disabledText
                CompositionLocalProvider(LocalContentColor provides textColor) {
                    content()
                }
            }
        }

        if (badgeCount != null && badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(PreviewPalette.CrimsonMuted)
                    .border(1.2.dp, Color.White, CircleShape)
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = Color.White,
                    fontFamily = PreviewFonts.Sans,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun PreviewCardContainer(
    modifier: Modifier = Modifier,
    elevation: Dp = 2.dp,
    cornerRadius: Dp = 16.dp,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val themeColors = LudoTheme.colors
    val defaultBorder = if (themeColors.isDark) {
        PreviewPalette.HairlineBorderDark
    } else {
        PreviewPalette.HairlineBorderLight
    }
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        shape = RoundedCornerShape(cornerRadius),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = BorderStroke(0.9.dp, borderColor ?: defaultBorder),
        colors = CardDefaults.cardColors(containerColor = containerColor ?: themeColors.cardSurface),
        modifier = cardModifier
    ) {
        content()
    }
}

/**
 * Refined milled antique-gold coin medallion (replaces toy-like cartoon coin).
 */
@Composable
internal fun CoinEmblem(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer milled bronze-gold edge
        drawCircle(color = Color(0xFF8C6615), radius = r, center = c)
        // Brushed metallic face
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF2DC96), Color(0xFFC99F3E), Color(0xFF9A721B)),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r)
            ),
            radius = r * 0.88f,
            center = c
        )
        // Engraved recessed ring
        drawCircle(
            color = Color(0xFF7E5B13).copy(alpha = 0.7f),
            radius = r * 0.68f,
            center = c,
            style = Stroke(width = r * 0.08f)
        )
        // Minimal 4-point compass diamond engraving
        val d = r * 0.36f
        val star = Path().apply {
            moveTo(c.x, c.y - d)
            lineTo(c.x + d * 0.36f, c.y - d * 0.36f)
            lineTo(c.x + d, c.y)
            lineTo(c.x + d * 0.36f, c.y + d * 0.36f)
            lineTo(c.x, c.y + d)
            lineTo(c.x - d * 0.36f, c.y + d * 0.36f)
            lineTo(c.x - d, c.y)
            lineTo(c.x - d * 0.36f, c.y - d * 0.36f)
            close()
        }
        drawPath(star, color = Color(0xFFF8E7B2).copy(alpha = 0.9f))
        drawPath(star, color = Color(0xFF805D14).copy(alpha = 0.55f), style = Stroke(width = r * 0.04f))
    }
}

/**
 * Refined Shop Coin Pack artwork using the studio 3D milled-gold coin render.
 * Tier subtly adjusts framing/presentation (no cartoon treasure chests!).
 */
@Composable
internal fun CoinPackIllustration(
    tier: Int,
    modifier: Modifier = Modifier
) {
    val isFeaturedTier = tier >= 2
    val borderColor = if (isFeaturedTier) {
        PreviewPalette.GoldBorder.copy(alpha = 0.55f)
    } else {
        PreviewPalette.StudioFrameLight
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(width = 96.dp, height = 74.dp)
    ) {
        StudioAssetImage(
            resId = R.drawable.img_shop_coins_3d_1798817327536,
            contentDescription = null,
            cornerRadius = 12.dp,
            borderColor = borderColor,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle engraved tier numeral badge in bottom-right corner
        if (tier >= 1) {
            val label = when (tier) {
                1 -> "II"
                2 -> "III"
                else -> "IV"
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(PreviewPalette.ForestDark.copy(alpha = 0.86f))
                    .border(0.6.dp, PreviewPalette.GoldHighlight.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = PreviewFonts.Display,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = PreviewPalette.GoldHighlight
                )
            }
        }
    }
}

/**
 * Sophisticated engraved crest monogram badge (replaces smiling cartoon kid face).
 */
@Composable
internal fun PlayerAvatarBadge(
    size: Dp = 56.dp,
    showLaurel: Boolean = false,
    initial: String = "P",
    useBrandGold: Boolean = false,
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
            val outerR = w * (if (showLaurel) 0.43f else 0.47f)

            if (showLaurel) {
                // Fine brushed gold ceremonial double ring
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldBottom, PreviewPalette.GoldBorder)
                    ),
                    radius = w * 0.48f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.032f)
                )
                drawCircle(
                    color = PreviewPalette.GoldBorder.copy(alpha = 0.45f),
                    radius = w * 0.445f,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.012f)
                )
            }

            if (useBrandGold) {
                // Warm Royal Gold & Cream medallion (zero black/near-black on Home Screen!)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldTop, PreviewPalette.GoldBottom),
                        center = Offset(cx - outerR * 0.25f, cy - outerR * 0.28f),
                        radius = outerR * 1.45f
                    ),
                    radius = outerR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = PreviewPalette.GoldBorder,
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.032f)
                )
            } else {
                // Existing deep navy brushed medallion face (for Profile screen)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(TabletopSurfaceElevated, LightInkPrimary, TabletopMidnight),
                        center = Offset(cx - outerR * 0.25f, cy - outerR * 0.28f),
                        radius = outerR * 1.4f
                    ),
                    radius = outerR,
                    center = Offset(cx, cy)
                )
                // Gold hairline bezel
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldBottom)
                    ),
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.03f)
                )
            }
            // Subtle inner geometric diamond frame
            val innerR = outerR * 0.72f
            val frame = Path().apply {
                moveTo(cx, cy - innerR)
                lineTo(cx + innerR, cy)
                lineTo(cx, cy + innerR)
                lineTo(cx - innerR, cy)
                close()
            }
            drawPath(
                path = frame,
                color = if (useBrandGold) {
                    PreviewPalette.Walnut.copy(alpha = 0.24f)
                } else {
                    PreviewPalette.GoldHighlight.copy(alpha = 0.22f)
                },
                style = Stroke(width = w * 0.016f)
            )
        }

        Text(
            text = initial.take(1).uppercase(),
            fontFamily = PreviewFonts.Display,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.40f).sp,
            color = if (useBrandGold) PreviewPalette.Walnut else PreviewPalette.GoldHighlight
        )
    }
}

/**
 * Refined architectural 3D chamfered die preview for Shop Dice Skins.
 */
@Composable
internal fun DiceSkinIllustration(
    bodyTop: Color,
    bodyBottom: Color,
    pipColor: Color,
    borderColor: Color,
    size: Dp = 56.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val pad = w * 0.10f
        val d = w - pad * 2f
        val cr = d * 0.18f

        // Grounded ambient shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.16f),
            topLeft = Offset(pad + d * 0.06f, pad + d * 0.88f),
            size = Size(d * 0.88f, d * 0.20f)
        )
        // Lower chamfer thickness edge
        drawRoundRect(
            color = borderColor.copy(alpha = 0.85f),
            topLeft = Offset(pad, pad + d * 0.07f),
            size = Size(d, d * 0.96f),
            cornerRadius = CornerRadius(cr, cr)
        )
        // Top satin face
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(bodyTop, bodyBottom),
                start = Offset(pad, pad),
                end = Offset(pad + d, pad + d)
            ),
            topLeft = Offset(pad, pad),
            size = Size(d, d * 0.94f),
            cornerRadius = CornerRadius(cr, cr)
        )
        // Fine hairline bevel
        drawRoundRect(
            color = borderColor.copy(alpha = 0.65f),
            topLeft = Offset(pad, pad),
            size = Size(d, d * 0.94f),
            cornerRadius = CornerRadius(cr, cr),
            style = Stroke(width = d * 0.03f)
        )
        // Recessed machined pips with subtle inner highlight
        val p = d * 0.082f
        val c1 = pad + d * 0.27f
        val c2 = pad + d * 0.50f
        val c3 = pad + d * 0.73f
        val y1 = pad + d * 0.25f
        val y2 = pad + d * 0.47f
        val y3 = pad + d * 0.69f
        listOf(
            Offset(c1, y1), Offset(c3, y1),
            Offset(c2, y2),
            Offset(c1, y3), Offset(c3, y3)
        ).forEach { pos ->
            drawCircle(color = Color.White.copy(alpha = 0.3f), radius = p * 1.12f, center = Offset(pos.x, pos.y + 1.2f))
            drawCircle(color = pipColor, radius = p, center = pos)
        }
    }
}

/**
 * Refined brushed-gold architectural crown emblem (clean geometry, no cartoon gems).
 */
@Composable
internal fun CrownEmblem(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.72f)
            lineTo(w * 0.11f, h * 0.32f)
            lineTo(w * 0.33f, h * 0.51f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.67f, h * 0.51f)
            lineTo(w * 0.89f, h * 0.32f)
            lineTo(w * 0.84f, h * 0.72f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(PreviewPalette.GoldHighlight, PreviewPalette.GoldTop, PreviewPalette.GoldBottom),
                start = Offset(w * 0.15f, h * 0.2f),
                end = Offset(w * 0.85f, h * 0.8f)
            )
        )
        drawPath(
            path = path,
            color = PreviewPalette.GoldBorder,
            style = Stroke(width = w * 0.032f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Band base
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(PreviewPalette.GoldBorder, PreviewPalette.GoldTop, PreviewPalette.GoldBorder)
            ),
            topLeft = Offset(w * 0.16f, h * 0.70f),
            size = Size(w * 0.68f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
        )
        // Minimal finial pearls
        listOf(
            Offset(w * 0.11f, h * 0.30f),
            Offset(w * 0.50f, h * 0.18f),
            Offset(w * 0.89f, h * 0.30f)
        ).forEach { tip ->
            drawCircle(color = PreviewPalette.GoldHighlight, radius = w * 0.042f, center = tip)
            drawCircle(color = PreviewPalette.GoldBorder, radius = w * 0.042f, center = tip, style = Stroke(width = w * 0.015f))
        }
        // Subtle emerald center inlay
        drawCircle(color = PreviewPalette.Forest, radius = w * 0.052f, center = Offset(w * 0.50f, h * 0.59f))
        drawCircle(color = PreviewPalette.GoldHighlight.copy(alpha = 0.75f), radius = w * 0.052f, center = Offset(w * 0.50f, h * 0.59f), style = Stroke(width = w * 0.015f))
    }
}
