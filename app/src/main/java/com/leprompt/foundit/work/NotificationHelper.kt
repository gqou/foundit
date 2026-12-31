package com.leprompt.foundit.work

import com.leprompt.foundit.data.model.NotificationType
import com.leprompt.foundit.data.repository.NotificationDraft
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
    const val CHANNEL_CHAT = "chats"
    const val CHANNEL_REMINDER = "reminders"
    const val DEEP_LINK_BASE = "foundit://app"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_MATCH, "Laporan cocok", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Kabar saat ada barang yang mungkin milikmu" },
                NotificationChannel(CHANNEL_CLAIM, "Klaim", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Kabar klaim masuk dan hasil klaimmu" },
                NotificationChannel(CHANNEL_CHAT, "Pesan", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Kabar saat ada pesan baru di chat" },
                NotificationChannel(CHANNEL_REMINDER, "Pengingat", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Pengingat serah terima dan menutup laporan" },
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

    fun show(context: Context, notificationId: Long, draft: NotificationDraft) {
        if (!canPost(context)) return
        val id = notificationId.toInt()
        val channel = when (draft.type) {
            NotificationType.MATCH -> CHANNEL_MATCH
            NotificationType.CLAIM, NotificationType.CLAIM_RESULT -> CHANNEL_CLAIM
            NotificationType.CHAT -> CHANNEL_CHAT
            NotificationType.HANDOVER_REMINDER, NotificationType.CLOSE_REMINDER -> CHANNEL_REMINDER
        }
        val urgent = channel != CHANNEL_REMINDER
        val path = when {
            draft.type == NotificationType.HANDOVER_REMINDER && draft.claimId != null -> "handover/${draft.claimId}"
            draft.type == NotificationType.CHAT && draft.claimId != null -> "chat/${draft.claimId}"
            else -> "report/${draft.reportId}"
        }
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_foundit)
            .setContentTitle(draft.title)
            .setContentText(draft.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(draft.body))
            .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(deepLinkIntent(context, path, id))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
