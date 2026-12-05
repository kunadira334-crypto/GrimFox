package com.grimfox.manager.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalConfiguration
import com.grimfox.manager.ui.navigation.GrimTopNavigation
import com.grimfox.manager.ui.navigation.GrimNavMode
import com.grimfox.manager.ui.navigation.GrimSideNavigation
import com.grimfox.manager.ui.navigation.grimNavModeFor
import androidx.compose.animation.core.EaseInCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutBounce
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.animations.NavHostAnimatedDestinationStyle
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.ActivateScreenDestination
import com.ramcosta.composedestinations.generated.destinations.FlashScreenDestination
import com.ramcosta.composedestinations.generated.destinations.HomeScreenDestination
import com.ramcosta.composedestinations.generated.destinations.QuickShellScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.navigation.dependency
import com.ramcosta.composedestinations.utils.isRouteOnBackStackAsState
import com.ramcosta.composedestinations.utils.rememberDestinationsNavigator
import com.grimfox.api.GrimfoxInfo
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.FloatingBarFabHost
import com.grimfox.manager.ui.component.bottomBarFadeBrush
import com.grimfox.manager.ui.component.FloatingBarFabSlot
import com.grimfox.manager.ui.component.LocalFloatingBarFabHost
import com.grimfox.manager.ui.navigation.BottomBarDestination
import com.grimfox.manager.ui.screen.FlashIt
import com.grimfox.manager.ui.component.BackgroundImageLayer
import com.grimfox.manager.ui.component.GrimSplashOverlay
import com.grimfox.manager.ui.theme.GrimFoxTheme
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.LocalThemePalette
import com.grimfox.manager.ui.theme.engine.MenuMotionId
import com.grimfox.manager.ui.theme.hexToColor
import com.grimfox.manager.ui.util.LocalFloatingBarInset
import com.grimfox.manager.ui.util.LocalSnackbarHost
import com.grimfox.manager.ui.util.LocaleHelper
import com.grimfox.manager.ui.viewmodel.ActivateViewModel
import com.grimfox.manager.ui.viewmodel.AppsViewModel
import com.grimfox.manager.ui.viewmodel.PluginViewModel
import com.grimfox.manager.ui.viewmodel.PrivilegeViewModel
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import com.grimfox.manager.ui.viewmodel.ViewModelGlobal
import com.grimfox.server.PluginInstaller
import kotlinx.coroutines.delay

class GrimfoxActivity : ComponentActivity() {

    companion object {
        const val OPEN_QUICK_SHELL = "GrimManager.QUICK_SHELL"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(newBase))
    }

    var zipUri by mutableStateOf<List<PluginInstaller>?>(emptyList())

    val shortcut by lazy {
        ShortcutInfoCompat.Builder(this, "quick-shell")
            .setShortLabel(getString(R.string.quick_shell_short))
            .setLongLabel(getString(R.string.quick_shell))
            .setDisabledMessage(getString(R.string.quick_shell_not_supported))
            .setIcon(IconCompat.createWithResource(this, R.drawable.terminal))
            .setIntent(
                Intent(this, GrimfoxActivity::class.java).apply {
                    action = OPEN_QUICK_SHELL
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            )
            .build()
    }

    private var intentState: Intent? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ShortcutManagerCompat.pushDynamicShortcut(this@GrimfoxActivity, shortcut)

        // Only a fresh start: after a recreate (rotation, theme change) the intent was already
        // handled, and handling a VIEW again would flash the same zip a second time.
        if (savedInstanceState == null) intentState = intent

        setContent {
            GrimFoxTheme {
                MainScreen(it)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intentState = intent
        Log.i("GrimfoxActivity", "onNewIntent")
    }

    @Composable
    fun MainScreen(settingsViewModel: SettingsViewModel) {
        val snackBarHostState = remember { SnackbarHostState() }
        val navController = rememberNavController()
        val navigator = navController.rememberDestinationsNavigator()
        val currentDestination = navController.currentBackStackEntryAsState().value?.destination

        val activateViewModel: ActivateViewModel = viewModel<ActivateViewModel>()

        val appsViewModel: AppsViewModel = viewModel<AppsViewModel>()
        val privilegeViewModel: PrivilegeViewModel = viewModel<PrivilegeViewModel>()
        val pluginViewModel: PluginViewModel = viewModel<PluginViewModel>()

        val grimfoxInfo = activateViewModel.grimfoxInfo

        LaunchedEffect(intentState) {
            if (intentState == null) return@LaunchedEffect
            Log.i("GrimfoxActivity", "intent: $intentState")
            when (intentState!!.action) {
                OPEN_QUICK_SHELL -> {
                    if (grimfoxInfo.isRunning()) {
                        navigator.navigate(HomeScreenDestination()) {
                            popUpTo(NavGraphs.root) {
                                saveState = true
                            }
                        }
                        if (navController.currentDestination?.route == HomeScreenDestination.route) {
                            navigator.navigate(QuickShellScreenDestination())
                        }
                    }
                }

                Intent.ACTION_VIEW -> {
                    // The intent being handled: with singleTask a VIEW often arrives through
                    // onNewIntent, while `intent` is still the one that first created the activity.
                    val view = intentState!!
                    if (view.data?.scheme == "content") {
                        zipUri =
                            view.data?.let { uri ->
                                arrayListOf(PluginInstaller(uri))
                            } ?: run {
                                val uris: ArrayList<Uri>? =
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        view.getParcelableArrayListExtra("uris", Uri::class.java)
                                    } else {
                                        @Suppress("DEPRECATION")
                                        view.getParcelableArrayListExtra("uris")
                                    }

                                uris
                                    ?.map { PluginInstaller(it) }
                                    ?.toCollection(arrayListOf())
                                    ?: arrayListOf()
                            }
                        if (!zipUri.isNullOrEmpty()) {
                            navigator.navigate(
                                FlashScreenDestination(
                                    flashIt = FlashIt.FlashPlugins(zipUri!!)
                                )
                            )
                            zipUri = null
                        }
                    }
                }
            }

            intentState = null
        }

        // Reload only when the server process changes, not on every GrimfoxInfo emission.
        val serverProcess = grimfoxInfo.serverInfo.uid to grimfoxInfo.serverInfo.pid
        LaunchedEffect(serverProcess) {
            if (grimfoxInfo.isRunning()) {
                // Modules are prioritized for the ENGINE update badge
                pluginViewModel.fetchModuleList()

                // Stagger other loads to avoid UI stutter during startup/navigation
                delay(500)
                appsViewModel.loadInstalledApps()

                delay(500)
                privilegeViewModel.loadInstalledApps()
            }
        }

        val viewModelGlobal = remember {
            ViewModelGlobal(
                settingsViewModel = settingsViewModel,
                appsViewModel = appsViewModel,
                activateViewModel = activateViewModel,
                pluginViewModel = pluginViewModel,
                privilegeViewModel = privilegeViewModel
            )
        }

        val showPageActions = when (currentDestination?.route) {
            ActivateScreenDestination.route -> false // Hide for Activate
            FlashScreenDestination.route -> false // Hide for Flash and plugin actions
            else -> true
        }

        val fabHost = remember { FloatingBarFabHost() }

        // Root sections use a segmented top switcher on phones, never a bottom bar.
        // Detail pages retain their own Back action and do not repeat section navigation.
        val navMode = grimNavModeFor(LocalConfiguration.current.screenWidthDp)
        val useTopNavigation = navMode == GrimNavMode.Top
        val isRootDestination = currentDestination == null ||
            BottomBarDestination.entries.any { it.direction.route == currentDestination.route }
        val fabReserve = if (showPageActions && fabHost.current != null) 76.dp else 0.dp
        val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        val appearanceConfig = LocalAppearanceConfig.current
        val themePalette = LocalThemePalette.current
        val currentMotionId by rememberUpdatedState(appearanceConfig.motionId)
        val hasWallpaper = !appearanceConfig.wallpaperUri.isNullOrBlank() || settingsViewModel.isBackgroundImageEnabled
        val rootPageColor = if (settingsViewModel.customBackgroundColorHex.isNotBlank()) {
            hexToColor(settingsViewModel.customBackgroundColorHex)
        } else {
            themePalette.pageBg
        }

        var showSplash by remember { mutableStateOf(true) }
        Box(
            Modifier
                .fillMaxSize()
                .background(rootPageColor)
        ) {
            // Lapisan paling belakang: WallpaperBackgroundLayer (gambar + blur + dimmer)
            BackgroundImageLayer(settingsViewModel)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(if (hasWallpaper) Color.Transparent else rootPageColor)
        ) {
            AnimatedVisibility(
                visible = isRootDestination && !useTopNavigation,
                enter = fadeIn(tween(220)) + expandHorizontally(tween(260)),
                exit = fadeOut(tween(160)) + shrinkHorizontally(tween(220))
            ) {
                GrimSideNavigation(
                    navController = navController,
                    navigator = navigator,
                    grimfoxServerInfo = activateViewModel.grimfoxInfo,
                    moduleUpdateCount = pluginViewModel.pluginUpdateCount,
                    expanded = navMode == GrimNavMode.Sidebar
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Scaffold(
                    containerColor = if (hasWallpaper) Color.Transparent else rootPageColor,
                    topBar = {
                        if (isRootDestination && useTopNavigation) {
                            GrimTopNavigation(navController, navigator, grimfoxInfo,
                                pluginViewModel.pluginUpdateCount)
                        }
                    },
                    contentWindowInsets = WindowInsets()
                ) { innerPadding ->
                    CompositionLocalProvider(
                        LocalSnackbarHost provides snackBarHostState,
                        LocalFloatingBarInset provides fabReserve,
                        LocalFloatingBarFabHost provides fabHost,
                    ) {
                        DestinationsNavHost(
                            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                            navGraph = NavGraphs.root,
                            navController = navController,
                            dependenciesContainerBuilder = {
                                dependency(viewModelGlobal)
                            },
                            defaultTransitions = object : NavHostAnimatedDestinationStyle() {
                                override val enterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
                                    get() = {
                                        val initialIndex = BottomBarDestination.entries.find { it.direction.route == initialState.destination.route }?.ordinal ?: -1
                                        val targetIndex = BottomBarDestination.entries.find { it.direction.route == targetState.destination.route }?.ordinal ?: -1

                                        if (initialIndex != -1 && targetIndex != -1) {
                                            val dir = if (targetIndex > initialIndex) 1 else -1
                                            when (currentMotionId) {
                                                MenuMotionId.GRAVITY_DROP ->
                                                    slideInVertically(tween(420, easing = EaseOutBounce)) { -it / 14 } + fadeIn(tween(240))
                                                MenuMotionId.LIQUID_SLINGSHOT ->
                                                    slideInHorizontally(tween(430, easing = EaseOutBack)) { dir * it / 5 } +
                                                            fadeIn(tween(260))
                                                MenuMotionId.MAGNETIC_SPRING ->
                                                    slideInHorizontally(
                                                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                                                    ) { dir * it / 7 } + fadeIn(tween(220))
                                                MenuMotionId.JELLY_WOBBLE ->
                                                    scaleIn(
                                                        spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
                                                        initialScale = 0.90f
                                                    ) + fadeIn(tween(240))
                                                MenuMotionId.PORTAL_WARP ->
                                                    scaleIn(tween(320), initialScale = 0.88f) + fadeIn(tween(260))
                                                MenuMotionId.STAGGER_UNBLUR ->
                                                    slideInVertically(tween(340, easing = EaseOutCubic)) { 28 } + fadeIn(tween(340))
                                                MenuMotionId.FLIP_3D ->
                                                    scaleIn(tween(320, easing = EaseOutCubic), initialScale = 0.92f) + fadeIn(tween(260))
                                                MenuMotionId.LEVITATE_ARC ->
                                                    slideInVertically(tween(340, easing = EaseOutCubic)) { -it / 16 } + fadeIn(tween(280))
                                            }
                                        } else {
                                            // Into a detail page: rise and fade.
                                            slideInVertically(tween(340, easing = EaseOutCubic)) { it / 22 } +
                                                    fadeIn(tween(300, easing = EaseOutCubic))
                                        }
                                    }

                                override val exitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition
                                    get() = {
                                        val initialIndex = BottomBarDestination.entries.find { it.direction.route == initialState.destination.route }?.ordinal ?: -1
                                        val targetIndex = BottomBarDestination.entries.find { it.direction.route == targetState.destination.route }?.ordinal ?: -1

                                        if (initialIndex != -1 && targetIndex != -1) {
                                            val dir = if (targetIndex > initialIndex) -1 else 1
                                            when (currentMotionId) {
                                                MenuMotionId.GRAVITY_DROP ->
                                                    slideOutVertically(tween(240, easing = EaseInCubic)) { it / 14 } + fadeOut(tween(180))
                                                MenuMotionId.LIQUID_SLINGSHOT ->
                                                    slideOutHorizontally(tween(260, easing = EaseInCubic)) { dir * it / 5 } +
                                                            fadeOut(tween(180))
                                                MenuMotionId.MAGNETIC_SPRING ->
                                                    fadeOut(tween(160))
                                                MenuMotionId.JELLY_WOBBLE ->
                                                    scaleOut(tween(200), targetScale = 0.94f) + fadeOut(tween(180))
                                                MenuMotionId.PORTAL_WARP ->
                                                    scaleOut(tween(220), targetScale = 1.06f) + fadeOut(tween(200))
                                                MenuMotionId.STAGGER_UNBLUR ->
                                                    fadeOut(tween(180))
                                                MenuMotionId.FLIP_3D ->
                                                    scaleOut(tween(220), targetScale = 0.92f) + fadeOut(tween(180))
                                                MenuMotionId.LEVITATE_ARC ->
                                                    fadeOut(tween(180))
                                            }
                                        } else {
                                            fadeOut(tween(200, easing = EaseInCubic))
                                        }
                                    }

                                // Back navigation mirrors the forward one: on a pop the initial and
                                // target swap places, so the same direction formulas slide the pages
                                // the other way instead of replaying the forward animation.
                                override val popEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
                                    get() = {
                                        val initialIndex = BottomBarDestination.entries.find { it.direction.route == initialState.destination.route }?.ordinal ?: -1
                                        val targetIndex = BottomBarDestination.entries.find { it.direction.route == targetState.destination.route }?.ordinal ?: -1

                                        if (initialIndex != -1 && targetIndex != -1) {
                                            val dir = if (targetIndex > initialIndex) 1 else -1
                                            when (currentMotionId) {
                                                MenuMotionId.GRAVITY_DROP ->
                                                    slideInVertically(tween(420, easing = EaseOutBounce)) { -it / 14 } + fadeIn(tween(240))
                                                MenuMotionId.LIQUID_SLINGSHOT ->
                                                    slideInHorizontally(tween(430, easing = EaseOutBack)) { dir * it / 5 } +
                                                            fadeIn(tween(260))
                                                MenuMotionId.MAGNETIC_SPRING ->
                                                    slideInHorizontally(
                                                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                                                    ) { dir * it / 7 } + fadeIn(tween(220))
                                                MenuMotionId.JELLY_WOBBLE ->
                                                    scaleIn(
                                                        spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
                                                        initialScale = 0.90f
                                                    ) + fadeIn(tween(240))
                                                MenuMotionId.PORTAL_WARP ->
                                                    scaleIn(tween(320), initialScale = 0.88f) + fadeIn(tween(260))
                                                MenuMotionId.STAGGER_UNBLUR ->
                                                    slideInVertically(tween(340, easing = EaseOutCubic)) { 28 } + fadeIn(tween(340))
                                                MenuMotionId.FLIP_3D ->
                                                    scaleIn(tween(320, easing = EaseOutCubic), initialScale = 0.92f) + fadeIn(tween(260))
                                                MenuMotionId.LEVITATE_ARC ->
                                                    slideInVertically(tween(340, easing = EaseOutCubic)) { -it / 16 } + fadeIn(tween(280))
                                            }
                                        } else {
                                            // Back to a page underneath: it simply reappears.
                                            fadeIn(tween(220))
                                        }
                                    }

                                override val popExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition
                                    get() = {
                                        val initialIndex = BottomBarDestination.entries.find { it.direction.route == initialState.destination.route }?.ordinal ?: -1
                                        val targetIndex = BottomBarDestination.entries.find { it.direction.route == targetState.destination.route }?.ordinal ?: -1

                                        if (initialIndex != -1 && targetIndex != -1) {
                                            val dir = if (targetIndex > initialIndex) -1 else 1
                                            when (currentMotionId) {
                                                MenuMotionId.GRAVITY_DROP ->
                                                    slideOutVertically(tween(240, easing = EaseInCubic)) { it / 14 } + fadeOut(tween(180))
                                                MenuMotionId.LIQUID_SLINGSHOT ->
                                                    slideOutHorizontally(tween(260, easing = EaseInCubic)) { dir * it / 5 } +
                                                            fadeOut(tween(180))
                                                MenuMotionId.MAGNETIC_SPRING ->
                                                    fadeOut(tween(160))
                                                MenuMotionId.JELLY_WOBBLE ->
                                                    scaleOut(tween(200), targetScale = 0.94f) + fadeOut(tween(180))
                                                MenuMotionId.PORTAL_WARP ->
                                                    scaleOut(tween(220), targetScale = 1.06f) + fadeOut(tween(200))
                                                MenuMotionId.STAGGER_UNBLUR ->
                                                    fadeOut(tween(180))
                                                MenuMotionId.FLIP_3D ->
                                                    scaleOut(tween(220), targetScale = 0.92f) + fadeOut(tween(180))
                                                MenuMotionId.LEVITATE_ARC ->
                                                    fadeOut(tween(180))
                                            }
                                        } else {
                                            // Leaving a detail page backwards: sink back down, the
                                            // reverse of the rise that brought it in.
                                            slideOutVertically(tween(260, easing = EaseInCubic)) { it / 22 } +
                                                    fadeOut(tween(200, easing = EaseInCubic))
                                        }
                                    }
                            }
                        )
                    }
                }

                // Page FABs float at the bottom end, above the bar (or the system bar on wide screens).
                if (showPageActions) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = 16.dp,
                                bottom = navInset + 16.dp
                            )
                    ) {
                        CompositionLocalProvider(LocalSnackbarHost provides snackBarHostState) {
                            FloatingBarFabSlot(fabHost)
                        }
                    }
                }
            }
        }
            // Cold-start splash over everything; fades itself out.
            AnimatedVisibility(
                visible = showSplash,
                exit = fadeOut(tween(480, easing = EaseOutCubic))
            ) { GrimSplashOverlay { showSplash = false } }
        }
    }
}

