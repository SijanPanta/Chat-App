package com.chatapp.android.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatapp.android.data.repository.ChatRepository
import com.chatapp.android.data.socket.ChatEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatMessageUi(
    val key: Long,
    val sender: String,
    val text: String,
    val mine: Boolean,
    val time: String,
)

data class ChatUiState(
    val messages: List<ChatMessageUi> = emptyList(),
    val input: String = "",
    val connected: Boolean = false,
    val error: String? = null,
    val typingUsers: Set<String> = emptySet(),
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val roomId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState = _uiState.asStateFlow()

    private var counter = 0L
    private var me: String = "Me"
    private var typingJob: Job? = null
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    init {
        viewModelScope.launch {
            me = repository.me()?.username ?: "Me"
            launch {
                repository.events.collect { event -> handle(event) }
            }
            try {
                repository.connect(roomId)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Could not connect") }
            }
        }
    }

    private fun handle(event: ChatEvent) {
        when (event) {
            ChatEvent.Connected -> _uiState.update { it.copy(connected = true, error = null) }
            ChatEvent.Disconnected -> _uiState.update { it.copy(connected = false) }
            is ChatEvent.Message -> addMessage(event.senderId, event.message, mine = false)
            is ChatEvent.Typing -> _uiState.update { state ->
                state.copy(
                    typingUsers = if (event.isTyping) {
                        state.typingUsers + event.userId
                    } else {
                        state.typingUsers - event.userId
                    },
                )
            }
            is ChatEvent.Error -> _uiState.update { it.copy(connected = false, error = event.message) }
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value) }
        repository.setTyping(roomId, value.isNotBlank())
        typingJob?.cancel()
        typingJob = viewModelScope.launch {
            delay(2000)
            repository.setTyping(roomId, false)
        }
    }

    fun send() {
        val text = _uiState.value.input.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(input = "") }
        repository.setTyping(roomId, false)
        addMessage(me, text, mine = true)
        repository.send(roomId, text) { ok ->
            if (!ok) {
                _uiState.update { it.copy(error = "Message was not delivered") }
            }
        }
    }

    private fun addMessage(sender: String, text: String, mine: Boolean) {
        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessageUi(
                    key = counter++,
                    sender = sender,
                    text = text,
                    mine = mine,
                    time = timeFormat.format(Date()),
                ),
            )
        }
    }

    override fun onCleared() {
        repository.disconnect()
    }
}
