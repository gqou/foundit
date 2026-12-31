package com.leprompt.foundit.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SeedUserDto(
    val name: String,
    val email: String,
    val role: String = "USER",
    val postLocation: String? = null,
)

@Serializable
data class SeedReportDto(
    val ownerEmail: String,
    val type: String,
    val category: String,
    val building: String,
    val description: String,
    val hoursAgo: Int,
    val status: String,
    val questions: List<String> = emptyList(),
    val photos: List<String> = emptyList(),
)

@Serializable
data class SeedPayload(
    val users: List<SeedUserDto>,
    val reports: List<SeedReportDto>,
)

interface RemoteDataSource {
    suspend fun fetchSeed(): SeedPayload
}

class MockRemoteDataSource(private val context: Context) : RemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun fetchSeed(): SeedPayload = withContext(Dispatchers.IO) {
        val text = context.assets.open("seed_reports.json").bufferedReader().use { it.readText() }
        json.decodeFromString(SeedPayload.serializer(), text)
    }
}
