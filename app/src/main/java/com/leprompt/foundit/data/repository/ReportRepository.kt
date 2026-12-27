package com.leprompt.foundit.data.repository

import com.leprompt.foundit.data.model.CloseReason
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import com.leprompt.foundit.data.model.User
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
    /** @return false jika masih ada serah terima berjalan, yang harus dibatalkan dulu. */
    suspend fun closeReport(id: Long, reason: CloseReason = CloseReason.OTHER): Boolean
    /** Menyerahkan barang titipan. Hanya berhasil untuk akun pos yang menyimpan barangnya. */
    suspend fun handOverStored(reportId: Long, officerId: Long, form: PickupForm): PickupResult
    /** Catatan penyerahan, hanya untuk pos yang menyerahkan dan Admin. */
    fun observePickup(reportId: Long, viewer: User): Flow<Pickup?>
    /** @return false jika pengguna sudah pernah melaporkan postingan ini. */
    suspend fun flagReport(reportId: Long, reporterId: Long, reason: String): Boolean
    suspend fun setHidden(reportId: Long, hidden: Boolean)
    fun observeFlagged(): Flow<List<FlaggedReport>>
    suspend fun dismissFlags(reportId: Long)
}
