package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundStatus

data class ClaimDecision(
    val claimId: Long,
    val status: ClaimStatus,
    val attemptsUsed: Int,
    val rejectReason: String? = null,
)

object ClaimRules {
    const val MAX_ATTEMPTS = 3
    const val OTHER_APPROVED_REASON = "Klaim lain sudah disetujui."
    const val CANCELLED_REASON = "Serah terima dibatalkan oleh penemu."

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

    fun approve(pending: List<ClaimDecision>, approvedId: Long): List<ClaimDecision> = pending.map {
        if (it.claimId == approvedId) it.copy(status = ClaimStatus.DISETUJUI, rejectReason = null)
        else it.copy(
            status = ClaimStatus.DITOLAK,
            attemptsUsed = refundAttempt(it.attemptsUsed),
            rejectReason = OTHER_APPROVED_REASON,
        )
    }

    fun refundAttempt(attemptsUsed: Int): Int = (attemptsUsed - 1).coerceAtLeast(0)

    fun canCancelHandover(isFinder: Boolean, status: ClaimStatus, ownerConfirmed: Boolean): Boolean =
        isFinder && status == ClaimStatus.DISETUJUI && !ownerConfirmed
}
