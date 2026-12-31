package com.leprompt.foundit.ui.screens.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.leprompt.foundit.domain.ReportMatcher
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.work.WorkScheduler

enum class ActivityTab(val label: String) { REPORTS("Laporan"), INCOMING("Klaim masuk"), MINE("Klaim saya") }

data class MyActivityUiState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val tab: ActivityTab = ActivityTab.REPORTS,
    val reports: List<Report> = emptyList(),
    val incoming: List<Claim> = emptyList(),
    val mine: List<Claim> = emptyList(),
    val matches: Map<Long, List<Long>> = emptyMap(),
) {
    val showClaimTabs: Boolean get() = user?.canClaim == true
    val pendingIncoming: Int get() = incoming.count { it.status == ClaimStatus.MENUNGGU }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MyActivityViewModel(
    reports: ReportRepository,
    private val claims: ClaimRepository,
    users: UserRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    private val tab = MutableStateFlow(ActivityTab.REPORTS)

    val uiState: StateFlow<MyActivityUiState> = users.currentUser.flatMapLatest { user ->
        if (user == null) flowOf(MyActivityUiState(isLoading = false))
        else combine(
            reports.observeReportsByUser(user.id),
            claims.observeIncoming(user.id),
            claims.observeMine(user.id),
            tab,
            reports.observeReports(),
        ) { myReports, incoming, mine, t, all ->
            MyActivityUiState(
                isLoading = false, user = user, tab = if (user.canClaim) t else ActivityTab.REPORTS,
                reports = myReports.sortedWith(compareByDescending<Report> { it.isActive }.thenByDescending { it.createdAt }),
                incoming = incoming,
                mine = mine,
                matches = myReports.filter { it is LostReport && it.isActive }
                    .associate { lost -> lost.id to ReportMatcher.findMatches(lost, all).map { it.id } },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyActivityUiState())

    fun selectTab(t: ActivityTab) { tab.value = t }

    fun approve(claimId: Long) = decide(claimId) { claims.approve(claimId, it.id) }
    fun reject(claimId: Long, reason: String) = decide(claimId) { claims.reject(claimId, it.id, reason) }

    private fun decide(claimId: Long, action: suspend (User) -> Boolean) {
        val reportId = uiState.value.incoming.firstOrNull { it.id == claimId }?.reportId ?: return
        withUser { if (action(it)) scheduler.scheduleClaimResults(reportId) }
    }

    private fun withUser(block: suspend (User) -> Unit) {
        val user = uiState.value.user ?: return
        viewModelScope.launch { runCatching { block(user) } }
    }
}
