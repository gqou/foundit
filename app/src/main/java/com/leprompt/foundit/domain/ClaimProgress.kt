package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus

enum class ClaimStep(val label: String) {
    WAITING("Menunggu"),
    APPROVED("Disetujui"),
    HANDOVER("Serah terima"),
    DONE("Selesai"),
}

object ClaimProgress {
    /** Tahap yang sedang berjalan, atau null kalau klaim ditolak. */
    fun currentStep(status: ClaimStatus, isComplete: Boolean): ClaimStep? = when {
        status == ClaimStatus.DITOLAK -> null
        status == ClaimStatus.MENUNGGU -> ClaimStep.WAITING
        isComplete -> ClaimStep.DONE
        else -> ClaimStep.HANDOVER
    }

    fun nextAction(claim: Claim, asFinder: Boolean): String? {
        val handover = claim.handover
        val mine = if (asFinder) handover?.finderConfirmed else handover?.ownerConfirmed
        val theirs = if (asFinder) handover?.ownerConfirmed else handover?.finderConfirmed
        return when {
            claim.status == ClaimStatus.DITOLAK -> null
            claim.status == ClaimStatus.MENUNGGU ->
                if (asFinder) null else "Penemu sedang mengecek jawabanmu. Kamu dikabari setelah ada hasilnya."
            handover?.isComplete == true -> "Barang sudah kembali ke pemiliknya."
            mine == true -> "Kamu sudah konfirmasi. Menunggu ${if (asFinder) "pemilik" else "penemu"} konfirmasi juga."
            theirs == true && asFinder -> "Pemilik sudah konfirmasi menerima barang. Konfirmasi juga di Serah terima."
            theirs == true -> "Penemu sudah konfirmasi. Kalau barangnya sudah kamu terima, konfirmasi di Serah terima."
            asFinder -> "Sepakati waktu dan tempat lewat chat. Setelah barang diserahkan, konfirmasi di Serah terima."
            else -> "Sepakati waktu dan tempat lewat chat. Setelah barang kamu terima, konfirmasi di Serah terima."
        }
    }
}
