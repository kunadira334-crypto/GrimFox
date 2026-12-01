package com.grimfox.manager.ui

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode

/** Real GrimfoxActivity screenshots. No server, no fabricated telemetry in these captures. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [27], qualifiers = PHONE)
class GrimScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<GrimfoxActivity>()

    // Compose animations and ViewModel Handler jobs run on different clocks under Robolectric.
    // Drain both before interacting or reading selection semantics.
    private fun settle(ms: Long = 2000) {
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        compose.mainClock.advanceTimeBy(ms)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }
    private fun shot(name: String) {
        settle()
        val roots = compose.onAllNodes(isRoot())
        roots[roots.fetchSemanticsNodes().lastIndex].captureRoboImage("src/test/screenshots/$name.png")
    }
    private fun open(label: String, scroll: Boolean = false) {
        val node = compose.onAllNodesWithText(label)[0]
        if (scroll) node.performScrollTo()
        node.performClick()
        settle()
    }
    private fun settings() {
        compose.onAllNodesWithContentDescription("Pengaturan")[0].performClick()
        settle()
    }
    private fun back() {
        compose.onAllNodesWithContentDescription("Kembali")[0].performClick()
        settle()
    }

    @Test fun phone() {
        compose.mainClock.autoAdvance = false
        shot("phone_1_dashboard")
        compose.onAllNodesWithText("14488").assertCountEquals(0)
        compose.onAllNodesWithText("CORE").assertCountEquals(1)
        settings()
        shot("phone_2_settings")
        open("Tampilan", scroll = true)
        open("Dark Theme")
        compose.onAllNodesWithText("Dark Theme")[0].assertIsSelected()
        shot("phone_6_appearance_dark")
        open("Light Theme")
        compose.onAllNodesWithText("Light Theme")[0].assertIsSelected()
        shot("phone_7_appearance_light")
        open("Follow System")
        back()
        open("CORE")
        open("WIRELESS", scroll = true)
        shot("phone_3_activation")
    }

    @Test fun paletteSelectionRecolorsTheWholeInterface() {
        compose.mainClock.autoAdvance = false
        settle()
        settings()
        open("Tampilan", scroll = true)
        open("Dark Theme")
        val description = compose.activity.getString(com.grimfox.manager.R.string.grim_tactical_accent_option, "#77B2C1")
        compose.onAllNodesWithContentDescription(description)[0].performClick()
        settle()
        val settings = androidx.lifecycle.ViewModelProvider(compose.activity)[com.grimfox.manager.ui.viewmodel.SettingsViewModel::class.java]
        try {
            org.junit.Assert.assertEquals("77B2C1", settings.customPrimaryColorHex.uppercase().takeLast(6))
            shot("phone_8_appearance_blue")
            back()
            open("CORE")
            shot("phone_9_dashboard_blue")
        } finally {
            // The accent is app-wide state, not per-test state: restore it even when a
            // screenshot comparison fails. Without this, one failed baseline leaves the
            // blue accent in the shared preferences and tints every later capture.
            compose.runOnIdle { settings.removeCustomPrimaryColor() }
            settle()
        }
    }

    @Test fun aboutUsesGrimFoxIdentityAndNoUpstreamProfile() {
        compose.mainClock.autoAdvance = false
        settle()
        settings()
        compose.onAllNodesWithContentDescription("Tentang GrimFox")[0].performClick()
        settle()
        compose.onAllNodesWithText("GrimManager", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("fahrez182", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("v${com.grimfox.manager.BuildConfig.VERSION_NAME} • ${com.grimfox.manager.BuildConfig.VERSION_CODE}")[0].assertExists()
        shot("phone_10_about")
    }

    @Test @Config(qualifiers = PHONE_LIGHT) fun phoneLight() {
        compose.mainClock.autoAdvance = false
        shot("phone_4_dashboard_light")
        settings()
        shot("phone_5_settings_light")
    }

    @Test @Config(qualifiers = TABLET) fun tablet() {
        compose.mainClock.autoAdvance = false
        shot("tablet_1_dashboard")
        settings()
        shot("tablet_2_settings")
    }

    @Test @Config(qualifiers = DESKTOP) fun desktop() {
        compose.mainClock.autoAdvance = false
        shot("desktop_1_dashboard")
        settings()
        shot("desktop_2_settings")
        open("CORE")
        open("ROOT", scroll = true)
        shot("desktop_3_activation")
    }
}

const val PHONE = "in-rID-w400dp-h880dp-night-xxhdpi"
const val PHONE_LIGHT = "in-rID-w400dp-h880dp-notnight-xxhdpi"
const val TABLET = "in-rID-w820dp-h1180dp-port-night-hdpi"
const val DESKTOP = "in-rID-w1280dp-h800dp-land-night-mdpi"
