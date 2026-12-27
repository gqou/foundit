package com.leprompt.foundit.domain

import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.Report

/** Kabar kecocokan untuk satu pemilik barang hilang. */
data class MatchNotice(val recipientId: Long, val foundReportId: Long, val title: String, val body: String)

/** Menentukan siapa yang dikabari saat ada laporan cocok. Penerimanya selalu pemilik laporan hilang. */
object MatchNotices {
    /** @param matches hasil [ReportMatcher.findMatches], yang paling cocok lebih dulu. */
    fun plan(report: Report, matches: List<Report>): List<MatchNotice> = when (report) {
        is LostReport -> matches.filterIsInstance<FoundReport>().let { found ->
            listOfNotNull(found.firstOrNull()?.let { notice(report, it, others = found.size - 1) })
        }
        is FoundReport -> matches.filterIsInstance<LostReport>()
            .distinctBy { it.userId }
            .map { notice(it, report, others = 0) }
        else -> emptyList()
    }

    private fun notice(lost: LostReport, found: FoundReport, others: Int): MatchNotice {
        val extra = if (others > 0) " Ada $others laporan lain yang mirip." else ""
        val stored = found.storedAt?.let { " Barangnya dititipkan di ${it.label}." }.orEmpty()
        val (title, body) = when {
            ReportMatcher.isLinked(lost, found) ->
                "Ada yang menemukan barangmu" to "Laporan \"${lost.title}\" dijawab.$stored Ketuk untuk melihat."
            lost.building == found.building ->
                "Mungkin ini barangmu" to "${found.category.label} di ${found.building.label} cocok dengan " +
                    "laporan \"${lost.title}\".$stored$extra Ketuk untuk melihat."
            else ->
                "Ada barang serupa di lokasi lain" to "${found.category.label} ditemukan di ${found.building.label}. " +
                    "Coba cek, mungkin ini \"${lost.title}\".$stored$extra"
        }
        return MatchNotice(lost.userId, found.id, title, body)
    }
}
