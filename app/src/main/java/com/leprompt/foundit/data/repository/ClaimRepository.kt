package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.model.UserRole
import androidx.room.withTransaction
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.local.entity.ClaimEntity
import com.leprompt.foundit.data.local.entity.HandoverEntity
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.domain.ClaimDecision
import com.leprompt.foundit.domain.ClaimRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Info percobaan klaim milik pengguna sendiri (tanpa jawaban). */
data class AttemptInfo(val claimId: Long, val attemptsUsed: Int, val status: ClaimStatus, val rejectReason: String?) {
    val attemptsLeft: Int get() = (ClaimRules.MAX_ATTEMPTS - attemptsUsed).coerceAtLeast(0)
}

interface ClaimRepository {
    suspend fun submitClaim(reportId: Long, claimantId: Long, answers: List<String>): ClaimResult
    fun observeAttempt(reportId: Long, userId: Long): Flow<AttemptInfo?>
    fun observeIncoming(finderId: Long): Flow<List<Claim>>
    fun observeMine(userId: Long): Flow<List<Claim>>
    fun observeForReport(reportId: Long, revealAnswers: Boolean): Flow<List<Claim>>
    fun observeClaim(claimId: Long, viewerId: Long, viewerIsAdmin: Boolean): Flow<Claim?>
    suspend fun approve(claimId: Long, finderId: Long): Boolean
    suspend fun reject(claimId: Long, finderId: Long, reason: String): Boolean
    /** Penemu membatalkan serah terima, sehingga barang bisa diklaim lagi. */
    suspend fun cancelHandover(claimId: Long, finderId: Long): Boolean
    /** Konfirmasi serah terima oleh pemilik atau penemu. Mengembalikan true jika kasus selesai. */
    suspend fun confirmHandover(claimId: Long, userId: Long): Boolean
}

class LocalClaimRepository(
    private val db: FoundItDatabase,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ClaimRepository {

    private val claimDao = db.claimDao()
    private val reportDao = db.reportDao()

    override suspend fun submitClaim(
        reportId: Long,
        claimantId: Long,
        answers: List<String>,
    ): ClaimResult = withContext(io) {
        db.withTransaction {
            val report = reportDao.getById(reportId)?.toModel() as? FoundReport
                ?: return@withTransaction ClaimResult.NotAllowed
            val claimant = db.userDao().getById(claimantId)
            val existing = claimDao.findAttempt(reportId, claimantId)
            ClaimRules.precheck(
                // Akun pos bukan milik satu orang, jadi tidak boleh mengklaim barang.
                isFinder = report.userId == claimantId || claimant?.role == UserRole.PETUGAS,
                foundStatus = report.status,
                myStatus = existing?.status,
                attemptsUsed = existing?.attemptCount ?: 0,
                isStored = report.storedAt != null,
            )?.let { return@withTransaction it }

            val now = System.currentTimeMillis()
            val entity = (existing ?: ClaimEntity(
                reportId = reportId, claimantId = claimantId, answers = emptyList(),
                status = ClaimStatus.MENUNGGU, attemptCount = 0, createdAt = now, updatedAt = now,
            )).copy(
                answers = answers.map { it.trim() },
                attemptCount = (existing?.attemptCount ?: 0) + 1,
                status = ClaimStatus.MENUNGGU,
                rejectReason = null,
                updatedAt = now,
            )
            val claimId = if (existing == null) claimDao.insert(entity) else {
                claimDao.update(entity); entity.id
            }
            ClaimResult.Success(claimId)
        }
    }

    override fun observeAttempt(reportId: Long, userId: Long): Flow<AttemptInfo?> =
        claimDao.observeAttempt(reportId, userId)
            .map { it?.let { c -> AttemptInfo(c.id, c.attemptCount, c.status, c.rejectReason) } }
            .flowOn(io)

    override fun observeIncoming(finderId: Long): Flow<List<Claim>> =
        claimDao.observeIncoming(finderId).map { rows -> rows.map { it.toModel(true) } }.flowOn(io)

    override fun observeMine(userId: Long): Flow<List<Claim>> =
        claimDao.observeMine(userId).map { rows -> rows.map { it.toModel(true) } }.flowOn(io)

    override fun observeForReport(reportId: Long, revealAnswers: Boolean): Flow<List<Claim>> =
        claimDao.observeForReport(reportId)
            .map { rows -> rows.map { it.toModel(revealAnswers) } }
            .flowOn(io)

    override fun observeClaim(claimId: Long, viewerId: Long, viewerIsAdmin: Boolean): Flow<Claim?> =
        claimDao.observeRow(claimId)
            .map { row ->
                row?.takeIf { viewerIsAdmin || it.finderId == viewerId || it.claimantId == viewerId }
                    ?.toModel(revealAnswers = true)
            }
            .flowOn(io)

    override suspend fun approve(claimId: Long, finderId: Long): Boolean = withContext(io) {
        db.withTransaction {
            val row = claimDao.getRow(claimId) ?: return@withTransaction false
            if (row.finderId != finderId || row.status != ClaimStatus.MENUNGGU) return@withTransaction false
            val report = reportDao.getById(row.reportId)?.toModel() as? FoundReport
            if (report?.isClaimable != true) return@withTransaction false

            val now = System.currentTimeMillis()
            val pending = claimDao.getPending(row.reportId).associateBy { it.id }
            ClaimRules.approve(pending.values.map { ClaimDecision(it.id, it.status, it.attemptCount) }, claimId)
                .forEach { d ->
                    claimDao.update(
                        pending.getValue(d.claimId).copy(
                            status = d.status, attemptCount = d.attemptsUsed,
                            rejectReason = d.rejectReason, updatedAt = now,
                        )
                    )
                }
            claimDao.insertHandover(HandoverEntity(claimId = claimId))
            reportDao.updateStatus(row.reportId, FoundStatus.DALAM_KLAIM.name)
            true
        }
    }

    override suspend fun reject(claimId: Long, finderId: Long, reason: String): Boolean = withContext(io) {
        db.withTransaction {
            val row = claimDao.getRow(claimId) ?: return@withTransaction false
            if (row.finderId != finderId || row.status != ClaimStatus.MENUNGGU || reason.isBlank()) {
                return@withTransaction false
            }
            markRejected(claimId, reason.trim())
            true
        }
    }

    override suspend fun cancelHandover(claimId: Long, finderId: Long): Boolean = withContext(io) {
        db.withTransaction {
            val row = claimDao.getRow(claimId) ?: return@withTransaction false
            val allowed = ClaimRules.canCancelHandover(
                isFinder = row.finderId == finderId, status = row.status, ownerConfirmed = row.ownerConfirmed == true,
            )
            if (!allowed) return@withTransaction false
            // Jawabannya sudah dinilai benar, jadi jatah pengajuan dikembalikan.
            markRejected(claimId, ClaimRules.CANCELLED_REASON, refund = true)
            claimDao.deleteHandover(claimId)
            // Laporan yang sudah ditutup penemu tidak dibuka lagi.
            val report = reportDao.getById(row.reportId)?.toModel() as? FoundReport
            if (report?.status == FoundStatus.DALAM_KLAIM) {
                reportDao.updateStatus(row.reportId, FoundStatus.DITEMUKAN.name)
            }
            true
        }
    }

    private suspend fun markRejected(claimId: Long, reason: String, refund: Boolean = false) {
        claimDao.getById(claimId)?.let {
            claimDao.update(
                it.copy(
                    status = ClaimStatus.DITOLAK, rejectReason = reason,
                    attemptCount = if (refund) ClaimRules.refundAttempt(it.attemptCount) else it.attemptCount,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    override suspend fun confirmHandover(claimId: Long, userId: Long): Boolean = withContext(io) {
        db.withTransaction {
            val row = claimDao.getRow(claimId) ?: return@withTransaction false
            if (row.status != ClaimStatus.DISETUJUI) return@withTransaction false
            val current = claimDao.getHandover(claimId) ?: HandoverEntity(claimId = claimId).let {
                it.copy(id = claimDao.insertHandover(it))
            }
            val updated = when (userId) {
                row.claimantId -> current.copy(ownerConfirmed = true)
                row.finderId -> current.copy(finderConfirmed = true)
                else -> return@withTransaction false
            }
            val now = System.currentTimeMillis()
            val complete = updated.ownerConfirmed && updated.finderConfirmed
            claimDao.updateHandover(if (complete) updated.copy(completedAt = now) else updated)
            claimDao.getById(claimId)?.let { claimDao.update(it.copy(updatedAt = now)) }

            if (complete) {
                reportDao.updateStatus(row.reportId, FoundStatus.DIKEMBALIKAN.name, now)
                closeAnsweredReport(row.claimantId, row.reportId, now)
            }
            complete
        }
    }

    /**
     * Laporan kehilangan yang dijawab langsung oleh penemu ikut menjadi Dikembalikan. Laporan lain
     * tidak ditebak; pemiliknya diingatkan lewat CloseReminderWorker.
     */
    private suspend fun closeAnsweredReport(ownerId: Long, foundId: Long, now: Long) {
        val answeredId = (reportDao.getById(foundId)?.toModel() as? FoundReport)?.linkedReportId ?: return
        val lost = reportDao.getById(answeredId)?.toModel() as? LostReport ?: return
        if (lost.userId != ownerId || lost.status != LostStatus.DICARI) return
        reportDao.updateStatus(lost.id, LostStatus.DIKEMBALIKAN.name, now)
        reportDao.setLinked(lost.id, foundId)
    }
}
