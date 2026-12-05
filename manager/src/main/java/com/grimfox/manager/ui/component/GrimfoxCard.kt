package com.grimfox.manager.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalGrimDark
import com.grimfox.manager.ui.theme.LocalThemePalette

// Continuous G2 curves soften the original tactical layout without changing its structure.
val GrimfoxCardShape = ContinuousRoundedRectangle(24.dp)
val AxPanelShape = ContinuousRoundedRectangle(18.dp)
val AxTileShape = ContinuousRoundedRectangle(13.dp)

/** Dialog surfaces. */
val AxDialogShape = ContinuousRoundedRectangle(26.dp)

/** A panel that remains square along the bottom edge (for modal bottom sheets). */
val AxTopPanelShape = ContinuousRoundedRectangle(26.dp).copy(
    bottomEnd = CornerSize(0.dp),
    bottomStart = CornerSize(0.dp)
)

/** Keep the scrollbar bubble's asymmetric corners, with continuous G2 curvature. */
val AxScrollbarBubbleShape = AxPanelShape.copy(
    topStart = CornerSize(50),
    topEnd = CornerSize(50),
    bottomEnd = CornerSize(8),
    bottomStart = CornerSize(50)
)

/** Shared 2dp antialiased outline. Its tint always comes from the active theme/palette. */
@Composable
fun grimHairline(alpha: Float = 1f): BorderStroke {
    val accent = MaterialTheme.colorScheme.primary
    val strength = if (LocalGrimDark.current) 1f else .82f
    return BorderStroke(2.dp, Brush.linearGradient(listOf(
        accent.copy(alpha = .60f * alpha * strength),
        accent.copy(alpha = .22f * alpha * strength),
        accent.copy(alpha = .42f * alpha * strength)
    )))
}

/**
 * Bounded, static bloom around the same curved outline. Layered translucent strokes keep
 * this available on API 26+, with no blur bitmap, RenderEffect, timer or continuous animation.
 * Draw before Surface's clip: the soft light can extend outside the panel while content stays clipped.
 */
@Composable
fun Modifier.grimGlow(
    shape: Shape = GrimfoxCardShape,
    strength: Float = 1f,
    tint: Color = MaterialTheme.colorScheme.primary
): Modifier {
    val intensity = strength.coerceIn(0f, 1.6f) * if (LocalGrimDark.current) 1f else .55f
    return drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawBehind {
            drawOutline(outline, tint.copy(alpha = .028f * intensity), style = Stroke(12.dp.toPx(), join = StrokeJoin.Round))
            drawOutline(outline, tint.copy(alpha = .045f * intensity), style = Stroke(8.dp.toPx(), join = StrokeJoin.Round))
            drawOutline(outline, tint.copy(alpha = .075f * intensity), style = Stroke(4.dp.toPx(), join = StrokeJoin.Round))
        }
    }
}

/** A quiet, palette-matched light wash instead of a fixed copper/white sheen. */
@Composable
fun Modifier.grimSheen(strength: Float = 1f): Modifier {
    val accent = MaterialTheme.colorScheme.primary
    val intensity = strength * if (LocalGrimDark.current) 1f else .50f
    return background(Brush.verticalGradient(
        0f to accent.copy(alpha = .095f * intensity),
        .48f to Color.Transparent,
        1f to accent.copy(alpha = .018f * intensity)
    ))
}

/** Subtle press feedback (scale) shared by cards and tiles. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.985f): Modifier {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressed else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 650f),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GrimfoxCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /** A long press; the card then handles both itself (Surface's onClick has no long press). */
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = GrimfoxCardShape,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalAppearanceConfig.current
    val palette = LocalThemePalette.current
    val resolvedShape = if (shape == GrimfoxCardShape) RoundedCornerShape(palette.cardCorner) else shape
    val color = palette.resolvedSurfaceColor(config.surfaceOpacity)
    val border = BorderStroke(palette.borderWidth, palette.borderCard)
    val elevation = if (config.surfaceOpacity > 0.45f) palette.shadowElevation else 0.dp
    val glowStrength = if (config.surfaceOpacity > 0.45f) 0.7f else 0.25f
    val sheenStrength = if (config.surfaceOpacity > 0.45f) 0.7f else 0.3f
    val interaction = remember { MutableInteractionSource() }
    if (onLongClick != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .pressScale(interaction)
                .grimGlow(resolvedShape, if (enabled) glowStrength else .20f)
                .clip(resolvedShape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    enabled = enabled,
                    onClick = onClick ?: {},
                    onLongClick = onLongClick
                ),
            shape = resolvedShape,
            color = color,
            contentColor = palette.textPrimary,
            border = border,
            shadowElevation = elevation
        ) {
            Column(modifier = Modifier.grimSheen(sheenStrength), content = content)
        }
    } else if (onClick != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .pressScale(interaction)
                .grimGlow(resolvedShape, if (enabled) glowStrength else .20f),
            onClick = onClick,
            enabled = enabled,
            shape = resolvedShape,
            color = color,
            contentColor = palette.textPrimary,
            border = border,
            shadowElevation = elevation,
            interactionSource = interaction
        ) {
            Column(modifier = Modifier.grimSheen(sheenStrength), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth().grimGlow(resolvedShape, glowStrength),
            shape = resolvedShape,
            color = color,
            contentColor = palette.textPrimary,
            border = border,
            shadowElevation = elevation
        ) {
            Column(modifier = Modifier.grimSheen(sheenStrength), content = content)
        }
    }
}

/** Tinted panel used inside an [GrimfoxCard] to group a row of values. */
fun Modifier.axPanel(color: Color): Modifier = this
    .clip(AxPanelShape)
    .background(color.copy(alpha = 0.6f))

/**
 * Duotone icon tile: a softly tinted square with a hairline in the same tint, holding an
 * outline icon. One icon language across the app.
 */
@Composable
fun IconBadge(
    painter: Painter,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 36.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .grimGlow(AxTileShape, .65f, tint)
            .clip(AxTileShape)
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.16f), tint.copy(alpha = 0.06f))
                )
            )
            .border(2.dp, tint.copy(alpha = 0.34f), AxTileShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            modifier = Modifier.size(size * 0.52f),
            painter = painter,
            contentDescription = null,
            tint = tint
        )
    }
}

@Composable
fun IconBadge(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 36.dp
) = IconBadge(rememberVectorPainter(imageVector), modifier, tint, size)

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.grimGlow(CircleShape, .4f, color),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(2.dp, color.copy(alpha = 0.38f)),
        shape = CircleShape
    ) {
        Text(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun InlineDivider(height: Dp) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    )
}

/**
 * Section eyebrow: small caps label with a short accent rule, the same on Home, Settings and
 * every list.
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 2.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    )
                )
        )
        Text(
            modifier = Modifier.padding(start = 8.dp),
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
    }
}
