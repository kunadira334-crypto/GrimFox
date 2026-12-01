package com.grimfox.manager.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PluginScreenDestination
import com.ramcosta.composedestinations.generated.destinations.PrivilegeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingsScreenDestination
import com.ramcosta.composedestinations.spec.DirectionDestinationSpec
import com.grimfox.manager.R

/**
 * The four top-level sections. One outline icon family; the selected state is shown by the
 * navigation indicator, not by swapping to a filled glyph.
 */
enum class BottomBarDestination(
    val direction: DirectionDestinationSpec,
    val labelId: Int,
    val iconSelected: ImageVector,
    val iconNotSelected: ImageVector,
    val needGrimfox: Boolean
) {
    Home(HomeScreenDestination, R.string.grim_tactical_core, Icons.Outlined.SpaceDashboard, Icons.Outlined.SpaceDashboard, false),

    //    QuickShell(QuickShellScreenDestination, "QuickShell", Icons.Outlined.Terminal, Icons.Outlined.Terminal, true),
    Privilege(
        PrivilegeScreenDestination,
        R.string.grim_tactical_apps,
        Icons.Outlined.GppGood,
        Icons.Outlined.GppGood,
        true
    ),
    Plugin(
        PluginScreenDestination,
        R.string.grim_tactical_engine,
        Icons.Outlined.Widgets,
        Icons.Outlined.Widgets,
        true
    ),
    Settings(
        SettingsScreenDestination,
        R.string.settings,
        Icons.Outlined.Tune,
        Icons.Outlined.Tune,
        false
    ),
}
