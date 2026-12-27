package com.leprompt.foundit.work

import com.leprompt.foundit.data.model.NotificationType
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.repository.NotificationDraft
import com.leprompt.foundit.domain.MatchNotices
import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.leprompt.foundit.FoundItApplication
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.domain.ReportMatcher
import java.io.File
import java.util.concurrent.TimeUnit

private val Context.container get() = (applicationContext as FoundItApplication).container

/** Mencocokkan laporan baru dengan laporan berlawanan, lalu mengabari pemilik barang hilang. */
class MatchingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val reportId = inputData.getLong(KEY_REPORT_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val container = applicationContext.container
        val report = container.reportRepository.getReport(reportId) ?: return Result.success()
        val matches = container.reportRepository.findMatches(reportId)
        MatchNotices.plan(report, matches).forEach { notice ->
            container.notifier.send(
                NotificationDraft(notice.recipientId, NotificationType.MATCH, notice.title, notice.body, notice.foundReportId)
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_REPORT_ID = "report_id"
    }
}

/** Memberi tahu penemu bahwa ada klaim yang perlu dicek. */
class ClaimNoticeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val claimId = inputData.getLong(KEY_CLAIM_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val container = applicationContext.container
        val claim = container.database.claimDao().getRow(claimId) ?: return Result.success()
        if (claim.status != ClaimStatus.MENUNGGU) return Result.success()
        container.notifier.send(
            NotificationDraft(
                claim.finderId, NotificationType.CLAIM, "Ada klaim masuk",
                "${claim.claimantName.substringBefore(" ")} mengklaim \"${claim.reportDescription.substringBefore(". ").take(60)}\". Cek jawabannya.",
                claim.reportId, claimId,
            )
        )
        return Result.success()
    }

    companion object {
        const val KEY_CLAIM_ID = "claim_id"
    }
}

/** Mengingatkan pemilik menutup laporan kehilangannya setelah barang yang cocok dikembalikan. */
class CloseReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val foundId = inputData.getLong(KEY_FOUND_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val ownerId = inputData.getLong(KEY_OWNER_ID, -1L).takeIf { it > 0 }
        val container = applicationContext.container
        val found = container.reportRepository.getReport(foundId) as? FoundReport ?: return Result.success()
        val reports = container.reportRepository.observeReports().first()
        ReportMatcher.closeCandidates(found, reports, ownerId).forEach { lost ->
            val place = found.storedAt?.let { " di ${it.label}" }.orEmpty()
            container.notifier.send(
                NotificationDraft(
                    lost.userId, NotificationType.CLOSE_REMINDER, "Barangmu sudah kembali?",
                    "\"${found.title}\" sudah diserahkan$place. Kalau itu \"${lost.title}\", tutup laporanmu.", lost.id,
                )
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_FOUND_ID = "found_id"
        const val KEY_OWNER_ID = "owner_id"
    }
}

/** Pengingat untuk klaim yang sudah disetujui tetapi tanpa aktivitas selama 30 hari. Diulang paling cepat 30 hari lagi. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = applicationContext.container
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        container.database.claimDao().staleApproved(before)
            .filterNot { container.notificationRepository.hasClaimNoticeSince(it.id, NotificationType.HANDOVER_REMINDER, before) }
            .forEach { claim ->
                container.notifier.send(
                    NotificationDraft(
                        claim.claimantId, NotificationType.HANDOVER_REMINDER, "Serah terima belum selesai",
                        "Sudah 30 hari tanpa kabar. Selesaikan serah terima atau hubungi penemu lewat chat.",
                        claim.reportId, claim.id,
                    )
                )
            }
        return Result.success()
    }
}

/** Retensi data: hapus chat, foto, dan identitas pengambil 90 hari setelah kasus selesai, serta notifikasi lama. */
class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        val db = applicationContext.container.database
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        db.messageDao().deleteForCompletedBefore(before)
        db.reportDao().expiredPhotos(before).forEach { path ->
            path.removePrefix("file://").let(::File).takeIf { it.exists() }?.delete()
        }
        db.reportDao().clearExpiredPhotos(before)
        db.reportDao().clearExpiredReceivers(before)
        db.notificationDao().deleteBefore(before)
        Result.success()
    }.getOrElse { Result.retry() }
}

class WorkScheduler(private val context: Context) {
    private val workManager get() = WorkManager.getInstance(context)

    fun scheduleMatching(reportId: Long) {
        val request = OneTimeWorkRequestBuilder<MatchingWorker>()
            .setInputData(workDataOf(MatchingWorker.KEY_REPORT_ID to reportId))
            .build()
        workManager.enqueue(request)
    }

    fun scheduleClaimNotice(claimId: Long) {
        val request = OneTimeWorkRequestBuilder<ClaimNoticeWorker>()
            .setInputData(workDataOf(ClaimNoticeWorker.KEY_CLAIM_ID to claimId))
            .build()
        workManager.enqueue(request)
    }

    /** @param ownerId penerima barang dari jalur klaim, atau `null` untuk barang titipan. */
    fun scheduleCloseReminder(foundReportId: Long, ownerId: Long? = null) {
        val request = OneTimeWorkRequestBuilder<CloseReminderWorker>()
            .setInputData(
                workDataOf(CloseReminderWorker.KEY_FOUND_ID to foundReportId, CloseReminderWorker.KEY_OWNER_ID to (ownerId ?: -1L))
            )
            .build()
        workManager.enqueue(request)
    }

    fun schedulePeriodic() {
        workManager.enqueueUniquePeriodicWork(
            "reminder", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build(),
        )
        workManager.enqueueUniquePeriodicWork(
            "cleanup", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CleanupWorker>(1, TimeUnit.DAYS).build(),
        )
    }
}
