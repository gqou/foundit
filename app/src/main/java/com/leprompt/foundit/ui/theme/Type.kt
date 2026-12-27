package com.leprompt.foundit.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.leprompt.foundit.R

/** Plus Jakarta Sans — huruf karya Tokotype (Jakarta). Jelas, hangat, dan punya akar lokal. */
val Jakarta = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold),
    Font(R.font.jakarta_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Jakarta,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

/**
 * Hierarki dibangun dari ukuran dan ketebalan, bukan dari warna atau kotak.
 * Sedikit tingkatan, jarak antartingkat jelas.
 */
val Typography = Typography(
    displaySmall = style(32, 38, FontWeight.ExtraBold, -0.8),
    headlineLarge = style(30, 36, FontWeight.ExtraBold, -0.8),
    headlineMedium = style(26, 32, FontWeight.Bold, -0.6),
    headlineSmall = style(22, 28, FontWeight.Bold, -0.4),
    titleLarge = style(19, 25, FontWeight.Bold, -0.3),
    titleMedium = style(16, 22, FontWeight.SemiBold, -0.1),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(13, 18, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.Bold),
    labelMedium = style(13, 18, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.SemiBold, 0.1),
)
