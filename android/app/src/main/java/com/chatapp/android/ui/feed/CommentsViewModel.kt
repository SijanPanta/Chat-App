package com.chatapp.android.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.remote.dto.Comment
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.ui.common.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommentsUiState(
    val comments: List<Comment> = emptyList(),
    val draft: String = "",
    val replyTarget: Comment? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

class CommentsViewModel(
    private val repository: PostRepository,
    private val postId: Int,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CommentsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true) }
            try {
                val response = repository.comments(postId)
                _uiState.update { it.copy(comments = response.comments, loading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value) }
    }

    fun onReplyTarget(comment: Comment?) {
        _uiState.update { it.copy(replyTarget = comment) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.draft.isBlank()) return
        viewModelScope.launch {
            try {
                val target = state.replyTarget
                if (target == null) {
                    repository.addComment(postId, state.draft.trim())
                } else {
                    repository.addReply(postId, target.id, state.draft.trim())
                }
                _uiState.update { it.copy(draft = "", replyTarget = null) }
                load()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            }
        }
    }

    fun delete(comment: Comment) {
        viewModelScope.launch {
            try {
                repository.deleteComment(comment.id)
                load()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            }
        }
    }
}
