package com.leprompt.foundit.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.leprompt.foundit.MainActivity
import com.leprompt.foundit.R

object NotificationHelper {
    const val CHANNEL_MATCH = "matches"
    const val CHANNEL_CLAIM = "claims"
    const val CHANNEL_REMINDER = "reminders"
    const val DEEP_LINK_BASE = "foundit://app"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_MATCH, "Laporan cocok", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Kabar saat ada barang yang mungkin milikmu" },
                NotificationChannel(CHANNEL_CLAIM, "Klaim masuk", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Kabar saat ada yang mengklaim barang temuanmu" },
                NotificationChannel(CHANNEL_REMINDER, "Pengingat", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Pengingat serah terima barang" },
            )
        )
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun deepLinkIntent(context: Context, path: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, "$DEEP_LINK_BASE/$path".toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun notifyMatch(context: Context, foundReportId: Long, title: String, body: String) {
        if (!canPost(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_MATCH)
            .setSmallIcon(R.drawable.ic_stat_foundit)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(deepLinkIntent(context, "report/$foundReportId", foundReportId.toInt()))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(foundReportId.toInt(), notification) }
    }

    fun notifyClaim(context: Context, claimId: Long, reportId: Long, body: String) {
        if (!canPost(context)) return
        val id = 20_000 + claimId.toInt()
        val notification = NotificationCompat.Builder(context, CHANNEL_CLAIM)
            .setSmallIcon(R.drawable.ic_stat_foundit)
            .setContentTitle("Ada klaim masuk")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(deepLinkIntent(context, "report/$reportId", id))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }

    fun notifyReminder(context: Context, claimId: Long, body: String) {
        if (!canPost(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER)
            .setSmallIcon(R.drawable.ic_stat_foundit)
            .setContentTitle("Serah terima belum selesai")
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(deepLinkIntent(context, "handover/$claimId", 10_000 + claimId.toInt()))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(10_000 + claimId.toInt(), notification) }
    }
}
