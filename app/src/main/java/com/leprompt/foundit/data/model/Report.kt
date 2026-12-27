package com.leprompt.foundit.data.model

/**
 * Base class laporan. LostReport dan FoundReport berbagi identitas, kategori, lokasi,
 * waktu, dan foto, tetapi punya alur status sendiri dan FoundReport membawa pertanyaan
 * verifikasi. Jawaban pengklaim ada di Claim, bukan di model ini.
 */
abstract class Report(
    val id: Long,
    val userId: Long,
    val ownerName: String,
    val category: Category,
    val building: Building,
    val description: String,
    val photoUri: String?,
    val occurredAt: Long,
    val createdAt: Long,
    val isHidden: Boolean,
) {
    abstract val type: ReportType

    /** Label status yang ditampilkan ke pengguna. */
    abstract val statusLabel: String

    /** Laporan masih aktif dan layak tampil di feed utama. */
    abstract val isActive: Boolean

    /** Laporan sudah tuntas (dikembalikan). */
    abstract val isResolved: Boolean

    /** Judul singkat: kalimat pertama deskripsi, atau nama kategori. */
    open val title: String
        get() = description.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
            ?.substringBefore(". ")?.take(60)
            ?: category.label

    fun isOwnedBy(userId: Long?): Boolean = userId != null && this.userId == userId
}

class LostReport(
    id: Long,
    userId: Long,
    ownerName: String,
    category: Category,
    building: Building,
    description: String,
    photoUri: String?,
    occurredAt: Long,
    createdAt: Long,
    isHidden: Boolean,
    val status: LostStatus,
    val linkedReportId: Long?,
) : Report(id, userId, ownerName, category, building, description, photoUri, occurredAt, createdAt, isHidden) {
    override val type = ReportType.LOST
    override val statusLabel: String get() = status.label
    override val isActive: Boolean get() = status == LostStatus.DICARI
    override val isResolved: Boolean get() = status == LostStatus.DIKEMBALIKAN
}

class FoundReport(
    id: Long,
    userId: Long,
    ownerName: String,
    category: Category,
    building: Building,
    description: String,
    photoUri: String?,
    occurredAt: Long,
    createdAt: Long,
    isHidden: Boolean,
    val status: FoundStatus,
    val questions: List<String>,
    /** Laporan hilang yang dijawab penemu lewat "Saya menemukan barang ini". */
    val linkedReportId: Long? = null,
    /** Pos tempat barang dititipkan; `null` jika barang disimpan penemu. */
    val storedAt: Building? = null,
) : Report(id, userId, ownerName, category, building, description, photoUri, occurredAt, createdAt, isHidden) {
    override val type = ReportType.FOUND
    override val statusLabel: String get() = status.label
    override val isActive: Boolean
        get() = status == FoundStatus.DITEMUKAN || status == FoundStatus.DALAM_KLAIM
    override val isResolved: Boolean get() = status == FoundStatus.DIKEMBALIKAN

    /** Barang titipan tidak diklaim lewat aplikasi, tetapi diambil langsung di pos. */
    val isClaimable: Boolean get() = status == FoundStatus.DITEMUKAN && storedAt == null
}
