package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.Report
import kotlin.math.abs

object ReportMatcher {
    fun matches(a: Report, b: Report): Boolean {
        if (!a.isActive || !b.isActive || a.isHidden || b.isHidden) return false
        return isSimilar(a, b)
    }

    private fun isSimilar(a: Report, b: Report): Boolean {
        if (a.type == b.type || a.userId == b.userId) return false
        return isLinked(a, b) || a.category == b.category
    }

    fun isLinked(a: Report, b: Report): Boolean =
        (a is FoundReport && a.linkedReportId == b.id) || (b is FoundReport && b.linkedReportId == a.id)

    fun findMatches(target: Report, candidates: List<Report>): List<Report> =
        candidates
            .filter { it.id != target.id && matches(target, it) }
            .sortedWith(
                compareByDescending<Report> { isLinked(target, it) }
                    .thenByDescending { it.building == target.building }
                    .thenBy { abs(it.occurredAt - target.occurredAt) }
            )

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
}
