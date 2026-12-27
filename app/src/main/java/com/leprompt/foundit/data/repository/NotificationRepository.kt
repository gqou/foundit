package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.local.dao.NotificationDao
import com.leprompt.foundit.data.local.entity.NotificationEntity
import com.leprompt.foundit.data.model.AppNotification
import com.leprompt.foundit.data.model.NotificationType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Isi notifikasi sebelum disimpan. [claimId] hanya diisi untuk notifikasi yang terkait klaim. */
data class NotificationDraft(
    val userId: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val reportId: Long,
    val claimId: Long? = null,
)

/** Riwayat notifikasi per pengguna, supaya kabar tidak hilang saat pop-up terlewat. */
interface NotificationRepository {
    fun observe(userId: Long): Flow<List<AppNotification>>
    fun observeUnreadCount(userId: Long): Flow<Int>
    /** @return id notifikasi yang tersimpan. */
    suspend fun add(draft: NotificationDraft): Long
    suspend fun hasClaimNoticeSince(claimId: Long, type: NotificationType, since: Long): Boolean
    suspend fun markRead(id: Long)
    suspend fun markReportRead(userId: Long, reportId: Long)
    suspend fun markAllRead(userId: Long)
}

class LocalNotificationRepository(
    private val dao: NotificationDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : NotificationRepository {

    override fun observe(userId: Long): Flow<List<AppNotification>> =
        dao.observe(userId).map { rows -> rows.map { it.toModel() } }.flowOn(io)

    override fun observeUnreadCount(userId: Long): Flow<Int> = dao.observeUnreadCount(userId).flowOn(io)

    override suspend fun add(draft: NotificationDraft): Long = withContext(io) {
        dao.insert(
            NotificationEntity(
                userId = draft.userId, type = draft.type, title = draft.title, body = draft.body,
                reportId = draft.reportId, claimId = draft.claimId, createdAt = System.currentTimeMillis(),
            )
        )
    }

    override suspend fun hasClaimNoticeSince(claimId: Long, type: NotificationType, since: Long): Boolean =
        withContext(io) { dao.countForClaim(claimId, type, since) > 0 }

    override suspend fun markRead(id: Long) = withContext(io) { dao.markRead(id) }

    override suspend fun markReportRead(userId: Long, reportId: Long) =
        withContext(io) { dao.markReportRead(userId, reportId) }

    override suspend fun markAllRead(userId: Long) = withContext(io) { dao.markAllRead(userId) }
}
