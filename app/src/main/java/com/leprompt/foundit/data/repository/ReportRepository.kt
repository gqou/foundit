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

interface ReportRepository {
    fun observeReports(): Flow<List<Report>>
    fun observeReport(id: Long): Flow<Report?>
    fun observeReportsByUser(userId: Long): Flow<List<Report>>
    suspend fun getReport(id: Long): Report?
    suspend fun createReport(draft: ReportDraft): Long
    suspend fun updateReport(id: Long, draft: ReportDraft): Boolean
    suspend fun findMatches(reportId: Long): List<Report>
    suspend fun closeReport(id: Long, reason: CloseReason = CloseReason.OTHER): Boolean
    suspend fun handOverStored(reportId: Long, officerId: Long, form: PickupForm): PickupResult
    fun observePickup(reportId: Long, viewer: User): Flow<Pickup?>
    suspend fun flagReport(reportId: Long, reporterId: Long, reason: String): Boolean
    suspend fun setHidden(reportId: Long, hidden: Boolean)
    fun observeFlagged(): Flow<List<FlaggedReport>>
    suspend fun dismissFlags(reportId: Long)
}
