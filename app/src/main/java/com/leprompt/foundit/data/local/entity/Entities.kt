package com.leprompt.foundit.data.local.entity

import com.leprompt.foundit.data.model.NotificationType
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.model.UserRole

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val role: UserRole = UserRole.USER,
    val isBlocked: Boolean = false,
    /** Nama Building untuk akun Petugas. */
    val postLocation: String? = null,
)

@Entity(
    tableName = "reports",
    foreignKeys = [ForeignKey(
        entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("userId"), Index("type"), Index("status")],
)
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: ReportType,
    val category: String,
    val description: String,
    val photoUri: String?,
    val building: String,
    val occurredAt: Long,
    val createdAt: Long,
    /** Nama dari LostStatus atau FoundStatus, tergantung [type]. */
    val status: String,
    val isHidden: Boolean = false,
    val linkedReportId: Long? = null,
    val resolvedAt: Long? = null,
    /** Nama Building tempat titip; NULL jika barang disimpan penemu. */
    val storedAt: String? = null,
)

/** Pertanyaan untuk pengklaim. Jawabannya dinilai penemu, jadi tidak disimpan di sini. */
@Entity(
    tableName = "verification_questions",
    foreignKeys = [ForeignKey(
        entity = ReportEntity::class, parentColumns = ["id"], childColumns = ["reportId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("reportId")],
)
data class VerificationQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val question: String,
)

@Entity(
    tableName = "claims",
    foreignKeys = [ForeignKey(
        entity = ReportEntity::class, parentColumns = ["id"], childColumns = ["reportId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("reportId"), Index("claimantId")],
)
data class ClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val claimantId: Long,
    val answers: List<String>,
    val status: ClaimStatus,
    val attemptCount: Int,
    val rejectReason: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(
        entity = ClaimEntity::class, parentColumns = ["id"], childColumns = ["claimId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("claimId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val claimId: Long,
    val senderId: Long,
    val body: String,
    val sentAt: Long,
)

@Entity(
    tableName = "handovers",
    foreignKeys = [ForeignKey(
        entity = ClaimEntity::class, parentColumns = ["id"], childColumns = ["claimId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["claimId"], unique = true)],
)
data class HandoverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val claimId: Long,
    val officerId: String? = null,
    val ownerConfirmed: Boolean = false,
    val finderConfirmed: Boolean = false,
    val completedAt: Long? = null,
)

@Entity(
    tableName = "moderation_flags",
    foreignKeys = [ForeignKey(
        entity = ReportEntity::class, parentColumns = ["id"], childColumns = ["reportId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("reportId")],
)
data class ModerationFlagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    val reporterId: Long,
    val reason: String,
    val createdAt: Long,
)

/** Penyerahan barang titipan di pos. HandoverEntity tidak dipakai karena selalu terhubung ke klaim. */
@Entity(
    tableName = "pickups",
    foreignKeys = [ForeignKey(
        entity = ReportEntity::class, parentColumns = ["id"], childColumns = ["reportId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["reportId"], unique = true)],
)
data class PickupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportId: Long,
    /** Akun pos yang menyerahkan. */
    val officerId: Long,
    /** Nama satpam yang bertugas. */
    val officerName: String,
    val receiverName: String?,
    val receiverIdNumber: String?,
    val pickedUpAt: Long,
)

@Entity(
    tableName = "notifications",
    foreignKeys = [ForeignKey(
        entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("userId")],
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Penerima notifikasi. */
    val userId: Long,
    val type: NotificationType,
    val title: String,
    val body: String,
    val reportId: Long,
    val claimId: Long? = null,
    val createdAt: Long,
    val isRead: Boolean = false,
)

/** Hasil JOIN laporan + nama pemilik + daftar pertanyaan (tanpa jawaban). */
data class ReportWithOwner(
    val id: Long,
    val userId: Long,
    val ownerName: String,
    val type: ReportType,
    val category: String,
    val description: String,
    val photoUri: String?,
    val building: String,
    val occurredAt: Long,
    val createdAt: Long,
    val status: String,
    val isHidden: Boolean,
    val linkedReportId: Long?,
    val storedAt: String?,
    /** Teks pertanyaan dipisah karakter US (\u001F); NULL jika tidak ada. */
    val questions: String?,
)

data class ClaimRow(
    val id: Long,
    val reportId: Long,
    val claimantId: Long,
    val claimantName: String,
    val finderId: Long,
    val reportDescription: String,
    val reportCategory: String,
    val answers: List<String>,
    val status: ClaimStatus,
    val attemptCount: Int,
    val rejectReason: String?,
    val createdAt: Long,
    val handoverId: Long?,
    val officerId: String?,
    val ownerConfirmed: Boolean?,
    val finderConfirmed: Boolean?,
    val completedAt: Long?,
    val questions: String?,
)

data class FlagSummary(
    val reportId: Long,
    val flagCount: Int,
    val reasons: String,
)
