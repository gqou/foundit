package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportMatcherTest {
    private val now = 1_700_000_000_000L
    private val day = 86_400_000L

    private fun lost(
        id: Long = 1, userId: Long = 1, category: Category = Category.DOMPET,
        building: Building = Building.FTI, at: Long = now, status: LostStatus = LostStatus.DICARI,
    ) = LostReport(id, userId, "A", category, building, "x", null, at, at, false, status, null)

    private fun found(
        id: Long = 2, userId: Long = 2, category: Category = Category.DOMPET,
        building: Building = Building.FTI, at: Long = now, hidden: Boolean = false, linkedTo: Long? = null,
    ) = FoundReport(id, userId, "B", category, building, "y", null, at, at, hidden, FoundStatus.DITEMUKAN, listOf("q"), linkedTo)

    @Test
    fun `kategori dan gedung sama dalam 3 hari dianggap cocok`() {
        assertTrue(ReportMatcher.matches(lost(), found(at = now + 2 * day)))
        assertTrue(ReportMatcher.matches(lost(), found(at = now - 3 * day)))
    }

    @Test
    fun `lebih dari 3 hari tidak cocok`() {
        assertFalse(ReportMatcher.matches(lost(), found(at = now + 3 * day + 1)))
    }

    @Test
    fun `kategori atau gedung berbeda tidak cocok`() {
        assertFalse(ReportMatcher.matches(lost(), found(category = Category.KUNCI)))
        assertFalse(ReportMatcher.matches(lost(), found(building = Building.FBE)))
    }

    @Test
    fun `jenis sama, pemilik sama, tersembunyi, atau tidak aktif tidak cocok`() {
        assertFalse(ReportMatcher.matches(lost(), lost(id = 3, userId = 2)))
        assertFalse(ReportMatcher.matches(lost(userId = 2), found(userId = 2)))
        assertFalse(ReportMatcher.matches(lost(), found(hidden = true)))
        assertFalse(ReportMatcher.matches(lost(status = LostStatus.DIKEMBALIKAN), found()))
    }

    @Test
    fun `hasil diurutkan dari waktu terdekat`() {
        val target = lost()
        val far = found(id = 10, at = now + 2 * day)
        val near = found(id = 11, at = now + day / 4)
        val other = found(id = 12, category = Category.TAS)
        assertEquals(listOf(11L, 10L), ReportMatcher.findMatches(target, listOf(far, other, near)).map { it.id })
    }

    @Test
    fun `laporan yang terhubung langsung tetap cocok walau lokasi dan waktunya beda`() {
        val linked = found(id = 20, building = Building.PARKIRAN, at = now + 10 * day, linkedTo = 1)
        assertTrue(ReportMatcher.matches(lost(), linked))
        assertFalse(ReportMatcher.matches(lost(id = 5), linked))
        assertEquals(listOf(20L, 2L), ReportMatcher.findMatches(lost(), listOf(found(), linked)).map { it.id })
    }
}
