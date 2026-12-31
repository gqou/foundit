package com.leprompt.foundit.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leprompt.foundit.data.DatabaseSeeder
import com.leprompt.foundit.data.repository.LoginResult
import com.leprompt.foundit.data.repository.UserRepository
import com.leprompt.foundit.domain.isCampusEmail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SessionState { LOADING, LOGGED_IN, LOGGED_OUT }

data class LoginUiState(
    val email: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val isEmailValid: Boolean get() = email.isCampusEmail()
    val showDomainHint: Boolean get() = email.contains("@") && !isEmailValid
}

class AuthViewModel(
    private val users: UserRepository,
    private val seeder: DatabaseSeeder,
) : ViewModel() {

    private val seeded = MutableStateFlow(false)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    val session: StateFlow<SessionState> = combine(seeded, users.currentUser) { ready, user ->
        when {
            !ready -> SessionState.LOADING
            user != null && !user.isBlocked -> SessionState.LOGGED_IN
            else -> SessionState.LOGGED_OUT
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.LOADING)

    val showActivity: StateFlow<Boolean> = users.currentUser
        .map { it?.canCreateReport == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            runCatching { seeder.seedIfEmpty() }
            seeded.value = true
        }
    }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim(), error = null) }

    fun login() = submit { users.login(_uiState.value.email) }

    fun loginAsDemo(email: String) {
        _uiState.update { it.copy(email = email) }
        submit { users.login(email) }
    }

    private fun submit(block: suspend () -> LoginResult) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val error = try {
                when (block()) {
                    is LoginResult.Success -> null
                    LoginResult.InvalidDomain -> "Gunakan email kampus yang valid."
                    LoginResult.Blocked -> "Akun ini diblokir oleh admin."
                }
            } catch (e: Exception) {
                "Gagal masuk. Coba lagi."
            }
            _uiState.update { it.copy(isLoading = false, error = error) }
        }
    }
}
