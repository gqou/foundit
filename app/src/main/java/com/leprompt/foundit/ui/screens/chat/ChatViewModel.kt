package com.leprompt.foundit.ui.screens.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.Claim
import com.leprompt.foundit.data.model.ClaimStatus
import com.leprompt.foundit.data.model.Message
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.ChatRepository
import com.leprompt.foundit.data.repository.ClaimRepository
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.ui.navigation.Screen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.leprompt.foundit.work.WorkScheduler
import com.leprompt.foundit.data.repository.NotificationRepository

data class ChatUiState(
    val isLoading: Boolean = true,
    val me: User? = null,
    val claim: Claim? = null,
    val messages: List<Message> = emptyList(),
) {
    val isOpen: Boolean get() = claim?.status == ClaimStatus.DISETUJUI
    val partnerName: String
        get() = when (me?.id) {
            claim?.claimantId -> "Penemu"
            else -> claim?.claimantName?.substringBefore(" ") ?: "Pemilik"
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    savedStateHandle: SavedStateHandle,
    private val chat: ChatRepository,
    claims: ClaimRepository,
    private val users: UserRepository,
    private val notifications: NotificationRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    val claimId: Long = requireNotNull(savedStateHandle.get<Long>(Screen.Chat.ARG_ID))

    init {
        viewModelScope.launch { users.currentUser.first()?.let { notifications.markChatRead(it.id, claimId) } }
    }

    private val _draft = MutableStateFlow("")
    val draft: StateFlow<String> = _draft.asStateFlow()

    val uiState: StateFlow<ChatUiState> = users.currentUser.flatMapLatest { me ->
        if (me == null) flowOf(ChatUiState(isLoading = false))
        else combine(claims.observeClaim(claimId, me.id, me.isAdmin), chat.observeMessages(claimId)) { claim, msgs ->
            ChatUiState(isLoading = false, me = me, claim = claim, messages = if (claim == null) emptyList() else msgs)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatUiState())

    fun onDraftChange(v: String) { _draft.value = v.take(1000) }

    fun send() {
        val me = uiState.value.me ?: return
        val text = _draft.value.trim()
        if (text.isEmpty()) return
        _draft.value = ""
        viewModelScope.launch {
            if (chat.send(claimId, me.id, text)) scheduler.scheduleChatNotice(claimId, me.id)
            else _draft.value = text
        }
    }

    fun sendQuick(text: String) {
        _draft.value = text
        send()
    }
}
