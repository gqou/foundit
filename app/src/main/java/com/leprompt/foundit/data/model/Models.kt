package com.leprompt.foundit.data.model

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: UserRole,
    val isBlocked: Boolean,
) {
    val isAdmin: Boolean get() = role == UserRole.ADMIN
    val initials: String
        get() = name.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }
    val firstName: String get() = name.substringBefore(" ")
}

/** Data yang diisi pengguna saat membuat laporan. */
data class ReportDraft(
    val userId: Long,
    val type: ReportType,
    val category: Category,
    val building: Building,
    val description: String,
    val photoUri: String?,
    val occurredAt: Long,
    /** Pertanyaan untuk pengklaim. Hanya untuk laporan temuan. */
    val questions: List<String> = emptyList(),
    /** Laporan hilang yang dijawab lewat tombol "Saya menemukan barang ini". */
    val linkedReportId: Long? = null,
)

/**
 * Klaim seperti yang dilihat UI. [answers] hanya diisi untuk penemu, admin,
 * dan pengklaim itu sendiri.
 */
data class Claim(
    val id: Long,
    val reportId: Long,
    val reportTitle: String,
    val reportCategory: Category,
    val finderId: Long,
    val claimantId: Long,
    val claimantName: String,
    val questions: List<String>,
    val answers: List<String>?,
    val status: ClaimStatus,
    val attemptCount: Int,
    val rejectReason: String?,
    val createdAt: Long,
    val handover: Handover?,
)

data class Message(
    val id: Long,
    val claimId: Long,
    val senderId: Long,
    val body: String,
    val sentAt: Long,
)

data class Handover(
    val id: Long,
    val claimId: Long,
    val officerId: String?,
    val ownerConfirmed: Boolean,
    val finderConfirmed: Boolean,
    val completedAt: Long?,
) {
    val isComplete: Boolean get() = ownerConfirmed && finderConfirmed
}

data class FlaggedReport(
    val report: Report,
    val flagCount: Int,
    val reasons: List<String>,
)

/** Hasil pengajuan klaim — semua cabang wajib ditangani lewat `when`. */
sealed interface ClaimResult {
    data class Success(val claimId: Long) : ClaimResult
    data object AlreadySubmitted : ClaimResult
    data object LimitReached : ClaimResult
    data object AlreadyClaimed : ClaimResult
    data object NotAllowed : ClaimResult
}
