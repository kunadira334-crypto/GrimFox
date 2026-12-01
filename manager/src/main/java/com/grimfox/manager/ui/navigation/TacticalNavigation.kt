package com.grimfox.manager.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.ActivateScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.api.GrimfoxInfo
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.component.grimGlow
import com.grimfox.manager.ui.component.grimHairline
import com.grimfox.manager.ui.component.AxTileShape
import com.grimfox.manager.ui.theme.GrimMono

/** Phone navigation is at the top; the shell launcher is an action, never a navigation bar. */
@Composable
fun GrimTopNavigation(
    navController: NavHostController,
    navigator: DestinationsNavigator,
    grimfoxServerInfo: GrimfoxInfo,
    moduleUpdateCount: Int
) {
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val colors = MaterialTheme.colorScheme
    val sections = listOf(
        BottomBarDestination.Home to R.string.grim_tactical_core,
        BottomBarDestination.Privilege to R.string.grim_tactical_apps,
        BottomBarDestination.Plugin to R.string.grim_tactical_engine
    )
    fun open(destination: BottomBarDestination) {
        if (destination.needGrimfox && !grimfoxServerInfo.isRunning()) {
            navigator.navigate(ActivateScreenDestination())
            return
        }
        navigator.navigate(destination.direction) {
            popUpTo(NavGraphs.root) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Row(
        Modifier.fillMaxWidth().background(colors.background).statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f).grimGlow(AxPanelShape, .75f).clip(AxPanelShape).background(colors.surfaceContainerLowest)
                .border(grimHairline(.8f), AxPanelShape).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            sections.forEach { (destination, labelId) ->
                val selected = route == destination.direction.route
                Surface(
                    onClick = { open(destination) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).grimGlow(AxTileShape, if (selected) .7f else 0f), shape = AxTileShape,
                    color = if (selected) colors.primaryContainer else colors.surfaceContainerLowest,
                    contentColor = if (selected) colors.primary else colors.onSurfaceVariant
                ) {
                    Row(Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center) {
                        Text(stringResource(labelId), fontFamily = GrimMono, fontSize = 11.sp,
                            letterSpacing = .5.sp, maxLines = 1)
                        if (destination == BottomBarDestination.Plugin && moduleUpdateCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Badge { Text(moduleUpdateCount.coerceAtMost(99).toString()) }
                        }
                    }
                }
            }
        }
        IconButton(
            onClick = { open(BottomBarDestination.Settings) },
            modifier = Modifier.size(48.dp).grimGlow(AxPanelShape, .75f).clip(AxPanelShape)
                .background(if (route == BottomBarDestination.Settings.direction.route)
                    colors.primaryContainer else colors.surfaceContainer)
                .border(grimHairline(.8f), AxPanelShape)
        ) {
            Icon(Icons.Outlined.Settings, stringResource(R.string.grim_tactical_settings),
                tint = if (route == BottomBarDestination.Settings.direction.route) colors.primary else colors.onSurfaceVariant)
        }
    }
}
