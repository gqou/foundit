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
    ) = LostReport(id, userId, "A", category, building, "x", emptyList(), at, at, false, status, null)

    private fun found(
        id: Long = 2, userId: Long = 2, category: Category = Category.DOMPET,
        building: Building = Building.FTI, at: Long = now, hidden: Boolean = false, linkedTo: Long? = null,
        storedAt: Building? = null,
    ) = FoundReport(id, userId, "B", category, building, "y", emptyList(), at, at, hidden, FoundStatus.DITEMUKAN, listOf("q"), linkedTo, storedAt)

    @Test
    fun `kategori sama dalam 3 hari dianggap cocok`() {
        assertTrue(ReportMatcher.matches(lost(), found(at = now + 2 * day)))
        assertTrue(ReportMatcher.matches(lost(), found(at = now - 3 * day)))
    }

    @Test
    fun `lebih dari 3 hari tidak cocok`() {
        assertFalse(ReportMatcher.matches(lost(), found(at = now + 3 * day + 1)))
    }

    @Test
    fun `kategori berbeda tidak cocok`() =
        assertFalse(ReportMatcher.matches(lost(), found(category = Category.KUNCI)))

    @Test
    fun `lokasi berbeda tetap cocok tetapi urutannya di bawah lokasi sama`() {
        val elsewhere = found(id = 10, building = Building.KANTIN, at = now)
        val sameSpot = found(id = 11, at = now + 2 * day)
        assertTrue(ReportMatcher.matches(lost(), elsewhere))
        assertEquals(listOf(11L, 10L), ReportMatcher.findMatches(lost(), listOf(elsewhere, sameSpot)).map { it.id })
    }

    @Test
    fun `yang dikabari selalu pemilik barang hilang, bukan pembuat laporan temuan`() {
        val owners = listOf(lost(id = 1, userId = 1), lost(id = 3, userId = 1), lost(id = 4, userId = 7))
        assertEquals(listOf(1L, 7L), MatchNotices.plan(found(), owners).map { it.recipientId })

        val single = MatchNotices.plan(lost(), listOf(found(id = 8), found(id = 9))).single()
        assertEquals(1L, single.recipientId)
        assertEquals(8L, single.foundReportId)
        assertTrue(MatchNotices.plan(lost(), emptyList()).isEmpty())
    }

    @Test
    fun `isi kabar dibedakan menurut lokasi, laporan terhubung, dan titipan`() {
        fun title(f: FoundReport) = MatchNotices.plan(f, listOf(lost())).single().title
        assertEquals("Mungkin ini barangmu", title(found()))
        assertEquals("Ada barang serupa di lokasi lain", title(found(building = Building.KANTIN)))
        assertEquals("Ada yang menemukan barangmu", title(found(building = Building.KANTIN, linkedTo = 1)))
        val body = MatchNotices.plan(found(storedAt = Building.POS_SATPAM), listOf(lost())).single().body
        assertTrue(body.contains("dititipkan di ${Building.POS_SATPAM.label}"))
    }

    @Test
    fun `pengingat menutup laporan mengikuti jalur pengembalian`() {
        val mine = lost(id = 1, userId = 1)
        val others = lost(id = 4, userId = 7)
        val old = lost(id = 5, userId = 1, at = now - 30 * day)
        val closed = lost(id = 6, userId = 1, status = LostStatus.DITUTUP)
        val all = listOf(mine, others, old, closed)
        fun ids(f: FoundReport, owner: Long?) = ReportMatcher.closeCandidates(f, all, owner).map { it.id }

        assertEquals("penerima diketahui", listOf(1L, 5L), ids(found(), 1))
        assertEquals("titipan, penerima tidak diketahui", listOf(1L, 4L), ids(found(storedAt = Building.POS_SATPAM), null))
        assertEquals("terhubung langsung", listOf(4L), ids(found(linkedTo = 4), null))
        assertEquals("yang terhubung sudah tertutup", emptyList<Long>(), ids(found(linkedTo = 6), 1))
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
