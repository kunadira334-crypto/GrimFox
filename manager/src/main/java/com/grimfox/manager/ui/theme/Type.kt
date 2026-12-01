package com.grimfox.manager.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.grimfox.manager.R

/**
 * GrimFox type system: Plus Jakarta Sans (OFL 1.1) — a geometric grotesk with a calm, premium
 * rhythm. Tight tracking on display sizes, open tracking on small labels.
 */
val GrimSans = FontFamily(
    Font(R.font.grim_sans_regular, FontWeight.Normal),
    Font(R.font.grim_sans_medium, FontWeight.Medium),
    Font(R.font.grim_sans_semibold, FontWeight.SemiBold),
    Font(R.font.grim_sans_bold, FontWeight.Bold),
    Font(R.font.grim_sans_bold, FontWeight.ExtraBold),
    Font(R.font.grim_sans_bold, FontWeight.Black)
)

val GrimMono = FontFamily(Font(R.font.grim_mono, FontWeight.Normal))

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    tracking: Double = 0.0
) = TextStyle(
    fontFamily = GrimSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

val Typography = Typography(
    displayLarge = style(54, 60, FontWeight.Bold, -1.2),
    displayMedium = style(44, 52, FontWeight.Bold, -0.9),
    displaySmall = style(34, 42, FontWeight.Bold, -0.6),

    headlineLarge = style(30, 38, FontWeight.Bold, -0.5),
    headlineMedium = style(26, 34, FontWeight.Bold, -0.4),
    headlineSmall = style(22, 30, FontWeight.Bold, -0.3),

    titleLarge = style(21, 28, FontWeight.Bold, -0.3),
    titleMedium = style(16, 24, FontWeight.SemiBold, -0.1),
    titleSmall = style(14, 20, FontWeight.SemiBold, 0.0),

    bodyLarge = style(16, 24, FontWeight.Normal, 0.1),
    bodyMedium = style(14, 21, FontWeight.Normal, 0.1),
    bodySmall = style(12, 18, FontWeight.Normal, 0.15),

    labelLarge = style(14, 20, FontWeight.SemiBold, 0.1),
    labelMedium = style(12, 16, FontWeight.SemiBold, 0.3),
    labelSmall = style(11, 16, FontWeight.Medium, 0.4)
)
