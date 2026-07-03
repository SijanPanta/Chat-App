package com.chatapp.android.ui.feed

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.remote.dto.Post
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.ui.common.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedUiState(
    val posts: List<Post> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val endReached: Boolean = false,
    val error: String? = null,
)

class FeedViewModel(private val repository: PostRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState = _uiState.asStateFlow()

    private var page = 0

    init {
        refresh()
    }

    fun refresh() {
        val state = _uiState.value
        if (state.loading || state.refreshing) return
        page = 0
        _uiState.update { it.copy(refreshing = true, endReached = false, error = null) }
        load()
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.loading || state.refreshing || state.endReached) return
        load()
    }

    private fun load() {
        _uiState.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val next = page + 1
                val rows = repository.posts(next)
                page = next
                _uiState.update {
                    it.copy(
                        posts = if (next == 1) rows else it.posts + rows,
                        loading = false,
                        refreshing = false,
                        endReached = rows.isEmpty(),
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(loading = false, refreshing = false, error = e.userMessage()) }
            }
        }
    }

    fun toggleLike(post: Post) {
        viewModelScope.launch {
            try {
                val liked = repository.toggleLike(post.postId) ?: !post.isLiked
                _uiState.update { state ->
                    state.copy(
                        posts = state.posts.map {
                            if (it.postId == post.postId) {
                                it.copy(
                                    isLiked = liked,
                                    likesCount = (it.likesCount + if (liked) 1 else -1).coerceAtLeast(0),
                                )
                            } else {
                                it
                            }
                        },
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            }
        }
    }

    fun delete(post: Post) {
        viewModelScope.launch {
            try {
                repository.delete(post.postId)
                _uiState.update { state ->
                    state.copy(posts = state.posts.filterNot { it.postId == post.postId })
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            }
        }
    }

    fun createPost(content: String, categories: List<String>, imageUri: Uri?, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.create(content, categories, imageUri)
                onDone()
                refresh()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.userMessage()) }
            }
        }
    }
}
