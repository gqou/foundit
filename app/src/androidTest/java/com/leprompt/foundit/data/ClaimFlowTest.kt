package com.leprompt.foundit.data

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.FoundStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.LocalClaimRepository
import com.leprompt.foundit.data.repository.LocalReportRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Alur klaim dengan Room sungguhan di memori: ajukan, nilai, batal, dan selesai. */
class ClaimFlowTest {
    private lateinit var db: FoundItDatabase
    private lateinit var reports: LocalReportRepository
    private lateinit var claims: LocalClaimRepository
    private var finder = 0L
    private var owner = 0L
    private var other = 0L

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, FoundItDatabase::class.java,
        ).build()
        reports = LocalReportRepository(db.reportDao())
        claims = LocalClaimRepository(db)
        finder = db.userDao().insert(UserEntity(name = "Penemu", email = "a@uii.ac.id"))
        owner = db.userDao().insert(UserEntity(name = "Pemilik", email = "b@uii.ac.id"))
        other = db.userDao().insert(UserEntity(name = "Lain", email = "c@uii.ac.id"))
    }

    @After
    fun tearDown() = db.close()

    private suspend fun report(userId: Long, type: ReportType, building: Building, linked: Long? = null) = reports.createReport(
        ReportDraft(userId, type, Category.KUNCI, building, "Kunci", null, 0L, if (type == ReportType.FOUND) listOf("Q") else emptyList(), linked)
    )
    private suspend fun submit(id: Long, user: Long) = (claims.submitClaim(id, user, listOf("x")) as ClaimResult.Success).claimId
    private suspend fun attempt(id: Long, user: Long) = claims.observeAttempt(id, user).first()!!
    private suspend fun status(id: Long) = (reports.getReport(id) as FoundReport).status

    @Test
    fun setujuBatalLaluSelesai() = runBlocking {
        val lost = report(owner, ReportType.LOST, Building.MASJID)
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN, linked = lost)
        assertEquals(listOf(lost), reports.findMatches(found).map { it.id })

        val mine = submit(found, owner)
        val theirs = submit(found, other)
        assertEquals(FoundStatus.DITEMUKAN, status(found))
        assertFalse(claims.approve(theirs, owner))

        assertTrue(claims.approve(theirs, finder))
        assertEquals(FoundStatus.DALAM_KLAIM, status(found))
        assertEquals(ClaimStatus.DITOLAK, attempt(found, owner).status)
        assertEquals(3, attempt(found, owner).attemptsLeft)

        assertTrue(claims.cancelHandover(theirs, finder))
        assertEquals(FoundStatus.DITEMUKAN, status(found))

        assertEquals(mine, submit(found, owner))
        assertTrue(claims.approve(mine, finder))
        assertFalse(claims.confirmHandover(mine, finder))
        assertTrue(claims.confirmHandover(mine, owner))
        assertEquals(FoundStatus.DIKEMBALIKAN, status(found))
        assertEquals(LostStatus.DIKEMBALIKAN, (reports.getReport(lost) as LostReport).status)
    }

    @Test
    fun pengajuanKeempatDitolak() = runBlocking {
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        repeat(3) { assertTrue(claims.reject(submit(found, owner), finder, "Tidak sesuai")) }
        assertEquals("Tidak sesuai", attempt(found, owner).rejectReason)
        assertEquals(ClaimResult.LimitReached, claims.submitClaim(found, owner, listOf("x")))
    }

    @Test
    fun menutupLaporanMenolakKlaimYangMenunggu() = runBlocking {
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        val claim = submit(found, owner)
        reports.closeReport(found)
        assertEquals(ClaimStatus.DITOLAK, attempt(found, owner).status)
        assertFalse(claims.approve(claim, finder))
    }
}
