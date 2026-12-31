package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportDetailsTest {
    private fun report(description: String) = LostReport(
        id = 1, userId = 1, ownerName = "Rani", category = Category.DOMPET, building = Building.entries.first(),
        description = description, photoUris = emptyList(), occurredAt = 0, createdAt = 0, isHidden = false,
        status = LostStatus.DICARI, linkedReportId = null,
    )

    @Test
    fun `kalimat pertama yang sudah jadi judul tidak diulang`() {
        assertEquals("Hilang setelah kelas.", report("Dompet cokelat. Hilang setelah kelas.").details)
        assertEquals("Hilang di parkiran", report("Dompet cokelat\nHilang di parkiran").details)
    }

    @Test
    fun `kosong jika deskripsi hanya berisi judul`() {
        assertNull(report("Dompet cokelat").details)
        assertNull(report("Dompet cokelat.").details)
        assertNull(report(" ").details)
    }

    @Test
    fun `deskripsi tetap utuh jika judulnya terpotong`() {
        val long = "Dompet kulit cokelat tua merek lokal dengan banyak kartu di dalam dan resleting rusak"
        assertEquals(long, report(long).details)
    }
}
