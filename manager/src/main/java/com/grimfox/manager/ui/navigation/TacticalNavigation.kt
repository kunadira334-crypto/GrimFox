package com.grimfox.manager.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.ActivateScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.api.GrimfoxInfo
import com.grimfox.manager.R
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalThemePalette
import com.grimfox.manager.ui.theme.engine.PhysicsNavigationDock

/**
 * Navigasi utama ponsel menggunakan [PhysicsNavigationDock] dengan 4 tab
 * (CORE, APPS, ENGINE, Pengaturan) serta mendukung 8 fisika animasi perpindahan menu
 * (termasuk Gravity Liquid Drop & Splash) dan opasitas dock dinamis.
 */
@Composable
fun GrimTopNavigation(
    navController: NavHostController,
    navigator: DestinationsNavigator,
    grimfoxServerInfo: GrimfoxInfo,
    moduleUpdateCount: Int
) {
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val config = LocalAppearanceConfig.current
    val palette = LocalThemePalette.current

    val settingsLabel = stringResource(R.string.grim_tactical_settings)
    val sections = listOf(
        BottomBarDestination.Home to stringResource(R.string.grim_tactical_core),
        BottomBarDestination.Privilege to stringResource(R.string.grim_tactical_apps),
        BottomBarDestination.Plugin to stringResource(R.string.grim_tactical_engine),
        BottomBarDestination.Settings to settingsLabel
    )

    val selectedIndex = sections.indexOfFirst { (destination, _) ->
        route == destination.direction.route
    }.coerceAtLeast(0)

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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        PhysicsNavigationDock(
            tabs = sections.map { it.second },
            selectedIndex = selectedIndex,
            onSelectTab = { index ->
                sections.getOrNull(index)?.let { (destination, _) -> open(destination) }
            },
            palette = palette,
            motionId = config.motionId,
            dockOpacity = config.dockOpacity,
            badgeCounts = if (moduleUpdateCount > 0) mapOf(2 to moduleUpdateCount) else emptyMap(),
            contentDescriptions = mapOf(3 to settingsLabel)
        )
    }
}
