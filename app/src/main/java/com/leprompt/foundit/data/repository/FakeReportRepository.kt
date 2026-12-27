package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.FlaggedReport
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.domain.ReportMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Implementasi #2: data di memori untuk unit test dan Compose Preview. */
class FakeReportRepository(initial: List<Report> = sampleReports()) : ReportRepository {

    private val reports = MutableStateFlow(initial)
    private val flags = MutableStateFlow<List<Triple<Long, Long, String>>>(emptyList())
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observeReports(): Flow<List<Report>> =
        reports.map { list -> list.sortedByDescending { it.createdAt } }

    override fun observeReport(id: Long): Flow<Report?> =
        reports.map { list -> list.firstOrNull { it.id == id } }

    override fun observeReportsByUser(userId: Long): Flow<List<Report>> =
        reports.map { list -> list.filter { it.userId == userId } }

    override suspend fun getReport(id: Long): Report? = reports.value.firstOrNull { it.id == id }

    override suspend fun createReport(draft: ReportDraft): Long {
        val id = nextId++
        val now = System.currentTimeMillis()
        val report: Report = when (draft.type) {
            ReportType.LOST -> LostReport(
                id, draft.userId, "Saya", draft.category, draft.building, draft.description,
                draft.photoUri, draft.occurredAt, now, false, LostStatus.DICARI, null,
            )
            ReportType.FOUND -> FoundReport(
                id, draft.userId, "Saya", draft.category, draft.building, draft.description,
                draft.photoUri, draft.occurredAt, now, false, FoundStatus.DITEMUKAN,
                draft.questions, draft.linkedReportId,
            )
        }
        reports.update { it + report }
        return id
    }

    override suspend fun findMatches(reportId: Long): List<Report> {
        val target = getReport(reportId) ?: return emptyList()
        return ReportMatcher.findMatches(target, reports.value)
    }

    override suspend fun closeReport(id: Long) {
        reports.update { list ->
            list.map { r ->
                if (r.id != id) r else when (r) {
                    is LostReport -> r.copyStatus(LostStatus.DITUTUP)
                    is FoundReport -> r.copyStatus(FoundStatus.DITUTUP)
                    else -> r
                }
            }
        }
    }

    override suspend fun flagReport(reportId: Long, reporterId: Long, reason: String): Boolean {
        if (flags.value.any { it.first == reportId && it.second == reporterId }) return false
        flags.update { it + Triple(reportId, reporterId, reason) }
        return true
    }

    override suspend fun setHidden(reportId: Long, hidden: Boolean) {
        reports.update { list ->
            list.map { r -> if (r.id == reportId) r.copyHidden(hidden) else r }
        }
    }

    override fun observeFlagged(): Flow<List<FlaggedReport>> =
        combine(reports, flags) { list, f ->
            f.groupBy { it.first }.mapNotNull { (id, entries) ->
                list.firstOrNull { it.id == id }?.let {
                    FlaggedReport(it, entries.size, entries.map { e -> e.third }.distinct())
                }
            }
        }

    override suspend fun dismissFlags(reportId: Long) {
        flags.update { list -> list.filterNot { it.first == reportId } }
    }

    private fun LostReport.copyStatus(s: LostStatus) = LostReport(
        id, userId, ownerName, category, building, description, photoUri,
        occurredAt, createdAt, isHidden, s, linkedReportId,
    )

    private fun FoundReport.copyStatus(s: FoundStatus) = FoundReport(
        id, userId, ownerName, category, building, description, photoUri,
        occurredAt, createdAt, isHidden, s, questions, linkedReportId,
    )

    private fun Report.copyHidden(hidden: Boolean): Report = when (this) {
        is LostReport -> LostReport(
            id, userId, ownerName, category, building, description, photoUri,
            occurredAt, createdAt, hidden, status, linkedReportId,
        )
        is FoundReport -> FoundReport(
            id, userId, ownerName, category, building, description, photoUri,
            occurredAt, createdAt, hidden, status, questions, linkedReportId,
        )
        else -> this
    }

    companion object {
        fun sampleReports(now: Long = System.currentTimeMillis()): List<Report> {
            val hour = 3_600_000L
            return listOf(
                FoundReport(
                    1, 2, "Bima Saputra", Category.DOMPET, Building.FTI,
                    "Dompet kulit warna cokelat. Ditemukan di Lab Komputer.", null,
                    now - 18 * hour, now - 17 * hour, false, FoundStatus.DITEMUKAN,
                    listOf("Ada gantungan apa di dompet itu?"),
                ),
                LostReport(
                    2, 1, "Rani Pratiwi", Category.DOMPET, Building.FTI,
                    "Dompet cokelat hilang setelah praktikum.", null,
                    now - 20 * hour, now - 19 * hour, false, LostStatus.DICARI, null,
                ),
                FoundReport(
                    3, 3, "Dewi Lestari", Category.ELEKTRONIK, Building.PERPUSTAKAAN,
                    "Earphone nirkabel putih dengan case.", null,
                    now - 5 * hour, now - 5 * hour, false, FoundStatus.DITEMUKAN,
                    listOf("Apa merek earphone tersebut?"),
                ),
            )
        }
    }
}
