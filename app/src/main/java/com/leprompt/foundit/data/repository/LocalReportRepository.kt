package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.local.dao.UserDao
import com.leprompt.foundit.data.local.entity.PickupEntity
import com.leprompt.foundit.data.model.CloseReason
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.domain.PickupRules
import com.leprompt.foundit.data.local.dao.ReportDao
import com.leprompt.foundit.data.local.entity.ModerationFlagEntity
import com.leprompt.foundit.data.local.entity.ReportEntity
import com.leprompt.foundit.data.model.FlaggedReport
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.domain.ReportMatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Implementasi #1: menyimpan dan membaca laporan dari Room. */
class LocalReportRepository(
    private val dao: ReportDao,
    private val userDao: UserDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ReportRepository {

    override fun observeReports(): Flow<List<Report>> =
        dao.observeAll().map { rows -> rows.map { it.toModel() } }.flowOn(io)

    override fun observeReport(id: Long): Flow<Report?> =
        dao.observeById(id).map { it?.toModel() }.flowOn(io)

    override fun observeReportsByUser(userId: Long): Flow<List<Report>> =
        dao.observeByUser(userId).map { rows -> rows.map { it.toModel() } }.flowOn(io)

    override suspend fun getReport(id: Long): Report? = withContext(io) {
        dao.getById(id)?.toModel()
    }

    override suspend fun createReport(draft: ReportDraft): Long = withContext(io) {
        require(draft.type == ReportType.LOST || draft.questions.any { it.isNotBlank() }) {
            "Laporan temuan wajib punya minimal satu pertanyaan"
        }
        val author = userDao.getById(draft.userId)?.toModel()
        val now = System.currentTimeMillis()
        val entity = ReportEntity(
            userId = draft.userId,
            type = draft.type,
            category = draft.category.name,
            description = draft.description.trim(),
            photoUri = draft.photoUri,
            building = draft.building.name,
            occurredAt = draft.occurredAt,
            createdAt = now,
            status = when (draft.type) {
                ReportType.LOST -> LostStatus.DICARI.name
                ReportType.FOUND -> FoundStatus.DITEMUKAN.name
            },
            linkedReportId = draft.linkedReportId,
            // Tempat titip selalu diambil dari akun pos, bukan dari isian formulir.
            storedAt = author?.postLocation?.name.takeIf { draft.type == ReportType.FOUND },
        )
        val cleanQuestions = draft.questions
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        dao.insertWithQuestions(entity, cleanQuestions)
    }

    override suspend fun findMatches(reportId: Long): List<Report> = withContext(io) {
        val target = dao.getById(reportId)?.toModel() ?: return@withContext emptyList()
        val all = dao.getAll().map { it.toModel() }
        ReportMatcher.findMatches(target, all)
    }

    override suspend fun closeReport(id: Long, reason: CloseReason): Boolean = withContext(io) {
        val report = dao.getById(id)?.toModel() ?: return@withContext false
        if ((report as? FoundReport)?.status == FoundStatus.DALAM_KLAIM) return@withContext false
        val status = when (report) {
            is LostReport -> LostStatus.DITUTUP.name
            is FoundReport -> FoundStatus.DITUTUP.name
            else -> return@withContext false
        }
        val now = System.currentTimeMillis()
        dao.updateStatus(id, status, now)
        dao.rejectPendingClaims(id, reason.claimMessage, now)
        true
    }

    override suspend fun handOverStored(reportId: Long, officerId: Long, form: PickupForm): PickupResult =
        withContext(io) {
            val report = dao.getById(reportId)?.toModel() as? FoundReport
                ?: return@withContext PickupResult.NotAllowed
            val post = userDao.getById(officerId)?.toModel()?.postLocation
            PickupRules.precheck(post, report.storedAt, report.status, form)?.let { return@withContext it }
            dao.completePickup(
                PickupEntity(
                    reportId = reportId, officerId = officerId, officerName = form.officerName.trim(),
                    receiverName = form.receiverName.trim(), receiverIdNumber = form.receiverIdNumber.trim(),
                    pickedUpAt = System.currentTimeMillis(),
                ),
                FoundStatus.DIKEMBALIKAN.name,
            )
            PickupResult.Success
        }

    override fun observePickup(reportId: Long, viewer: User): Flow<Pickup?> =
        dao.observePickup(reportId)
            .map { row -> row?.takeIf { viewer.isAdmin || it.officerId == viewer.id }?.toModel() }
            .flowOn(io)

    override suspend fun flagReport(reportId: Long, reporterId: Long, reason: String): Boolean =
        withContext(io) {
            if (dao.countFlagsBy(reportId, reporterId) > 0) return@withContext false
            dao.insertFlag(
                ModerationFlagEntity(
                    reportId = reportId, reporterId = reporterId,
                    reason = reason, createdAt = System.currentTimeMillis(),
                )
            )
            true
        }

    override suspend fun setHidden(reportId: Long, hidden: Boolean) = withContext(io) {
        dao.setHidden(reportId, hidden)
    }

    override fun observeFlagged(): Flow<List<FlaggedReport>> =
        combine(dao.observeFlagSummaries(), observeReports()) { flags, reports ->
            val byId = reports.associateBy { it.id }
            flags.mapNotNull { flag ->
                byId[flag.reportId]?.let { report ->
                    FlaggedReport(report, flag.flagCount, flag.reasons.splitQuestions().distinct())
                }
            }
        }.flowOn(io)

    override suspend fun dismissFlags(reportId: Long) = withContext(io) {
        dao.clearFlags(reportId)
    }

    // Status helpers dipakai LocalClaimRepository.
    internal suspend fun setFoundStatus(id: Long, status: FoundStatus, resolvedAt: Long? = null) =
        withContext(io) { dao.updateStatus(id, status.name, resolvedAt) }
}
