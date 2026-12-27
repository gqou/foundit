package com.leprompt.foundit.data.local

import com.leprompt.foundit.data.local.dao.NotificationDao
import com.leprompt.foundit.data.local.entity.NotificationEntity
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

@Database(
    entities = [
        UserEntity::class,
        ReportEntity::class,
        VerificationQuestionEntity::class,
        ClaimEntity::class,
        MessageEntity::class,
        HandoverEntity::class,
        ModerationFlagEntity::class,
        PickupEntity::class,
        NotificationEntity::class,
    ],
    version = 3,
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
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
