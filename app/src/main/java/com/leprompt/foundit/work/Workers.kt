package com.leprompt.foundit.work

import com.leprompt.foundit.data.model.NotificationType
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.repository.NotificationDraft
import com.leprompt.foundit.domain.MatchNotices
import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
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
import com.leprompt.foundit.domain.ClaimNotices

private val Context.container get() = (applicationContext as FoundItApplication).container

class MatchingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val reportId = inputData.getLong(KEY_REPORT_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val container = applicationContext.container
        val report = container.reportRepository.getReport(reportId) ?: return Result.success()
        val matches = container.reportRepository.findMatches(reportId)
        val isUpdate = inputData.getBoolean(KEY_IS_UPDATE, false)
        MatchNotices.plan(report, matches).filterNot {
            isUpdate && container.notificationRepository.hasMatchNotice(it.recipientId, it.foundReportId)
        }.forEach { notice ->
            container.notifier.send(
                NotificationDraft(notice.recipientId, NotificationType.MATCH, notice.title, notice.body, notice.foundReportId)
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_REPORT_ID = "report_id"
        const val KEY_IS_UPDATE = "is_update"
    }
}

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

class ClaimResultWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val reportId = inputData.getLong(KEY_REPORT_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val container = applicationContext.container
        val report = container.reportRepository.getReport(reportId) ?: return Result.success()
        container.database.claimDao().getDecided(reportId)
            .filterNot { container.notificationRepository.hasClaimNoticeSince(it.id, NotificationType.CLAIM_RESULT, it.updatedAt) }
            .forEach { claim ->
                val notice = ClaimNotices.result(claim.status, report.title, claim.rejectReason) ?: return@forEach
                container.notifier.send(
                    NotificationDraft(claim.claimantId, NotificationType.CLAIM_RESULT, notice.title, notice.body, reportId, claim.id)
                )
            }
        return Result.success()
    }

    companion object {
        const val KEY_REPORT_ID = "report_id"
    }
}

class ChatNoticeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val claimId = inputData.getLong(KEY_CLAIM_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val senderId = inputData.getLong(KEY_SENDER_ID, -1L)
        val container = applicationContext.container
        val claim = container.database.claimDao().getRow(claimId) ?: return Result.success()
        val report = container.reportRepository.getReport(claim.reportId) ?: return Result.success()
        val fromFinder = senderId == claim.finderId
        val notice = ClaimNotices.chat(if (fromFinder) "penemu" else claim.claimantName.substringBefore(" "), report.title)
        container.notifier.send(
            NotificationDraft(
                if (fromFinder) claim.claimantId else claim.finderId,
                NotificationType.CHAT, notice.title, notice.body, claim.reportId, claimId,
            )
        )
        return Result.success()
    }

    companion object {
        const val KEY_CLAIM_ID = "claim_id"
        const val KEY_SENDER_ID = "sender_id"
    }
}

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

class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        val db = applicationContext.container.database
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        db.messageDao().deleteForCompletedBefore(before)
        db.reportDao().expiredPhotos(before).forEach { path ->
            path.removePrefix("file://").let(::File).takeIf { it.exists() }?.delete()
        }
        db.reportDao().clearExpiredPhotos(before)
        // Foto dari formulir yang ditutup tanpa dikirim. Diberi jeda sehari agar formulir yang masih terbuka aman.
        applicationContext.container.photoStore.deleteUnused(
            db.reportDao().allPhotos(), before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1),
        )
        db.reportDao().clearExpiredReceivers(before)
        db.notificationDao().deleteBefore(before)
        Result.success()
    }.getOrElse { Result.retry() }
}

class WorkScheduler(private val context: Context) {
    private val workManager get() = WorkManager.getInstance(context)

    fun scheduleMatching(reportId: Long, isUpdate: Boolean = false) =
        enqueueOnce<MatchingWorker>(
            workDataOf(MatchingWorker.KEY_REPORT_ID to reportId, MatchingWorker.KEY_IS_UPDATE to isUpdate)
        )

    fun scheduleClaimNotice(claimId: Long) =
        enqueueOnce<ClaimNoticeWorker>(workDataOf(ClaimNoticeWorker.KEY_CLAIM_ID to claimId))

    fun scheduleClaimResults(reportId: Long) =
        enqueueOnce<ClaimResultWorker>(workDataOf(ClaimResultWorker.KEY_REPORT_ID to reportId))

    fun scheduleChatNotice(claimId: Long, senderId: Long) =
        enqueueOnce<ChatNoticeWorker>(
            workDataOf(ChatNoticeWorker.KEY_CLAIM_ID to claimId, ChatNoticeWorker.KEY_SENDER_ID to senderId)
        )

    fun scheduleCloseReminder(foundReportId: Long, ownerId: Long? = null) =
        enqueueOnce<CloseReminderWorker>(
            workDataOf(CloseReminderWorker.KEY_FOUND_ID to foundReportId, CloseReminderWorker.KEY_OWNER_ID to (ownerId ?: -1L))
        )

    private inline fun <reified W : CoroutineWorker> enqueueOnce(input: Data) {
        workManager.enqueue(OneTimeWorkRequestBuilder<W>().setInputData(input).build())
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
