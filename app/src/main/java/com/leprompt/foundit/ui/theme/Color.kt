package com.leprompt.foundit.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Palet foundIt — "kertas dan tinta".
 * Netral hangat untuk semua permukaan; warna hanya dipakai bila punya arti:
 *  - accent (hijau toska)  : satu-satunya warna untuk aksi utama & barang yang bisa diklaim
 *  - danger (terakota)     : barang hilang & aksi destruktif
 *  - warning (amber)       : sedang diproses / menunggu
 * Kasus yang sudah selesai sengaja memakai warna netral — yang tuntas mundur ke belakang.
 */

// Terang
internal val Paper = Color(0xFFF6F4EF)
internal val Card = Color(0xFFFFFFFF)
internal val Ink = Color(0xFF1C1B19)
internal val InkSecondary = Color(0xFF6E6A63)
internal val Fill = Color(0xFFECE9E2)
internal val Line = Color(0xFFE2DED6)
internal val Accent = Color(0xFF0E6B5C)
internal val Danger = Color(0xFFB4472E)
internal val Warning = Color(0xFF9A6410)

// Gelap
internal val PaperDark = Color(0xFF121110)
internal val CardDark = Color(0xFF1C1B19)
internal val InkDark = Color(0xFFF2EFE9)
internal val InkSecondaryDark = Color(0xFFA39E95)
internal val FillDark = Color(0xFF2A2825)
internal val LineDark = Color(0xFF34312D)
internal val AccentDark = Color(0xFF6CC9B3)
internal val DangerDark = Color(0xFFE8866E)
internal val WarningDark = Color(0xFFE2AA52)

@Immutable
data class FoundItColors(
    /** Berhasil / bisa diklaim — sama dengan accent. */
    val success: Color,
    val warning: Color,
    val danger: Color,
    val secondaryLabel: Color,
    val separator: Color,
    val fill: Color,
    val groupedBackground: Color,
)

internal val LightExtended = FoundItColors(
    success = Accent, warning = Warning, danger = Danger,
    secondaryLabel = InkSecondary, separator = Line, fill = Fill, groupedBackground = Paper,
)

internal val DarkExtended = FoundItColors(
    success = AccentDark, warning = WarningDark, danger = DangerDark,
    secondaryLabel = InkSecondaryDark, separator = LineDark, fill = FillDark, groupedBackground = PaperDark,
)

val LocalFoundItColors = staticCompositionLocalOf { LightExtended }
