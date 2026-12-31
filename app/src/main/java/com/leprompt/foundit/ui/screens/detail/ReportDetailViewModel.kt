package com.leprompt.foundit.ui.screens.detail

import com.leprompt.foundit.data.model.CloseReason
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.model.Pickup
import com.leprompt.foundit.data.model.PickupForm
import com.leprompt.foundit.data.model.PickupResult
import com.leprompt.foundit.data.repository.NotificationRepository
import com.leprompt.foundit.domain.EditRules
import com.leprompt.foundit.work.WorkScheduler
import kotlinx.coroutines.flow.first
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.LostReport
import com.leprompt.foundit.data.model.Report
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.AttemptInfo
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.ui.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportDetailUiState(
    val isLoading: Boolean = true,
    val report: Report? = null,
    val viewer: User? = null,
    val myAttempt: AttemptInfo? = null,
    val claims: List<Claim> = emptyList(),
    val matches: List<Report> = emptyList(),
    val message: String? = null,
    val pickup: Pickup? = null,
    val isHandingOver: Boolean = false,
) {
    val isOwner: Boolean get() = report?.isOwnedBy(viewer?.id) == true
    val isAdmin: Boolean get() = viewer?.isAdmin == true
    val canHandOver: Boolean
        get() = (report as? FoundReport)?.storedAt?.let { it == viewer?.postLocation } == true
    val canSubmitClaim: Boolean
        get() = (report as? FoundReport)?.isClaimable == true && !isOwner && viewer?.canClaim == true &&
            (myAttempt == null || (myAttempt.status == ClaimStatus.DITOLAK && myAttempt.attemptsLeft > 0))
    val canEdit: Boolean get() = report != null && EditRules.canEdit(report, viewer?.id, claims.size)
    val canAnswerLost: Boolean
        get() = report is LostReport && report.isActive && viewer != null && !isOwner && !isAdmin
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val reports: ReportRepository,
    private val claims: ClaimRepository,
    private val users: UserRepository,
    private val notifications: NotificationRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    val reportId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.ReportDetail.ARG_ID)) {
        "reportId wajib ada"
    }

    private val message = MutableStateFlow<String?>(null)

    private val isHandingOver = MutableStateFlow(false)

    init {
        viewModelScope.launch { users.currentUser.first()?.let { notifications.markReportRead(it.id, reportId) } }
    }

    private val pickupFlow = users.currentUser.flatMapLatest { u ->
        u?.let { reports.observePickup(reportId, it) } ?: flowOf(null)
    }

    private val reportFlow = reports.observeReport(reportId)

    private val attemptFlow = users.currentUser.flatMapLatest { u ->
        u?.let { claims.observeAttempt(reportId, it.id) } ?: flowOf(null)
    }

    private val claimsFlow = combine(reportFlow, users.currentUser) { r, u -> r to u }
        .flatMapLatest { (r, u) ->
            val canSee = r != null && u != null && (r.userId == u.id || u.isAdmin)
            if (canSee) claims.observeForReport(reportId, revealAnswers = true) else flowOf(emptyList())
        }

    private val matchesFlow = combine(reportFlow, users.currentUser) { r, u -> r to u }
        .mapLatest { (r, u) ->
            if (r != null && r.isOwnedBy(u?.id) && r.isActive) reports.findMatches(reportId) else emptyList()
        }

    val uiState: StateFlow<ReportDetailUiState> = combine(
        reportFlow, users.currentUser, attemptFlow, claimsFlow, combine(matchesFlow, message, pickupFlow, isHandingOver, ::Extras),
    ) { report, viewer, attempt, claimList, extras ->
        ReportDetailUiState(
            isLoading = false,
            report = report?.takeIf { !it.isHidden || viewer?.isAdmin == true || it.isOwnedBy(viewer?.id) },
            viewer = viewer,
            myAttempt = attempt,
            claims = claimList,
            matches = extras.matches,
            message = extras.message,
            pickup = extras.pickup,
            isHandingOver = extras.isHandingOver,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportDetailUiState())

    private data class Extras(
        val matches: List<Report>, val message: String?, val pickup: Pickup?, val isHandingOver: Boolean,
    )

    fun handOver(form: PickupForm) = launchWithUser { user ->
        if (isHandingOver.value) return@launchWithUser
        isHandingOver.value = true
        try {
            val result = reports.handOverStored(reportId, user.id, form)
            if (result is PickupResult.Success) scheduler.scheduleCloseReminder(reportId)
            message.value = when (result) {
                PickupResult.Success -> "Penyerahan tersimpan."
                PickupResult.NotAllowed -> "Hanya pos yang menyimpan barang ini yang bisa menyerahkannya."
                PickupResult.AlreadyProcessed -> "Barang ini sudah diproses."
                PickupResult.Incomplete -> "Lengkapi nama dan NIM/NIP pengambil serta nama satpam."
            }
        } finally {
            isHandingOver.value = false
        }
    }

    fun flag(reason: String) = launchWithUser { user ->
        val ok = reports.flagReport(reportId, user.id, reason)
        message.value = if (ok) "Terima kasih. Admin akan meninjau laporan ini." else "Kamu sudah melaporkan postingan ini."
    }

    fun toggleHidden() = launchWithUser { user ->
        if (!user.isAdmin) return@launchWithUser
        val hidden = uiState.value.report?.isHidden ?: return@launchWithUser
        reports.setHidden(reportId, !hidden)
        message.value = if (hidden) "Postingan ditampilkan kembali." else "Postingan disembunyikan dari feed."
    }

    fun closeReport(reason: CloseReason) = launchWithUser { user ->
        if (uiState.value.report?.isOwnedBy(user.id) != true) return@launchWithUser
        val closed = reports.closeReport(reportId, reason)
        if (closed) scheduler.scheduleClaimResults(reportId)
        message.value = if (closed) "Laporan ditutup."
        else "Batalkan serah terima yang sedang berjalan dulu, baru tutup laporan."
    }

    fun approve(claimId: Long) = launchWithUser { user ->
        val approved = claims.approve(claimId, user.id)
        if (approved) scheduler.scheduleClaimResults(reportId)
        message.value = if (approved) "Klaim disetujui. Chat terbuka dan klaim lain ditolak." else "Klaim tidak bisa disetujui."
    }

    fun reject(claimId: Long, reason: String) = launchWithUser { user ->
        val rejected = claims.reject(claimId, user.id, reason)
        if (rejected) scheduler.scheduleClaimResults(reportId)
        message.value = if (rejected) "Klaim ditolak. Pengklaim bisa melihat alasannya." else "Klaim tidak bisa ditolak."
    }

    fun messageShown() { message.value = null }

    private fun launchWithUser(block: suspend (User) -> Unit) {
        viewModelScope.launch {
            val user = uiState.value.viewer ?: return@launch
            runCatching { block(user) }.onFailure { message.value = "Terjadi kesalahan. Coba lagi." }
        }
    }
}
