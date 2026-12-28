package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    strong: Boolean = false,
    goldBorder: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = EventDeskTokens.current
    val shape = RoundedCornerShape(cornerRadius)
    val topColor = if (strong) tokens.cardStrongTop else tokens.cardTop
    val bottomColor = if (strong) tokens.cardStrongBottom else tokens.cardBottom
    val elevation = when {
        !tokens.isDark && strong -> 12.dp
        !tokens.isDark -> 10.dp
        strong -> 12.dp
        else -> 9.dp
    }

    val borderBrush = remember(tokens.isDark, goldBorder, strong) {
        if (tokens.isDark) {
            val midColor = if (goldBorder) {
                tokens.goldAccent.copy(alpha = if (strong) 0.14f else 0.08f)
            } else {
                Color.White.copy(alpha = 0.06f)
            }
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    midColor,
                    Color.Transparent
                )
            )
        } else {
            // Outdoor Daylight: crisp top bevel fading to an ultra-subtle neutral stroke so cards float naturally
            val edgeAlpha = if (goldBorder && strong) 0.08f else 0.06f
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFF0F172A).copy(alpha = edgeAlpha),
                    Color(0xFF0F172A).copy(alpha = edgeAlpha * 0.65f)
                )
            )
        }
    }

    val borderWidth = if (tokens.isDark) 0.85.dp else 0.75.dp

    val baseModifier = modifier
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = tokens.shadowAmbient,
            spotColor = tokens.shadowSpot
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor)
            ),
            shape = shape
        )
        .border(BorderStroke(borderWidth, borderBrush), shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = tokens.goldAccent.copy(alpha = 0.25f)),
                    onClick = onClick
                )
            } else Modifier
        )

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    dotVisible: Boolean = true
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (dotVisible) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = color,
                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val tokens = EventDeskTokens.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                brush = if (enabled) tokens.goldBrush else Brush.linearGradient(
                    listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.3f))
                )
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.Black.copy(alpha = 0.2f)),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) ObsidianBgTop else tokens.textMuted,
                style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GoldEdMonogramVector(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    progress: Float = 1f
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 1100),
        label = "monogramProgress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeOuter = this.size.minDimension * 0.038f
            val strokeInner = this.size.minDimension * 0.016f
            val outerInset = strokeOuter
            val innerInset = strokeOuter * 2.55f

            val goldSweep = Brush.sweepGradient(
                colors = listOf(GoldHighlight, GoldPrimary, GoldShadow, GoldHighlight)
            )
            val goldLinear = Brush.linearGradient(
                colors = listOf(GoldHighlight, GoldPrimary, GoldShadow),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height)
            )

            // Soft radial glow behind monogram
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoldPrimary.copy(alpha = 0.22f * animatedProgress),
                        Color.Transparent
                    ),
                    radius = this.size.minDimension * 0.56f
                )
            )

            // Inner dark disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF161D31), Color(0xFF0B0F1A))
                ),
                radius = (this.size.minDimension / 2f) - outerInset
            )

            // Outer ring
            drawArc(
                brush = goldSweep,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(this.size.width - outerInset * 2, this.size.height - outerInset * 2),
                style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
            )

            // Inner thin ring
            drawArc(
                brush = goldLinear,
                startAngle = 90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(this.size.width - innerInset * 2, this.size.height - innerInset * 2),
                style = Stroke(width = strokeInner, cap = StrokeCap.Round)
            )

            // Subtle compass ticks
            if (animatedProgress > 0.4f) {
                val tickAlpha = ((animatedProgress - 0.4f) / 0.6f).coerceIn(0f, 1f)
                for (angle in listOf(0f, 90f, 180f, 270f)) {
                    rotate(angle) {
                        drawCircle(
                            color = GoldHighlight.copy(alpha = tickAlpha),
                            radius = strokeOuter * 0.5f,
                            center = Offset(this.size.width / 2f, outerInset)
                        )
                    }
                }
            }
        }

        // Intertwined luxury serif ED monogram text
        Text(
            text = "ED",
            style = TextStyle(
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.34f).sp,
                letterSpacing = (-2).sp,
                brush = Brush.linearGradient(
                    colors = listOf(GoldHighlight, GoldPrimary, GoldShadow)
                )
            )
        )
    }
}

@Composable
fun CircularProgressGoldRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    strokeWidth: Dp = 8.dp,
    trackColor: Color? = null,
    centerTitle: String,
    centerSubtitle: String
) {
    val tokens = EventDeskTokens.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(750),
        label = "ringProgress"
    )
    val track = trackColor ?: if (tokens.isDark) Color(0x26FFFFFF) else Color(0x1A0F172A)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(GoldHighlight, GoldPrimary, StatusEmerald, GoldHighlight)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                color = tokens.textPrimary,
                style = EventDeskTypography.headlineMedium.copy(fontSize = 17.sp)
            )
            Text(
                text = centerSubtitle,
                color = tokens.textMuted,
                style = EventDeskTypography.labelSmall.copy(fontSize = 9.sp)
            )
        }
    }
}

fun formatInr(amount: Long, masked: Boolean = false): String {
    if (masked) return "₹••••••"
    return try {
        val nf = NumberFormat.getNumberInstance(Locale.Builder().setLanguage("en").setRegion("IN").build())
        "₹${nf.format(amount)}"
    } catch (_: Exception) {
        "₹$amount"
    }
}

fun formatInrCompact(amount: Long, masked: Boolean = false): String {
    if (masked) return "₹••••"
    return when {
        amount >= 10_000_000L -> String.format(Locale.US, "₹%.2fCr", amount / 10_000_000.0)
        amount >= 100_000L -> String.format(Locale.US, "₹%.2fL", amount / 100_000.0)
        amount >= 1_000L -> String.format(Locale.US, "₹%.1fk", amount / 1_000.0)
        else -> "₹$amount"
    }
}

@Composable
fun CurrencyText(
    amount: Long,
    privacyMasked: Boolean,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    fontSize: TextUnit = TextUnit.Unspecified
) {
    val display = if (compact) formatInrCompact(amount, privacyMasked) else formatInr(amount, privacyMasked)
    Text(
        text = display,
        modifier = modifier,
        color = color,
        style = if (fontSize != TextUnit.Unspecified) style.copy(fontSize = fontSize) else style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
