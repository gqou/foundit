package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.DateRange
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.FakeReportRepository
import com.leprompt.foundit.ui.screens.feed.FeedFilter
import com.leprompt.foundit.ui.screens.feed.FeedViewModel
import com.leprompt.foundit.ui.screens.feed.StatusFilter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Menguji filter feed memakai FakeReportRepository (implementasi #2 ReportRepository). */
class FeedFilterTest {
    private val now = System.currentTimeMillis()

    @Test
    fun `filter jenis, kategori, dan gedung diterapkan bersamaan`() = runTest {
        val all = FakeReportRepository(FakeReportRepository.sampleReports(now)).observeReports().first()
        val result = FeedViewModel.applyFilter(
            all,
            FeedFilter(type = ReportType.FOUND, categories = setOf(Category.DOMPET), building = Building.FTI),
            now,
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun `laporan selesai tidak tampil di feed aktif`() = runTest {
        val repo = FakeReportRepository(FakeReportRepository.sampleReports(now))
        repo.closeReport(3)
        val all = repo.observeReports().first()
        assertTrue(FeedViewModel.applyFilter(all, FeedFilter(), now).none { it.id == 3L })
        assertEquals(listOf(3L), FeedViewModel.applyFilter(all, FeedFilter(status = StatusFilter.RESOLVED), now).map { it.id })
    }

    @Test
    fun `filter tanggal dan kata kunci`() = runTest {
        val repo = FakeReportRepository(emptyList())
        repo.createReport(ReportDraft(1, ReportType.LOST, Category.TAS, Building.FBE, "Tas ransel hitam", null, now - 10 * 86_400_000L))
        repo.createReport(ReportDraft(1, ReportType.LOST, Category.TAS, Building.FBE, "Tas selempang", null, now))
        val all = repo.observeReports().first()
        assertEquals(1, FeedViewModel.applyFilter(all, FeedFilter(dateRange = DateRange.WEEK), now).size)
        assertEquals("Tas ransel hitam", FeedViewModel.applyFilter(all, FeedFilter(query = "ransel"), now).single().description)
    }
}
