package com.grimfox.manager.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val TitleStartInset = 10.dp
private val ActionsEndInset = 10.dp

/** Where the header title text starts on screens without a back button; edge-to-edge list rows align to it. */
val HeaderTitleStart = 16.dp + TitleStartInset

/**
 * GrimFox header: a tall, quiet bar with a bold display title. It never tints; content scrolling
 * underneath fades into a soft gradient, and a hairline appears once something passes beneath.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrimfoxTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val background = MaterialTheme.colorScheme.background
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val overlapped by remember(scrollBehavior) {
        derivedStateOf { (scrollBehavior?.state?.overlappedFraction ?: 0f) > 0.01f }
    }
    val lineAlpha by animateFloatAsState(if (overlapped) 1f else 0f, tween(220), label = "topBarLine")

    TopAppBar(
        title = {
            Box(Modifier.padding(start = if (navigationIcon == null) TitleStartInset else 0.dp)) {
                ProvideTextStyle(MaterialTheme.typography.titleLarge) {
                    title()
                }
            }
        },
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    0f to background,
                    0.62f to background.copy(alpha = background.alpha * 0.94f),
                    1f to background.copy(alpha = background.alpha * if (overlapped) 0.6f else 0f)
                )
            )
            .drawBehind {
                if (lineAlpha > 0f) {
                    drawLine(
                        color = hairline.copy(alpha = lineAlpha),
                        start = Offset(0f, size.height - 1f),
                        end = Offset(size.width, size.height - 1f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            },
        navigationIcon = navigationIcon ?: {},
        actions = {
            actions()
            Spacer(Modifier.width(ActionsEndInset))
        },
        expandedHeight = 68.dp,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface
        ),
        scrollBehavior = scrollBehavior
    )
}

/**
 * Pull-to-refresh for lists that scroll under [GrimfoxTopAppBar]: the box spans the whole screen,
 * so the indicator is pushed down by [topInset] to appear below the bar instead of behind it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AxPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    topInset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset)
            )
        },
        content = content
    )
}

/** Matching fade for the bottom edge (kept for screens that draw their own bottom chrome). */
fun bottomBarFadeBrush(background: Color): Brush = Brush.verticalGradient(
    0f to background.copy(alpha = 0f),
    0.5f to background.copy(alpha = background.alpha * 0.7f),
    1f to background.copy(alpha = background.alpha * 0.95f)
)
