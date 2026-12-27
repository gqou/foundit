package com.leprompt.foundit.data

import androidx.room.withTransaction
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.local.entity.ReportEntity
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.model.UserRole
import com.leprompt.foundit.data.remote.RemoteDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Mengisi Room dengan data awal dari [RemoteDataSource] saat aplikasi pertama kali dibuka. */
class DatabaseSeeder(
    private val db: FoundItDatabase,
    private val remote: RemoteDataSource,
) {
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (db.userDao().count() > 0) return@withContext
        val payload = runCatching { remote.fetchSeed() }.getOrElse { return@withContext }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L

        db.withTransaction {
            val idsByEmail = payload.users.associate { dto ->
                val role = UserRole.entries.firstOrNull { it.name == dto.role } ?: UserRole.USER
                dto.email to db.userDao().insert(
                    UserEntity(name = dto.name, email = dto.email, role = role, postLocation = dto.postLocation)
                )
            }
            val postsByEmail = payload.users.associate { it.email to it.postLocation }
            payload.reports.forEach { dto ->
                val ownerId = idsByEmail[dto.ownerEmail] ?: return@forEach
                val type = ReportType.entries.firstOrNull { it.name == dto.type } ?: return@forEach
                val occurredAt = now - dto.hoursAgo * hour
                db.reportDao().insertWithQuestions(
                    ReportEntity(
                        userId = ownerId,
                        type = type,
                        category = dto.category,
                        description = dto.description,
                        photoUri = null,
                        building = dto.building,
                        occurredAt = occurredAt,
                        createdAt = occurredAt + hour / 2,
                        status = dto.status,
                        resolvedAt = if (dto.status == "DIKEMBALIKAN") occurredAt + 2 * hour else null,
                        storedAt = postsByEmail[dto.ownerEmail].takeIf { type == ReportType.FOUND },
                    ),
                    dto.questions,
                )
            }
        }
    }
}
