package com.grimfox.manager.ui.theme

import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.capsule.ContinuousRoundedRectangle
import com.grimfox.manager.ui.component.AxPanelShape
import com.grimfox.manager.ui.component.GrimfoxCardShape
import com.grimfox.manager.ui.theme.engine.AppThemeId
import com.grimfox.manager.ui.theme.engine.AppearanceConfig
import com.grimfox.manager.ui.theme.engine.AppearanceRepository
import com.grimfox.manager.ui.theme.engine.ThemePalette
import com.grimfox.manager.ui.theme.engine.ThemePresets
import com.grimfox.manager.ui.viewmodel.SettingsViewModel
import java.io.File

/** True while the active GrimFox theme is dark; used for glow/highlight effects. */
val LocalGrimDark = staticCompositionLocalOf { true }

/** Konfigurasi tampilan aktif (12 tema, 8 animasi, 4 slider opasitas & blur, wallpaperUri). */
val LocalAppearanceConfig = staticCompositionLocalOf { AppearanceConfig() }

/** Palet aktif yang diturunkan dari [ThemePresets.getPalette]. */
val LocalThemePalette = staticCompositionLocalOf { ThemePresets.getPalette(AppThemeId.TACTICAL_DARK) }

fun hexToColor(hex: String): Color {
    val cleanHex = hex.removePrefix("#")
    val cleanDefault = basePrimaryDefault.toHexString().removePrefix("#")
    return when (cleanHex.length) {
        6 -> Color(("FF$cleanHex").toLong(16))
        8 -> Color(cleanHex.toLong(16))
        else -> Color(cleanDefault.toLong(16))
    }
}

private fun buildThemeColorScheme(
    palette: ThemePalette,
    config: AppearanceConfig,
    hasWallpaper: Boolean,
    customBgHex: String
): ColorScheme {
    val isDark = palette.isDark
    val resolvedBgBase = if (customBgHex.isNotBlank()) hexToColor(customBgHex) else palette.pageBg
    val pageColor = if (hasWallpaper) resolvedBgBase.copy(alpha = 0f) else resolvedBgBase
    val surfaceResolved = palette.resolvedSurfaceColor(config.surfaceOpacity)
    val liftWith = if (isDark) Color.White else Color.Black

    fun steppedSurface(ratio: Float): Color =
        surfaceResolved.blend(liftWith, ratio).copy(alpha = surfaceResolved.alpha)

    val accent = palette.accent
    val onAccent = if (ColorUtils.calculateContrast(Color.White.toArgb(), accent.toArgb()) >= 3.2) {
        Color.White
    } else {
        Color(0xFF0F172A)
    }

    val primaryContainer = accent.copy(alpha = if (isDark) 0.24f else 0.16f)
    val onPrimaryContainer = if (isDark) palette.textPrimary else palette.textPrimary
    val secondary = accent.blend(palette.textSecondary, 0.45f)
    val tertiary = accent.blend(palette.textPrimary, 0.20f)

    val errorColor = if (isDark) AuroraPalette.Bad else Color(0xFFC04534)
    val onErrorColor = if (isDark) Color(0xFF2A0F0A) else Color.White
    val errorContainer = errorColor.copy(alpha = if (isDark) 0.24f else 0.14f)

    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = accent.blend(Color.White, 0.20f),

            secondary = secondary,
            onSecondary = onAccent,
            secondaryContainer = secondary.copy(alpha = 0.20f),
            onSecondaryContainer = palette.textPrimary,

            tertiary = tertiary,
            onTertiary = onAccent,
            tertiaryContainer = tertiary.copy(alpha = 0.20f),
            onTertiaryContainer = palette.textPrimary,

            background = pageColor,
            onBackground = palette.textPrimary,
            surface = pageColor,
            onSurface = palette.textPrimary,
            surfaceVariant = steppedSurface(0.06f),
            onSurfaceVariant = palette.textSecondary,
            surfaceTint = accent,
            inverseSurface = palette.textPrimary,
            inverseOnSurface = palette.pageBg,

            error = errorColor,
            onError = onErrorColor,
            errorContainer = errorContainer,
            onErrorContainer = palette.textPrimary,

            outline = palette.borderActive,
            outlineVariant = palette.borderCard,
            scrim = Color.Black,

            surfaceBright = steppedSurface(0.10f),
            surfaceDim = pageColor,
            surfaceContainerLowest = surfaceResolved.blend(palette.pageBg, 0.16f).copy(alpha = surfaceResolved.alpha),
            surfaceContainerLow = surfaceResolved.blend(palette.pageBg, 0.08f).copy(alpha = surfaceResolved.alpha),
            surfaceContainer = surfaceResolved,
            surfaceContainerHigh = steppedSurface(0.05f),
            surfaceContainerHighest = steppedSurface(0.10f),

            primaryFixed = accent.blend(Color.White, 0.12f),
            primaryFixedDim = accent,
            onPrimaryFixed = onAccent,
            onPrimaryFixedVariant = palette.textPrimary,

            secondaryFixed = secondary.blend(Color.White, 0.15f),
            secondaryFixedDim = secondary,
            onSecondaryFixed = onAccent,
            onSecondaryFixedVariant = palette.textPrimary,

            tertiaryFixed = tertiary.blend(Color.White, 0.15f),
            tertiaryFixedDim = tertiary,
            onTertiaryFixed = onAccent,
            onTertiaryFixedVariant = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = accent.blend(Color.White, 0.35f),

            secondary = secondary,
            onSecondary = onAccent,
            secondaryContainer = secondary.copy(alpha = 0.14f),
            onSecondaryContainer = palette.textPrimary,

            tertiary = tertiary,
            onTertiary = onAccent,
            tertiaryContainer = tertiary.copy(alpha = 0.14f),
            onTertiaryContainer = palette.textPrimary,

            background = pageColor,
            onBackground = palette.textPrimary,
            surface = pageColor,
            onSurface = palette.textPrimary,
            surfaceVariant = steppedSurface(0.04f),
            onSurfaceVariant = palette.textSecondary,
            surfaceTint = accent,
            inverseSurface = palette.textPrimary,
            inverseOnSurface = palette.pageBg,

            error = errorColor,
            onError = onErrorColor,
            errorContainer = errorContainer,
            onErrorContainer = Color(0xFF571A10),

            outline = palette.borderActive,
            outlineVariant = palette.borderCard,
            scrim = Color.Black,

            surfaceBright = surfaceResolved,
            surfaceDim = pageColor,
            surfaceContainerLowest = surfaceResolved.blend(palette.pageBg, 0.12f).copy(alpha = surfaceResolved.alpha),
            surfaceContainerLow = surfaceResolved.blend(palette.pageBg, 0.06f).copy(alpha = surfaceResolved.alpha),
            surfaceContainer = surfaceResolved,
            surfaceContainerHigh = steppedSurface(0.04f),
            surfaceContainerHighest = steppedSurface(0.08f),

            primaryFixed = accent.blend(Color.White, 0.75f),
            primaryFixedDim = accent.blend(Color.White, 0.50f),
            onPrimaryFixed = palette.textPrimary,
            onPrimaryFixedVariant = palette.textSecondary,

            secondaryFixed = secondary.blend(Color.White, 0.75f),
            secondaryFixedDim = secondary.blend(Color.White, 0.50f),
            onSecondaryFixed = palette.textPrimary,
            onSecondaryFixedVariant = palette.textSecondary,

            tertiaryFixed = tertiary.blend(Color.White, 0.75f),
            tertiaryFixedDim = tertiary.blend(Color.White, 0.50f),
            onTertiaryFixed = palette.textPrimary,
            onTertiaryFixedVariant = palette.textSecondary
        )
    }
}

@Composable
fun GrimFoxTheme(
    contentCompose: @Composable (SettingsViewModel) -> Unit
) {
    val settingsViewModel: SettingsViewModel = viewModel<SettingsViewModel>()
    val context = LocalContext.current
    val appearanceRepo = remember(context) { AppearanceRepository.getInstance(context) }
    val appearanceConfig by appearanceRepo.config.collectAsState()

    // Sinkronisasi satu kali saat startup apabila pengguna sudah mengaktifkan bg_image.jpg sebelumnya.
    LaunchedEffect(Unit) {
        if (settingsViewModel.isBackgroundImageEnabled && appearanceConfig.wallpaperUri.isNullOrBlank()) {
            val existingFile = File(context.filesDir, "bg_image.jpg")
            if (existingFile.exists()) {
                appearanceRepo.setWallpaperUri(Uri.fromFile(existingFile).toString())
            }
        }
    }

    val palette = remember(appearanceConfig.themeId) {
        ThemePresets.getPalette(appearanceConfig.themeId)
    }
    val hasWallpaper = !appearanceConfig.wallpaperUri.isNullOrBlank() || settingsViewModel.isBackgroundImageEnabled
    val customBgHex = settingsViewModel.customBackgroundColorHex

    val colorScheme = remember(palette, appearanceConfig, hasWallpaper, customBgHex) {
        buildThemeColorScheme(
            palette = palette,
            config = appearanceConfig,
            hasWallpaper = hasWallpaper,
            customBgHex = customBgHex
        )
    }

    CompositionLocalProvider(
        LocalGrimDark provides palette.isDark,
        LocalAppearanceConfig provides appearanceConfig,
        LocalThemePalette provides palette
    ) {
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
