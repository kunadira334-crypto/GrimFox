package com.grimfox.manager.ui.screen

import com.grimfox.manager.ui.component.GrimAdaptiveWidth
import com.grimfox.manager.ui.component.GrimFigure
import com.grimfox.manager.ui.component.GrimListSummary
import androidx.compose.material.icons.outlined.GppGood
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.grimfox.api.Grimfox
import com.grimfox.manager.data.PackageControl
import com.grimfox.manager.ui.component.AxDropdownDivider
import com.grimfox.manager.ui.component.AxDropdownHeader
import com.grimfox.manager.ui.component.GrimfoxDropdownMenu
import com.grimfox.manager.ui.component.AxSnackBarHost
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.component.CountdownConfirmSheet
import com.grimfox.manager.ui.util.LocalSnackbarHost
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Api
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grimfox.manager.ui.theme.GrimMono
import com.grimfox.manager.ui.component.TacticalPageHeader
import com.grimfox.manager.ui.component.TacticalSearchField
import com.grimfox.manager.ui.component.TacticalFilterPill
import com.grimfox.manager.ui.component.TacticalEyebrow
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.PrivilegeDetailScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.GrimfoxCard
import com.grimfox.manager.ui.component.AxOptionsSheet
import com.grimfox.manager.ui.component.OptionTile
import com.grimfox.manager.ui.component.OptionTileGrid
import com.grimfox.manager.ui.component.OptionsSectionHeader
import com.grimfox.manager.ui.component.OrderToggle
import com.grimfox.manager.ui.component.AxPullToRefreshBox
import com.grimfox.manager.ui.component.EmptyState
import com.grimfox.manager.ui.component.SearchAppBar
import com.grimfox.manager.ui.component.UseLifecycle
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.viewmodel.AppsViewModel
import com.grimfox.manager.ui.viewmodel.PrivilegeViewModel
import com.grimfox.manager.ui.viewmodel.PrivilegeViewModel.Access
import com.grimfox.manager.ui.viewmodel.PrivilegeViewModel.AccessFilter
import com.grimfox.manager.ui.viewmodel.access
import com.grimfox.manager.ui.viewmodel.PrivilegeViewModel.AppFilter
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>
@Composable
fun PrivilegeScreen(
    navigator: DestinationsNavigator,
    viewModelGlobal: ViewModelGlobal
) {
    val privilegeViewModel = viewModelGlobal.privilegeViewModel
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyGridState()
    val gridColumns = if (LocalConfiguration.current.screenWidthDp < 600) GridCells.Fixed(2) else GridCells.Adaptive(180.dp)

    UseLifecycle(
        {
            privilegeViewModel.loadInstalledApps(false)
        }
    )

    var showFilterSheet by remember { mutableStateOf(false) }
    if (showFilterSheet) {
        PrivilegeFilterSheet(
            privilegeViewModel = privilegeViewModel,
            onDismissRequest = { showFilterSheet = false }
        )
    }

    Scaffold(
        snackbarHost = { AxSnackBarHost(LocalSnackbarHost.current) },
        topBar = {
            TacticalPageHeader(
                title = stringResource(R.string.privilege_manager).uppercase(),
                kicker = "APPS / ACCESS CONTROL"
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    TacticalSearchField(privilegeViewModel.search, { privilegeViewModel.search = it },
                        stringResource(R.string.search_label_apps), Modifier.weight(1f))
                    IconButton(onClick = { showFilterSheet = true },
                        modifier = Modifier.size(48.dp).clip(AxPanelShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)) {
                        BadgedBox(badge = { if (!privilegeViewModel.isFilterDefault) Badge() }) {
                            Icon(Icons.Outlined.FilterList, stringResource(R.string.filter_settings))
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        AxPullToRefreshBox(
            isRefreshing = privilegeViewModel.isRefreshing,
            onRefresh = {
                privilegeViewModel.loadInstalledApps()
            },
            topInset = paddingValues.calculateTopPadding()
        ) {
            GrimAdaptiveWidth { side ->
            LazyVerticalGrid(
                columns = gridColumns,
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                // Scroll under the fading top bar and clear the floating bar.
                contentPadding = PaddingValues(
                    start = side,
                    top = paddingValues.calculateTopPadding() + 10.dp,
                    end = side,
                    bottom = paddingValues.calculateBottomPadding() + LocalFloatingBarInset.current + 16.dp
                )
            ) {
                item(key = "access_filters", span = { GridItemSpan(maxLineSpan) }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(
                            AccessFilter.ALL to R.string.grim_tactical_all,
                            AccessFilter.ALLOWED to R.string.grim_tactical_allowed,
                            AccessFilter.DENIED to R.string.grim_tactical_denied
                        ).forEach { (filter, label) ->
                            TacticalFilterPill(stringResource(label), privilegeViewModel.accessCounts[filter] ?: 0,
                                selected = privilegeViewModel.access == filter,
                                onClick = { privilegeViewModel.updateAccess(filter) },
                                modifier = Modifier.weight(1f))
                        }
                    }
                }
                item(key = "access_heading", span = { GridItemSpan(maxLineSpan) }) {
                    TacticalEyebrow(stringResource(R.string.grim_fig_apps), trailing = "GRID / ${privilegeViewModel.privilegeList.size}")
                }
                if (privilegeViewModel.privilegeList.isEmpty() && !privilegeViewModel.isRefreshing) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Outlined.Lock,
                            title = stringResource(if (privilegeViewModel.search.isBlank())
                                R.string.privilege_empty_title else R.string.grim_tactical_no_results),
                            subtitle = stringResource(R.string.privilege_empty_desc)
                        )
                    }
                }
                items(
                    privilegeViewModel.privilegeList,
                    key = { it.packageName + it.uid }
                ) { app ->
                    PrivilegeAppRow(
                        app = app,
                        onDetails = {
                            navigator.navigate(PrivilegeDetailScreenDestination(appInfo = app))
                        },
                        onAccessChange = { privilegeViewModel.setAccess(app.uid, it) },
                        onPackageChanged = { privilegeViewModel.refreshPackage(app.uid) }
                    )
                }
            }
            }
        }
    }
}

/** Grayscale, for an app that is disabled. */
private val DisabledIconFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/** What the quick menu asks to confirm first: both lose state the user may care about. */
private enum class QuickConfirm { FORCE_STOP, DISABLE }

/**
 * One app. A tap opens its details; a long press opens a quick menu at the right: the Grimfox
 * permission, open, clear cache, force stop and enable/disable. A disabled app is in grayscale.
 */
@Composable
private fun PrivilegeAppRow(
    app: AppsViewModel.AppInfo,
    onDetails: () -> Unit,
    onAccessChange: (Access) -> Unit,
    onPackageChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHost.current
    val outcomes = outcomeTexts()
    val iconRequest = remember(app.packageInfo) {
        ImageRequest.Builder(context)
            .data(app.packageInfo)
            .crossfade(true)
            .build()
    }

    val disabled = app.packageInfo.applicationInfo?.enabled == false
    val userId = PackageControl.userIdOf(app.uid)
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<QuickConfirm?>(null) }
    // Re-read each time the menu opens: the server may have started or stopped meanwhile.
    var serverRunning by remember { mutableStateOf(false) }
    val launchIntent = remember(app.packageName, disabled) {
        if (disabled) null else context.packageManager.getLaunchIntentForPackage(app.packageName)
    }

    fun run(label: String, block: suspend () -> PackageControl.Outcome) {
        scope.launch {
            val outcome = block()
            if (outcome.ok) onPackageChanged()
            snackbar.showSnackbar(outcomes.of(outcome, label))
        }
    }

    val forceStopLabel = stringResource(R.string.privilege_force_stop)
    val clearCacheLabel = stringResource(R.string.privilege_clear_cache)
    val disableLabel = stringResource(R.string.privilege_disable_app)
    val enableLabel = stringResource(R.string.privilege_enable_app)

    val subject: @Composable () -> Unit = {
        AppChip(iconRequest = iconRequest, label = app.label, packageName = app.packageName)
    }
    when (confirm) {
        QuickConfirm.FORCE_STOP -> CountdownConfirmSheet(
            title = forceStopLabel,
            message = stringResource(R.string.privilege_force_stop_desc, app.label),
            confirmLabel = forceStopLabel,
            icon = Icons.Outlined.StopCircle,
            destructive = false,
            subject = subject,
            onConfirm = {
                confirm = null
                run(forceStopLabel) { PackageControl.forceStop(app.packageName, userId) }
            },
            onDismissRequest = { confirm = null }
        )
        QuickConfirm.DISABLE -> CountdownConfirmSheet(
            title = disableLabel,
            message = stringResource(R.string.privilege_disable_app_desc, app.label),
            confirmLabel = disableLabel,
            icon = Icons.Outlined.Block,
            subject = subject,
            onConfirm = {
                confirm = null
                run(disableLabel) { PackageControl.setEnabled(app.packageName, userId, false) }
            },
            onDismissRequest = { confirm = null }
        )
        null -> Unit
    }

    Box {
        // The right side stays tight so labels get room.
        GrimfoxCard(
            onClick = onDetails,
            onLongClick = {
                serverRunning = Grimfox.pingBinder()
                menu = true
            }
        ) {
            Column(
                Modifier.fillMaxWidth().padding(12.dp).alpha(if (disabled) .6f else 1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = iconRequest, contentDescription = app.label,
                        colorFilter = if (disabled) DisabledIconFilter else null,
                        modifier = Modifier.size(36.dp))
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { serverRunning = Grimfox.pingBinder(); menu = true },
                        modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.MoreHoriz,
                            stringResource(R.string.grim_tactical_app_options, app.label),
                            modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(app.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (disabled) stringResource(R.string.privilege_disabled_tag, app.packageName) else app.packageName,
                    fontFamily = GrimMono, fontSize = 10.sp, lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Surface(
                    onClick = { serverRunning = Grimfox.pingBinder(); menu = true },
                    shape = AxPanelShape,
                    color = app.access.color().copy(alpha = .09f),
                    border = BorderStroke(2.dp, app.access.color().copy(alpha = .28f)),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)
                ) {
                    Text(stringResource(app.access.labelId()),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelSmall, color = app.access.color(),
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // A zero-size anchor at the card's bottom-right corner: the menu opens on the right,
        // under the access label, and the popup shifts left only as far as the screen needs.
        Box(Modifier.align(Alignment.BottomEnd)) {
            GrimfoxDropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                minWidth = 260.dp,
                maxWidth = 340.dp
            ) {
                AxDropdownHeader(app.label)
                Box(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                    AccessOptions(
                        access = app.access,
                        enabled = serverRunning,
                        onSelect = {
                            menu = false
                            onAccessChange(it)
                        }
                    )
                }
                AxDropdownDivider()
                // Icon-only actions in one row; each says what it is to TalkBack.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val launchFailed = stringResource(R.string.privilege_launch_failed, app.label)
                    QuickIconAction(
                        icon = Icons.Outlined.PlayArrow,
                        label = stringResource(R.string.privilege_launch),
                        enabled = launchIntent != null
                    ) {
                        menu = false
                        val intent = launchIntent ?: return@QuickIconAction
                        try {
                            context.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: ActivityNotFoundException) {
                            scope.launch {
                                snackbar.showSnackbar(launchFailed)
                            }
                        }
                    }
                    QuickIconAction(
                        icon = Icons.Outlined.CleaningServices,
                        label = clearCacheLabel,
                        enabled = serverRunning
                    ) {
                        menu = false
                        run(clearCacheLabel) { PackageControl.clearCache(app.packageName, userId) }
                    }
                    QuickIconAction(
                        icon = Icons.Outlined.StopCircle,
                        label = forceStopLabel,
                        enabled = serverRunning
                    ) {
                        menu = false
                        confirm = QuickConfirm.FORCE_STOP
                    }
                    QuickIconAction(
                        icon = Icons.Outlined.PowerSettingsNew,
                        label = if (disabled) enableLabel else disableLabel,
                        enabled = serverRunning,
                        destructive = !disabled
                    ) {
                        menu = false
                        // Enabling gives nothing up, so only disabling asks first.
                        if (disabled) {
                            run(enableLabel) { PackageControl.setEnabled(app.packageName, userId, true) }
                        } else {
                            confirm = QuickConfirm.DISABLE
                        }
                    }
                }
            }
        }
    }
}

/** One action of the quick menu's icon row; [label] is what TalkBack says. */
@Composable
private fun QuickIconAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = if (destructive) {
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else IconButtonDefaults.filledTonalIconButtonColors()
    ) {
        Icon(imageVector = icon, contentDescription = label)
    }
}

/**
 * Allowed / Ask / Denied as a column of radio options, in the style of the app-op mode picker.
 * [withDescriptions] adds what each does (the detail sheet); the quick menu keeps to the names.
 */
@Composable
internal fun AccessOptions(
    access: Access,
    onSelect: (Access) -> Unit,
    enabled: Boolean = true,
    withDescriptions: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (withDescriptions) 6.dp else 4.dp)) {
        Access.entries.forEach { option ->
            val selected = option == access
            Surface(
                onClick = { if (!selected) onSelect(option) },
                enabled = enabled,
                shape = AxPanelShape,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.alpha(if (enabled) 1f else 0.5f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    RadioButton(
                        selected = selected,
                        enabled = enabled,
                        onClick = { if (!selected) onSelect(option) }
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(option.labelId()),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (withDescriptions) {
                            Text(
                                text = stringResource(option.descriptionId()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivilegeFilterSheet(
    privilegeViewModel: PrivilegeViewModel,
    onDismissRequest: () -> Unit
) {
    val counts = privilegeViewModel.filterCounts

    AxOptionsSheet(
        title = stringResource(R.string.filter_settings),
        description = stringResource(R.string.privilege_filter_desc),
        onDismissRequest = onDismissRequest,
        headerAction = {
            TextButton(
                enabled = !privilegeViewModel.isFilterDefault,
                onClick = privilegeViewModel::resetFilter
            ) {
                Text(stringResource(R.string.reset))
            }
        }
    ) {
        OptionsSectionHeader(stringResource(R.string.privilege_filter_show))
        OptionTileGrid(
            items = listOf(
                Triple(AppFilter.INSTALLED, Icons.Outlined.Apps, R.string.privilege_filter_installed),
                Triple(AppFilter.SYSTEM, Icons.Outlined.Android, R.string.privilege_filter_system),
                Triple(AppFilter.SHIZUKU, Icons.Outlined.Api, R.string.privilege_filter_shizuku)
            )
        ) { (filter, icon, labelId), modifier ->
            OptionTile(
                modifier = modifier,
                icon = icon,
                label = stringResource(labelId),
                subtitle = stringResource(R.string.privilege_filter_count, counts[filter] ?: 0),
                selected = privilegeViewModel.filter == filter,
                onClick = { privilegeViewModel.updateFilter(filter) }
            )
        }

        val accessCounts = privilegeViewModel.accessCounts
        OptionsSectionHeader(stringResource(R.string.privilege_filter_access))
        OptionTileGrid(
            items = listOf(
                Triple(AccessFilter.ALL, Icons.Outlined.DoneAll, R.string.privilege_filter_all),
                Triple(AccessFilter.ALLOWED, Icons.Outlined.CheckCircle, R.string.privilege_access_allowed),
                Triple(AccessFilter.ASK, Icons.AutoMirrored.Outlined.HelpOutline, R.string.privilege_access_ask),
                Triple(AccessFilter.DENIED, Icons.Outlined.Block, R.string.privilege_access_denied)
            ),
            columns = 2
        ) { (access, icon, labelId), modifier ->
            OptionTile(
                modifier = modifier,
                icon = icon,
                label = stringResource(labelId),
                subtitle = stringResource(R.string.privilege_filter_count, accessCounts[access] ?: 0),
                selected = privilegeViewModel.access == access,
                onClick = { privilegeViewModel.updateAccess(access) }
            )
        }

        OptionsSectionHeader(stringResource(R.string.sort_order))
        OrderToggle(
            ascending = privilegeViewModel.ascending,
            onChange = privilegeViewModel::updateAscending
        )
    }
}

/** "Allowed" / "Ask (default)" / "Denied", as the list and the detail screen show it. */
internal fun Access.labelId(): Int = when (this) {
    Access.ALLOWED -> R.string.privilege_access_allowed
    Access.ASK -> R.string.privilege_access_ask
    Access.DENIED -> R.string.privilege_access_denied
}

/** What the server does when the app asks, for the detail screen. */
internal fun Access.descriptionId(): Int = when (this) {
    Access.ALLOWED -> R.string.privilege_access_allowed_desc
    Access.ASK -> R.string.privilege_access_ask_desc
    Access.DENIED -> R.string.privilege_access_denied_desc
}

@Composable
internal fun Access.color(): Color = when (this) {
    Access.ALLOWED -> MaterialTheme.colorScheme.primary
    Access.ASK -> MaterialTheme.colorScheme.primary
    Access.DENIED -> MaterialTheme.colorScheme.error
}

// [grimfox-6c]
