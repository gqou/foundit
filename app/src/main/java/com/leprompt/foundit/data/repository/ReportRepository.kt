package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.model.FlaggedReport
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.ReportDraft
import kotlinx.coroutines.flow.Flow

/**
 * Kontrak akses data laporan. ViewModel hanya bergantung pada interface ini,
 * sehingga sumber data (Room, memori, atau REST di Fase 2) bisa diganti tanpa mengubah UI.
 */
interface ReportRepository {
    fun observeReports(): Flow<List<Report>>
    fun observeReport(id: Long): Flow<Report?>
    fun observeReportsByUser(userId: Long): Flow<List<Report>>
    suspend fun getReport(id: Long): Report?
    suspend fun createReport(draft: ReportDraft): Long
    suspend fun findMatches(reportId: Long): List<Report>
    suspend fun closeReport(id: Long)
    /** @return false jika pengguna sudah pernah melaporkan postingan ini. */
    suspend fun flagReport(reportId: Long, reporterId: Long, reason: String): Boolean
    suspend fun setHidden(reportId: Long, hidden: Boolean)
    fun observeFlagged(): Flow<List<FlaggedReport>>
    suspend fun dismissFlags(reportId: Long)
}
