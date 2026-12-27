package com.leprompt.foundit.work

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
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.domain.ReportMatcher
import java.io.File
import java.util.concurrent.TimeUnit

private val Context.container get() = (applicationContext as FoundItApplication).container

/** Mencocokkan laporan baru dengan laporan berlawanan dan memunculkan notifikasi. */
class MatchingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val reportId = inputData.getLong(KEY_REPORT_ID, -1L).takeIf { it > 0 } ?: return Result.failure()
        val container = applicationContext.container
        if (!container.session.notificationsEnabledOnce()) return Result.success()

        val report = container.reportRepository.getReport(reportId) ?: return Result.success()
        val matches = container.reportRepository.findMatches(reportId)
        val best = matches.firstOrNull() ?: return Result.success()

        val found = if (report.type == ReportType.FOUND) report else best
        val lost = if (report.type == ReportType.LOST) report else best
        val linked = ReportMatcher.isLinked(found, lost)
        val extra = if (matches.size > 1) " dan ${matches.size - 1} laporan lain" else ""
        NotificationHelper.notifyMatch(
            context = applicationContext,
            foundReportId = found.id,
            title = if (linked) "Ada yang menemukan barangmu" else "Mungkin ini barangmu",
            body = if (linked) "${found.ownerName.substringBefore(" ")} menjawab laporan \"${lost.title}\". Ketuk untuk melihat."
            else "${found.category.label} di ${found.building.label} cocok dengan laporan " +
                "\"${lost.title}\"$extra. Ketuk untuk melihat.",
        )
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
        if (!container.session.notificationsEnabledOnce()) return Result.success()
        val claim = container.database.claimDao().getRow(claimId) ?: return Result.success()
        if (claim.status != ClaimStatus.MENUNGGU) return Result.success()
        NotificationHelper.notifyClaim(
            applicationContext, claimId, claim.reportId,
            "${claim.claimantName.substringBefore(" ")} mengklaim \"${claim.reportDescription.substringBefore(". ").take(60)}\". Cek jawabannya.",
        )
        return Result.success()
    }

    companion object {
        const val KEY_CLAIM_ID = "claim_id"
    }
}

/** Pengingat untuk klaim yang sudah disetujui tetapi tanpa aktivitas selama 30 hari. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = applicationContext.container
        if (!container.session.notificationsEnabledOnce()) return Result.success()
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        container.database.claimDao().staleApproved(before).forEach { claim ->
            NotificationHelper.notifyReminder(
                applicationContext, claim.id,
                "Sudah 30 hari tanpa kabar. Selesaikan serah terima atau hubungi penemu lewat chat.",
            )
        }
        return Result.success()
    }
}

/** Retensi data: hapus chat dan foto 90 hari setelah kasus selesai. */
class CleanupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = runCatching {
        val db = applicationContext.container.database
        val before = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        db.messageDao().deleteForCompletedBefore(before)
        db.reportDao().expiredPhotos(before).forEach { path ->
            path.removePrefix("file://").let(::File).takeIf { it.exists() }?.delete()
        }
        db.reportDao().clearExpiredPhotos(before)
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
