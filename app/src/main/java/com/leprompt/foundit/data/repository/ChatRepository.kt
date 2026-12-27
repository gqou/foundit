package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.local.dao.ClaimDao
import com.leprompt.foundit.data.local.dao.MessageDao
import com.leprompt.foundit.data.local.entity.MessageEntity
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.Message
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface ChatRepository {
    fun observeMessages(claimId: Long): Flow<List<Message>>
    /** @return false jika chat belum dibuka (klaim belum disetujui). */
    suspend fun send(claimId: Long, senderId: Long, body: String): Boolean
}

class LocalChatRepository(
    private val messageDao: MessageDao,
    private val claimDao: ClaimDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ChatRepository {

    override fun observeMessages(claimId: Long): Flow<List<Message>> =
        messageDao.observe(claimId)
            .map { list -> list.map { Message(it.id, it.claimId, it.senderId, it.body, it.sentAt) } }
            .flowOn(io)

    override suspend fun send(claimId: Long, senderId: Long, body: String): Boolean = withContext(io) {
        val text = body.trim()
        val claim = claimDao.getRow(claimId) ?: return@withContext false
        val isParticipant = senderId == claim.claimantId || senderId == claim.finderId
        if (text.isEmpty() || !isParticipant || claim.status != ClaimStatus.DISETUJUI) {
            return@withContext false
        }
        val now = System.currentTimeMillis()
        messageDao.insert(MessageEntity(claimId = claimId, senderId = senderId, body = text, sentAt = now))
        claimDao.getById(claimId)?.let { claimDao.update(it.copy(updatedAt = now)) }
        true
    }
}
