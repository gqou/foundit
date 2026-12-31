package com.leprompt.foundit.data

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.leprompt.foundit.PhotoStore
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.remote.MockRemoteDataSource
import com.leprompt.foundit.data.local.MIGRATION_3_4
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.Building
import com.leprompt.foundit.data.model.Category
import com.leprompt.foundit.data.model.LostStatus
import com.leprompt.foundit.data.model.ReportDraft
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.repository.LocalReportRepository
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PhotoStorageTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    @After
    fun hapusDatabaseUji() {
        context.deleteDatabase(DB_NAME)
    }

    @Test
    fun migrasi3Ke4MenjagaLaporanFotoDanKlaim() = runBlocking {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DB_NAME).apply { parentFile?.mkdirs() }, null).use { old ->
            SCHEMA_V3.forEach(old::execSQL)
            old.execSQL("INSERT INTO users VALUES (1, 'Rani', 'r@uii.ac.id', 'USER', 0, NULL)")
            old.execSQL("INSERT INTO reports VALUES (7, 1, 'FOUND', 'KUNCI', 'Kunci', 'file:///a.jpg', 'MASJID', 1, 2, 'DITEMUKAN', 0, NULL, NULL, NULL)")
            old.execSQL("INSERT INTO reports VALUES (8, 1, 'LOST', 'TAS', 'Tas', NULL, 'MASJID', 1, 2, 'DICARI', 0, 7, NULL, NULL)")
            old.execSQL("INSERT INTO verification_questions VALUES (1, 7, 'Warnanya apa?')")
            old.execSQL("INSERT INTO claims VALUES (1, 7, 1, '[]', 'MENUNGGU', 1, NULL, 1, 1)")
            old.version = 3
        }
        val db = Room.databaseBuilder(context, FoundItDatabase::class.java, DB_NAME).addMigrations(MIGRATION_3_4).build()
        try {
            val reports = LocalReportRepository(db.reportDao(), db.userDao())
            assertEquals(listOf("file:///a.jpg"), reports.getReport(7)?.photoUris)
            assertEquals(emptyList<String>(), reports.getReport(8)?.photoUris)
            assertEquals("Warnanya apa?", db.reportDao().getById(7)?.questions)
            assertEquals(1, db.claimDao().getPending(7).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun urutanFotoTersimpanDanSemuaDibersihkanSetelahRetensi() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, FoundItDatabase::class.java).build()
        try {
            val reports = LocalReportRepository(db.reportDao(), db.userDao())
            val user = db.userDao().insert(UserEntity(name = "Rani", email = "r@uii.ac.id"))
            suspend fun report(vararg photos: String) =
                reports.createReport(ReportDraft(user, ReportType.LOST, Category.TAS, Building.MASJID, "Tas", photos.toList(), 0L))

            val done = report("c", "a", "b")
            val active = report("x")
            assertEquals(listOf("c", "a", "b"), reports.getReport(done)?.photoUris)

            db.reportDao().updateStatus(done, LostStatus.DIKEMBALIKAN.name, resolvedAt = 100)
            assertEquals(setOf("a", "b", "c"), db.reportDao().expiredPhotos(before = 200).toSet())
            db.reportDao().clearExpiredPhotos(before = 200)
            assertEquals(emptyList<String>(), reports.getReport(done)?.photoUris)
            assertEquals(listOf("x"), reports.getReport(active)?.photoUris)
        } finally {
            db.close()
        }
    }

    @Test
    fun hanyaFotoLamaYangTidakTerpakaiDihapus() {
        val root = File(context.cacheDir, "photo-test").apply { deleteRecursively(); mkdirs() }
        try {
            val store = PhotoStore(object : ContextWrapper(context) { override fun getFilesDir() = root })
            fun photo(name: String, modified: Long) =
                File(root, "photos/$name").apply { parentFile?.mkdirs(); writeText("x"); setLastModified(modified) }
            val used = photo("used.jpg", 1_000)
            val abandoned = photo("abandoned.jpg", 1_000)
            val recent = photo("recent.jpg", 90_000)

            store.deleteUnused(listOf("file://${used.path}"), before = 50_000)
            assertEquals(listOf(true, false, true), listOf(used, abandoned, recent).map { it.exists() })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun dataDemoMemuatFotoDanDicocokkan() = runBlocking {
        val root = File(context.cacheDir, "seed-test").apply { deleteRecursively(); mkdirs() }
        val db = Room.inMemoryDatabaseBuilder(context, FoundItDatabase::class.java).build()
        try {
            val store = PhotoStore(object : ContextWrapper(context) { override fun getFilesDir() = root })
            val lostIds = mutableListOf<Long>()
            DatabaseSeeder(db, MockRemoteDataSource(context), store) { lostIds += it }.seedIfEmpty()
            val reports = LocalReportRepository(db.reportDao(), db.userDao())
            val matched = lostIds.filter { reports.findMatches(it).isNotEmpty() }.map { reports.getReport(it)?.category }
            assertEquals(setOf(Category.DOMPET, Category.KUNCI), matched.toSet())
            val photos = db.reportDao().allPhotos()
            assertEquals(8, photos.size)
            assertEquals(8, File(root, "photos").listFiles().orEmpty().count { it.length() > 0 })
        } finally {
            db.close()
            root.deleteRecursively()
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"

        val SCHEMA_V3 = listOf(
            """CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `email` TEXT NOT NULL, `role` TEXT NOT NULL, `isBlocked` INTEGER NOT NULL, `postLocation` TEXT)""",
            """CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)""",
            """CREATE TABLE IF NOT EXISTS `reports` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `type` TEXT NOT NULL, `category` TEXT NOT NULL, `description` TEXT NOT NULL, `photoUri` TEXT, `building` TEXT NOT NULL, `occurredAt` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `status` TEXT NOT NULL, `isHidden` INTEGER NOT NULL, `linkedReportId` INTEGER, `resolvedAt` INTEGER, `storedAt` TEXT, FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_reports_userId` ON `reports` (`userId`)""",
            """CREATE INDEX IF NOT EXISTS `index_reports_type` ON `reports` (`type`)""",
            """CREATE INDEX IF NOT EXISTS `index_reports_status` ON `reports` (`status`)""",
            """CREATE TABLE IF NOT EXISTS `verification_questions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `reportId` INTEGER NOT NULL, `question` TEXT NOT NULL, FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_verification_questions_reportId` ON `verification_questions` (`reportId`)""",
            """CREATE TABLE IF NOT EXISTS `claims` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `reportId` INTEGER NOT NULL, `claimantId` INTEGER NOT NULL, `answers` TEXT NOT NULL, `status` TEXT NOT NULL, `attemptCount` INTEGER NOT NULL, `rejectReason` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_claims_reportId` ON `claims` (`reportId`)""",
            """CREATE INDEX IF NOT EXISTS `index_claims_claimantId` ON `claims` (`claimantId`)""",
            """CREATE TABLE IF NOT EXISTS `messages` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `claimId` INTEGER NOT NULL, `senderId` INTEGER NOT NULL, `body` TEXT NOT NULL, `sentAt` INTEGER NOT NULL, FOREIGN KEY(`claimId`) REFERENCES `claims`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_messages_claimId` ON `messages` (`claimId`)""",
            """CREATE TABLE IF NOT EXISTS `handovers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `claimId` INTEGER NOT NULL, `officerId` TEXT, `ownerConfirmed` INTEGER NOT NULL, `finderConfirmed` INTEGER NOT NULL, `completedAt` INTEGER, FOREIGN KEY(`claimId`) REFERENCES `claims`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE UNIQUE INDEX IF NOT EXISTS `index_handovers_claimId` ON `handovers` (`claimId`)""",
            """CREATE TABLE IF NOT EXISTS `moderation_flags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `reportId` INTEGER NOT NULL, `reporterId` INTEGER NOT NULL, `reason` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_moderation_flags_reportId` ON `moderation_flags` (`reportId`)""",
            """CREATE TABLE IF NOT EXISTS `pickups` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `reportId` INTEGER NOT NULL, `officerId` INTEGER NOT NULL, `officerName` TEXT NOT NULL, `receiverName` TEXT, `receiverIdNumber` TEXT, `pickedUpAt` INTEGER NOT NULL, FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE UNIQUE INDEX IF NOT EXISTS `index_pickups_reportId` ON `pickups` (`reportId`)""",
            """CREATE TABLE IF NOT EXISTS `notifications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `type` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `reportId` INTEGER NOT NULL, `claimId` INTEGER, `createdAt` INTEGER NOT NULL, `isRead` INTEGER NOT NULL, FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""",
            """CREATE INDEX IF NOT EXISTS `index_notifications_userId` ON `notifications` (`userId`)""",
            """CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)""",
            """INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'e8d814b5b4dd132c243ff9f28fe48da2')""",
        )
    }
}
