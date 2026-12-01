package com.grimfox.manager.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

// ─────────────────────────────────────────────────────────────────────────────
//  GrimFox soft-glow design system — palette-aware colour tokens
//  Obsidian surfaces, chamfered panels, and warm copper as
//  the only brand accent, and quiet stone/brass support tones. Editorial and
//  restrained: colour is spent on meaning, not decoration.
// ─────────────────────────────────────────────────────────────────────────────

val GREEN = Color(0xFF8FAE8B)             // Sage (status: ok)
val RED = Color(0xFFD97B6C)               // Muted coral (status: error)
val YELLOW = Color(0xFFD9A648)            // Amber
val ORANGE = Color(0xFFE8B780)            // Ember highlight

object AuroraPalette {
    // Surfaces (dark) — layered obsidian
    val Ink950 = Color(0xFF080B0D)
    val Ink900 = Color(0xFF0B0F12)
    val Ink800 = Color(0xFF161D21)
    val Ink700 = Color(0xFF20272B)
    val Ink600 = Color(0xFF2A3338)
    val Ink500 = Color(0xFF50595D)

    // Text
    val TextPrimary = Color(0xFFEDECE8)
    val TextSecondary = Color(0xFFA5AFB2)
    val TextTertiary = Color(0xFF7D898E)

    // Brand — copper and amber; the original wolf artwork stays untouched
    val Ember = Color(0xFFD89660)
    val EmberHi = Color(0xFFE8B780)
    val EmberLo = Color(0xFFAF7247)
    val Cream = Color(0xFFF3DCC3)

    // Supporting tones — intentionally quiet (formerly teal/violet accents)
    val Stone = Color(0xFFACA294)
    val Brass = Color(0xFFC2A878)

    // Signals
    val Ok = Color(0xFF8FAE8B)
    val Warn = Color(0xFFD9A648)
    val Bad = Color(0xFFD97B6C)

    // Surfaces (light) — warm paper
    val Paper = Color(0xFFF6F4EF)
    val Cloud = Color(0xFFFDFCF9)
    val Mist = Color(0xFFEDE9E1)
    val Fog = Color(0xFFDCD5C8)
    val InkText = Color(0xFF1E1B17)
    val InkTextSoft = Color(0xFF5D564C)
}

fun Color.blend(other: Color, ratio: Float): Color {
    val inv = 1f - ratio
    return Color(
        red = red * inv + other.red * ratio,
        green = green * inv + other.green * ratio,
        blue = blue * inv + other.blue * ratio,
        alpha = alpha
    )
}


fun Color.saturate(factor: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(this.toArgb(), hsl)

    hsl[1] = (hsl[1] * factor).coerceIn(0f, 10f)

    return Color(ColorUtils.HSLToColor(hsl))
}

fun Color.adjust(
    hueDelta: Float = 0f,
    satMul: Float = 1f,
    lightMul: Float = 1f
): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(this.toArgb(), hsl)
    hsl[0] = (hsl[0] + hueDelta) % 360f
    hsl[1] = (hsl[1] * satMul).coerceIn(0f, 1f)
    hsl[2] = (hsl[2] * lightMul).coerceIn(0f, 1f)
    return Color(ColorUtils.HSLToColor(hsl))
}


fun Color.toHexString(includeAlpha: Boolean = true): String {
    val argb = toArgb()
    return if (includeAlpha) {
        String.format("#%08X", argb)
    } else {
        String.format("#%06X", argb and 0xFFFFFF)
    }
}


val AMOLED_BLACK: Color = Color(0xFF000000)

/**
 * Repaint the backdrop with the user's colour, deriving the container steps from it.
 * With a wallpaper active ([imageActive]) the page backdrop drops to 28% opacity so the
 * image is clearly visible, while card containers stay at 70% — a frosted-glass read:
 * the wallpaper shows through, the content stays legible.
 */
fun ColorScheme.withCustomBackground(bg: Color, dark: Boolean, imageActive: Boolean): ColorScheme {
    val liftWith = if (dark) Color.White else Color.Black
    val backdrop = if (imageActive) 0.28f else 1f
    val container = if (imageActive) 0.70f else 1f
    fun lift(r: Float) = bg.blend(liftWith, r).copy(alpha = container)
    return copy(
        background = bg.copy(alpha = backdrop),
        surface = bg.copy(alpha = backdrop),
        surfaceContainerLowest = lift(if (dark) 0.020f else 0.00f),
        surfaceContainerLow = lift(if (dark) 0.045f else 0.02f),
        surfaceContainer = lift(if (dark) 0.070f else 0.05f),
        surfaceContainerHigh = lift(if (dark) 0.095f else 0.07f),
        surfaceContainerHighest = lift(if (dark) 0.125f else 0.10f),
        surfaceDim = bg.blend(liftWith, if (dark) 0.010f else 0.03f).copy(alpha = backdrop),
        surfaceBright = bg.blend(liftWith, if (dark) 0.125f else 0.00f).copy(alpha = backdrop)
    )
}

/** GrimFox default accent: copper. The Palette setting can still replace it. */
val basePrimaryDefault = AuroraPalette.Ember

private fun Color.isNeutral(): Boolean {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(this.toArgb(), hsl)
    return hsl[1] < 0.16f
}

/**
 * Dark scheme. Warm ink surface layers stay fixed regardless of the accent, so a custom
 * accent only recolours highlights — the app keeps its calm, monochrome Ember base.
 */
fun getVortexDarkColorScheme(
    customColor: Color = basePrimaryDefault,
): ColorScheme {
    val p = AuroraPalette
    val accent = customColor.copy(alpha = 1f)
    val onAccent = if (ColorUtils.calculateContrast(Color.White.toArgb(), accent.toArgb()) < 4.5) Color.Black else Color.White

    return darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.blend(p.Ink800, 0.72f),
        onPrimaryContainer = accent.blend(Color.White, 0.82f),
        inversePrimary = accent.blend(Color.White, 0.20f),

        secondary = p.Stone,
        onSecondary = Color(0xFF221F1B),
        secondaryContainer = p.Stone.blend(p.Ink800, 0.80f),
        onSecondaryContainer = p.Stone.blend(Color.White, 0.72f),

        tertiary = p.Brass,
        onTertiary = Color(0xFF2A2118),
        tertiaryContainer = p.Brass.blend(p.Ink800, 0.80f),
        onTertiaryContainer = p.Brass.blend(Color.White, 0.75f),

        background = p.Ink900,
        onBackground = p.TextPrimary,
        surface = p.Ink900,
        onSurface = p.TextPrimary,
        surfaceVariant = p.Ink700,
        onSurfaceVariant = p.TextSecondary,
        surfaceTint = accent,
        inverseSurface = p.TextPrimary,
        inverseOnSurface = p.Ink700,

        error = p.Bad,
        onError = Color(0xFF2A0F0A),
        errorContainer = p.Bad.blend(p.Ink800, 0.72f),
        onErrorContainer = p.Bad.blend(Color.White, 0.85f),

        outline = p.Ink500,
        outlineVariant = p.Ink600,
        scrim = Color.Black,

        surfaceBright = Color(0xFF252D32),
        surfaceDim = Color(0xFF090D10),
        surfaceContainerLowest = p.Ink950,
        surfaceContainerLow = Color(0xFF11171B),
        surfaceContainer = p.Ink800,
        surfaceContainerHigh = Color(0xFF1D252A),
        surfaceContainerHighest = Color(0xFF263037),

        primaryFixed = accent.blend(Color.White, 0.12f),
        primaryFixedDim = accent,
        onPrimaryFixed = onAccent,
        onPrimaryFixedVariant = accent.blend(p.Ink800, 0.55f),

        secondaryFixed = p.Stone.blend(Color.White, 0.15f),
        secondaryFixedDim = p.Stone,
        onSecondaryFixed = Color(0xFF221F1B),
        onSecondaryFixedVariant = p.Stone.blend(p.Ink800, 0.55f),

        tertiaryFixed = p.Brass.blend(Color.White, 0.15f),
        tertiaryFixedDim = p.Brass,
        onTertiaryFixed = Color(0xFF2A2118),
        onTertiaryFixedVariant = p.Brass.blend(p.Ink800, 0.55f)
    )
}

/** Light scheme: warm paper white; the ember accent is deepened for contrast. */
fun getVortexLightColorScheme(
    customColor: Color = basePrimaryDefault,
): ColorScheme {
    val p = AuroraPalette
    var accent = if (customColor.isNeutral()) Color(0xFF2A2521) else customColor.copy(alpha = 1f)
    repeat(24) {
        if (ColorUtils.calculateContrast(accent.toArgb(), p.Paper.toArgb()) < 4.5) {
            accent = accent.blend(Color.Black, .06f)
        }
    }
    val onAccent = Color.White

    return lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.blend(Color.White, 0.82f),
        onPrimaryContainer = accent.blend(Color.Black, 0.45f),
        inversePrimary = accent.blend(Color.White, 0.45f),

        secondary = Color(0xFF6E675C),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE9E3D8),
        onSecondaryContainer = Color(0xFF3B362E),

        tertiary = Color(0xFF8A6C42),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0E5CF),
        onTertiaryContainer = Color(0xFF42321B),

        background = p.Paper,
        onBackground = p.InkText,
        surface = p.Cloud,
        onSurface = p.InkText,
        surfaceVariant = p.Mist,
        onSurfaceVariant = p.InkTextSoft,
        surfaceTint = accent,
        inverseSurface = Color(0xFF2C2823),
        inverseOnSurface = Color(0xFFF1ECE3),

        error = Color(0xFFC04534),
        onError = Color.White,
        errorContainer = Color(0xFFF9E0D9),
        onErrorContainer = Color(0xFF571A10),

        outline = Color(0xFFA79D8F),
        outlineVariant = p.Fog,
        scrim = Color.Black,

        surfaceBright = Color.White,
        surfaceDim = Color(0xFFE3DDD2),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF3F0E9),
        surfaceContainer = Color(0xFFEDE9E0),
        surfaceContainerHigh = Color(0xFFE7E2D8),
        surfaceContainerHighest = Color(0xFFDFD9CD),

        primaryFixed = accent.blend(Color.White, 0.80f),
        primaryFixedDim = accent.blend(Color.White, 0.55f),
        onPrimaryFixed = accent.blend(Color.Black, 0.5f),
        onPrimaryFixedVariant = accent.blend(Color.Black, 0.35f),

        secondaryFixed = Color(0xFFE9E3D8),
        secondaryFixedDim = Color(0xFFCFC6B6),
        onSecondaryFixed = Color(0xFF3B362E),
        onSecondaryFixedVariant = Color(0xFF6E675C),

        tertiaryFixed = Color(0xFFF0E5CF),
        tertiaryFixedDim = Color(0xFFDBC9A4),
        onTertiaryFixed = Color(0xFF42321B),
        onTertiaryFixedVariant = Color(0xFF8A6C42)
    )
}
