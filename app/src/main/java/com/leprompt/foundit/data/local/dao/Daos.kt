package com.leprompt.foundit.data.local.dao

import com.leprompt.foundit.data.local.entity.NotificationEntity
import com.leprompt.foundit.data.local.entity.PickupEntity
import com.leprompt.foundit.data.local.entity.ReportPhotoEntity
import com.leprompt.foundit.data.model.NotificationType
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.leprompt.foundit.data.local.entity.ClaimEntity
import com.leprompt.foundit.data.local.entity.ClaimRow
import com.leprompt.foundit.data.local.entity.FlagSummary
import com.leprompt.foundit.data.local.entity.HandoverEntity
import com.leprompt.foundit.data.local.entity.MessageEntity
import com.leprompt.foundit.data.local.entity.ModerationFlagEntity
import com.leprompt.foundit.data.local.entity.ReportEntity
import com.leprompt.foundit.data.local.entity.ReportWithOwner
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.local.entity.VerificationQuestionEntity
import kotlinx.coroutines.flow.Flow

private const val REPORT_SELECT = """
    SELECT r.id, r.userId, u.name AS ownerName, r.type, r.category, r.description,
           r.building, r.occurredAt, r.createdAt, r.status, r.isHidden, r.linkedReportId, r.storedAt,
           (SELECT group_concat(question, char(31)) FROM verification_questions
              WHERE reportId = r.id) AS questions,
           (SELECT group_concat(uri, char(31)) FROM
              (SELECT uri FROM report_photos WHERE reportId = r.id ORDER BY id)) AS photos
    FROM reports r JOIN users u ON u.id = r.userId
"""

private const val CLAIM_SELECT = """
    SELECT c.id, c.reportId, c.claimantId, u.name AS claimantName, r.userId AS finderId,
           r.description AS reportDescription, r.category AS reportCategory, c.answers,
           c.status, c.attemptCount, c.rejectReason, c.createdAt,
           h.id AS handoverId, h.officerId, h.ownerConfirmed, h.finderConfirmed, h.completedAt,
           (SELECT group_concat(question, char(31)) FROM verification_questions
              WHERE reportId = c.reportId) AS questions
    FROM claims c
    JOIN reports r ON r.id = c.reportId
    JOIN users u ON u.id = c.claimantId
    LEFT JOIN handovers h ON h.claimId = c.id
"""

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY role DESC, name")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE email = :email COLLATE NOCASE LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Query("UPDATE users SET isBlocked = :blocked WHERE id = :id")
    suspend fun setBlocked(id: Long, blocked: Boolean)
}

@Dao
interface ReportDao {
    @Query("$REPORT_SELECT ORDER BY r.createdAt DESC")
    fun observeAll(): Flow<List<ReportWithOwner>>

    @Query("$REPORT_SELECT WHERE r.id = :id")
    fun observeById(id: Long): Flow<ReportWithOwner?>

    @Query("$REPORT_SELECT WHERE r.id = :id")
    suspend fun getById(id: Long): ReportWithOwner?

    @Query("$REPORT_SELECT WHERE r.userId = :userId ORDER BY r.createdAt DESC")
    fun observeByUser(userId: Long): Flow<List<ReportWithOwner>>

    @Query("$REPORT_SELECT ORDER BY r.createdAt DESC")
    suspend fun getAll(): List<ReportWithOwner>

    @Insert
    suspend fun insert(report: ReportEntity): Long

    @Insert
    suspend fun insertQuestions(questions: List<VerificationQuestionEntity>)

    @Insert
    suspend fun insertPhotos(photos: List<ReportPhotoEntity>)

    @Transaction
    suspend fun insertWithDetails(report: ReportEntity, questions: List<String>, photoUris: List<String> = emptyList()): Long {
        val id = insert(report)
        if (questions.isNotEmpty()) {
            insertQuestions(questions.map { VerificationQuestionEntity(reportId = id, question = it) })
        }
        insertPhotos(photoUris.map { ReportPhotoEntity(reportId = id, uri = it) })
        return id
    }

    @Query("SELECT COUNT(*) FROM claims WHERE reportId = :reportId")
    suspend fun countClaims(reportId: Long): Int

    @Query(
        """UPDATE reports SET category = :category, description = :description, building = :building,
           occurredAt = :occurredAt WHERE id = :id"""
    )
    suspend fun updateFields(id: Long, category: String, description: String, building: String, occurredAt: Long)

    @Query("DELETE FROM verification_questions WHERE reportId = :reportId")
    suspend fun deleteQuestions(reportId: Long)

    @Query("DELETE FROM report_photos WHERE reportId = :reportId")
    suspend fun deletePhotos(reportId: Long)

    @Transaction
    suspend fun updateWithDetails(
        id: Long, category: String, description: String, building: String, occurredAt: Long,
        questions: List<String>, photoUris: List<String>,
        canEdit: (ReportWithOwner, claimCount: Int) -> Boolean,
    ): Boolean {
        val current = getById(id) ?: return false
        if (!canEdit(current, countClaims(id))) return false
        updateFields(id, category, description, building, occurredAt)
        deleteQuestions(id)
        insertQuestions(questions.map { VerificationQuestionEntity(reportId = id, question = it) })
        deletePhotos(id)
        insertPhotos(photoUris.map { ReportPhotoEntity(reportId = id, uri = it) })
        return true
    }

    @Query("UPDATE reports SET status = :status, resolvedAt = :resolvedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, resolvedAt: Long? = null)

    @Query("UPDATE reports SET linkedReportId = :linkedId WHERE id = :id")
    suspend fun setLinked(id: Long, linkedId: Long?)

    @Query(
        """UPDATE claims SET status = 'DITOLAK', rejectReason = :reason,
           attemptCount = MAX(attemptCount - 1, 0), updatedAt = :now
           WHERE reportId = :reportId AND status = 'MENUNGGU'"""
    )
    suspend fun rejectPendingClaims(reportId: Long, reason: String, now: Long)

    @Insert
    suspend fun insertPickup(pickup: PickupEntity): Long

    @Query("SELECT * FROM pickups WHERE reportId = :reportId")
    fun observePickup(reportId: Long): Flow<PickupEntity?>

    @Transaction
    suspend fun completePickup(pickup: PickupEntity, status: String) {
        insertPickup(pickup)
        updateStatus(pickup.reportId, status, pickup.pickedUpAt)
    }

    @Query("UPDATE pickups SET receiverName = NULL, receiverIdNumber = NULL WHERE pickedUpAt < :before")
    suspend fun clearExpiredReceivers(before: Long): Int

    @Query("UPDATE reports SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Insert
    suspend fun insertFlag(flag: ModerationFlagEntity)

    @Query("SELECT COUNT(*) FROM moderation_flags WHERE reportId = :reportId AND reporterId = :userId")
    suspend fun countFlagsBy(reportId: Long, userId: Long): Int

    @Query(
        """SELECT reportId, COUNT(*) AS flagCount, group_concat(reason, char(31)) AS reasons
           FROM moderation_flags GROUP BY reportId ORDER BY flagCount DESC"""
    )
    fun observeFlagSummaries(): Flow<List<FlagSummary>>

    @Query("DELETE FROM moderation_flags WHERE reportId = :reportId")
    suspend fun clearFlags(reportId: Long)

    @Query("SELECT p.uri FROM report_photos p JOIN reports r ON r.id = p.reportId WHERE r.resolvedAt < :before")
    suspend fun expiredPhotos(before: Long): List<String>

    @Query("DELETE FROM report_photos WHERE reportId IN (SELECT id FROM reports WHERE resolvedAt < :before)")
    suspend fun clearExpiredPhotos(before: Long): Int

    @Query("SELECT uri FROM report_photos")
    suspend fun allPhotos(): List<String>
}

@Dao
interface ClaimDao {
    @Query("SELECT * FROM claims WHERE reportId = :reportId AND claimantId = :userId LIMIT 1")
    suspend fun findAttempt(reportId: Long, userId: Long): ClaimEntity?

    @Query("SELECT * FROM claims WHERE reportId = :reportId AND claimantId = :userId LIMIT 1")
    fun observeAttempt(reportId: Long, userId: Long): Flow<ClaimEntity?>

    @Query("SELECT * FROM claims WHERE reportId = :reportId AND status = 'MENUNGGU'")
    suspend fun getPending(reportId: Long): List<ClaimEntity>

    @Query("SELECT * FROM claims WHERE reportId = :reportId AND status != 'MENUNGGU'")
    suspend fun getDecided(reportId: Long): List<ClaimEntity>

    @Query("SELECT * FROM claims WHERE id = :id")
    suspend fun getById(id: Long): ClaimEntity?

    @Insert
    suspend fun insert(claim: ClaimEntity): Long

    @Update
    suspend fun update(claim: ClaimEntity)

    @Query("$CLAIM_SELECT WHERE c.id = :id")
    fun observeRow(id: Long): Flow<ClaimRow?>

    @Query("$CLAIM_SELECT WHERE c.id = :id")
    suspend fun getRow(id: Long): ClaimRow?

    @Query("$CLAIM_SELECT WHERE r.userId = :finderId ORDER BY c.updatedAt DESC")
    fun observeIncoming(finderId: Long): Flow<List<ClaimRow>>

    @Query("$CLAIM_SELECT WHERE c.claimantId = :userId ORDER BY c.updatedAt DESC")
    fun observeMine(userId: Long): Flow<List<ClaimRow>>

    @Query("$CLAIM_SELECT WHERE c.reportId = :reportId ORDER BY c.updatedAt DESC")
    fun observeForReport(reportId: Long): Flow<List<ClaimRow>>

    @Query("SELECT * FROM handovers WHERE claimId = :claimId")
    suspend fun getHandover(claimId: Long): HandoverEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHandover(handover: HandoverEntity): Long

    @Query("DELETE FROM handovers WHERE claimId = :claimId")
    suspend fun deleteHandover(claimId: Long)

    @Update
    suspend fun updateHandover(handover: HandoverEntity)

    @Query(
        """SELECT c.* FROM claims c LEFT JOIN handovers h ON h.claimId = c.id
           WHERE c.status = 'DISETUJUI' AND (h.completedAt IS NULL)
           AND c.updatedAt < :before
           AND NOT EXISTS (SELECT 1 FROM messages m WHERE m.claimId = c.id AND m.sentAt >= :before)"""
    )
    suspend fun staleApproved(before: Long): List<ClaimEntity>
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE claimId = :claimId ORDER BY sentAt")
    fun observe(claimId: Long): Flow<List<MessageEntity>>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Query(
        """DELETE FROM messages WHERE claimId IN
           (SELECT claimId FROM handovers WHERE completedAt IS NOT NULL AND completedAt < :before)"""
    )
    suspend fun deleteForCompletedBefore(before: Long): Int
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC, id DESC")
    fun observe(userId: Long): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND isRead = 0")
    fun observeUnreadCount(userId: Long): Flow<Int>

    @Insert
    suspend fun insert(notification: NotificationEntity): Long

    @Query("SELECT COUNT(*) FROM notifications WHERE claimId = :claimId AND type = :type AND createdAt >= :since")
    suspend fun countForClaim(claimId: Long, type: NotificationType, since: Long): Int

    @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND reportId = :reportId AND type = :type")
    suspend fun countForReport(userId: Long, reportId: Long, type: NotificationType): Int

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId AND reportId = :reportId AND isRead = 0 AND type != 'CHAT'")
    suspend fun markReportRead(userId: Long, reportId: Long)

    @Query("SELECT id FROM notifications WHERE userId = :userId AND claimId = :claimId AND type = 'CHAT' AND isRead = 0 LIMIT 1")
    suspend fun findUnreadChat(userId: Long, claimId: Long): Long?

    @Query("UPDATE notifications SET createdAt = :createdAt WHERE id = :id")
    suspend fun updateTime(id: Long, createdAt: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId AND claimId = :claimId AND type = 'CHAT' AND isRead = 0")
    suspend fun markChatRead(userId: Long, claimId: Long)

    @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId AND isRead = 0")
    suspend fun markAllRead(userId: Long)

    @Query("DELETE FROM notifications WHERE createdAt < :before")
    suspend fun deleteBefore(before: Long): Int
}
