package com.grimfox.manager.ui.screen.plugin

import android.app.Activity.RESULT_OK
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.ui.unit.sp
import com.grimfox.manager.ui.theme.GrimMono
import com.grimfox.manager.ui.component.TacticalPageHeader
import com.grimfox.manager.ui.component.TacticalSearchField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.api.GrimfoxPluginService.ensureManageExternalStorageAllowed
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.GrimfoxCard
import com.grimfox.manager.ui.component.AxOptionsSheet
import com.grimfox.manager.ui.component.AxSnackBarHost
import com.grimfox.manager.ui.component.OptionTile
import com.grimfox.manager.ui.component.OptionTileGrid
import com.grimfox.manager.ui.component.OptionsSectionHeader
import com.grimfox.manager.ui.component.OrderToggle
import com.grimfox.manager.ui.component.SearchAppBar
import com.grimfox.manager.ui.component.SettingsRow
import com.grimfox.manager.ui.component.rememberReigniteSheet
import com.grimfox.manager.ui.screen.FlashIt
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.component.FloatingBarFab
import com.grimfox.manager.ui.util.LocalSnackbarHost
import com.grimfox.manager.ui.viewmodel.PluginViewModel
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal
import com.grimfox.manager.ui.webui.WebUIActivity
import com.grimfox.server.PluginInfo
import com.grimfox.server.PluginInstaller
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun PluginScreen(navigator: DestinationsNavigator, viewModelGlobal: ViewModelGlobal) {
    val settingsViewModel = viewModelGlobal.settingsViewModel
    val context = LocalContext.current
    val snackBarHost = LocalSnackbarHost.current
    val pluginViewModel = viewModelGlobal.pluginViewModel
    val running = viewModelGlobal.activateViewModel.grimfoxInfo.isRunning()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reigniteSheet = rememberReigniteSheet()
    var showExtraDialog by remember { mutableStateOf(false) }

    LaunchedEffect(running, pluginViewModel.isNeedRefresh) {
        if (running && (pluginViewModel.plugins.isEmpty() || pluginViewModel.isNeedRefresh)) {
            pluginViewModel.fetchModuleList()
        }
    }
    val webUILauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        pluginViewModel.fetchModuleList()
    }
    val selectZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) return@rememberLauncherForActivityResult
        val data = result.data ?: return@rememberLauncherForActivityResult
        val installers = mutableListOf<PluginInstaller>()
        val clips = data.clipData
        if (clips != null) {
            for (i in 0 until clips.itemCount) {
                clips.getItemAt(i)?.uri?.let { installers.add(PluginInstaller(it)) }
            }
        } else data.data?.let { installers.add(PluginInstaller(it)) }
        if (installers.isEmpty()) return@rememberLauncherForActivityResult
        pluginViewModel.updateZipUris(installers)
        navigator.navigate(FlashScreenDestination(FlashIt.FlashPlugins(installers)))
        pluginViewModel.clearZipUris()
        pluginViewModel.markNeedRefresh()
    }
    val permissionDenied = stringResource(R.string.permission_denied)
    val selectZip: () -> Unit = {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            ensureManageExternalStorageAllowed(context) { allowed ->
                if (allowed) selectZipLauncher.launch(intent)
                else Toast.makeText(context, permissionDenied, Toast.LENGTH_LONG).show()
            }
        } else selectZipLauncher.launch(intent)
    }
    ExtraFilterSettings(showExtraDialog, settingsViewModel, pluginViewModel) { showExtraDialog = false }

    Scaffold(
        topBar = {
            TacticalPageHeader(
                title = stringResource(R.string.plugin), kicker = "ENGINE / EXTENSIONS",
                actions = {
                    if (pluginViewModel.isNeedReignite) {
                        IconButton(enabled = running, onClick = {
                            scope.launch { if (reigniteSheet.reignite()) pluginViewModel.fetchModuleList() }
                        }) {
                            Icon(Icons.Outlined.LocalFireDepartment, stringResource(R.string.re_ignite_now),
                                tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = { showExtraDialog = true }) {
                        BadgedBox(badge = { if (!pluginViewModel.isFilterDefault) Badge() }) {
                            Icon(Icons.Outlined.FilterList, stringResource(R.string.filter_settings))
                        }
                    }
                }
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TacticalSearchField(pluginViewModel.search, { pluginViewModel.search = it },
                        stringResource(R.string.search_label_plugin), Modifier.weight(1f))
                    Button(onClick = selectZip, enabled = running, shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.grim_tactical_install), fontFamily = GrimMono, fontSize = 11.sp)
                    }
                }
            }
        },
        snackbarHost = { AxSnackBarHost(hostState = snackBarHost) }
    ) { paddingValues ->
        PluginList(
            navigator = navigator,
            settings = settingsViewModel,
            viewModel = pluginViewModel,
            modifier = Modifier,
            contentPadding = paddingValues,
            onInstallModule = { uri ->
                navigator.navigate(FlashScreenDestination(FlashIt.FlashPlugins(listOf(PluginInstaller(uri)))))
            },
            onClickModule = { plugin ->
                if (plugin.hasWebUi) webUILauncher.launch(WebUIActivity.intentFor(context, plugin.prop.id))
            },
            context = context,
            snackBarHost = snackBarHost,
            listState = listState
        )
    }
}

@Composable
fun ExtraFilterSettings(
    showDialog: Boolean,
    settingsViewModel: SettingsViewModel,
    pluginViewModel: PluginViewModel,
    onDismissRequest: () -> Unit
) {
    if (!showDialog) return

    AxOptionsSheet(
        title = stringResource(R.string.filter_settings),
        description = stringResource(R.string.plugin_filter_desc),
        onDismissRequest = onDismissRequest,
        headerAction = {
            TextButton(
                enabled = !pluginViewModel.isFilterDefault,
                onClick = pluginViewModel::resetFilter
            ) {
                Text(stringResource(R.string.reset))
            }
        }
    ) {
        // Index order matches PluginViewModel's sort codes.
        OptionsSectionHeader(stringResource(R.string.sort_by))
        OptionTileGrid(
            items = listOf(
                Icons.Outlined.SortByAlpha to R.string.name,
                Icons.Outlined.SdStorage to R.string.size,
                Icons.Outlined.ToggleOn to R.string.enable,
                Icons.Outlined.Terminal to R.string.action,
                Icons.Outlined.Web to R.string.web_ui
            ).withIndex().toList()
        ) { (index, option), modifier ->
            OptionTile(
                modifier = modifier,
                icon = option.first,
                label = stringResource(option.second),
                selected = pluginViewModel.getSelectedSort == index,
                onClick = { pluginViewModel.setSelectedSort(index) }
            )
        }

        OptionsSectionHeader(stringResource(R.string.sort_order))
        OrderToggle(
            ascending = pluginViewModel.getSelectedAsc == 0,
            onChange = { ascending -> pluginViewModel.setSelectedAsc(if (ascending) 0 else 1) }
        )

        OptionsSectionHeader(stringResource(R.string.settings_section_more))
        GrimfoxCard {
            SettingsRow(
                iconVector = Icons.Outlined.DeveloperMode,
                label = stringResource(R.string.enable_developer_mode),
                description = stringResource(R.string.enable_developer_mode_msg),
                checked = settingsViewModel.isDeveloperModeEnabled,
                onSwitchChange = { settingsViewModel.setDeveloperOptions(it) }
            )
        }
    }
}



val dummyPlugin = PluginInfo()

@Preview
@Composable
fun ItemPreview() {
    PluginItem(
        navigator = null,
        settings = viewModel(),
        viewModel = viewModel(),
        plugin = dummyPlugin,
        updateUrl = "https://example.com/update",
        onUninstall = {},
        onRestore = {},
        onCheckChanged = {},
        onUpdate = {},
        onClick = {},
        expanded = false,
        onExpandToggle = {},
    )
}