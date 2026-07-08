package com.chatapp.android.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.repository.UserRepository
import com.chatapp.android.ui.common.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatHubUiState(
    val users: List<User> = emptyList(),
    val query: String = "",
    val meId: String = "",
    val loading: Boolean = false,
    val error: String? = null,
) {
    val filtered: List<User>
        get() = if (query.isBlank()) {
            users
        } else {
            users.filter { it.username.contains(query, ignoreCase = true) }
        }
}

class ChatHubViewModel(
    private val userRepository: UserRepository,
    private val sessionStore: SessionStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChatHubUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val me = sessionStore.user()
            _uiState.update { it.copy(meId = me?.userId ?: "") }
            load()
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            try {
                val meId = _uiState.value.meId
                val users = userRepository.users().filter { it.userId != meId }
                _uiState.update { it.copy(users = users, loading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }
}
