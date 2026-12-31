package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.FakeReportRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditRulesTest {
    private fun found(status: FoundStatus) = FoundReport(
        1, 1, "A", Category.KUNCI, Building.MASJID, "Kunci", emptyList(), 0, 0, false, status, listOf("q"),
    )

    private fun lost(status: LostStatus) = LostReport(
        2, 1, "A", Category.KUNCI, Building.MASJID, "Kunci", emptyList(), 0, 0, false, status, null,
    )

    @Test
    fun `pemilik boleh mengedit laporan aktif tanpa klaim`() {
        assertTrue(EditRules.canEdit(found(FoundStatus.DITEMUKAN), 1, claimCount = 0))
        assertTrue(EditRules.canEdit(lost(LostStatus.DICARI), 1, claimCount = 0))
    }

    @Test
    fun `orang lain tidak boleh mengedit`() {
        assertFalse(EditRules.canEdit(found(FoundStatus.DITEMUKAN), 9, claimCount = 0))
        assertFalse(EditRules.canEdit(found(FoundStatus.DITEMUKAN), null, claimCount = 0))
    }

    @Test
    fun `laporan terkunci setelah ada klaim atau tidak aktif`() {
        assertFalse(EditRules.canEdit(found(FoundStatus.DITEMUKAN), 1, claimCount = 1))
        (FoundStatus.entries - FoundStatus.DITEMUKAN).forEach { assertFalse(EditRules.canEdit(found(it), 1, 0)) }
        (LostStatus.entries - LostStatus.DICARI).forEach { assertFalse(EditRules.canEdit(lost(it), 1, 0)) }
    }

    @Test
    fun `mengedit mengganti isi tanpa membuat laporan baru`() = runTest {
        val repo = FakeReportRepository(listOf(lost(LostStatus.DICARI)))
        val draft = ReportDraft(1, ReportType.LOST, Category.TAS, Building.FBE, "Tas", listOf("a"), 5)
        assertTrue(repo.updateReport(2, draft))
        assertEquals("Tas", repo.getReport(2)?.title)
        assertEquals(Category.TAS, repo.getReport(2)?.category)
        assertFalse(repo.updateReport(2, draft.copy(userId = 9)))
        assertFalse(repo.updateReport(2, draft.copy(type = ReportType.FOUND)))
    }
}
