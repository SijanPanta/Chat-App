package com.chatapp.android.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.repository.AuthRepository
import com.chatapp.android.ui.common.Validation
import com.chatapp.android.ui.common.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        val error = Validation.email(email)
            ?: if (password.length < 8) "Password must be at least 8 characters" else null
        if (error != null) {
            _uiState.value = AuthUiState(error = error)
            return
        }
        submit(onSuccess) { repository.login(email, password) }
    }

    fun register(username: String, email: String, password: String, onSuccess: () -> Unit) {
        val error = Validation.username(username)
            ?: Validation.email(email)
            ?: Validation.password(password)
        if (error != null) {
            _uiState.value = AuthUiState(error = error)
            return
        }
        submit(onSuccess) { repository.register(username, email, password) }
    }

    private fun submit(onSuccess: () -> Unit, action: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(loading = true)
            try {
                action()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = AuthUiState(error = e.userMessage())
            }
        }
    }
}
