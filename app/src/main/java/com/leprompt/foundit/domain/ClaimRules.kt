package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundStatus

/** Bagian klaim yang berubah saat penemu mengambil keputusan. */
data class ClaimDecision(
    val claimId: Long,
    val status: ClaimStatus,
    val attemptsUsed: Int,
    val rejectReason: String? = null,
)

/**
 * Aturan bisnis klaim, dipisah dari Room agar mudah diuji (ClaimRulesTest).
 * Jawaban tidak dicocokkan oleh sistem: penemu yang menilai Benar atau Tidak.
 */
object ClaimRules {
    const val MAX_ATTEMPTS = 3
    const val OTHER_APPROVED_REASON = "Klaim lain sudah disetujui."
    const val CANCELLED_REASON = "Serah terima dibatalkan oleh penemu."

    /**
     * Pemeriksaan sebelum klaim disimpan.
     * @param myStatus status klaim pengguna ini untuk barang yang sama, `null` jika belum pernah.
     * @param isStored barang dititipkan di pos, sehingga tidak diklaim lewat aplikasi.
     * @return hasil penolakan, atau `null` jika pengguna boleh mengajukan.
     */
    fun precheck(
        isFinder: Boolean,
        foundStatus: FoundStatus,
        myStatus: ClaimStatus?,
        attemptsUsed: Int,
        isStored: Boolean = false,
    ): ClaimResult? = when {
        isFinder || isStored -> ClaimResult.NotAllowed
        myStatus?.isActive == true -> ClaimResult.AlreadySubmitted
        foundStatus == FoundStatus.DALAM_KLAIM -> ClaimResult.AlreadyClaimed
        foundStatus != FoundStatus.DITEMUKAN -> ClaimResult.NotAllowed
        attemptsUsed >= MAX_ATTEMPTS -> ClaimResult.LimitReached
        else -> null
    }

    /**
     * Menyetujui satu klaim menolak klaim lain yang masih menunggu.
     * Penolakan otomatis tidak mengurangi jatah, karena jawabannya belum tentu salah.
     */
    fun approve(pending: List<ClaimDecision>, approvedId: Long): List<ClaimDecision> = pending.map {
        if (it.claimId == approvedId) it.copy(status = ClaimStatus.DISETUJUI, rejectReason = null)
        else it.copy(
            status = ClaimStatus.DITOLAK,
            attemptsUsed = refundAttempt(it.attemptsUsed),
            rejectReason = OTHER_APPROVED_REASON,
        )
    }

    /** Mengembalikan satu jatah, untuk klaim yang batal bukan karena jawabannya salah. */
    fun refundAttempt(attemptsUsed: Int): Int = (attemptsUsed - 1).coerceAtLeast(0)

    /** Penemu boleh membatalkan selama pemilik belum mengonfirmasi barang diterima. */
    fun canCancelHandover(isFinder: Boolean, status: ClaimStatus, ownerConfirmed: Boolean): Boolean =
        isFinder && status == ClaimStatus.DISETUJUI && !ownerConfirmed
}
