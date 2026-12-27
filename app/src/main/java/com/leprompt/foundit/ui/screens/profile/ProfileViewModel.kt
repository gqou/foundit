package com.leprompt.foundit.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.model.User
import com.leprompt.foundit.data.repository.UserRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val notificationsEnabled: Boolean = true,
    val demoAccounts: List<User> = emptyList(),
)

class ProfileViewModel(private val users: UserRepository) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        users.currentUser, users.notificationsEnabled, users.observeUsers(),
    ) { user, notif, all ->
        ProfileUiState(user, notif, all.filter { it.id != user?.id && !it.isBlocked })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun setNotifications(enabled: Boolean) = viewModelScope.launch { users.setNotificationsEnabled(enabled) }
    fun switchTo(userId: Long) = viewModelScope.launch { users.switchTo(userId) }
    fun logout() = viewModelScope.launch { users.logout() }
}
