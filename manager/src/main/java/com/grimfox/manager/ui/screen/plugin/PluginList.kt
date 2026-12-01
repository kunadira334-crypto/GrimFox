package com.grimfox.manager.ui.screen.plugin

import com.grimfox.manager.ui.component.GrimAdaptiveWidth
import com.grimfox.manager.ui.component.GrimFigure
import com.grimfox.manager.ui.component.GrimListSummary
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Widgets
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NorthEast
import com.grimfox.manager.ui.component.GrimfoxCard
import com.grimfox.manager.ui.component.TacticalMetric
import com.grimfox.manager.ui.component.TacticalMetricStrip
import com.grimfox.manager.ui.component.TacticalEyebrow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.api.GrimfoxPluginService
import com.grimfox.manager.GrimfoxApplication.Companion.grimfoxApp
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.AxPullToRefreshBox
import com.grimfox.manager.ui.component.ConfirmResult
import com.grimfox.manager.ui.component.disableWebUIShortcut
import com.grimfox.manager.ui.component.enableWebUIShortcut
import com.grimfox.manager.ui.component.rememberConfirmDialog
import com.grimfox.manager.ui.component.rememberLoadingDialog
import com.grimfox.manager.ui.util.DownloadListener
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.util.download
import com.grimfox.manager.ui.viewmodel.PluginViewModel
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import com.grimfox.server.PluginInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginList(
    navigator: DestinationsNavigator,
    settings: SettingsViewModel,
    viewModel: PluginViewModel,
    modifier: Modifier,
    /** Scaffold padding; applied inside the list so it can scroll under the top bar. */
    contentPadding: PaddingValues,
    onInstallModule: (Uri) -> Unit,
    onClickModule: (plugin: PluginInfo) -> Unit,
    context: Context,
    snackBarHost: SnackbarHostState,
    listState: LazyListState
) {
    val failedEnable = stringResource(R.string.failed_enable_plugin)
    val failedDisable = stringResource(R.string.failed_disable_plugin)

    val loadingDialog = rememberLoadingDialog()
    val confirmDialog = rememberConfirmDialog()

    var expandedPluginId by rememberSaveable { mutableStateOf<String?>(null) }

    val updateText = stringResource(R.string.update)
    val changelogText = stringResource(R.string.changelog)
    val downloadingText = stringResource(R.string.downloading_plugin)
    val startDownloadingText = stringResource(R.string.start_downloading_plugin)
    val fetchChangeLogFailed = stringResource(R.string.fetch_changelog_failed)

    suspend fun onModuleUpdate(
        plugin: PluginInfo,
        changelogUrl: String,
        downloadUrl: String,
        fileName: String,
    ) {
        val changelogResult = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                runCatching {
                    grimfoxApp.okhttpClient.newCall(
                        Request.Builder().url(changelogUrl).build()
                    ).execute().body!!.string()
                }
            }
        }

        val showToast: suspend (String) -> Unit = { msg ->
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    msg,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val changelog = changelogResult.getOrElse {
            showToast(fetchChangeLogFailed.format(it.message))
            return
        }.ifBlank {
            showToast(fetchChangeLogFailed.format(plugin.prop.name))
            return
        }

        // changelog is not empty, show it and wait for confirm
        val confirmResult = confirmDialog.awaitConfirm(
            title = changelogText,
            content = changelog,
            markdown = true,
            confirm = updateText,
            dragHandle = true,
        )

        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        showToast(startDownloadingText.format(plugin.prop.name))

        val downloading = downloadingText.format(plugin.prop.name)
        withContext(Dispatchers.IO) {
            download(
                context,
                downloadUrl,
                fileName,
                downloading,
                onDownloaded = onInstallModule,
                onDownloading = {
                    launch(Dispatchers.Main) {
                        Toast.makeText(context, downloading, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    val askUninstallPlugin = stringResource(R.string.ask_uninstall_plugin)
    val uninstall = stringResource(R.string.uninstall)
    val cancel = stringResource(R.string.cancel)
    val moduleUninstallConfirm = stringResource(R.string.uninstall_plugin_confirmation)
    val successUninstall = stringResource(R.string.plugin_uninstalled)
    val failedUninstall = stringResource(R.string.failed_to_uninstall_plugin)
    val restartService = stringResource(R.string.restart_service)

    suspend fun onModuleUninstall(plugin: PluginInfo) {
        val confirmResult = confirmDialog.awaitConfirm(
            askUninstallPlugin,
            content = moduleUninstallConfirm.format(plugin.prop.name),
            confirm = uninstall,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                GrimfoxPluginService.uninstallPlugin(plugin.dirId)
            }
        }

        if (success) {
            // Its WebUI shortcut would point at nothing once re-ignited; retire it now.
            disableWebUIShortcut(context, plugin.prop.id)
            viewModel.fetchModuleList()
        }
        if (success) {
            successUninstall.format(plugin.prop.name)
        } else {
            failedUninstall.format(plugin.prop.name)
        }
        if (success) {
            restartService
        } else {
            null
        }
    }

    val askRestorePlugin = stringResource(R.string.ask_restore_plugin)
    val restore = stringResource(R.string.restore)
    val moduleRestoreConfirm = stringResource(R.string.restore_plugin_confirmation)

    suspend fun onModuleRestore(plugin: PluginInfo) {

        val confirmResult = confirmDialog.awaitConfirm(
            askRestorePlugin,
            content = moduleRestoreConfirm.format(plugin.prop.name),
            confirm = restore,
            dismiss = cancel
        )
        if (confirmResult != ConfirmResult.Confirmed) {
            return
        }

        val success = loadingDialog.withLoading {
            withContext(Dispatchers.IO) {
                GrimfoxPluginService.restorePlugin(plugin.dirId)
            }
        }

        if (success) {
            enableWebUIShortcut(context, plugin.prop.id)
            viewModel.fetchModuleList()
        }
    }

    AxPullToRefreshBox(
        modifier = modifier,
        isRefreshing = viewModel.isRefreshing,
        onRefresh = {
            viewModel.fetchModuleList()
        },
        topInset = contentPadding.calculateTopPadding()
    ) {

        GrimAdaptiveWidth { side ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState()).nestedScrollConnection),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            // Scroll under the fading top bar and clear the floating bar (FABs sit inside it).
            contentPadding = PaddingValues(
                start = side,
                top = contentPadding.calculateTopPadding() + 12.dp,
                end = side,
                bottom = contentPadding.calculateBottomPadding() + LocalFloatingBarInset.current + 16.dp
            ),
        ) {
            // First item, so it sits right under the search pill and scrolls with the list.
            if (settings.isDeveloperModeEnabled) {
                item(key = "plugin_dev_info") {
                    PluginDevInfoCard(viewModel.plugins)
                }
            }

            item(key = "tactical_metrics") {
                TacticalMetricStrip(listOf(
                    TacticalMetric(viewModel.plugins.size.toString(), stringResource(R.string.grim_fig_modules)),
                    TacticalMetric(viewModel.plugins.count { it.enabled && !it.remove }.toString(), stringResource(R.string.grim_fig_enabled)),
                    TacticalMetric(viewModel.pluginUpdateCount.toString(), stringResource(R.string.grim_fig_updates))
                ))
            }
            item(key = "tactical_module_heading") {
                TacticalEyebrow(stringResource(R.string.grim_tactical_local_module))
            }
            when {
                viewModel.pluginList.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.no_plugin_installed),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    items(viewModel.pluginList, key = { it.dirId }) { plugin ->
                        val scope = rememberCoroutineScope()
                        val updatedModule by produceState(
                            key1 = plugin.prop.id,
                            initialValue = Triple("", "", "")
                        ) {
                            value = withContext(Dispatchers.IO) {
                                viewModel.checkUpdate(plugin)
                            }
                        }

                        PluginItem(
                            navigator = navigator,
                            settings = settings,
                            viewModel = viewModel,
                            plugin = plugin,
                            updateUrl = updatedModule.first,
                            onUninstall = {
                                scope.launch { onModuleUninstall(plugin) }
                            },
                            onRestore = {
                                scope.launch { onModuleRestore(plugin) }
                            },
                            onCheckChanged = {
                                scope.launch {
                                    val success = loadingDialog.withLoading {
                                        withContext(Dispatchers.IO) {
                                            GrimfoxPluginService.togglePlugin(
                                                plugin.dirId,
                                                !plugin.enabled
                                            )
                                        }
                                    }

                                    if (success) {
                                        viewModel.fetchModuleList()
                                    } else {
                                        val message =
                                            if (plugin.enabled) failedDisable else failedEnable
                                        snackBarHost.showSnackbar(message.format(plugin.prop.name))
                                    }
                                }
                            },
                            onUpdate = {
                                scope.launch {
                                    onModuleUpdate(
                                        plugin,
                                        updatedModule.third,
                                        updatedModule.first,
                                        "${plugin.prop.name}-${updatedModule.second}.zip"
                                    )
                                    viewModel.fetchModuleList()
                                }
                            },
                            onClick = {
                                onClickModule(plugin)
                            },
                            expanded = expandedPluginId == plugin.prop.id,
                            onExpandToggle = {
                                expandedPluginId =
                                    if (expandedPluginId == plugin.prop.id) null else plugin.prop.id
                            }
                        )

                        Spacer(Modifier.height(1.dp))
                    }
                }
            }

        }
        }

        DownloadListener(context, onInstallModule)
    }
}
// [grimfox-6c]
