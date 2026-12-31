package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.Report

object EditRules {
    // Terkunci sejak klaim pertama, karena pengklaim menjawab berdasarkan isi laporan saat itu.
    fun canEdit(report: Report, userId: Long?, claimCount: Int): Boolean =
        report.isOwnedBy(userId) && claimCount == 0 && when (report) {
            is LostReport -> report.status == LostStatus.DICARI
            is FoundReport -> report.status == FoundStatus.DITEMUKAN
            else -> false
        }
}
