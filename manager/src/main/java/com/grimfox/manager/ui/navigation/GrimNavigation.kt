package com.grimfox.manager.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.utils.isRouteOnBackStackAsState
import com.grimfox.api.GrimfoxInfo
import com.grimfox.manager.BuildConfig
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.component.pressScale
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalThemePalette

/** How the app navigates at the current window width. */
enum class GrimNavMode { Top, Rail, Sidebar }

fun grimNavModeFor(widthDp: Int): GrimNavMode = when {
    widthDp >= 1000 -> GrimNavMode.Sidebar
    widthDp >= 600 -> GrimNavMode.Rail
    else -> GrimNavMode.Top
}

/** The GrimFox emblem in its tile: used by the rail, the sidebar and the Dashboard header. */
@Composable
fun GrimBrandMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Image(
        painter = painterResource(R.drawable.grim_emblem),
        contentDescription = null,
        modifier = modifier.size(size)
    )
}

/** Shared navigation action, identical to the original bottom bar's behaviour. */
private fun DestinationsNavigator.openSection(destination: BottomBarDestination, alreadyOnStack: Boolean) {
    if (alreadyOnStack) {
        popBackStack(destination.direction, false)
    }
    navigate(destination.direction) {
        popUpTo(NavGraphs.root) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun NavIcon(icon: ImageVector, label: String, badgeCount: Int, tint: Color, modifier: Modifier = Modifier) {
    if (badgeCount > 0) {
        BadgedBox(
            modifier = modifier,
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Text(badgeCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
    } else {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = modifier.size(22.dp))
    }
}

// Shared entries for the adaptive rail and sidebar. Phone switcher: TacticalNavigation.kt.

/** One section in the navigation, resolved against the back stack. */
internal data class GrimNavEntry(val destination: BottomBarDestination, val selected: Boolean, val badge: Int)

@Composable
private fun rememberNavEntries(
    navController: NavHostController,
    grimfoxServerInfo: GrimfoxInfo,
    moduleUpdateCount: Int
): List<GrimNavEntry> = BottomBarDestination.entries.mapNotNull { destination ->
    if (!grimfoxServerInfo.isRunning() && destination.needGrimfox) return@mapNotNull null
    val selected by navController.isRouteOnBackStackAsState(destination.direction)
    GrimNavEntry(
        destination = destination,
        selected = selected,
        badge = if (destination == BottomBarDestination.Plugin) moduleUpdateCount else 0
    )
}

// ─────────────────────────── Tablet / desktop: rail and sidebar ───────────────────────────

@Composable
fun GrimSideNavigation(
    navController: NavHostController,
    navigator: DestinationsNavigator,
    grimfoxServerInfo: GrimfoxInfo,
    moduleUpdateCount: Int,
    expanded: Boolean,
    modifier: Modifier = Modifier
) {
    GrimSideNavigationLayout(
        entries = rememberNavEntries(navController, grimfoxServerInfo, moduleUpdateCount),
        expanded = expanded,
        modifier = modifier,
        onOpen = { entry -> navigator.openSection(entry.destination, entry.selected) }
    )
}

@Composable
internal fun GrimSideNavigationLayout(
    entries: List<GrimNavEntry>,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (GrimNavEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val config = LocalAppearanceConfig.current
    val palette = LocalThemePalette.current
    val trackColor = palette.resolvedTrackColor(config.dockOpacity)
    val hairline = palette.borderCard
    val width by animateDpAsState(if (expanded) 252.dp else 92.dp, tween(260), label = "sideNavWidth")

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(width)
            .background(trackColor)
            .drawBehind {
                drawLine(hairline, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = if (expanded) 16.dp else 12.dp, vertical = 20.dp),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = if (expanded) 4.dp else 0.dp, bottom = 22.dp)
        ) {
            GrimBrandMark(size = 44.dp)
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        entries.forEach { entry ->
            SideItem(
                expanded = expanded,
                selected = entry.selected,
                icon = entry.destination.iconNotSelected,
                label = stringResource(entry.destination.labelId),
                badgeCount = entry.badge,
                onClick = { onOpen(entry) }
            )
        }
    }
}

@Composable
private fun SideItem(
    expanded: Boolean,
    selected: Boolean,
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        if (selected) colors.surfaceContainerHighest else Color.Transparent, tween(220), label = "sideContainer"
    )
    val tint by animateColorAsState(
        if (selected) colors.onSurface else colors.onSurfaceVariant, tween(220), label = "sideTint"
    )
    val accentAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(220), label = "sideAccent")
    val accent = colors.primary

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pressScale(interaction, 0.97f)
                .clip(AxPanelShape)
                .background(container)
                .drawBehind {
                    if (accentAlpha > 0f) {
                        drawRoundRect(
                            color = accent.copy(alpha = accentAlpha),
                            topLeft = Offset(0f, size.height * 0.28f),
                            size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height * 0.44f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                        )
                    }
                }
                .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavIcon(icon = icon, label = label, badgeCount = 0, tint = tint)
            Text(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp),
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1
            )
            if (badgeCount > 0) {
                Badge(containerColor = colors.primary, contentColor = colors.onPrimary) {
                    Text(badgeCount.toString())
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .width(68.dp)
                .clip(AxPanelShape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .pressScale(interaction, 0.92f)
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 56.dp, height = 34.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                NavIcon(
                    icon = icon,
                    label = label,
                    badgeCount = badgeCount,
                    tint = if (selected) colors.onPrimary else colors.onSurfaceVariant
                )
            }
            Text(
                modifier = Modifier.padding(top = 4.dp),
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 11.sp
            )
        }
    }
}
// [grimfox-7]
