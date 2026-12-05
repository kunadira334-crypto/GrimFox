package com.grimfox.manager.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grimfox.manager.R
import com.grimfox.manager.ui.theme.GrimMono
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalGrimDark
import com.grimfox.manager.ui.theme.LocalThemePalette
import kotlin.math.cos
import kotlin.math.sin

/** Shared, theme-aware chrome. No bitmap mockups or fixed sample telemetry in the app. */
@Composable
fun TacticalEyebrow(text: String, modifier: Modifier = Modifier, trailing: String = "///") {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text.uppercase(), modifier = Modifier.weight(1f),
            fontFamily = GrimMono, fontSize = 10.sp, letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(trailing, fontFamily = GrimMono, fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun TacticalPageHeader(
    title: String,
    kicker: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().background(colors.background).statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.grim_tactical_back))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(kicker, fontFamily = GrimMono, fontSize = 9.sp, letterSpacing = 1.sp,
                    color = colors.primary)
                Text(title, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
            }
            actions()
        }
        content()
    }
}

/** A 48dp search target, always visible (no expanding search mode or disappearing title). */
@Composable
fun TacticalSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val config = LocalAppearanceConfig.current
    val palette = LocalThemePalette.current
    BasicTextField(
        value = value, onValueChange = onValueChange, singleLine = true,
        modifier = modifier.heightIn(min = 48.dp)
            .grimGlow(AxPanelShape, .45f).clip(AxPanelShape)
            .background(palette.resolvedSurfaceColor(config.surfaceOpacity))
            .border(palette.borderWidth, palette.borderCard, AxPanelShape),
        textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
        cursorBrush = SolidColor(palette.accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { input ->
            Row(
                Modifier.heightIn(min = 48.dp).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null,
                    tint = colors.onSurfaceVariant, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    input()
                }
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.Close,
                            stringResource(R.string.grim_tactical_clear_search), Modifier.size(18.dp))
                    }
                } else Spacer(Modifier.width(12.dp))
            }
        }
    )
}

@Composable
fun TacticalFilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalAppearanceConfig.current
    val palette = LocalThemePalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).grimGlow(CircleShape, if (selected) .7f else .2f), shape = CircleShape,
        color = if (selected) palette.accent.copy(alpha = 0.22f) else palette.resolvedTrackColor(config.dockOpacity),
        contentColor = if (selected) palette.accent else palette.textSecondary,
        border = androidx.compose.foundation.BorderStroke(
            palette.borderWidth, if (selected) palette.borderActive else palette.borderCard)
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(label, fontFamily = GrimMono, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.width(5.dp))
            Text(count.toString(), fontFamily = GrimMono, fontSize = 10.sp, maxLines = 1)
        }
    }
}

data class TacticalMetric(val value: String, val label: String)

@Composable
fun TacticalMetricStrip(metrics: List<TacticalMetric>, modifier: Modifier = Modifier) {
    GrimfoxCard(modifier) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically) {
            metrics.forEachIndexed { index, metric ->
                if (index > 0) VerticalDivider(Modifier.height(32.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.weight(1f).padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(metric.value, fontFamily = GrimMono, fontSize = 26.sp,
                        color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    Text(metric.label, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Deliberately static HUD rings: no continuous rendering while the dashboard is idle. */
@Composable
fun TacticalStatusRing(
    title: String,
    detail: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val d = size.minDimension - 20.dp.toPx()
            val top = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            drawArc(color.copy(alpha = .05f), 0f, 360f, false, top, Size(d, d), style = Stroke(12.dp.toPx()))
            drawArc(color.copy(alpha = .1f), 0f, 360f, false, top, Size(d, d), style = Stroke(5.dp.toPx()))
            drawArc(color, -98f, 288f, false, top, Size(d, d), style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(color.copy(alpha = .5f), 20f, 57f, false,
                top - Offset(6.dp.toPx(), 6.dp.toPx()), Size(d + 12.dp.toPx(), d + 12.dp.toPx()),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            val inner = d / 2f - 8.dp.toPx()
            repeat(36) { tick ->
                val angle = tick * Math.PI * 2 / 36
                val p = center + Offset((cos(angle) * inner).toFloat(), (sin(angle) * inner).toFloat())
                drawCircle(color.copy(alpha = .38f), .9.dp.toPx(), p)
            }
            repeat(4) { tick ->
                val angle = tick * Math.PI / 2
                val r = d / 2f + 5.dp.toPx()
                val unit = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                drawLine(color, center + unit * r, center + unit * (r + 5.dp.toPx()), 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = color, maxLines = 2)
            Text(detail, fontFamily = GrimMono, fontSize = 9.sp, letterSpacing = 1.sp,
                color = color.copy(alpha = .85f), modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/** Subtle dot texture using the current theme, not the presentation background. */
@Composable
fun Modifier.tacticalTexture(): Modifier {
    val ink = MaterialTheme.colorScheme.onBackground.copy(alpha = if (LocalGrimDark.current) .035f else .025f)
    return drawBehind {
        val step = 16.dp.toPx()
        var y = 0f
        while (y < size.height) {
            var x = 0f
            while (x < size.width) {
                drawCircle(ink, .55.dp.toPx(), Offset(x, y))
                x += step
            }
            y += step
        }
    }
}
