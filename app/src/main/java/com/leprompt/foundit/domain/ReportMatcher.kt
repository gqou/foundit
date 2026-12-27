package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportType
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Mencocokkan laporan hilang ↔ temuan berdasarkan kategori dan rentang waktu. Lokasi yang sama hanya
 * menaikkan urutan, karena pemilik sering tidak tahu persis di mana barangnya hilang.
 */
object ReportMatcher {
    const val WINDOW_DAYS = 3L

    fun matches(a: Report, b: Report, windowDays: Long = WINDOW_DAYS): Boolean {
        if (!a.isActive || !b.isActive || a.isHidden || b.isHidden) return false
        return isSimilar(a, b, windowDays)
    }

    private fun isSimilar(a: Report, b: Report, windowDays: Long = WINDOW_DAYS): Boolean {
        if (a.type == b.type || a.userId == b.userId) return false
        if (isLinked(a, b)) return true
        if (a.category != b.category) return false
        return abs(a.occurredAt - b.occurredAt) <= TimeUnit.DAYS.toMillis(windowDays)
    }

    /** Penemu menjawab laporan hilang ini langsung, jadi lokasi dan waktunya boleh berbeda. */
    fun isLinked(a: Report, b: Report): Boolean =
        (a is FoundReport && a.linkedReportId == b.id) || (b is FoundReport && b.linkedReportId == a.id)

    /** Kandidat yang cocok untuk [target], yang terhubung langsung lebih dulu, lalu lokasi sama, lalu waktu terdekat. */
    fun findMatches(target: Report, candidates: List<Report>): List<Report> =
        candidates
            .filter { it.id != target.id && matches(target, it) }
            .sortedWith(
                compareByDescending<Report> { isLinked(target, it) }
                    .thenByDescending { it.building == target.building }
                    .thenBy { abs(it.occurredAt - target.occurredAt) }
            )

    /**
     * Laporan hilang yang pemiliknya perlu diingatkan untuk menutupnya, setelah [found] dikembalikan.
     * @param ownerId penerima barang, atau `null` untuk barang titipan karena penerimanya tidak dicatat sebagai akun.
     */
    fun closeCandidates(found: FoundReport, reports: List<Report>, ownerId: Long?): List<LostReport> {
        val lost = reports.filterIsInstance<LostReport>().filter { ownerId == null || it.userId == ownerId }
        val answered = lost.firstOrNull { it.id == found.linkedReportId }
        val candidates = when {
            answered != null -> listOf(answered)
            ownerId != null -> lost.filter { it.category == found.category }
            else -> lost.filter { isSimilar(found, it) }
        }
        return candidates.filter { it.isActive && !it.isHidden }
    }

    fun oppositeOf(type: ReportType) =
        if (type == ReportType.LOST) ReportType.FOUND else ReportType.LOST
}
