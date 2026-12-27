package com.leprompt.foundit.ui.screens.claim

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.ClaimResult
import com.leprompt.foundit.data.model.FoundReport
import com.leprompt.foundit.data.repository.AttemptInfo
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.ReportRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.ui.navigation.Screen
import com.leprompt.foundit.work.WorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClaimForm(
    val answers: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val result: ClaimResult? = null,
)

data class ClaimUiState(
    val isLoading: Boolean = true,
    val report: FoundReport? = null,
    val attempt: AttemptInfo? = null,
    val form: ClaimForm = ClaimForm(),
) {
    val questions: List<String> get() = report?.questions.orEmpty()
    val canSubmit: Boolean
        get() = !form.isSubmitting && questions.isNotEmpty() &&
            form.answers.size == questions.size && form.answers.all { it.isNotBlank() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClaimViewModel(
    savedStateHandle: SavedStateHandle,
    reports: ReportRepository,
    private val claims: ClaimRepository,
    private val users: UserRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    private val reportId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.Claim.ARG_ID))

    private val _form = MutableStateFlow(ClaimForm())

    val uiState: StateFlow<ClaimUiState> = combine(
        reports.observeReport(reportId),
        users.currentUser.flatMapLatest { u -> u?.let { claims.observeAttempt(reportId, it.id) } ?: flowOf(null) },
        _form,
    ) { report, attempt, form ->
        val found = report as? FoundReport
        val answers = if (found != null && form.answers.size != found.questions.size) {
            List(found.questions.size) { i -> form.answers.getOrElse(i) { "" } }
        } else form.answers
        ClaimUiState(isLoading = false, report = found, attempt = attempt, form = form.copy(answers = answers))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClaimUiState())

    fun onAnswerChange(index: Int, value: String) = _form.update { f ->
        val size = uiState.value.questions.size
        val list = List(size) { i -> f.answers.getOrElse(i) { "" } }.toMutableList()
        if (index in list.indices) list[index] = value
        f.copy(answers = list)
    }

    fun submit() {
        val state = uiState.value
        if (!state.canSubmit) return
        _form.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            val user = users.currentUser.first()
            val result = if (user == null) ClaimResult.NotAllowed
            else runCatching { claims.submitClaim(reportId, user.id, state.form.answers) }
                .getOrDefault(ClaimResult.NotAllowed)
            if (result is ClaimResult.Success) scheduler.scheduleClaimNotice(result.claimId)
            _form.update { it.copy(isSubmitting = false, result = result) }
        }
    }
}
