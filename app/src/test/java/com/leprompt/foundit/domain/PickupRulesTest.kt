package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupRulesTest {
    private val form = PickupForm("Rani Pratiwi", "21523001", "Pak Budi")

    private fun precheck(
        officerPost: Building? = Building.POS_SATPAM, storedAt: Building? = Building.POS_SATPAM,
        status: FoundStatus = FoundStatus.DITEMUKAN, form: PickupForm = this.form,
    ) = PickupRules.precheck(officerPost, storedAt, status, form)

    private fun found(storedAt: Building?) = FoundReport(
        1, 1, "Pos", Category.KUNCI, Building.PARKIRAN, "Kunci", emptyList(), 0, 0, false,
        FoundStatus.DITEMUKAN, listOf("q"), storedAt = storedAt,
    )

    @Test
    fun `pos yang menyimpan barang boleh menyerahkan`() = assertNull(precheck())

    @Test
    fun `pos lain dan pengguna biasa tidak boleh menyerahkan`() {
        assertEquals(PickupResult.NotAllowed, precheck(officerPost = Building.MASJID))
        assertEquals(PickupResult.NotAllowed, precheck(officerPost = null))
    }

    @Test
    fun `barang yang disimpan penemu tidak diserahkan lewat pos`() {
        assertEquals(PickupResult.NotAllowed, precheck(storedAt = null))
        assertEquals(PickupResult.NotAllowed, precheck(officerPost = null, storedAt = null))
    }

    @Test
    fun `barang yang sudah diserahkan atau ditutup tidak bisa diproses lagi`() {
        assertEquals(PickupResult.AlreadyProcessed, precheck(status = FoundStatus.DIKEMBALIKAN))
        assertEquals(PickupResult.AlreadyProcessed, precheck(status = FoundStatus.DITUTUP))
    }

    @Test
    fun `identitas pengambil dan nama satpam wajib diisi`() {
        assertEquals(PickupResult.Incomplete, precheck(form = form.copy(receiverName = " ")))
        assertEquals(PickupResult.Incomplete, precheck(form = form.copy(receiverIdNumber = "")))
        assertEquals(PickupResult.Incomplete, precheck(form = form.copy(officerName = "")))
    }

    @Test
    fun `barang titipan tidak bisa diklaim`() {
        assertFalse(found(storedAt = Building.POS_SATPAM).isClaimable)
        assertTrue(found(storedAt = null).isClaimable)
        assertEquals(
            ClaimResult.NotAllowed,
            ClaimRules.precheck(isFinder = false, FoundStatus.DITEMUKAN, myStatus = null, attemptsUsed = 0, isStored = true),
        )
    }
}
