package com.chatapp.android.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.repository.AuthRepository
import com.chatapp.android.data.repository.UserRepository
import com.chatapp.android.ui.common.Validation
import com.chatapp.android.ui.common.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: User? = null,
    val username: String = "",
    val email: String = "",
    val oldPassword: String = "",
    val newPassword: String = "",
    val message: String? = null,
    val error: String? = null,
    val loading: Boolean = false,
)

class ProfileViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val me = sessionStore.user()
            if (me != null) {
                _uiState.update { it.copy(user = me, username = me.username, email = me.email) }
            }
        }
        viewModelScope.launch {
            sessionStore.userFlow.collect { user ->
                if (user != null) _uiState.update { it.copy(user = user) }
            }
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onOldPasswordChange(value: String) {
        _uiState.update { it.copy(oldPassword = value) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value) }
    }

    fun save() {
        val state = _uiState.value
        val user = state.user ?: return
        val error = Validation.username(state.username) ?: Validation.email(state.email)
        if (error != null) {
            _uiState.update { it.copy(error = error, message = null) }
            return
        }
        runAction("Profile updated") {
            val updated = userRepository.update(user.userId, state.username.trim(), state.email.trim())
            if (updated != null) sessionStore.saveUser(updated)
        }
    }

    fun uploadPicture(uri: Uri) {
        val user = _uiState.value.user ?: return
        runAction("Profile picture updated") {
            val updated = userRepository.uploadProfilePicture(user.userId, uri)
            if (updated != null) sessionStore.saveUser(updated)
        }
    }

    fun deletePicture() {
        val user = _uiState.value.user ?: return
        runAction("Profile picture removed") {
            userRepository.deleteProfilePicture(user.userId)
            sessionStore.saveUser(user.copy(profilePicture = null))
        }
    }

    fun changePassword(onLoggedOut: () -> Unit) {
        val state = _uiState.value
        val error = Validation.password(state.newPassword)
            ?: if (state.oldPassword.isBlank()) "Enter your current password" else null
        if (error != null) {
            _uiState.update { it.copy(error = error, message = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null, message = null) }
            try {
                userRepository.changePassword(state.oldPassword, state.newPassword)
                _uiState.update { it.copy(loading = false, oldPassword = "", newPassword = "") }
                // The backend invalidates this token, so a fresh login is required.
                authRepository.logout()
                onLoggedOut()
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }

    private fun runAction(successMessage: String, action: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null, message = null) }
            try {
                action()
                _uiState.update { it.copy(loading = false, message = successMessage) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }
}
