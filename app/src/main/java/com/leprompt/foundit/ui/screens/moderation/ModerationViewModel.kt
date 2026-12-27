package com.leprompt.foundit.ui.screens.moderation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.FlaggedReport
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ModerationUiState(
    val isLoading: Boolean = true,
    val isAdmin: Boolean = false,
    val flagged: List<FlaggedReport> = emptyList(),
    val users: List<User> = emptyList(),
    val message: String? = null,
)

class ModerationViewModel(
    private val reports: ReportRepository,
    private val userRepo: UserRepository,
) : ViewModel() {

    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ModerationUiState> = combine(
        userRepo.currentUser, reports.observeFlagged(), userRepo.observeUsers(), message,
    ) { me, flagged, users, msg ->
        val admin = me?.isAdmin == true
        ModerationUiState(
            isLoading = false,
            isAdmin = admin,
            flagged = if (admin) flagged else emptyList(),
            users = if (admin) users.filter { it.id != me?.id } else emptyList(),
            message = msg,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ModerationUiState())

    fun toggleHidden(item: FlaggedReport) = guarded {
        reports.setHidden(item.report.id, !item.report.isHidden)
        message.value = if (item.report.isHidden) "Postingan ditampilkan." else "Postingan disembunyikan."
    }

    fun dismiss(item: FlaggedReport) = guarded {
        reports.dismissFlags(item.report.id)
        message.value = "Laporan pengguna diabaikan."
    }

    fun toggleBlocked(user: User) = guarded {
        userRepo.setBlocked(user.id, !user.isBlocked)
        message.value = if (user.isBlocked) "${user.firstName} dibuka blokirnya." else "${user.firstName} diblokir."
    }

    fun messageShown() { message.value = null }

    private fun guarded(block: suspend () -> Unit) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch { runCatching { block() } }
    }
}
