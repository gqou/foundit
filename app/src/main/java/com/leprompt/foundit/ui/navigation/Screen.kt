package com.leprompt.foundit.ui.navigation

import com.leprompt.foundit.data.model.ReportType

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Feed : Screen("feed")
    data object Activity : Screen("activity")
    data object Profile : Screen("profile")
    data object Notifications : Screen("notifications")
    data object Moderation : Screen("admin/moderation")

    data object CreateReport : Screen("report/create?type={type}&lostId={lostId}&editId={editId}") {
        const val ARG_TYPE = "type"
        const val ARG_LOST_ID = "lostId"
        const val ARG_EDIT_ID = "editId"
        fun createRoute(type: ReportType) = "report/create?type=${type.name}"
        fun answerRoute(lostId: Long) = "report/create?type=${ReportType.FOUND.name}&lostId=$lostId"
        fun editRoute(id: Long) = "report/create?editId=$id"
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
