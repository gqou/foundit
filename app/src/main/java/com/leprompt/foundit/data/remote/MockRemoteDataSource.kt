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
    /** Nama Building, hanya untuk akun Petugas. */
    val postLocation: String? = null,
)

@Serializable
data class SeedReportDto(
    val ownerEmail: String,
    val type: String,
    val category: String,
    val building: String,
    val description: String,
    /** Berapa jam yang lalu barang hilang/ditemukan. */
    val hoursAgo: Int,
    val status: String,
    val questions: List<String> = emptyList(),
)

@Serializable
data class SeedPayload(
    val users: List<SeedUserDto>,
    val reports: List<SeedReportDto>,
)

/** Kontrak sumber data remote. Di Fase 2 bisa diganti implementasi Retrofit. */
interface RemoteDataSource {
    suspend fun fetchSeed(): SeedPayload
}

/**
 * Sumber data mock: membaca assets/seed_reports.json dengan kotlinx.serialization.
 * Kampus belum punya API, jadi data mock dipakai agar aplikasi bisa didemokan offline.
 */
class MockRemoteDataSource(private val context: Context) : RemoteDataSource {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun fetchSeed(): SeedPayload = withContext(Dispatchers.IO) {
        val text = context.assets.open("seed_reports.json").bufferedReader().use { it.readText() }
        json.decodeFromString(SeedPayload.serializer(), text)
    }
}
