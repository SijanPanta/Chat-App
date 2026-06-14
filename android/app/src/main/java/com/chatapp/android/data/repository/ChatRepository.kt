package com.chatapp.android.data.repository

import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.socket.ChatEvent
import com.chatapp.android.data.socket.ChatSocket
import kotlinx.coroutines.flow.SharedFlow

class ChatRepository(
    private val chatSocket: ChatSocket,
    private val sessionStore: SessionStore,
) {
    val events: SharedFlow<ChatEvent> = chatSocket.events

    suspend fun connect(roomId: String) = chatSocket.connect(roomId)

    fun send(roomId: String, message: String, onResult: (Boolean) -> Unit) =
        chatSocket.send(roomId, message, onResult)

    fun setTyping(roomId: String, isTyping: Boolean) = chatSocket.setTyping(roomId, isTyping)

    fun disconnect() = chatSocket.disconnect()

    suspend fun me(): User? = sessionStore.user()
}
