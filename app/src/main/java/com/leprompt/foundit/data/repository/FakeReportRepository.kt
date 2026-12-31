package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.model.CloseReason
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.domain.EditRules
import com.leprompt.foundit.domain.PickupRules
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

class FakeReportRepository(
    initial: List<Report> = sampleReports(),
    private val officerPosts: Map<Long, Building> = emptyMap(),
) : ReportRepository {

    private val reports = MutableStateFlow(initial)
    private val pickups = MutableStateFlow<Map<Long, Pair<Long, Pickup>>>(emptyMap())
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
                draft.photoUris, draft.occurredAt, now, false, LostStatus.DICARI, null,
            )
            ReportType.FOUND -> FoundReport(
                id, draft.userId, "Saya", draft.category, draft.building, draft.description,
                draft.photoUris, draft.occurredAt, now, false, FoundStatus.DITEMUKAN,
                draft.questions, draft.linkedReportId, officerPosts[draft.userId],
            )
        }
        reports.update { it + report }
        return id
    }

    override suspend fun updateReport(id: Long, draft: ReportDraft): Boolean {
        val old = getReport(id) ?: return false
        if (old.type != draft.type || !EditRules.canEdit(old, draft.userId, claimCount = 0)) return false
        val updated = when (old) {
            is LostReport -> LostReport(
                id, old.userId, old.ownerName, draft.category, draft.building, draft.description, draft.photoUris,
                draft.occurredAt, old.createdAt, old.isHidden, old.status, old.linkedReportId,
            )
            is FoundReport -> FoundReport(
                id, old.userId, old.ownerName, draft.category, draft.building, draft.description, draft.photoUris,
                draft.occurredAt, old.createdAt, old.isHidden, old.status, draft.questions, old.linkedReportId, old.storedAt,
            )
            else -> return false
        }
        reports.update { list -> list.map { if (it.id == id) updated else it } }
        return true
    }

    override suspend fun findMatches(reportId: Long): List<Report> {
        val target = getReport(reportId) ?: return emptyList()
        return ReportMatcher.findMatches(target, reports.value)
    }

    override suspend fun closeReport(id: Long, reason: CloseReason): Boolean {
        val target = getReport(id) ?: return false
        if ((target as? FoundReport)?.status == FoundStatus.DALAM_KLAIM) return false
        reports.update { list ->
            list.map { r ->
                if (r.id != id) r else when (r) {
                    is LostReport -> r.copyStatus(LostStatus.DITUTUP)
                    is FoundReport -> r.copyStatus(FoundStatus.DITUTUP)
                    else -> r
                }
            }
        }
        return true
    }

    override suspend fun handOverStored(reportId: Long, officerId: Long, form: PickupForm): PickupResult {
        val report = getReport(reportId) as? FoundReport ?: return PickupResult.NotAllowed
        PickupRules.precheck(officerPosts[officerId], report.storedAt, report.status, form)?.let { return it }
        val pickup = Pickup(form.officerName, form.receiverName, form.receiverIdNumber, System.currentTimeMillis())
        pickups.update { it + (reportId to (officerId to pickup)) }
        reports.update { list -> list.map { if (it.id == reportId) report.copyStatus(FoundStatus.DIKEMBALIKAN) else it } }
        return PickupResult.Success
    }

    override fun observePickup(reportId: Long, viewer: User): Flow<Pickup?> =
        pickups.map { all -> all[reportId]?.takeIf { (officerId, _) -> viewer.isAdmin || officerId == viewer.id }?.second }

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
        id, userId, ownerName, category, building, description, photoUris,
        occurredAt, createdAt, isHidden, s, linkedReportId,
    )

    private fun FoundReport.copyStatus(s: FoundStatus) = FoundReport(
        id, userId, ownerName, category, building, description, photoUris,
        occurredAt, createdAt, isHidden, s, questions, linkedReportId, storedAt,
    )

    private fun Report.copyHidden(hidden: Boolean): Report = when (this) {
        is LostReport -> LostReport(
            id, userId, ownerName, category, building, description, photoUris,
            occurredAt, createdAt, hidden, status, linkedReportId,
        )
        is FoundReport -> FoundReport(
            id, userId, ownerName, category, building, description, photoUris,
            occurredAt, createdAt, hidden, status, questions, linkedReportId, storedAt,
        )
        else -> this
    }

    companion object {
        fun sampleReports(now: Long = System.currentTimeMillis()): List<Report> {
            val hour = 3_600_000L
            return listOf(
                FoundReport(
                    1, 2, "Bima Saputra", Category.DOMPET, Building.FTI,
                    "Dompet kulit warna cokelat. Ditemukan di Lab Komputer.", emptyList(),
                    now - 18 * hour, now - 17 * hour, false, FoundStatus.DITEMUKAN,
                    listOf("Ada gantungan apa di dompet itu?"),
                ),
                LostReport(
                    2, 1, "Rani Pratiwi", Category.DOMPET, Building.FTI,
                    "Dompet cokelat hilang setelah praktikum.", emptyList(),
                    now - 20 * hour, now - 19 * hour, false, LostStatus.DICARI, null,
                ),
                FoundReport(
                    3, 3, "Dewi Lestari", Category.ELEKTRONIK, Building.PERPUSTAKAAN,
                    "Earphone nirkabel putih dengan case.", emptyList(),
                    now - 5 * hour, now - 5 * hour, false, FoundStatus.DITEMUKAN,
                    listOf("Apa merek earphone tersebut?"),
                ),
            )
        }
    }
}
