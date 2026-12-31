package com.leprompt.foundit.data

import androidx.room.withTransaction
import com.leprompt.foundit.PhotoStore
import com.leprompt.foundit.data.local.FoundItDatabase
import com.leprompt.foundit.data.local.entity.ReportEntity
import com.leprompt.foundit.data.local.entity.UserEntity
import com.leprompt.foundit.data.model.ReportType
import com.leprompt.foundit.data.model.UserRole
import com.leprompt.foundit.data.remote.RemoteDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DatabaseSeeder(
    private val db: FoundItDatabase,
    private val remote: RemoteDataSource,
    private val photoStore: PhotoStore,
    private val onLostReportSeeded: (Long) -> Unit = {},
) {
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (db.userDao().count() > 0) return@withContext
        val payload = runCatching { remote.fetchSeed() }.getOrElse { return@withContext }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val photos = payload.reports.associateWith { dto -> dto.photos.mapNotNull { photoStore.importSeedPhoto(it) } }

        val lostIds = db.withTransaction {
            val idsByEmail = payload.users.associate { dto ->
                val role = UserRole.entries.firstOrNull { it.name == dto.role } ?: UserRole.USER
                dto.email to db.userDao().insert(
                    UserEntity(name = dto.name, email = dto.email, role = role, postLocation = dto.postLocation)
                )
            }
            val postsByEmail = payload.users.associate { it.email to it.postLocation }
            payload.reports.mapNotNull { dto ->
                val ownerId = idsByEmail[dto.ownerEmail] ?: return@mapNotNull null
                val type = ReportType.entries.firstOrNull { it.name == dto.type } ?: return@mapNotNull null
                val occurredAt = now - dto.hoursAgo * hour
                val id = db.reportDao().insertWithDetails(
                    ReportEntity(
                        userId = ownerId,
                        type = type,
                        category = dto.category,
                        description = dto.description,
                        building = dto.building,
                        occurredAt = occurredAt,
                        createdAt = occurredAt + hour / 2,
                        status = dto.status,
                        resolvedAt = if (dto.status == "DIKEMBALIKAN") occurredAt + 2 * hour else null,
                        storedAt = postsByEmail[dto.ownerEmail].takeIf { type == ReportType.FOUND },
                    ),
                    dto.questions,
                    photos[dto].orEmpty(),
                )
                id.takeIf { type == ReportType.LOST }
            }
        }
        // Cukup dari sisi laporan hilang, supaya pasangan yang sama tidak dikabari dua kali.
        lostIds.forEach(onLostReportSeeded)
    }
}
