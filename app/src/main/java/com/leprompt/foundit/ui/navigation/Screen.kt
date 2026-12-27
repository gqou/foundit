package com.leprompt.foundit.ui.navigation

import com.leprompt.foundit.data.model.ReportType

/** Semua route aplikasi. Sealed class menjamin `when` atas Screen selalu lengkap. */
sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Feed : Screen("feed")
    data object Activity : Screen("activity")
    data object Profile : Screen("profile")
    data object Notifications : Screen("notifications")
    data object Moderation : Screen("admin/moderation")

    data object CreateReport : Screen("report/create?type={type}&lostId={lostId}") {
        const val ARG_TYPE = "type"
        const val ARG_LOST_ID = "lostId"
        fun createRoute(type: ReportType) = "report/create?type=${type.name}"
        /** Formulir temuan yang terhubung ke laporan hilang [lostId]. */
        fun answerRoute(lostId: Long) = "report/create?type=${ReportType.FOUND.name}&lostId=$lostId"
    }

    data object ReportDetail : Screen("report/{reportId}") {
        const val ARG_ID = "reportId"
        fun createRoute(id: Long) = "report/$id"
    }

    data object Claim : Screen("claim/{reportId}") {
        const val ARG_ID = "reportId"
        fun createRoute(reportId: Long) = "claim/$reportId"
    }

    data object Chat : Screen("chat/{claimId}") {
        const val ARG_ID = "claimId"
        fun createRoute(claimId: Long) = "chat/$claimId"
    }

    data object Handover : Screen("handover/{claimId}") {
        const val ARG_ID = "claimId"
        fun createRoute(claimId: Long) = "handover/$claimId"
    }
}
