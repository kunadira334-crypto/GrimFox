package com.grimfox.manager.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.ramcosta.composedestinations.utils.rememberDestinationsNavigator
import com.grimfox.manager.ui.component.*
import com.grimfox.manager.ui.navigation.GrimBrandMark
import com.grimfox.manager.ui.screen.CoreTelemetry
import com.grimfox.manager.ui.screen.PrivilegeScreen
import com.grimfox.manager.ui.screen.TacticalCoreBento
import androidx.compose.ui.graphics.toArgb
import com.grimfox.manager.ui.screen.plugin.PluginScreen
import com.grimfox.manager.ui.screen.plugin.PluginItem
import com.grimfox.manager.ui.theme.GrimFoxTheme
import com.grimfox.manager.ui.util.LocalSnackbarHost
import com.grimfox.manager.ui.viewmodel.*
import com.grimfox.server.PluginInfo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

/**
 * Sample data is confined to tests. These captures exercise the real Compose components,
 * the package-loading/search/filter ViewModel, and the module toggle callback contract.
 * They are not evidence of an active root/ADB service on physical hardware.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [27], qualifiers = PHONE)
class TacticalComponentScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<GrimfoxActivity>()
    private lateinit var models: ViewModelGlobal

    private fun scene(content: @Composable (ViewModelGlobal) -> Unit) {
        compose.activityRule.scenario.onActivity { activity ->
            val p = ViewModelProvider(activity)
            models = ViewModelGlobal(p[SettingsViewModel::class.java], p[AppsViewModel::class.java],
                p[PrivilegeViewModel::class.java], p[ActivateViewModel::class.java], p[PluginViewModel::class.java])
            models.settingsViewModel.setAppTheme(1)
            activity.setContent {
                GrimFoxTheme {
                    val snackbar = remember { SnackbarHostState() }
                    CompositionLocalProvider(LocalSnackbarHost provides snackbar) {
                        Surface(Modifier.fillMaxSize()) { content(models) }
                    }
                }
            }
        }
        compose.waitForIdle()
    }
    private fun capture(name: String) {
        org.robolectric.shadows.ShadowLooper.idleMainLooper(500, java.util.concurrent.TimeUnit.MILLISECONDS)
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test fun activeCoreUsesSuppliedTelemetry() {
        scene {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GrimBrandMark(size = 38.dp)
                    Column { Text("GrimFox", style = MaterialTheme.typography.titleLarge); Text("v${com.grimfox.manager.BuildConfig.VERSION_NAME} • ${com.grimfox.manager.BuildConfig.VERSION_CODE}") }
                }
                TacticalCoreBento(CoreTelemetry(true, false, false, 2000, 14488, 30000, 114000),
                    moduleCount = 1, accessCount = 0,
                    onActivation = {}, onMethod = {}, onShell = {}, onAccess = {}, onModules = {}, onPower = {})
            }
        }
        compose.onNodeWithText("14488").assertExists()
        compose.onNodeWithText("00:01:54").assertExists()
        capture("fixture_core_active")
    }

    @Test fun appGridSearchAndAccessFilters() {
        val fixturePackages = mutableListOf<PackageInfo>()
        compose.activityRule.scenario.onActivity { activity ->
            val pm = Shadows.shadowOf(activity.packageManager)
            listOf("Anime Go" to "com.animego.app", "Authenticator" to "com.google.android.apps.authenticator2",
                "CapCut" to "com.lemon.lvoverseas", "ChatGPT" to "com.openai.chatgpt").forEachIndexed { index, (label, pkg) ->
                val info = PackageInfo().apply {
                    packageName = pkg
                    applicationInfo = ApplicationInfo().apply {
                        packageName = pkg; uid = 10101 + index; nonLocalizedLabel = label
                        enabled = true; flags = ApplicationInfo.FLAG_HAS_CODE
                        icon = android.R.drawable.sym_def_app_icon
                    }
                }
                pm.installPackage(info)
                fixturePackages += info
                // Preload the system placeholder icons. Memory hits skip Coil's real-time
                // crossfade, so the visual baseline is independent of IO completion order.
                coil.Coil.imageLoader(activity).enqueue(coil.request.ImageRequest.Builder(activity)
                    .data(info).size(108).build())
            }
        }
        compose.waitUntil(10000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val keys = coil.Coil.imageLoader(compose.activity).memoryCache?.keys.orEmpty()
            fixturePackages.all { app -> keys.any { it.key.startsWith("raw-icon:${app.packageName}:") } }
        }
        scene { models ->
            val controller = rememberNavController()
            PrivilegeScreen(controller.rememberDestinationsNavigator(), models)
        }
        compose.runOnIdle { models.privilegeViewModel.loadInstalledApps() }
        compose.waitUntil(10000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            models.privilegeViewModel.privilegeList.size >= 4
        }
        compose.waitForIdle()
        compose.onNodeWithText("Anime Go").assertExists()
        compose.onNodeWithText("ChatGPT").assertExists()
        compose.waitUntil(10000) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val keys = coil.Coil.imageLoader(compose.activity).memoryCache?.keys.orEmpty()
            models.privilegeViewModel.privilegeList.all { app ->
                keys.any { it.key.startsWith("raw-icon:${app.packageName}:") }
            }
        }
        capture("fixture_apps_grid")
        compose.onNodeWithText("ALLOWED").performClick()
        compose.onAllNodesWithText("ChatGPT").assertCountEquals(0)
        compose.onNodeWithText("ALL").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("ChatGPT")
        org.junit.Assert.assertEquals(listOf("ChatGPT"), models.privilegeViewModel.privilegeList.map { it.label })
        compose.onAllNodesWithText("Anime Go").assertCountEquals(0)
    }

    @Test fun engineHasOneInstallEntry() {
        scene { models ->
            val controller = rememberNavController()
            PluginScreen(controller.rememberDestinationsNavigator(), models)
        }
        compose.onAllNodesWithText("INSTALL").assertCountEquals(1)
        compose.onAllNodesWithText("Tambahkan modul", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Add module", substring = true).assertCountEquals(0)
        capture("fixture_engine_empty")
    }

    @Test fun accentTextKeepsContrastOnLightAndDarkSurfaces() {
        listOf("#D89660", "#77B2C1", "#777777", "#FFFFFF", "#101010").forEach { hex ->
            val color = com.grimfox.manager.ui.theme.hexToColor(hex)
            val light = com.grimfox.manager.ui.theme.getVortexLightColorScheme(color)
            val dark = com.grimfox.manager.ui.theme.getVortexDarkColorScheme(color)
            org.junit.Assert.assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(
                light.primary.toArgb(), light.background.toArgb()) >= 4.5)
            org.junit.Assert.assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(
                dark.onPrimary.toArgb(), dark.primary.toArgb()) >= 4.5)
        }
    }

    @Test fun hardwareBladeKeepsToggleAndMetadata() {
        scene { models ->
            var enabled by remember { mutableStateOf(false) }
            val plugin = remember(enabled) {
                PluginInfo("""{"dir_id":"fps_unlocker","enabled":$enabled,"action":true,
                  "prop":{"id":"fps_unlocker","name":"AX FPS Unlocker 120Hz","version":"1.0",
                  "author":"OpenAI","versionCode":1,"description":""}}""")
            }
            var expanded by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                TacticalPageHeader("Modul", "ENGINE / EXTENSIONS")
                TacticalMetricStrip(listOf(TacticalMetric("1", "Modul"),
                    TacticalMetric(if (enabled) "1" else "0", "Aktif"), TacticalMetric("0", "Pembaruan")))
                TacticalEyebrow("MODUL LOKAL")
                PluginItem(navigator = null, settings = models.settingsViewModel, viewModel = models.pluginViewModel,
                    plugin = plugin, updateUrl = "", onUninstall = {}, onRestore = {},
                    onCheckChanged = { enabled = it }, onUpdate = {}, onClick = {},
                    expanded = expanded, onExpandToggle = { expanded = !expanded })
            }
        }
        compose.onNodeWithText("AX FPS Unlocker 120Hz").assertExists()
        compose.onNodeWithText("Penulis: OpenAI").assertExists()
        compose.onNodeWithContentDescription("Aktif AX FPS Unlocker 120Hz").assertIsOff()
        capture("fixture_module_blade")
        compose.onNodeWithContentDescription("Aktif AX FPS Unlocker 120Hz").performClick().assertIsOn()
    }
}
