package com.grimfox.manager.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import java.io.File

/**
 * The user's imported wallpaper, painted behind the whole UI when enabled. The theme's
 * surface colours drop to ~62% opacity in this mode (see withCustomBackground), so the
 * image reads as a soft, frosted backdrop under the cards. A light scrim keeps contrast.
 */
@Composable
fun BackgroundImageLayer(settingsViewModel: SettingsViewModel) {
    if (!settingsViewModel.isBackgroundImageEnabled) return
    val context = LocalContext.current
    val file = remember(settingsViewModel.backgroundImageVersion) {
        File(context.filesDir, "bg_image.jpg")
    }
    if (!file.exists()) return

    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(file).build(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.20f))
        )
    }
}
