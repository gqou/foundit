package com.leprompt.foundit.data.model

/** Jenis laporan. */
enum class ReportType(val label: String) {
    LOST("Hilang"),
    FOUND("Temuan");
}

/** Status laporan kehilangan: DICARI → DIKEMBALIKAN / DITUTUP. */
enum class LostStatus(val label: String) {
    DICARI("Dicari"),
    DIKEMBALIKAN("Dikembalikan"),
    DITUTUP("Ditutup");
}

/** Status laporan temuan: DITEMUKAN → DALAM_KLAIM → DIKEMBALIKAN / DITUTUP. Barang titipan melewati DALAM_KLAIM. */
enum class FoundStatus(val label: String) {
    DITEMUKAN("Ditemukan"),
    DALAM_KLAIM("Dalam klaim"),
    DIKEMBALIKAN("Dikembalikan"),
    DITUTUP("Ditutup");
}

/** Status klaim: MENUNGGU → DISETUJUI / DITOLAK. */
enum class ClaimStatus(val label: String) {
    MENUNGGU("Menunggu"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak");

    val isActive: Boolean get() = this == MENUNGGU || this == DISETUJUI
}

/** PETUGAS adalah akun pos satpam: satu pos memakai satu akun. */
enum class UserRole { USER, PETUGAS, ADMIN }

/** Jenis notifikasi, menentukan ikon dan channel Android yang dipakai. */
enum class NotificationType { MATCH, CLAIM, HANDOVER_REMINDER, CLOSE_REMINDER }

/** Alasan menutup laporan. [claimMessage] dibaca pengklaim yang klaimnya masih menunggu. */
enum class CloseReason(val label: String, val claimMessage: String) {
    OTHER("Alasan lain", "Laporan ditutup oleh penemu."),
    MOVED_TO_POST("Sudah dititipkan ke pos satpam", "Barang sudah dititipkan ke pos satpam. Cek laporan dari pos di feed."),
}

/**
 * Kategori barang. [ownQuestion] adalah pertanyaan bawaan khusus kategori itu;
 * kategori tanpa pertanyaan sendiri memakai pertanyaan umum lewat [defaultQuestion].
 */
enum class Category(val label: String, private val ownQuestion: String? = null) {
    ELEKTRONIK("Elektronik", "Apa gambar wallpaper-nya atau ada ciri khusus di casing/bodi?"),
    DOMPET("Dompet", "Sebutkan warna bagian dalam atau nama yang tertera di kartu identitas di dalamnya."),
    KUNCI("Kunci", "Ada berapa anak kunci atau apa bentuk gantungan kuncinya?"),
    KARTU("Kartu / Dokumen", "Sebutkan 3 angka terakhir nomor kartu atau nama lengkap yang tertera."),
    TAS("Tas"),
    PAKAIAN("Aksesori / Pakaian", "Sebutkan merek, ukuran, atau ciri khusus/bekas noda yang tidak terlihat di foto."),
    BOTOL("Botol / Tumbler", "Ada stiker, goresan, atau penyok di bagian mana? Apa warna bagian dalam tutupnya?"),
    BUKU("Buku & ATK"),
    LAINNYA("Lainnya");

    /** Dipakai kalau pencatat laporan temuan tidak menulis pertanyaan sendiri. */
    val defaultQuestion: String get() = ownQuestion ?: GENERAL_QUESTION

    companion object {
        const val GENERAL_QUESTION =
            "Sebutkan ciri khusus atau isi barang yang tidak terlihat di foto. " +
                "Kalau tidak ada, di mana persisnya dan kapan terakhir kamu memakainya?"

        fun fromName(name: String?): Category =
            entries.firstOrNull { it.name == name } ?: LAINNYA
    }
}

/** Lokasi di kampus: gedung dan area bersama. */
enum class Building(val label: String) {
    FTI("FTI – Gedung KH. Mas Mansur"),
    PERPUSTAKAAN("Perpustakaan Pusat"),
    MASJID("Masjid Ulil Albab"),
    AUDITORIUM("Auditorium Abdulkahar Mudzakkir"),
    GKU("GKU Prof. Dr. Sardjito"),
    FTSP("FTSP"),
    FMIPA("FMIPA"),
    FBE("FBE"),
    FH("Fakultas Hukum"),
    FK("Fakultas Kedokteran"),
    FPSB("FPSB"),
    FIAI("FIAI"),
    JALAN_KAMPUS("Jalan Kampus"),
    PARKIRAN("Parkiran"),
    KANTIN("Kantin"),
    POS_SATPAM("Pos Satpam Utama");

    companion object {
        fun fromName(name: String?): Building =
            entries.firstOrNull { it.name == name } ?: FTI
    }
}

/** Rentang tanggal untuk filter feed. */
enum class DateRange(val label: String, val days: Int?) {
    ALL("Kapan saja", null),
    TODAY("Hari ini", 1),
    WEEK("7 hari", 7),
    MONTH("30 hari", 30);
}
