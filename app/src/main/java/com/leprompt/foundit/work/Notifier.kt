package com.leprompt.foundit.work

import android.content.Context
import com.leprompt.foundit.data.prefs.SessionPreferences
import com.leprompt.foundit.data.repository.NotificationDraft
import com.leprompt.foundit.data.repository.NotificationRepository

/**
 * Menyimpan notifikasi untuk penerimanya, lalu memunculkan pop-up jika penerima sedang login di
 * perangkat ini dan notifikasi tidak dimatikan. Untuk akun lain, kabarnya menunggu di halaman Notifikasi.
 */
class Notifier(
    private val context: Context,
    private val notifications: NotificationRepository,
    private val session: SessionPreferences,
) {
    suspend fun send(draft: NotificationDraft) {
        val id = notifications.add(draft)
        if (session.currentUserIdOnce() == draft.userId && session.notificationsEnabledOnce()) {
            NotificationHelper.show(context, id, draft)
        }
    }
}
