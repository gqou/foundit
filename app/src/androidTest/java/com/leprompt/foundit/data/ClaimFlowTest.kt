package com.leprompt.foundit.data

import com.leprompt.foundit.data.repository.toModel
import com.leprompt.foundit.data.model.CloseReason
import com.leprompt.foundit.data.model.NotificationType
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import com.leprompt.foundit.data.model.UserRole
import com.leprompt.foundit.data.repository.LocalNotificationRepository
import com.leprompt.foundit.data.repository.NotificationDraft
import org.junit.Assert.assertNull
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

class ClaimFlowTest {
    private lateinit var db: FoundItDatabase
    private lateinit var reports: LocalReportRepository
    private lateinit var claims: LocalClaimRepository
    private var finder = 0L
    private var owner = 0L
    private var other = 0L
    private var post = 0L
    private val form = PickupForm("Pemilik", "21523001", "Pak Budi")

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, FoundItDatabase::class.java,
        ).build()
        reports = LocalReportRepository(db.reportDao(), db.userDao())
        claims = LocalClaimRepository(db)
        finder = db.userDao().insert(UserEntity(name = "Penemu", email = "a@uii.ac.id"))
        owner = db.userDao().insert(UserEntity(name = "Pemilik", email = "b@uii.ac.id"))
        other = db.userDao().insert(UserEntity(name = "Lain", email = "c@uii.ac.id"))
        post = db.userDao().insert(
            UserEntity(name = "Pos", email = "p@uii.ac.id", role = UserRole.PETUGAS, postLocation = Building.POS_SATPAM.name)
        )
    }

    @After
    fun tearDown() = db.close()

    private suspend fun report(userId: Long, type: ReportType, building: Building, linked: Long? = null) = reports.createReport(
        ReportDraft(userId, type, Category.KUNCI, building, "Kunci", emptyList(), 0L, if (type == ReportType.FOUND) listOf("Q") else emptyList(), linked)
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
        assertTrue(reports.closeReport(found, CloseReason.MOVED_TO_POST))
        assertEquals(ClaimStatus.DITOLAK, attempt(found, owner).status)
        assertEquals(CloseReason.MOVED_TO_POST.claimMessage, attempt(found, owner).rejectReason)
        assertFalse(claims.approve(claim, finder))
    }

    @Test
    fun pembatalanMengembalikanJatahPengajuan() = runBlocking {
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        repeat(2) { claims.reject(submit(found, owner), finder, "Tidak sesuai") }
        val third = submit(found, owner)
        assertTrue(claims.approve(third, finder))
        assertFalse("serah terima berjalan harus dibatalkan dulu", reports.closeReport(found))
        assertTrue(claims.cancelHandover(third, finder))
        assertEquals(1, attempt(found, owner).attemptsLeft)
        assertEquals(third, submit(found, owner))
    }

    @Test
    fun laporanHilangLainTidakIkutTertutup() = runBlocking {
        val unrelated = report(owner, ReportType.LOST, Building.MASJID)
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        val claim = submit(found, owner)
        claims.approve(claim, finder)
        claims.confirmHandover(claim, finder)
        assertTrue(claims.confirmHandover(claim, owner))
        assertEquals(LostStatus.DICARI, (reports.getReport(unrelated) as LostReport).status)
    }

    @Test
    fun barangTitipanDiserahkanOlehPosnya() = runBlocking {
        val stored = report(post, ReportType.FOUND, Building.PARKIRAN)
        assertEquals(Building.POS_SATPAM, (reports.getReport(stored) as FoundReport).storedAt)
        assertEquals(ClaimResult.NotAllowed, claims.submitClaim(stored, owner, listOf("x")))
        assertEquals(PickupResult.NotAllowed, reports.handOverStored(stored, finder, form))
        assertEquals(PickupResult.Incomplete, reports.handOverStored(stored, post, form.copy(receiverName = "")))
        assertEquals(FoundStatus.DITEMUKAN, status(stored))

        assertEquals(PickupResult.Success, reports.handOverStored(stored, post, form))
        assertEquals(FoundStatus.DIKEMBALIKAN, status(stored))
        assertEquals(PickupResult.AlreadyProcessed, reports.handOverStored(stored, post, form))

        suspend fun seenBy(id: Long) = reports.observePickup(stored, db.userDao().getById(id)!!.toModel()).first()
        assertEquals("Pemilik", seenBy(post)?.receiverName)
        assertNull(seenBy(owner))

        db.reportDao().clearExpiredReceivers(System.currentTimeMillis() + 1)
        assertNull(seenBy(post)?.receiverIdNumber)
        assertEquals("Pak Budi", seenBy(post)?.officerName)
    }

    @Test
    fun akunPosTidakBisaMengklaim() = runBlocking {
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        assertEquals(ClaimResult.NotAllowed, claims.submitClaim(found, post, listOf("x")))
    }

    @Test
    fun notifikasiTersimpanPerPenerima() = runBlocking {
        val inbox = LocalNotificationRepository(db.notificationDao())
        inbox.add(NotificationDraft(owner, NotificationType.MATCH, "A", "a", reportId = 1))
        inbox.add(NotificationDraft(owner, NotificationType.CLAIM, "B", "b", reportId = 2, claimId = 9))
        assertEquals(2, inbox.observeUnreadCount(owner).first())
        assertEquals(0, inbox.observe(finder).first().size)

        inbox.markReportRead(owner, 1)
        assertEquals(1, inbox.observeUnreadCount(owner).first())
        assertTrue(inbox.hasClaimNoticeSince(9, NotificationType.CLAIM, since = 0))
        assertFalse(inbox.hasClaimNoticeSince(9, NotificationType.HANDOVER_REMINDER, since = 0))
        inbox.markAllRead(owner)
        assertEquals(0, inbox.observeUnreadCount(owner).first())
    }

    @Test
    fun editLaporanTerkunciSetelahAdaKlaim() = runBlocking {
        val lost = report(owner, ReportType.LOST, Building.MASJID)
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN, linked = lost)
        val edit = ReportDraft(finder, ReportType.FOUND, Category.TAS, Building.FBE, " Tas biru ", listOf("b", "a"), 7L, listOf("Isinya?", " "))

        assertFalse("bukan pemilik", reports.updateReport(found, edit.copy(userId = owner)))
        assertTrue(reports.updateReport(found, edit))
        val updated = reports.getReport(found) as FoundReport
        assertEquals("Tas biru", updated.description)
        assertEquals(Category.TAS, updated.category)
        assertEquals(Building.FBE, updated.building)
        assertEquals(7L, updated.occurredAt)
        assertEquals(listOf("b", "a"), updated.photoUris)
        assertEquals(listOf("Isinya?"), updated.questions)
        assertEquals(lost, updated.linkedReportId)

        claims.reject(submit(found, owner), finder, "Tidak sesuai")
        assertFalse("sudah pernah diklaim", reports.updateReport(found, edit.copy(description = "Lain")))
        assertEquals("Tas biru", reports.getReport(found)?.description)

        reports.closeReport(lost)
        assertFalse("sudah ditutup", reports.updateReport(lost, edit.copy(userId = owner, type = ReportType.LOST)))
    }

    @Test
    fun kabarKecocokanDikenaliPerPenerima() = runBlocking {
        val inbox = LocalNotificationRepository(db.notificationDao())
        inbox.add(NotificationDraft(owner, NotificationType.MATCH, "A", "a", reportId = 1))
        assertTrue(inbox.hasMatchNotice(owner, 1))
        assertFalse(inbox.hasMatchNotice(owner, 2))
        assertFalse(inbox.hasMatchNotice(finder, 1))
    }

    @Test
    fun pesanBeruntunCukupSatuKabar() = runBlocking {
        val notifications = LocalNotificationRepository(db.notificationDao())
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        val claim = submit(found, owner)
        val draft = NotificationDraft(owner, NotificationType.CHAT, "Pesan baru", "x", found, claim)
        val first = notifications.add(draft)
        assertEquals(first, notifications.add(draft))

        notifications.markReportRead(owner, found)
        assertEquals("membuka laporan tidak berarti chat sudah dibaca", 1, notifications.observeUnreadCount(owner).first())
        notifications.markChatRead(owner, claim)
        assertEquals(0, notifications.observeUnreadCount(owner).first())
        assertTrue(notifications.add(draft) != first)
    }

    @Test
    fun hasilKlaimTercatatUntukSemuaPengklaim() = runBlocking {
        val found = report(finder, ReportType.FOUND, Building.PARKIRAN)
        val mine = submit(found, owner)
        submit(found, other)
        assertTrue(db.claimDao().getDecided(found).isEmpty())
        assertTrue(claims.approve(mine, finder))
        assertEquals(
            mapOf(owner to ClaimStatus.DISETUJUI, other to ClaimStatus.DITOLAK),
            db.claimDao().getDecided(found).associate { it.claimantId to it.status },
        )
    }
}
