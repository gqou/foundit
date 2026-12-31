package com.leprompt.foundit.ui.screens.handover

import com.leprompt.foundit.work.WorkScheduler
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.domain.ClaimRules
import com.leprompt.foundit.ui.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HandoverUiState(
    val isLoading: Boolean = true,
    val me: User? = null,
    val claim: Claim? = null,
    val isConfirming: Boolean = false,
    val justCompleted: Boolean = false,
    val isCancelled: Boolean = false,
) {
    val isOwner: Boolean get() = me != null && claim?.claimantId == me.id
    val isFinder: Boolean get() = me != null && claim?.finderId == me.id
    val ownerConfirmed: Boolean get() = claim?.handover?.ownerConfirmed == true
    val finderConfirmed: Boolean get() = claim?.handover?.finderConfirmed == true
    val isComplete: Boolean get() = claim?.handover?.isComplete == true
    val canCancel: Boolean
        get() = claim != null && ClaimRules.canCancelHandover(isFinder, claim.status, ownerConfirmed)
    val myConfirmed: Boolean get() = (isOwner && ownerConfirmed) || (isFinder && finderConfirmed)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HandoverViewModel(
    savedStateHandle: SavedStateHandle,
    private val claims: ClaimRepository,
    users: UserRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    private val claimId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.Handover.ARG_ID))
    private val local = MutableStateFlow(LocalState())

    private data class LocalState(
        val confirming: Boolean = false, val justCompleted: Boolean = false, val cancelled: Boolean = false,
    )

    val uiState: StateFlow<HandoverUiState> = users.currentUser.flatMapLatest { me ->
        if (me == null) flowOf(HandoverUiState(isLoading = false))
        else combine(claims.observeClaim(claimId, me.id, me.isAdmin), local) { claim, l ->
            HandoverUiState(false, me, claim, l.confirming, l.justCompleted, l.cancelled)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HandoverUiState())

    fun confirm() {
        val me = uiState.value.me ?: return
        val claim = uiState.value.claim ?: return
        local.value = LocalState(confirming = true)
        viewModelScope.launch {
            val completed = runCatching { claims.confirmHandover(claimId, me.id) }.getOrDefault(false)
            if (completed) scheduler.scheduleCloseReminder(claim.reportId, claim.claimantId)
            local.value = LocalState(justCompleted = completed)
        }
    }

    fun cancel() {
        val me = uiState.value.me ?: return
        val claim = uiState.value.claim ?: return
        viewModelScope.launch {
            val cancelled = runCatching { claims.cancelHandover(claimId, me.id) }.getOrDefault(false)
            if (cancelled) {
                scheduler.scheduleClaimResults(claim.reportId)
                local.value = LocalState(cancelled = true)
            }
        }
    }
}
