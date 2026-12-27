package com.leprompt.foundit.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.AppNotification
import com.leprompt.foundit.data.repository.NotificationRepository
import com.leprompt.foundit.data.repository.UserRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val items: List<AppNotification> = emptyList(),
) {
    val hasUnread: Boolean get() = items.any { !it.isRead }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    private val notifications: NotificationRepository,
    private val users: UserRepository,
) : ViewModel() {

    val uiState: StateFlow<NotificationsUiState> = users.currentUser
        .flatMapLatest { user -> user?.let { notifications.observe(it.id) } ?: flowOf(emptyList()) }
        .map { NotificationsUiState(isLoading = false, items = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationsUiState())

    fun markRead(id: Long) {
        viewModelScope.launch { notifications.markRead(id) }
    }

    fun markAllRead() {
        viewModelScope.launch { users.currentUser.first()?.let { notifications.markAllRead(it.id) } }
    }
}
