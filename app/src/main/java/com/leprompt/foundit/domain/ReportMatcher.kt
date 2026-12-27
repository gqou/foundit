package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportType
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** Mencocokkan laporan hilang ↔ temuan berdasarkan kategori, lokasi, dan rentang waktu. */
object ReportMatcher {
    const val WINDOW_DAYS = 3L

    fun matches(a: Report, b: Report, windowDays: Long = WINDOW_DAYS): Boolean {
        if (a.type == b.type) return false
        if (a.userId == b.userId) return false
        if (!a.isActive || !b.isActive || a.isHidden || b.isHidden) return false
        if (isLinked(a, b)) return true
        if (a.category != b.category || a.building != b.building) return false
        return abs(a.occurredAt - b.occurredAt) <= TimeUnit.DAYS.toMillis(windowDays)
    }

    /** Penemu menjawab laporan hilang ini langsung, jadi lokasi dan waktunya boleh berbeda. */
    fun isLinked(a: Report, b: Report): Boolean =
        (a is FoundReport && a.linkedReportId == b.id) || (b is FoundReport && b.linkedReportId == a.id)

    /** Kandidat yang cocok untuk [target], yang terhubung langsung lebih dulu, lalu waktu kejadian terdekat. */
    fun findMatches(target: Report, candidates: List<Report>): List<Report> =
        candidates
            .filter { it.id != target.id && matches(target, it) }
            .sortedWith(
                compareByDescending<Report> { isLinked(target, it) }
                    .thenBy { abs(it.occurredAt - target.occurredAt) }
            )

    fun oppositeOf(type: ReportType) =
        if (type == ReportType.LOST) ReportType.FOUND else ReportType.LOST
}
