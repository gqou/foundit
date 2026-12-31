package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.ClaimStatus

data class ClaimNotice(val title: String, val body: String)

object ClaimNotices {
    fun result(status: ClaimStatus, itemTitle: String, rejectReason: String?): ClaimNotice? = when (status) {
        ClaimStatus.MENUNGGU -> null
        ClaimStatus.DISETUJUI -> ClaimNotice(
            "Klaimmu disetujui", "Sepakati waktu serah terima \"$itemTitle\" dengan penemu lewat chat.",
        )
        ClaimStatus.DITOLAK -> if (rejectReason == ClaimRules.CANCELLED_REASON) ClaimNotice(
            "Serah terima dibatalkan", "Penemu membatalkan serah terima \"$itemTitle\". Ketuk untuk melihat.",
        ) else ClaimNotice(
            "Klaimmu ditolak", "Klaim \"$itemTitle\" ditolak: ${rejectReason ?: "tanpa alasan"}",
        )
    }

    // Isi pesan sengaja tidak disalin ke notifikasi.
    fun chat(senderName: String, itemTitle: String) =
        ClaimNotice("Pesan baru dari $senderName", "Tentang \"$itemTitle\". Ketuk untuk membuka chat.")
}
