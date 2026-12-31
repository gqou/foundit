package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.Handover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimProgressTest {
    private fun claim(status: ClaimStatus, owner: Boolean = false, finder: Boolean = false) = Claim(
        1, 1, "Kunci", Category.KUNCI, 2, 3, "Bima", emptyList(), null, status, 1, null, 0,
        if (status == ClaimStatus.DISETUJUI) Handover(1, 1, null, owner, finder, null) else null,
    )

    @Test
    fun `tahap mengikuti status klaim`() {
        assertEquals(ClaimStep.WAITING, ClaimProgress.currentStep(ClaimStatus.MENUNGGU, false))
        assertEquals(ClaimStep.HANDOVER, ClaimProgress.currentStep(ClaimStatus.DISETUJUI, false))
        assertEquals(ClaimStep.DONE, ClaimProgress.currentStep(ClaimStatus.DISETUJUI, true))
        assertNull(ClaimProgress.currentStep(ClaimStatus.DITOLAK, false))
        assertNull("barang kembali ke orang lain", ClaimProgress.currentStep(ClaimStatus.DITOLAK, true))
    }

    @Test
    fun `petunjuk membedakan siapa yang belum konfirmasi`() {
        val finderDone = claim(ClaimStatus.DISETUJUI, finder = true)
        assertTrue(ClaimProgress.nextAction(finderDone, asFinder = true)!!.startsWith("Kamu sudah konfirmasi. Menunggu pemilik"))
        assertTrue(ClaimProgress.nextAction(finderDone, asFinder = false)!!.startsWith("Penemu sudah konfirmasi"))
        val ownerDone = claim(ClaimStatus.DISETUJUI, owner = true)
        assertTrue(ClaimProgress.nextAction(ownerDone, asFinder = true)!!.startsWith("Pemilik sudah konfirmasi"))
        assertNull(ClaimProgress.nextAction(claim(ClaimStatus.DITOLAK), asFinder = false))
    }

    @Test
    fun `kabar hasil klaim membedakan ditolak dan dibatalkan`() {
        assertNull(ClaimNotices.result(ClaimStatus.MENUNGGU, "Kunci", null))
        assertEquals("Klaimmu disetujui", ClaimNotices.result(ClaimStatus.DISETUJUI, "Kunci", null)?.title)
        assertTrue(ClaimNotices.result(ClaimStatus.DITOLAK, "Kunci", "Salah warna")!!.body.endsWith("Salah warna"))
        assertEquals(
            "Serah terima dibatalkan",
            ClaimNotices.result(ClaimStatus.DITOLAK, "Kunci", ClaimRules.CANCELLED_REASON)?.title,
        )
    }
}
