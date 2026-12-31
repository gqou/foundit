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

data class NotificationDraft(
    val userId: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val reportId: Long,
    val claimId: Long? = null,
)

interface NotificationRepository {
    fun observe(userId: Long): Flow<List<AppNotification>>
    fun observeUnreadCount(userId: Long): Flow<Int>
    suspend fun add(draft: NotificationDraft): Long
    suspend fun hasClaimNoticeSince(claimId: Long, type: NotificationType, since: Long): Boolean
    suspend fun hasMatchNotice(userId: Long, reportId: Long): Boolean
    suspend fun markRead(id: Long)
    suspend fun markReportRead(userId: Long, reportId: Long)
    suspend fun markChatRead(userId: Long, claimId: Long)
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
        val now = System.currentTimeMillis()
        // Pesan beruntun cukup satu kabar per chat sampai dibaca.
        if (draft.type == NotificationType.CHAT && draft.claimId != null) {
            dao.findUnreadChat(draft.userId, draft.claimId)?.let { id ->
                dao.updateTime(id, now)
                return@withContext id
            }
        }
        dao.insert(
            NotificationEntity(
                userId = draft.userId, type = draft.type, title = draft.title, body = draft.body,
                reportId = draft.reportId, claimId = draft.claimId, createdAt = now,
            )
        )
    }

    override suspend fun hasClaimNoticeSince(claimId: Long, type: NotificationType, since: Long): Boolean =
        withContext(io) { dao.countForClaim(claimId, type, since) > 0 }

    override suspend fun hasMatchNotice(userId: Long, reportId: Long): Boolean =
        withContext(io) { dao.countForReport(userId, reportId, NotificationType.MATCH) > 0 }

    override suspend fun markRead(id: Long) = withContext(io) { dao.markRead(id) }

    override suspend fun markReportRead(userId: Long, reportId: Long) =
        withContext(io) { dao.markReportRead(userId, reportId) }

    override suspend fun markChatRead(userId: Long, claimId: Long) =
        withContext(io) { dao.markChatRead(userId, claimId) }

    override suspend fun markAllRead(userId: Long) = withContext(io) { dao.markAllRead(userId) }
}
