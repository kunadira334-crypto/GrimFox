package com.grimfox.manager.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.capsule.ContinuousRoundedRectangle
import com.grimfox.manager.ui.component.GrimfoxCardShape
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.viewmodel.SettingsViewModel

/** True while the dark GrimFox scheme is active; used for glow/highlight effects. */
val LocalGrimDark = staticCompositionLocalOf { true }

fun hexToColor(hex: String): Color {
    val cleanHex = hex.removePrefix("#")
    val cleanDefault = basePrimaryDefault.toHexString().removePrefix("#")
    return when (cleanHex.length) {
        6 -> Color(("FF$cleanHex").toLong(16))
        8 -> Color(cleanHex.toLong(16))
        else -> Color(cleanDefault.toLong(16))
    }
}

@Composable
fun GrimFoxTheme(
    // Dynamic color is available on Android 12+ ,
    contentCompose: @Composable (SettingsViewModel) -> Unit
) {
    val settingsViewModel: SettingsViewModel = viewModel<SettingsViewModel>()

    val darkTheme = when (settingsViewModel.getAppThemeId) {
        1 -> true
        2 -> false
        else -> isSystemInDarkTheme()
    }

    val dynamicColor = settingsViewModel.isDynamicColorEnabled
    val customPrimaryColor =
        hexToColor(settingsViewModel.customPrimaryColorHex)

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            when {
                darkTheme -> dynamicDarkColorScheme(context)
                else -> dynamicLightColorScheme(context)
            }
        }

        darkTheme -> getVortexDarkColorScheme(customPrimaryColor)
        else -> getVortexLightColorScheme(customPrimaryColor)
    }

    // User-chosen backdrop colour and/or wallpaper (wallpaper also drops surface opacity).
    val customBgHex = settingsViewModel.customBackgroundColorHex
    val bgImageActive = settingsViewModel.isBackgroundImageEnabled
    val colorScheme = if (customBgHex.isNotBlank() || bgImageActive) {
        baseScheme.withCustomBackground(
            bg = if (customBgHex.isNotBlank()) hexToColor(customBgHex) else baseScheme.background,
            dark = darkTheme,
            imageActive = bgImageActive
        )
    } else baseScheme

    CompositionLocalProvider(LocalGrimDark provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = Shapes(
                extraSmall = ContinuousRoundedRectangle(8.dp),
                small = AxPanelShape,
                medium = AxPanelShape,
                large = GrimfoxCardShape,
                extraLarge = ContinuousRoundedRectangle(28.dp)
            ),
            typography = Typography
        ) {
            contentCompose(settingsViewModel)
        }
    }
}
