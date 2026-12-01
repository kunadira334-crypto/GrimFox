package com.grimfox.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.sp
import com.grimfox.manager.BuildConfig
import com.grimfox.manager.R
import com.grimfox.manager.ui.navigation.GrimBrandMark

/** Switches follow the chosen accent, including system dynamic color. */
@Composable
fun grimSwitchColors(): SwitchColors {
    val c = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = c.onPrimary,
        checkedTrackColor = c.primary,
        checkedBorderColor = c.primary,
        checkedIconColor = c.primary,
        uncheckedThumbColor = c.onSurfaceVariant,
        uncheckedTrackColor = c.surfaceContainerLowest,
        uncheckedBorderColor = c.outline.copy(alpha = 0.6f),
        uncheckedIconColor = c.surfaceContainerLowest
    )
}

/** Brand header at the top of Settings: emblem, name, tagline, version and live status. */
@Composable
fun GrimSettingsHeader(running: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val status = if (running) colors.primary else colors.error
    GrimfoxCard(modifier = modifier.padding(horizontal = 16.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(colors.primary.copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = size.width * 0.9f
                        )
                    )
                }
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GrimBrandMark(size = 56.dp)
                Spacer(Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.grim_settings_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceContainerHighest)
                                .border(2.dp, colors.outlineVariant, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(status.copy(alpha = 0.12f))
                                .border(2.dp, status.copy(alpha = 0.3f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(status)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(if (running) R.string.home_running else R.string.home_not_running),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = status
                            )
                        }
                    }
                }
            }
        }
    }
}


/** Widest a reading column gets on tablets and desktop; wider screens centre it. */
val GrimContentMaxWidth: Dp = 880.dp

/**
 * Gives [content] the horizontal padding that keeps it at most [maxWidth] wide and centred,
 * never less than [minPadding]. The scrolling container itself stays full width, so it still
 * scrolls from the margins.
 */
@Composable
fun GrimAdaptiveWidth(
    modifier: Modifier = Modifier,
    maxWidth: Dp = GrimContentMaxWidth,
    minPadding: Dp = 16.dp,
    content: @Composable (sidePadding: Dp) -> Unit
) {
    BoxWithConstraints(modifier) {
        val side = ((this.maxWidth - maxWidth) / 2).coerceAtLeast(minPadding)
        content(side)
    }
}

/** One figure in a [GrimListSummary]. */
data class GrimFigure(val value: String, val label: String, val accent: Boolean = false)

/**
 * The head of a list screen: an outline icon, a title and up to three figures, separated by
 * hairlines. Purely a read-out of numbers the screen already has.
 */
@Composable
fun GrimListSummary(
    icon: ImageVector,
    title: String,
    figures: List<GrimFigure>,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    GrimfoxCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .grimSheen(0.6f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(imageVector = icon, tint = colors.primary)
            Spacer(Modifier.width(12.dp))
            Text(
                modifier = Modifier.weight(1f),
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            figures.forEachIndexed { index, figure ->
                if (index > 0) {
                    Box(
                        Modifier
                            .padding(horizontal = 12.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colors.outlineVariant)
                    )
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = figure.value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (figure.accent) colors.primary else colors.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = figure.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** The opening lines of a task screen: an outlined icon tile, a title and one line of context. */
@Composable
fun GrimPageIntro(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(AxPanelShape)
                .background(colors.surfaceContainerHigh)
                .border(2.dp, colors.outlineVariant, AxPanelShape)
                .grimSheen(),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}
