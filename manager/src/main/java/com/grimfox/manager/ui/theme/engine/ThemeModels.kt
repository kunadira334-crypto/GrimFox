package com.grimfox.manager.ui.theme.engine

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AppThemeId(val code: String, val title: String, val subtitle: String, val isGlassWhite: Boolean = false) {
    TACTICAL_DARK("01-tactical", "01. Tactical Dark", "Hitam pekat, border presisi, glow zamrud"),
    FROSTED_BENTO("02-bento", "02. Frosted Bento", "Kaca buram modular + pantulan atas"),
    EDITORIAL_SWISS("03-editorial", "03. Editorial Swiss", "Putih bersih kontras tinggi & garis tegas"),
    TACTILE_HARDWARE("04-hardware", "04. Tactile Hardware", "Permukaan matte synthesizer & tombol fisik"),
    NEUROMORPHIC_LIGHT("05-neuromorphic", "05. Neuromorphic Light", "Porcelain timbul & jalur cekung lembut"),
    GLASSY_UI("06-glassy", "06. Glassy UI & Specular", "Kaca bening berkilau + latar aurora", isGlassWhite = true),
    GELAS_MORFIN("07-gelas-morfin", "07. Gelas Morfin Dashboard", "Glassmorphism multi-lapis + kilau diagonal", isGlassWhite = true),
    DARK_NEURO("08-dark-neuro", "08. Dark Neuromorphic", "Obsidian matte timbul & cekung gelap"),
    CYBER_NEON("09-cyber-neon", "09. Cyber Neon Grid", "Kontras tinggi ungu elektrik & cyan neon"),
    CLAYMORPHISM_3D("10-claymorphism", "10. Claymorphism 3D", "Kartu empuk 3D dengan inner shadow lembut"),
    AURORA_PASTEL("11-aurora-pastel", "11. Aurora Pastel Glass", "Kaca terang lembut dengan gradien pastel", isGlassWhite = true),
    MONOCHROME_INK("12-monochrome-ink", "12. Monochrome E-Ink", "Kertas digital minimalis hitam-putih tajam")
}

enum class MenuMotionId(val code: String, val title: String, val subtitle: String) {
    GRAVITY_DROP("gravity-drop", "01. Gravity Liquid Drop & Splash", "Tetesan air jatuh melengkung mengikuti gravitasi, memercik, dan beriak."),
    LIQUID_SLINGSHOT("liquid-slingshot", "02. Liquid Slingshot (Ketapel Cair)", "Tetesan menarik diri lalu melesat elastis dengan ekor gooey."),
    LEVITATE_ARC("levitate-arc", "03. Levitate Arc (Melompat ke Atas)", "Kapsul melompat membentuk busur ke atas lalu mendarat memantul."),
    MAGNETIC_SPRING("magnetic-spring", "04. Magnetic Spring Slide", "Kapsul meluncur presisi dengan peregangan kecepatan dan redaman pegas."),
    JELLY_WOBBLE("jelly-wobble", "05. Jelly Elastic Wobble", "Indikator kenyal seperti agar-agar yang bergetar harmonis."),
    PORTAL_WARP("portal-warp", "06. Quantum Portal Warp", "Mengecil masuk ke portal di tab asal dan muncul mekar di tab tujuan."),
    FLIP_3D("flip-3d", "07. 3D Perspective Flip", "Berputar dalam ruang 3D saat berpindah dengan transisi kartu 3D."),
    STAGGER_UNBLUR("stagger-unblur", "08. Staggered Unblur Cascade", "Luncuran halus disertai efek fokus tajam berurutan pada setiap kartu.")
}

@Immutable
data class AppearanceConfig(
    val themeId: AppThemeId = AppThemeId.TACTICAL_DARK,
    val motionId: MenuMotionId = MenuMotionId.GRAVITY_DROP,
    val surfaceOpacity: Float = 0.65f,   // 0.05f .. 1.0f (Opasitas Kartu & Panel)
    val dockOpacity: Float = 0.72f,      // 0.05f .. 1.0f (Opasitas Dock Navigasi)
    val dimmerOpacity: Float = 0.18f,    // 0.00f .. 0.85f (Kegelapan Lapisan Gambar)
    val backdropBlurDp: Float = 4f,      // 0f .. 36f (Intensitas Blur Latar)
    val wallpaperUri: String? = null     // URI / Path / ContentUri dari Menu Gambar Anda
)

@Immutable
data class ThemePalette(
    val pageBg: Color,
    val surfaceBase: Color,
    val trackBase: Color,
    val pillBrush: Brush,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val activeTabText: Color,
    val borderCard: Color,
    val borderActive: Color,
    val cardCorner: Dp = 18.dp,
    val borderWidth: Dp = 1.dp,
    val shadowElevation: Dp = 6.dp,
    val isGlassWhite: Boolean = false,
    val isAuroraGlass: Boolean = false
) {
    /** True jika palet ini termasuk tema gelap. */
    val isDark: Boolean
        get() = pageBg.luminance() < 0.45f

    /** Menghitung warna permukaan kartu dengan opasitas dinamis (terkalibrasi untuk tema kaca) */
    fun resolvedSurfaceColor(opacity: Float): Color {
        val factor = when {
            isGlassWhite -> 0.24f
            isAuroraGlass -> 0.72f
            else -> 1.0f
        }
        return surfaceBase.copy(alpha = (opacity * factor).coerceIn(0.03f, 1.0f))
    }

    /** Menghitung warna dock navigasi dengan opasitas dinamis */
    fun resolvedTrackColor(opacity: Float): Color {
        val factor = when {
            isGlassWhite -> 0.26f
            isAuroraGlass -> 0.68f
            else -> 1.0f
        }
        return trackBase.copy(alpha = (opacity * factor).coerceIn(0.03f, 1.0f))
    }
}

object ThemePresets {
    fun getPalette(id: AppThemeId): ThemePalette = when (id) {
        AppThemeId.TACTICAL_DARK -> ThemePalette(
            pageBg = Color(0xFF09090B),
            surfaceBase = Color(0xFF12151C),
            trackBase = Color(0xFF0C0E13),
            pillBrush = Brush.horizontalGradient(listOf(Color(0x4410B981), Color(0x33059669))),
            textPrimary = Color(0xFFF4F4F5),
            textSecondary = Color(0xFFCBD5E1),
            accent = Color(0xFF10B981),
            activeTabText = Color(0xFFF4F4F5),
            borderCard = Color(0x22FFFFFF),
            borderActive = Color(0x9910B981),
            shadowElevation = 8.dp
        )

        AppThemeId.FROSTED_BENTO -> ThemePalette(
            pageBg = Color(0xFF0B1120),
            surfaceBase = Color(0xFF1E293B),
            trackBase = Color(0xFF0F172A),
            pillBrush = Brush.linearGradient(listOf(Color(0x5C38BDF8), Color(0x526366F1))),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFE2E8F0),
            accent = Color(0xFF38BDF8),
            activeTabText = Color(0xFFF8FAFC),
            borderCard = Color(0x2EFFFFFF),
            borderActive = Color(0xA638BDF8),
            shadowElevation = 8.dp
        )

        AppThemeId.EDITORIAL_SWISS -> ThemePalette(
            pageBg = Color(0xFFF8FAFC),
            surfaceBase = Color(0xFFFFFFFF),
            trackBase = Color(0xFFF1F5F9),
            pillBrush = Brush.horizontalGradient(listOf(Color(0xFFF97316), Color(0xFFEA580C))),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF334155),
            accent = Color(0xFFF97316),
            activeTabText = Color(0xFFFFFFFF),
            borderCard = Color(0x330F172A),
            borderActive = Color(0xFF0F172A),
            cardCorner = 8.dp,
            borderWidth = 1.5.dp,
            shadowElevation = 0.dp
        )

        AppThemeId.TACTILE_HARDWARE -> ThemePalette(
            pageBg = Color(0xFF1C1C1F),
            surfaceBase = Color(0xFF27272A),
            trackBase = Color(0xFF141416),
            pillBrush = Brush.verticalGradient(listOf(Color(0xFFFACC15), Color(0xFFEAB308))),
            textPrimary = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFD4D4D8),
            accent = Color(0xFFEAB308),
            activeTabText = Color(0xFF18181B),
            borderCard = Color(0x22FFFFFF),
            borderActive = Color(0xFFFACC15),
            cardCorner = 14.dp,
            shadowElevation = 10.dp
        )

        AppThemeId.NEUROMORPHIC_LIGHT -> ThemePalette(
            pageBg = Color(0xFFE4E9F2),
            surfaceBase = Color(0xFFE4E9F2),
            trackBase = Color(0xFFE4E9F2),
            pillBrush = Brush.linearGradient(listOf(Color(0xFFEDF2FA), Color(0xFFD6DFEC))),
            textPrimary = Color(0xFF1E293B),
            textSecondary = Color(0xFF475569),
            accent = Color(0xFF3B82F6),
            activeTabText = Color(0xFF1D4ED8),
            borderCard = Color(0x99FFFFFF),
            borderActive = Color(0x733B82F6),
            shadowElevation = 6.dp
        )

        AppThemeId.GLASSY_UI -> ThemePalette(
            pageBg = Color(0xFF070B19),
            surfaceBase = Color(0xFFFFFFFF),
            trackBase = Color(0xFFFFFFFF),
            pillBrush = Brush.verticalGradient(listOf(Color(0x5CFFFFFF), Color(0x24FFFFFF))),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xD6FFFFFF),
            accent = Color(0xFF67E8F9),
            activeTabText = Color(0xFFFFFFFF),
            borderCard = Color(0x47FFFFFF),
            borderActive = Color(0xB3FFFFFF),
            isGlassWhite = true
        )

        AppThemeId.GELAS_MORFIN -> ThemePalette(
            pageBg = Color(0xFF090617),
            surfaceBase = Color(0xFFFFFFFF),
            trackBase = Color(0xFFFFFFFF),
            pillBrush = Brush.linearGradient(listOf(Color(0x73EC4899), Color(0x733B82F6))),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xD9F1F5F9),
            accent = Color(0xFFF472B6),
            activeTabText = Color(0xFFFFFFFF),
            borderCard = Color(0x42FFFFFF),
            borderActive = Color(0xB3F472B6),
            isGlassWhite = true
        )

        AppThemeId.DARK_NEURO -> ThemePalette(
            pageBg = Color(0xFF1E2026),
            surfaceBase = Color(0xFF1E2026),
            trackBase = Color(0xFF1E2026),
            pillBrush = Brush.linearGradient(listOf(Color(0xFF23262E), Color(0xFF181A1F))),
            textPrimary = Color(0xFFF1F5F9),
            textSecondary = Color(0xFFCBD5E1),
            accent = Color(0xFF38BDF8),
            activeTabText = Color(0xFF38BDF8),
            borderCard = Color(0x14FFFFFF),
            borderActive = Color(0x7338BDF8),
            shadowElevation = 8.dp
        )

        AppThemeId.CYBER_NEON -> ThemePalette(
            pageBg = Color(0xFF05020D),
            surfaceBase = Color(0xFF0E0821),
            trackBase = Color(0xFF080414),
            pillBrush = Brush.horizontalGradient(listOf(Color(0xFFA855F7), Color(0xFF06B6D4))),
            textPrimary = Color(0xFFFAF5FF),
            textSecondary = Color(0xFFE9D5FF),
            accent = Color(0xFF22D3EE),
            activeTabText = Color(0xFFFFFFFF),
            borderCard = Color(0x66A855F7),
            borderActive = Color(0xFF22D3EE),
            cardCorner = 12.dp,
            shadowElevation = 8.dp
        )

        AppThemeId.CLAYMORPHISM_3D -> ThemePalette(
            pageBg = Color(0xFFEEF2FF),
            surfaceBase = Color(0xFFFFFFFF),
            trackBase = Color(0xFFE0E7FF),
            pillBrush = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))),
            textPrimary = Color(0xFF1E1B4B),
            textSecondary = Color(0xFF3730A3),
            accent = Color(0xFF6366F1),
            activeTabText = Color(0xFFFFFFFF),
            borderCard = Color(0xD9FFFFFF),
            borderActive = Color(0xFFC7D2FE),
            cardCorner = 24.dp,
            borderWidth = 2.dp,
            shadowElevation = 10.dp
        )

        AppThemeId.AURORA_PASTEL -> ThemePalette(
            pageBg = Color(0xFFF5F3FF),
            surfaceBase = Color(0xFFFFFFFF),
            trackBase = Color(0xFFFFFFFF),
            pillBrush = Brush.linearGradient(listOf(Color(0x61F472B6), Color(0x6138BDF8))),
            textPrimary = Color(0xFF1E293B),
            textSecondary = Color(0xFF334155),
            accent = Color(0xFFEC4899),
            activeTabText = Color(0xFF1E293B),
            borderCard = Color(0xD9FFFFFF),
            borderActive = Color(0x8CEC4899),
            isAuroraGlass = true
        )

        AppThemeId.MONOCHROME_INK -> ThemePalette(
            pageBg = Color(0xFFF4F4F0),
            surfaceBase = Color(0xFFFAF9F6),
            trackBase = Color(0xFFEAEAE4),
            pillBrush = Brush.horizontalGradient(listOf(Color(0xFF18181B), Color(0xFF18181B))),
            textPrimary = Color(0xFF18181B),
            textSecondary = Color(0xFF3F3F46),
            accent = Color(0xFF18181B),
            activeTabText = Color(0xFFFAF9F6),
            borderCard = Color(0xFF18181B),
            borderActive = Color(0xFF18181B),
            cardCorner = 6.dp,
            borderWidth = 1.5.dp,
            shadowElevation = 0.dp
        )
    }
}
