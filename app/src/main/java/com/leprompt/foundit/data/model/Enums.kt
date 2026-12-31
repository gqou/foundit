package com.leprompt.foundit.data.model

enum class ReportType(val label: String) {
    LOST("Hilang"),
    FOUND("Temuan");
}

enum class LostStatus(val label: String) {
    DICARI("Dicari"),
    DIKEMBALIKAN("Dikembalikan"),
    DITUTUP("Ditutup");
}

enum class FoundStatus(val label: String) {
    DITEMUKAN("Ditemukan"),
    DALAM_KLAIM("Dalam klaim"),
    DIKEMBALIKAN("Dikembalikan"),
    DITUTUP("Ditutup");
}

enum class ClaimStatus(val label: String) {
    MENUNGGU("Menunggu"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak");

    val isActive: Boolean get() = this == MENUNGGU || this == DISETUJUI
}

enum class UserRole { USER, PETUGAS, ADMIN }

enum class NotificationType { MATCH, CLAIM, CLAIM_RESULT, CHAT, HANDOVER_REMINDER, CLOSE_REMINDER }

enum class CloseReason(val label: String, val claimMessage: String) {
    OTHER("Alasan lain", "Laporan ditutup oleh penemu."),
    MOVED_TO_POST("Sudah dititipkan ke pos satpam", "Barang sudah dititipkan ke pos satpam. Cek laporan dari pos di feed."),
}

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

    val defaultQuestion: String get() = ownQuestion ?: GENERAL_QUESTION

    companion object {
        const val GENERAL_QUESTION =
            "Sebutkan ciri khusus atau isi barang yang tidak terlihat di foto. " +
                "Kalau tidak ada, di mana persisnya dan kapan terakhir kamu memakainya?"

        fun fromName(name: String?): Category =
            entries.firstOrNull { it.name == name } ?: LAINNYA
    }
}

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

enum class DateRange(val label: String, val days: Int?) {
    ALL("Kapan saja", null),
    TODAY("Hari ini", 1),
    WEEK("7 hari", 7),
    MONTH("30 hari", 30);
}
