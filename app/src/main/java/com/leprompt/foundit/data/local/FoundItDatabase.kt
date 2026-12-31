package com.leprompt.foundit.data.local

import com.leprompt.foundit.data.local.dao.NotificationDao
import com.leprompt.foundit.data.local.entity.NotificationEntity
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.leprompt.foundit.data.local.entity.PickupEntity
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.leprompt.foundit.data.local.dao.ClaimDao
import com.leprompt.foundit.data.local.dao.MessageDao
import com.leprompt.foundit.data.local.dao.ReportDao
import com.leprompt.foundit.data.local.dao.UserDao
import com.leprompt.foundit.data.local.entity.ClaimEntity
import com.leprompt.foundit.data.local.entity.HandoverEntity
import com.leprompt.foundit.data.local.entity.MessageEntity
import com.leprompt.foundit.data.local.entity.ModerationFlagEntity
import com.leprompt.foundit.data.local.entity.ReportEntity
import com.leprompt.foundit.data.local.entity.ReportPhotoEntity
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.local.entity.VerificationQuestionEntity
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

class Converters {
    @TypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun toList(value: String): List<String> =
        runCatching { Json.decodeFromString(ListSerializer(String.serializer()), value) }.getOrDefault(emptyList())
}

// Foto pindah dari kolom reports.photoUri ke tabel report_photos. Tabel reports dibuat ulang
// karena SQLite di Android lama belum mendukung DROP COLUMN.
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE reports_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, type TEXT NOT NULL,
                category TEXT NOT NULL, description TEXT NOT NULL, building TEXT NOT NULL,
                occurredAt INTEGER NOT NULL, createdAt INTEGER NOT NULL, status TEXT NOT NULL,
                isHidden INTEGER NOT NULL, linkedReportId INTEGER, resolvedAt INTEGER, storedAt TEXT,
                FOREIGN KEY(userId) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE)"""
        )
        db.execSQL(
            """INSERT INTO reports_new SELECT id, userId, type, category, description, building,
               occurredAt, createdAt, status, isHidden, linkedReportId, resolvedAt, storedAt FROM reports"""
        )
        db.execSQL(
            """CREATE TABLE report_photos (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, reportId INTEGER NOT NULL, uri TEXT NOT NULL,
                FOREIGN KEY(reportId) REFERENCES reports(id) ON UPDATE NO ACTION ON DELETE CASCADE)"""
        )
        db.execSQL("INSERT INTO report_photos (reportId, uri) SELECT id, photoUri FROM reports WHERE photoUri IS NOT NULL")
        db.execSQL("DROP TABLE reports")
        db.execSQL("ALTER TABLE reports_new RENAME TO reports")
        db.execSQL("CREATE INDEX index_reports_userId ON reports (userId)")
        db.execSQL("CREATE INDEX index_reports_type ON reports (type)")
        db.execSQL("CREATE INDEX index_reports_status ON reports (status)")
        db.execSQL("CREATE INDEX index_report_photos_reportId ON report_photos (reportId)")
    }
}

@Database(
    entities = [
        UserEntity::class,
        ReportEntity::class,
        ReportPhotoEntity::class,
        VerificationQuestionEntity::class,
        ClaimEntity::class,
        MessageEntity::class,
        HandoverEntity::class,
        ModerationFlagEntity::class,
        PickupEntity::class,
        NotificationEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class FoundItDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun reportDao(): ReportDao
    abstract fun claimDao(): ClaimDao
    abstract fun messageDao(): MessageDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var instance: FoundItDatabase? = null

        fun get(context: Context): FoundItDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext, FoundItDatabase::class.java, "foundit.db",
                ).addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
