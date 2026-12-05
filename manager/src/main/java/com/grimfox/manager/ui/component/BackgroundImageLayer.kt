package com.grimfox.manager.ui.component

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.grimfox.manager.ui.theme.LocalAppearanceConfig
import com.grimfox.manager.ui.theme.engine.WallpaperBackgroundLayer
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import java.io.File

/**
 * Lapisan gambar latar paling belakang aplikasi:
 * Menghubungkan [WallpaperBackgroundLayer] (opasitas dimmer + blur Android 12+)
 * ke `wallpaperUri` milik AppearanceRepository dengan fallback aman ke file lokal `bg_image.jpg`
 * dari menu pemilihan gambar yang sudah ada di GrimFox.
 */
@Composable
fun BackgroundImageLayer(settingsViewModel: SettingsViewModel) {
    val context = LocalContext.current
    val config = LocalAppearanceConfig.current

    val fallbackFile = remember(
        settingsViewModel.isBackgroundImageEnabled,
        settingsViewModel.backgroundImageVersion,
        config.wallpaperUri
    ) {
        val f = File(context.filesDir, "bg_image.jpg")
        if (f.exists() && (settingsViewModel.isBackgroundImageEnabled || !config.wallpaperUri.isNullOrBlank())) {
            f
        } else {
            null
        }
    }

    val effectiveUri = config.wallpaperUri?.takeIf { it.isNotBlank() }
        ?: fallbackFile?.let { Uri.fromFile(it).toString() }

    if (effectiveUri.isNullOrBlank() && fallbackFile == null) return

    WallpaperBackgroundLayer(
        wallpaperUri = effectiveUri,
        dimmerOpacity = config.dimmerOpacity,
        blurDp = config.backdropBlurDp,
        fallbackFile = fallbackFile,
        reloadKey = "${settingsViewModel.backgroundImageVersion}-${fallbackFile?.lastModified() ?: 0L}"
    )
}
