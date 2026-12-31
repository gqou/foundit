package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.FakeReportRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ReportPhotosTest {
    private fun draft(vararg photos: String) =
        ReportDraft(1, ReportType.LOST, Category.TAS, Building.FBE, "Tas", photos.toList(), 0L)

    @Test
    fun `laporan menolak lebih dari tiga foto`() {
        assertEquals(3, draft("a", "b", "c").photoUris.size)
        assertThrows(IllegalArgumentException::class.java) { draft("a", "b", "c", "d") }
    }

    @Test
    fun `foto pertama menjadi sampul`() = runTest {
        val repo = FakeReportRepository(emptyList())
        assertEquals("a", repo.getReport(repo.createReport(draft("a", "b")))?.coverPhoto)
        assertNull(repo.getReport(repo.createReport(draft()))?.coverPhoto)
    }
}
