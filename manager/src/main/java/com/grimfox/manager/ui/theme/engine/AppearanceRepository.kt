package com.grimfox.manager.ui.theme.engine

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Penyimpanan permanen (SharedPreferences + StateFlow) untuk:
 * - 12 Gaya Tampilan
 * - 8 Animasi Perpindahan Menu
 * - Pengaturan Opasitas Kartu, Dock, Dimmer & Blur
 * - Jembatan URI Gambar dari Menu Pemilihan Gambar Android Anda
 */
class AppearanceRepository private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("app_ui_appearance_prefs", Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(loadInitialConfig())
    val config: StateFlow<AppearanceConfig> = _config.asStateFlow()

    private fun loadInitialConfig(): AppearanceConfig {
        val themeCode = prefs.getString("theme_id", AppThemeId.TACTICAL_DARK.code)
        val motionCode = prefs.getString("motion_id", MenuMotionId.GRAVITY_DROP.code)
        return AppearanceConfig(
            themeId = AppThemeId.entries.find { it.code == themeCode } ?: AppThemeId.TACTICAL_DARK,
            motionId = MenuMotionId.entries.find { it.code == motionCode } ?: MenuMotionId.GRAVITY_DROP,
            surfaceOpacity = prefs.getFloat("surface_opacity", 0.65f),
            dockOpacity = prefs.getFloat("dock_opacity", 0.72f),
            dimmerOpacity = prefs.getFloat("dimmer_opacity", 0.18f),
            backdropBlurDp = prefs.getFloat("backdrop_blur", 4f),
            wallpaperUri = prefs.getString("wallpaper_uri", null)
        )
    }

    fun setTheme(themeId: AppThemeId) {
        prefs.edit().putString("theme_id", themeId.code).apply()
        _config.update { it.copy(themeId = themeId) }
    }

    fun setMotion(motionId: MenuMotionId) {
        prefs.edit().putString("motion_id", motionId.code).apply()
        _config.update { it.copy(motionId = motionId) }
    }

    fun setSurfaceOpacity(value: Float) {
        val clamped = value.coerceIn(0.05f, 1.0f)
        prefs.edit().putFloat("surface_opacity", clamped).apply()
        _config.update { it.copy(surfaceOpacity = clamped) }
    }

    fun setDockOpacity(value: Float) {
        val clamped = value.coerceIn(0.05f, 1.0f)
        prefs.edit().putFloat("dock_opacity", clamped).apply()
        _config.update { it.copy(dockOpacity = clamped) }
    }

    fun setDimmerOpacity(value: Float) {
        val clamped = value.coerceIn(0.0f, 0.85f)
        prefs.edit().putFloat("dimmer_opacity", clamped).apply()
        _config.update { it.copy(dimmerOpacity = clamped) }
    }

    fun setBackdropBlur(dp: Float) {
        val clamped = dp.coerceIn(0f, 36f)
        prefs.edit().putFloat("backdrop_blur", clamped).apply()
        _config.update { it.copy(backdropBlurDp = clamped) }
    }

    /**
     * PANGGIL FUNGSI INI DARI MENU PENAMBAHAN GAMBAR APLIKASI ANDA
     * Mendukung content:// URI (Photo Picker / SAF), file:// path, atau URL.
     */
    fun setWallpaperUri(uriString: String?) {
        prefs.edit().putString("wallpaper_uri", uriString).apply()
        _config.update { it.copy(wallpaperUri = uriString) }
    }

    fun clearWallpaper() {
        setWallpaperUri(null)
    }

    companion object {
        @Volatile
        private var INSTANCE: AppearanceRepository? = null

        fun getInstance(context: Context): AppearanceRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppearanceRepository(context).also { INSTANCE = it }
            }
        }
    }
}
