package com.grimfox.manager.ui.screen

import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.TextButton
import com.grimfox.manager.ui.component.tacticalTexture
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.ui.platform.LocalConfiguration
import com.grimfox.manager.ui.navigation.GrimNavMode
import com.grimfox.manager.ui.navigation.grimNavModeFor
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.security.MessageDigest
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import com.grimfox.manager.ui.component.GrimfoxTopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.grimfox.manager.ui.component.SettingsDivider
import com.grimfox.api.Grimfox
import com.grimfox.api.core.GrimfoxSettings
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.outlined.History
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.destinations.ActivateScreenDestination
import com.ramcosta.composedestinations.generated.destinations.QuickShellScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.grimfox.manager.BuildConfig
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.AnimateIn
import com.grimfox.manager.ui.component.GrimfoxCard
import com.grimfox.manager.ui.component.GrimfoxCardShape
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.component.SectionHeader
import com.grimfox.manager.ui.component.IconBadge
import com.grimfox.manager.ui.component.StatusPill
import com.grimfox.manager.data.QuickSettingsStore
import com.grimfox.manager.data.SettingsAccess
import androidx.compose.material.icons.outlined.Bolt
import com.grimfox.manager.ui.component.InlineDivider
import com.grimfox.manager.ui.component.NeedMoreStepDialog
import com.grimfox.manager.ui.component.PowerDialog
import com.grimfox.manager.ui.component.rememberConfirmDialog
import com.grimfox.manager.ui.component.rememberReigniteSheet
import com.grimfox.manager.ui.util.ClipboardUtil
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.component.FloatingBarFab
import com.grimfox.manager.ui.util.checkNewVersion
import com.grimfox.manager.ui.util.module.LatestVersionInfo
import com.grimfox.manager.ui.viewmodel.ActivateViewModel
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal
import com.grimfox.server.Mode
import com.grimfox.server.ServerInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.grimfox.shared.GrimfoxApiConstant.server.VERSION_CODE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Button
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.ramcosta.composedestinations.generated.NavGraphs
import com.grimfox.manager.ui.component.grimHairline
import com.grimfox.manager.ui.component.grimSheen
import com.grimfox.manager.ui.component.pressScale
import com.grimfox.manager.ui.navigation.GrimBrandMark
import com.grimfox.manager.ui.navigation.BottomBarDestination
import com.grimfox.manager.ui.theme.ORANGE

// ===== GRIMFOX NEW HOME (part A: screen) =====
@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(start = true)
@Composable
fun HomeScreen(navigator: DestinationsNavigator, viewModelGlobal: ViewModelGlobal) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val pluginViewModel = viewModelGlobal.pluginViewModel
    val privilegeViewModel = viewModelGlobal.privilegeViewModel
    val activateViewModel = viewModelGlobal.activateViewModel

    val isRunning = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.Running

    val verification = rememberServerVerification()
    var showSignature by remember { mutableStateOf(false) }
    if (showSignature && isRunning) {
        SignatureSheet(
            verification = verification,
            serverInfo = activateViewModel.grimfoxInfo.serverInfo,
            onDismiss = { showSignature = false }
        )
    }

    val reigniteSheet = rememberReigniteSheet()
    val shutdownTitle = stringResource(R.string.server_shutdown)
    val restartTitle = stringResource(R.string.server_restart)
    val scope = rememberCoroutineScope()
    var showPowerDialog by remember { mutableStateOf(false) }

    if (showPowerDialog) {
        PowerDialog(
            onDismiss = { showPowerDialog = false },
            onReignite = {
                scope.launch {
                    val success = reigniteSheet.reignite()

                    if (success) {
                        pluginViewModel.fetchModuleList()
                    }
                }
            },
            onShutdown = {
                scope.launch {
                    reigniteSheet.run(shutdownTitle) { activateViewModel.shutdownServer(it) }
                }
            },
            onRestart = {
                scope.launch {
                    val success = reigniteSheet.run(restartTitle) {
                        activateViewModel.restartServer(it)
                    }
                    if (success) {
                        pluginViewModel.fetchModuleList()
                    }
                }
            }
        )
    }

    // Same navigation the section bar performs, so a stat card behaves like its tab.
    val openSection: (BottomBarDestination) -> Unit = { destination ->
        navigator.navigate(destination.direction) {
            popUpTo(NavGraphs.root) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        topBar = {
            GrimfoxTopAppBar(
                title = {
                    val sidebar = grimNavModeFor(LocalConfiguration.current.screenWidthDp) == GrimNavMode.Sidebar
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!sidebar) {
                            GrimBrandMark(size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                        }
                        Column {
                            Text(
                                text = stringResource(if (sidebar) R.string.home else R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} • ${BuildConfig.VERSION_CODE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    if (isRunning) {
                        SignatureBadge(verification, activateViewModel.grimfoxInfo.serverInfo) {
                            showSignature = true
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().tacticalTexture()) {
            val wide = maxWidth >= 760.dp
            Column(
                modifier = Modifier
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    // Padding inside the scroll lets content pass under the fading top bar.
                    .padding(
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + LocalFloatingBarInset.current + 20.dp
                    )
                    .padding(horizontal = if (wide) 24.dp else 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (wide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(
                            modifier = Modifier.weight(1.15f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeOverview(
                                activateViewModel = activateViewModel,
                                pluginCount = pluginViewModel.plugins.size,
                                privilegeCount = privilegeViewModel.privilegedCount,
                                isRunning = isRunning,
                                onOpenActivation = { navigator.navigate(ActivateScreenDestination()) },
                                onActivationMethod = { method -> navigator.navigate(ActivateScreenDestination(initialMethod = method)) },
                                onOpenShell = { navigator.navigate(QuickShellScreenDestination) },
                                onOpenSection = openSection,
                                onPowerClick = { showPowerDialog = true }
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HomeDetails(activateViewModel)
                        }
                    }
                } else {
                    HomeOverview(
                        activateViewModel = activateViewModel,
                        pluginCount = pluginViewModel.plugins.size,
                        privilegeCount = privilegeViewModel.privilegedCount,
                        isRunning = isRunning,
                        onOpenActivation = { navigator.navigate(ActivateScreenDestination()) },
                                onActivationMethod = { method -> navigator.navigate(ActivateScreenDestination(initialMethod = method)) },
                        onOpenShell = { navigator.navigate(QuickShellScreenDestination) },
                        onOpenSection = openSection,
                        onPowerClick = { showPowerDialog = true }
                    )
                    HomeDetails(activateViewModel)
                }
            }
        }
    }
}

/** Left/primary column: service hero, stats, quick actions, offline quick settings, update. */
@Composable
private fun ColumnScope.HomeOverview(
    activateViewModel: ActivateViewModel,
    pluginCount: Int,
    privilegeCount: Int,
    isRunning: Boolean,
    onOpenActivation: () -> Unit,
    onActivationMethod: (String) -> Unit,
    onOpenShell: () -> Unit,
    onOpenSection: (BottomBarDestination) -> Unit,
    onPowerClick: () -> Unit
) {
    val info = activateViewModel.grimfoxInfo
    val elapsed by produceState(initialValue = 0L, key1 = isRunning, key2 = info.serverInfo.starting) {
        if (isRunning) {
            while (true) {
                value = (SystemClock.elapsedRealtime() - info.serverInfo.starting).coerceAtLeast(0)
                delay(1000)
            }
        }
    }
    val updating = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.Updating
    val needsAction = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.NeedExtraStep
    TacticalCoreBento(
        state = CoreTelemetry(isRunning, updating, needsAction, info.serverInfo.uid,
            info.serverInfo.pid, info.getVersionCode(), elapsed),
        moduleCount = pluginCount,
        accessCount = privilegeCount,
        onActivation = onOpenActivation,
        onMethod = onActivationMethod,
        onShell = onOpenShell,
        onAccess = { onOpenSection(BottomBarDestination.Privilege) },
        onModules = { onOpenSection(BottomBarDestination.Plugin) },
        onPower = onPowerClick
    )
    if (updating) UpdatingStrip()
    var showFix by remember { mutableStateOf(false) }
    if (needsAction) FixGuideStrip(onClick = { showFix = true })
    if (showFix) NeedMoreStepDialog(onDismiss = { showFix = false })

    // With the server off, Quick Settings still works through the settings permissions
    // the server granted earlier; offer it while both are held.
    val context = LocalContext.current
    val quickSettingsOffline = remember(isRunning) {
        !isRunning && SettingsAccess.canWriteWithoutServer(context)
    }
    var showQuickSettings by remember { mutableStateOf(false) }
    if (showQuickSettings) {
        QuickSettingsSheet(onDismissRequest = { showQuickSettings = false })
    }
    AnimatedVisibility(visible = quickSettingsOffline) {
        QuickSettingsCard(
            count = QuickSettingsStore.items.size,
            onClick = { showQuickSettings = true }
        )
    }

    AnimateIn(4) { UpdateCard() }
}

/** Right/secondary column: device facts. */
@Composable
private fun ColumnScope.HomeDetails(activateViewModel: ActivateViewModel) {
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.PhoneAndroid, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.grim_tactical_device), modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
        Icon(Icons.Outlined.ExpandMore, null)
    }
    AnimatedVisibility(expanded) { InfoCard(activateViewModel) }
}

/** A dashboard metric: duotone icon, large animated number, caption. Opens its section. */
@Composable
private fun StatTile(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: Int,
    accent: Color,
    onClick: () -> Unit
) {
    GrimfoxCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(imageVector = icon, tint = accent, size = 36.dp)
                Spacer(Modifier.weight(1f))
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Outlined.NorthEast,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(260)))
                        .togetherWith(slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(160)))
                },
                label = "statValue"
            ) { count ->
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Compact shortcut card. */
@Composable
private fun ActionTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    GrimfoxCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconBadge(imageVector = icon, size = 36.dp)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ===== GRIMFOX NEW HOME (part B: service hero) =====
@Composable
fun StatusCard(
    activateViewModel: ActivateViewModel,
    onOpenActivation: () -> Unit,
    onPowerClick: () -> Unit,
    shape: Shape = GrimfoxCardShape
) {
    val grimfoxInfo = activateViewModel.grimfoxInfo
    val context = LocalContext.current
    val isRunning = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.Running
    val isUpdating = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.Updating
    val isNeedExtraStep = activateViewModel.activateStatus is ActivateViewModel.ActivateStatus.NeedExtraStep
    val colors = MaterialTheme.colorScheme

    val statusColor by animateColorAsState(
        targetValue = when {
            isUpdating -> colors.tertiary
            isNeedExtraStep -> ORANGE
            isRunning -> colors.tertiary
            else -> colors.error
        },
        animationSpec = tween(400),
        label = "statusColor"
    )

    val updating = stringResource(R.string.updating)
    var showNeedMoreStepDialog by remember { mutableStateOf(false) }

    if (showNeedMoreStepDialog) {
        NeedMoreStepDialog(onDismiss = { showNeedMoreStepDialog = false })
    }

    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = shape,
        color = colors.surfaceContainer,
        border = grimHairline(),
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.99f),
        // The activation screen is always reachable from here, except mid-update.
        onClick = {
            if (isUpdating) {
                Toast.makeText(context, updating, Toast.LENGTH_SHORT).show()
            } else {
                onOpenActivation()
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Status glow from the top-right corner, plus a faint sheen.
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(statusColor.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(size.width * 0.95f, 0f),
                            radius = size.width * 0.85f
                        )
                    )
                }
                .grimSheen(1.4f)
        ) {
            // The emblem as a quiet watermark.
            Icon(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 34.dp, y = 30.dp)
                    .size(180.dp),
                painter = painterResource(R.drawable.ic_grimfox),
                contentDescription = null,
                tint = colors.onSurface.copy(alpha = 0.045f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusOrb(color = statusColor, pulsing = isRunning || isUpdating)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.grim_service_status).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = colors.onSurfaceVariant
                    )
                    if (!isUpdating) {
                        HeaderActionsPill(
                            showPower = isRunning,
                            onPowerClick = onPowerClick
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                AnimatedContent(
                    targetState = when {
                        isUpdating -> updating
                        isNeedExtraStep -> stringResource(R.string.home_need_fix)
                        isRunning -> stringResource(R.string.home_running)
                        else -> stringResource(R.string.home_not_running)
                    },
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 3 })
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "statusTitle"
                ) { title ->
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Every state gets a badge, like the server mode while running.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        isRunning -> ModeBadge(
                            grimfoxInfo.serverInfo.getMode(),
                            grimfoxInfo.serverInfo.uid
                        )

                        isUpdating -> StatusBadge(
                            text = "v${grimfoxInfo.getVersionCode()} → v$VERSION_CODE",
                            container = colors.tertiary,
                            content = colors.onTertiary
                        )

                        isNeedExtraStep -> StatusBadge(
                            text = stringResource(R.string.home_badge_action),
                            container = ORANGE,
                            content = Color(0xFF2A1700)
                        )

                        else -> StatusBadge(
                            text = stringResource(R.string.home_badge_stopped),
                            container = colors.error,
                            content = colors.onError
                        )
                    }
                }

                if (!isRunning && !isNeedExtraStep) {
                    Text(
                        modifier = Modifier.padding(top = 10.dp),
                        text = stringResource(
                            if (isUpdating) R.string.home_updating_msg else R.string.home_not_running_msg
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(18.dp))

                when {
                    isUpdating -> UpdatingStrip()
                    // The fix guide gets its own tap target; the card itself opens activation.
                    isNeedExtraStep -> FixGuideStrip(onClick = { showNeedMoreStepDialog = true })
                    !isRunning -> {
                        StoppedStrip()
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onOpenActivation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = AxPanelShape
                        ) {
                            Icon(Icons.Outlined.Bolt, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.activate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isRunning) {
                    var time by remember { mutableLongStateOf(0) }

                    LaunchedEffect(Unit) {
                        while (true) {
                            time = SystemClock.elapsedRealtime() - grimfoxInfo.serverInfo.starting
                            delay(1000)
                        }
                    }

                    ServiceInfoStrip(
                        uptime = formatUptime(
                            time,
                            stringResource(R.string.day_singular),
                            stringResource(R.string.day_plural)
                        ),
                        pid = grimfoxInfo.serverInfo.pid.toString(),
                        version = grimfoxInfo.getVersionCode().toString()
                    )

                    if (activateViewModel.wakeLockUsable) {
                        Spacer(Modifier.height(10.dp))
                        WakeLockStrip(
                            held = activateViewModel.wakeLockHeld,
                            onChange = activateViewModel::setWakeLock
                        )
                    }
                }
            }
        }
    }
}

/** Live status dot; a soft ring breathes out of it while the service runs. */
@Composable
private fun StatusOrb(color: Color, pulsing: Boolean) {
    val pulse = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "orb")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing), RepeatMode.Restart),
            label = "orbPulse"
        )
    } else null

    Box(
        modifier = Modifier
            .size(22.dp)
            .drawBehind {
                val r = size.minDimension / 2f
                val p = pulse?.value
                if (p != null) {
                    drawCircle(color.copy(alpha = (1f - p) * 0.4f), radius = r * (0.4f + 0.6f * p))
                }
                drawCircle(color.copy(alpha = 0.22f), radius = r * 0.55f)
                drawCircle(color, radius = r * 0.3f)
            }
    )
}

/**
 * Power (while running) and the "opens activation" chevron as round, outlined buttons.
 * Only the power one is its own tap target; taps on the chevron fall through to the card.
 */
@Composable
private fun HeaderActionsPill(showPower: Boolean, onPowerClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showPower) {
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .pressScale(interaction, 0.9f)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHighest)
                    .border(2.dp, colors.outline.copy(alpha = 0.35f), CircleShape)
                    .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onPowerClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Outlined.PowerSettingsNew,
                    contentDescription = "Power",
                    tint = colors.onSurface
                )
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.onSurface.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant
            )
        }
    }
}
// ===== END PART B =====


/**
 * Filled pill with the server's uid, colored by its mode. Also hosts the hidden crash test (tap
 * 8x quickly), since tapping the card itself now opens the activation screen.
 */
@Composable
private fun ModeBadge(mode: Mode, uid: Int) {
    val scope = rememberCoroutineScope()
    var debugClickCount by remember { mutableIntStateOf(0) }
    var debugJob: Job? by remember { mutableStateOf(null) }

    val (container, content) = when (mode) {
        Mode.ROOT -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.onTertiary
        else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
    }
    UidBadge(
        uid = uid,
        container = container,
        content = content,
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            debugClickCount++
            debugJob?.cancel()
            debugJob = scope.launch {
                delay(1000)
                debugClickCount = 0
            }
            if (debugClickCount >= 8) {
                throw RuntimeException("GrimFox Manual Crash Test")
            }
        }
    )
}

/**
 * Two-part pill: a tinted "UID" label segment, a hairline, then the uid itself in bold
 * monospace, so the number reads as the value and the label as its caption.
 */
@Composable
private fun UidBadge(uid: Int, container: Color, content: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .clip(CircleShape)
            .background(container)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .background(content.copy(alpha = 0.16f))
                .padding(start = 10.dp, end = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "UID",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                color = content.copy(alpha = 0.8f),
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(content.copy(alpha = 0.35f))
        )
        Text(
            text = uid.toString(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(start = 7.dp, end = 10.dp, top = 3.dp, bottom = 3.dp)
        )
    }
}

/** Filled pill next to the status title (server mode, "Stopped", version change…). */
@Composable
private fun StatusBadge(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .then(modifier)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun StripIconText(icon: ImageVector, text: String, tint: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(modifier = Modifier.size(14.dp), imageVector = icon, contentDescription = null, tint = tint)
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Stopped: how GrimFox was last started and whether boot will start it again. */
@Composable
private fun StoppedStrip() {
    val method = when (GrimfoxSettings.getLastLaunchMode()) {
        GrimfoxSettings.LaunchMethod.ADB -> stringResource(R.string.home_method_adb)
        GrimfoxSettings.LaunchMethod.ROOT -> stringResource(R.string.home_method_root)
        GrimfoxSettings.LaunchMethod.ROOT_AS_SHELL -> stringResource(R.string.home_method_root_shell)
        else -> stringResource(R.string.home_method_never)
    }
    StatusStrip {
        StripIconText(
            icon = Icons.Outlined.History,
            text = stringResource(R.string.home_strip_last_method, method),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f, fill = false)
        )
        InlineDivider(height = 12.dp)
        StripItem(
            label = stringResource(R.string.home_strip_boot),
            value = stringResource(if (GrimfoxSettings.getStartOnBoot()) R.string.home_strip_on else R.string.home_strip_off)
        )
    }
}

/** Needs an extra step: the fix guide as the strip itself, tappable. */
@Composable
private fun FixGuideStrip(onClick: () -> Unit) {
    StatusStrip(onClick = onClick) {
        StripIconText(
            icon = Icons.Outlined.Info,
            text = stringResource(R.string.home_need_fix_msg),
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        Icon(
            modifier = Modifier.size(16.dp),
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error
        )
    }
}

/** Updating: indeterminate progress while the server is replaced. */
@Composable
private fun UpdatingStrip() {
    StatusStrip {
        StripIconText(
            icon = Icons.Outlined.Update,
            text = stringResource(R.string.please_wait),
            tint = MaterialTheme.colorScheme.primary
        )
        LinearProgressIndicator(
            modifier = Modifier
                .weight(1f)
                .height(4.dp)
                .clip(CircleShape),
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        )
    }
}

/** Section title between Home cards, matching the Settings section headers. */
@Composable
private fun HomeSectionHeader(text: String) {
    SectionHeader(
        text = text,
        modifier = Modifier.padding(top = 8.dp)
    )
}

private fun formatUptime(millis: Long, daySingular: String, dayPlural: String): String {
    val totalSeconds = millis / 1000
    val days = totalSeconds / 86400
    val hours = (totalSeconds % 86400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val dayPart = when {
        days == 1L -> "1 $daySingular "
        days > 1 -> "$days $dayPlural "
        else -> ""
    }

    return "$dayPart%02d:%02d:%02d".format(hours, minutes, seconds)
}

/**
 * Server wakelock (keeps the CPU awake with the screen off) as a chip in the info strip's
 * style: tap it to toggle. The icon and label turn primary while it is held.
 */
@Composable
private fun WakeLockStrip(held: Boolean, onChange: (Boolean) -> Unit) {
    StatusStrip(onClick = { onChange(!held) }, fillWidth = false) {
        StripIconText(
            icon = Icons.Outlined.Coffee,
            text = stringResource(R.string.home_wakelock),
            tint = if (held) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        InlineDivider(height = 12.dp)
        Text(
            text = stringResource(if (held) R.string.home_strip_on else R.string.home_strip_off),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (held) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** What the server's callback proved so far; it lands after the screen is composed. */
private data class ServerVerification(val verified: Boolean, val callbackUid: Int)

// Plain fields in Grimfox, not state: the info read right after the callback is equal to the one
// before, so nothing else would redraw.
@Composable
private fun rememberServerVerification(): ServerVerification {
    var verification by remember {
        mutableStateOf(ServerVerification(Grimfox.isServerVerified(), Grimfox.serverCallbackUid()))
    }
    DisposableEffect(Unit) {
        val listener = Grimfox.OnBinderReceivedListener {
            verification = ServerVerification(Grimfox.isServerVerified(), Grimfox.serverCallbackUid())
        }
        Grimfox.addBinderReceivedListenerSticky(listener, Handler(Looper.getMainLooper()))
        onDispose { Grimfox.removeBinderReceivedListener(listener) }
    }
    return verification
}

/**
 * Whether this server was started by a manager signed like this one, as with root managers, and
 * whether the binder behind that answer is the server's at all: icon, verdict, colour, and what
 * the verdict means.
 */
@Composable
private fun signatureVerdict(
    verification: ServerVerification,
    serverInfo: ServerInfo
): Quad<ImageVector, Int, Color, Int> {
    val colors = MaterialTheme.colorScheme
    return when {
        !verification.verified -> Quad(
            Icons.Outlined.Warning, R.string.home_signature_unverified, colors.error,
            R.string.home_signature_unverified_msg
        )
        serverInfo.callerIsManager -> Quad(
            Icons.Outlined.VerifiedUser, R.string.home_signature_match, colors.primary,
            R.string.home_signature_match_msg
        )
        else -> Quad(
            Icons.Outlined.Warning, R.string.home_signature_mismatch, colors.error,
            R.string.home_signature_mismatch_msg
        )
    }
}

/** The verdict as a pill: tinted, not filled, with a thin edge so it still reads on any background. */
@Composable
private fun SignaturePill(
    icon: ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .border(2.dp, tint.copy(alpha = 0.35f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(modifier = Modifier.size(16.dp), imageVector = icon, contentDescription = null, tint = tint)
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1
        )
    }
}

/** Top right of Home while the server runs: the verdict at a glance, the details on a tap. */
@Composable
private fun SignatureBadge(
    verification: ServerVerification,
    serverInfo: ServerInfo,
    onClick: () -> Unit
) {
    val (icon, verdict, tint, _) = signatureVerdict(verification, serverInfo)
    SignaturePill(
        icon = icon,
        text = stringResource(verdict),
        tint = tint,
        onClick = onClick,
        modifier = Modifier
            .padding(end = 8.dp)
    )
}

/**
 * What the badge means, and what it was read from, as it is read, so a "no" says why: who
 * called back, and both certificates to compare by eye (a tap copies one).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SignatureSheet(
    verification: ServerVerification,
    serverInfo: ServerInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val copied = stringResource(R.string.copied)
    val colors = MaterialTheme.colorScheme
    val own = remember { ownCertDigest(context) }
    val (icon, verdict, tint, explanation) = signatureVerdict(verification, serverInfo)

    fun copy(value: String) {
        if (ClipboardUtil.put(context, value) && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
        }
    }

    ModalBottomSheet(
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLowest,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.home_signature),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                SignaturePill(icon = icon, text = stringResource(verdict), tint = tint)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(explanation),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.home_signature_about),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }

            Surface(
                shape = AxPanelShape,
                color = colors.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SignatureRow(
                        label = stringResource(R.string.home_signature_binder),
                        value = when {
                            verification.verified -> stringResource(
                                R.string.home_signature_called_back, uidName(verification.callbackUid)
                            )
                            verification.callbackUid >= 0 -> stringResource(
                                R.string.home_signature_called_back_wrong, uidName(verification.callbackUid)
                            )
                            else -> stringResource(R.string.home_signature_no_callback)
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = colors.outline.copy(alpha = 0.2f)
                    )
                    SignatureBlock(
                        label = stringResource(R.string.home_signature_server),
                        value = serverInfo.managerCert,
                        onCopy = ::copy
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = colors.outline.copy(alpha = 0.2f)
                    )
                    SignatureBlock(
                        label = stringResource(R.string.home_signature_this),
                        value = own.orEmpty(),
                        onCopy = ::copy
                    )
                }
            }

            Text(
                text = stringResource(R.string.home_signature_copy_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.outline
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/** A label and its short value on one line. */
@Composable
private fun SignatureRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.ifEmpty { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

/**
 * A certificate digest under its label, in groups of 8 characters, 4 groups to a line, so two
 * of them can be compared line by line. More than one signer gets a gap between them. A tap
 * copies the digest as one string.
 */
@Composable
private fun SignatureBlock(label: String, value: String, onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (value.isNotEmpty()) Modifier.clickable { onCopy(value) } else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (value.isNotEmpty()) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = colors.outline
                )
            }
        }
        Text(
            text = value.split(',').filter { it.isNotEmpty() }.joinToString("\n\n") { digest ->
                digest.chunked(8).chunked(4).joinToString("\n") { it.joinToString(" ") }
            }.ifEmpty { "—" },
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.5.sp,
            lineHeight = 20.sp
        )
    }
}

/** root and shell are what a real server calls back as; any other uid is shown as a number. */
private fun uidName(uid: Int): String = when (uid) {
    0 -> "root (0)"
    2000 -> "shell (2000)"
    else -> "uid $uid"
}

/**
 * SHA-256 of this app's signing certificate(s), computed as the server computes the one it
 * trusts, to show next to it. Display only: whether they match is the server's call.
 */
private fun ownCertDigest(context: Context): String? = runCatching {
    val pm = context.packageManager
    val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo?.apkContentsSigners
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
    }
    signers?.joinToString(",") { signer ->
        MessageDigest.getInstance("SHA-256").digest(signer.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }
}.getOrNull()

@Composable
fun UpdateCard() {
    val latestVersionInfo = LatestVersionInfo()
    val newVersion by produceState(initialValue = latestVersionInfo) {
        value = withContext(Dispatchers.IO) {
            checkNewVersion()
        }
    }

    val currentVersionCode = BuildConfig.VERSION_CODE
    val newVersionCode = newVersion.versionCode
    val newVersionUrl = newVersion.downloadUrl
    val changelog = newVersion.changelog

    val uriHandler = LocalUriHandler.current
    val title = stringResource(R.string.changelog)
    val updateText = stringResource(R.string.update)
    val newVersionAvailable = stringResource(R.string.new_version_available)

    AnimatedVisibility(
        visible = newVersionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersionUrl) })
        WarningCard(
            message = newVersionAvailable.format(newVersionCode),
            color = MaterialTheme.colorScheme.primary,
            icon = Icons.Outlined.Update
        ) {
            if (changelog.isEmpty()) {
                uriHandler.openUri(newVersionUrl)
            } else {
                updateDialog.showConfirm(
                    title = title,
                    content = changelog,
                    markdown = true,
                    confirm = updateText
                )
            }
        }
    }
}

/** Entry to Quick Settings while the server is off. */
@Composable
private fun QuickSettingsCard(count: Int, onClick: () -> Unit) {
    GrimfoxCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(imageVector = Icons.Outlined.Bolt)
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.quick_settings),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.quick_settings_offline_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (count > 0) {
                StatusPill(text = count.toString(), color = MaterialTheme.colorScheme.primary)
            }
            Chevron()
        }
    }
}

@Composable
fun WarningCard(
    message: String,
    color: Color = MaterialTheme.colorScheme.error,
    icon: ImageVector = Icons.Outlined.Cancel,
    onClick: (() -> Unit)? = null
) {
    GrimfoxCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconBadge(imageVector = icon, tint = color)
            Text(
                modifier = Modifier.weight(1f),
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
            if (onClick != null) {
                Chevron()
            }
        }
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    )
}

@Composable
private fun InfoRowDivider() {
    // Same inset as Settings rows: lines up with the text after the badge.
    SettingsDivider()
}

@Composable
private fun StripItem(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}


// ===== GRIMFOX NEW HOME (part C: strips) =====
/**
 * The sub panel inside the status card, in every state: server facts while running, last
 * method/boot while stopped, the fix guide, or update progress.
 */
@Composable
private fun StatusStrip(
    onClick: (() -> Unit)? = null,
    /** False wraps the strip around its content, as a chip (the wakelock toggle). */
    fillWidth: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val width = if (fillWidth) Modifier.fillMaxWidth() else Modifier
    Row(
        modifier = width
            .clip(AxPanelShape)
            .background(colors.surfaceContainerLowest.copy(alpha = 0.85f))
            .border(2.dp, colors.outlineVariant.copy(alpha = 0.9f), AxPanelShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
// ===== END PART C =====

// ===== GRIMFOX NEW HOME (part D: service metrics) =====
@Composable
private fun ServiceInfoStrip(uptime: String, pid: String, version: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(AxPanelShape)
            .background(colors.surfaceContainerLowest.copy(alpha = 0.85f))
            .border(2.dp, colors.outlineVariant.copy(alpha = 0.9f), AxPanelShape)
    ) {
        MetricCell(
            modifier = Modifier.weight(1.5f),
            icon = Icons.Outlined.Timer,
            label = stringResource(R.string.grim_uptime),
            value = uptime,
            accent = colors.tertiary
        )
        VerticalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
        MetricCell(modifier = Modifier.weight(1f), icon = null, label = "PID", value = pid)
        VerticalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.outlineVariant)
        MetricCell(
            modifier = Modifier.weight(1f),
            icon = null,
            label = stringResource(R.string.grim_version_short),
            value = version
        )
    }
}

@Composable
private fun MetricCell(
    modifier: Modifier,
    icon: ImageVector?,
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon != null) {
                Icon(icon, null, modifier = Modifier.size(12.dp), tint = accent)
            }
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
// ===== END PART D =====

// ===== GRIMFOX NEW HOME (part E: device) =====
/** A device fact: [shown] is the short form for the grid, [full] is what a tap copies. */
private data class DeviceFact(val label: String, val shown: String, val full: String = shown)

/**
 * Device facts: the model as the card's headline, the rest as a grid of small tiles. Long
 * values are shortened (kernel version number, primary ABI). Tapping a fact copies its full
 * value. Server UID/PID/version live in the status card.
 */
@Composable
fun InfoCard(activateViewModel: ActivateViewModel) {
    val grimfoxInfo = activateViewModel.grimfoxInfo
    val kernel = System.getProperty("os.version").orEmpty()

    val facts = listOf(
        DeviceFact(
            stringResource(R.string.device_model),
            "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        ),
        DeviceFact(
            stringResource(R.string.android_version),
            "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        ),
        DeviceFact(stringResource(R.string.security_patch), Build.VERSION.SECURITY_PATCH),
        DeviceFact(stringResource(R.string.kernel_version), kernel.substringBefore('-'), kernel),
        DeviceFact(
            stringResource(R.string.abi_supported),
            Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
            Build.SUPPORTED_ABIS.joinToString(", ")
        ),
        DeviceFact(stringResource(R.string.selinux_context), grimfoxInfo.serverInfo.selinuxContext)
    )

    val context = LocalContext.current
    val copied = stringResource(R.string.copied)
    val copy: (String) -> Unit = { value ->
        // Android 13+ shows its own clipboard confirmation.
        if (ClipboardUtil.put(context, value) &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
        }
    }

    GrimfoxCard {
        val model = facts[0]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { copy(model.full) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(imageVector = Icons.Outlined.PhoneAndroid, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = model.shown.ifEmpty { "—" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            facts.drop(1).chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { fact ->
                        DeviceFactCell(fact, Modifier.weight(1f), onCopy = copy)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceFactCell(fact: DeviceFact, modifier: Modifier, onCopy: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(AxPanelShape)
            .background(colors.surfaceContainerLowest.copy(alpha = 0.7f))
            .border(2.dp, colors.outlineVariant.copy(alpha = 0.8f), AxPanelShape)
            .clickable { onCopy(fact.full) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = fact.label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = fact.shown.ifEmpty { "—" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
// ===== END PART E =====

/** Server off: the three ways in, each opening the activation screen. */
@Composable
private fun GrimStartGuide(onOpenActivation: () -> Unit) {
    val steps = listOf(
        Triple(Icons.Outlined.Tag, R.string.grim_start_root, R.string.grim_start_root_desc),
        Triple(Icons.Outlined.Wifi, R.string.grim_start_wireless, R.string.grim_start_wireless_desc),
        Triple(Icons.Outlined.Computer, R.string.grim_start_pc, R.string.grim_start_pc_desc),
    )
    GrimfoxCard {
        steps.forEachIndexed { index, (icon, title, desc) ->
            if (index > 0) InfoRowDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenActivation)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(imageVector = icon)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "0${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
// [grimfox-7]
