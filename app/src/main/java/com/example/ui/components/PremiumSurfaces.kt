package com.example.ui.components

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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChantierThemeExtras

/**
 * Refined ambient canvas gradient inspired by executive Apple macOS/iOS surfaces.
 * Adds subtle atmospheric depth without visual noise.
 */
@Composable
fun Modifier.executiveCanvas(): Modifier {
    val sem = ChantierThemeExtras.semantic
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = if (sem.isDark) 0.06f else 0.045f)
    return this
        .background(
            Brush.verticalGradient(
                0f to sem.canvasTop,
                0.5f to sem.canvasMid,
                1f to sem.canvasBottom
            )
        )
        .drawBehind {
            val radius = size.width * 0.95f
            if (radius.isFinite() && radius > 0f && size.height > 0f) {
                val center = Offset(size.width * 0.12f, 0f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
}

/**
 * Architectural low-radius card with soft grounded shadow underneath,
 * satin vertical surface gradient, and top-to-bottom specular hairline rim.
 */
@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    elevation: Dp = 8.dp,
    topColor: Color? = null,
    bottomColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val gradTop = topColor ?: sem.surfaceTop
    val gradBottom = bottomColor ?: sem.surfaceBottom

    val rimBrush = if (borderColor != null) {
        Brush.verticalGradient(listOf(borderColor.copy(alpha = 0.72f), borderColor.copy(alpha = 0.28f)))
    } else {
        Brush.verticalGradient(listOf(sem.hairlineTop, sem.border.copy(alpha = if (sem.isDark) 0.7f else 0.55f), sem.hairlineBottom))
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = true),
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = sem.shadowAmbient,
                spotColor = sem.shadowSpot
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(gradTop, gradBottom)))
            .border(width = 0.75.dp, brush = rimBrush, shape = shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Sober, grounded gradient primary CTA button with soft bottom shadow and crisp specular rim.
 * Guarantees a minimum 48.dp touch target height.
 */
@Composable
fun PremiumAccentButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(8.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val sem = ChantierThemeExtras.semantic
    val fg = MaterialTheme.colorScheme.onPrimary
    val bgBrush = if (enabled) {
        Brush.verticalGradient(listOf(sem.accentGradientStart, sem.accentGradientEnd))
    } else {
        Brush.verticalGradient(listOf(sem.surfaceElevated, sem.surfaceElevated))
    }
    val borderBrush = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (enabled) 0.28f else 0.06f), Color.Black.copy(alpha = 0.14f))
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .shadow(
                elevation = if (enabled) 6.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = if (enabled) sem.accentGradientEnd.copy(alpha = 0.35f) else Color.Transparent,
                spotColor = if (enabled) sem.accentGradientEnd.copy(alpha = 0.45f) else Color.Transparent
            )
            .clip(shape)
            .background(bgBrush)
            .border(0.75.dp, borderBrush, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) fg else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}

/**
 * Quiet frosted secondary button matching Apple's translucent slate controls.
 */
@Composable
fun PremiumSubtleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(8.dp),
    containerColor: Color = Color.White.copy(alpha = 0.12f),
    contentColor: Color = Color(0xFFF3F5F8),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(containerColor)
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}

/**
 * Uppercase micro-eyebrow label for razor-sharp visual hierarchy above headlines & metrics.
 */
@Composable
fun PremiumEyebrow(
    text: String,
    color: Color = ChantierThemeExtras.semantic.textTertiary,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
            fontSize = 9.5.sp
        ),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
