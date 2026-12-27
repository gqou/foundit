package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimRulesTest {

    private fun precheck(
        isFinder: Boolean = false, foundStatus: FoundStatus = FoundStatus.DITEMUKAN,
        myStatus: ClaimStatus? = null, attemptsUsed: Int = 0,
    ) = ClaimRules.precheck(isFinder, foundStatus, myStatus, attemptsUsed)

    @Test
    fun `pengajuan pertama diizinkan`() = assertNull(precheck())

    @Test
    fun `setelah ditolak boleh mengajukan lagi sampai 3 kali`() {
        assertNull(precheck(myStatus = ClaimStatus.DITOLAK, attemptsUsed = 2))
        assertEquals(ClaimResult.LimitReached, precheck(myStatus = ClaimStatus.DITOLAK, attemptsUsed = 3))
    }

    @Test
    fun `penemu tidak boleh mengklaim barangnya sendiri`() =
        assertEquals(ClaimResult.NotAllowed, precheck(isFinder = true))

    @Test
    fun `klaim yang masih menunggu tidak bisa diajukan dua kali`() =
        assertEquals(ClaimResult.AlreadySubmitted, precheck(myStatus = ClaimStatus.MENUNGGU, attemptsUsed = 1))

    @Test
    fun `barang yang sudah punya klaim disetujui atau sudah selesai tidak bisa diklaim`() {
        assertEquals(ClaimResult.AlreadyClaimed, precheck(foundStatus = FoundStatus.DALAM_KLAIM))
        assertEquals(ClaimResult.NotAllowed, precheck(foundStatus = FoundStatus.DIKEMBALIKAN))
        assertEquals(ClaimResult.NotAllowed, precheck(foundStatus = FoundStatus.DITUTUP))
    }

    @Test
    fun `menyetujui satu klaim menolak klaim lainnya tanpa mengurangi jatah`() {
        val pending = listOf(
            ClaimDecision(1, ClaimStatus.MENUNGGU, 2),
            ClaimDecision(2, ClaimStatus.MENUNGGU, 3),
        )
        assertEquals(
            listOf(
                ClaimDecision(1, ClaimStatus.DISETUJUI, 2),
                ClaimDecision(2, ClaimStatus.DITOLAK, 2, ClaimRules.OTHER_APPROVED_REASON),
            ),
            ClaimRules.approve(pending, approvedId = 1),
        )
    }

    @Test
    fun `serah terima hanya bisa dibatalkan penemu sebelum pemilik menerima barang`() {
        assertTrue(ClaimRules.canCancelHandover(true, ClaimStatus.DISETUJUI, ownerConfirmed = false))
        assertFalse(ClaimRules.canCancelHandover(false, ClaimStatus.DISETUJUI, ownerConfirmed = false))
        assertFalse(ClaimRules.canCancelHandover(true, ClaimStatus.DISETUJUI, ownerConfirmed = true))
        assertFalse(ClaimRules.canCancelHandover(true, ClaimStatus.MENUNGGU, ownerConfirmed = false))
    }
}
