package com.chatapp.android.data.socket

import com.chatapp.android.BuildConfig
import com.chatapp.android.data.local.SessionStore
import io.socket.client.Ack
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.json.JSONObject

sealed interface ChatEvent {
    data object Connected : ChatEvent
    data object Disconnected : ChatEvent
    data class Message(val senderId: String, val message: String) : ChatEvent
    data class Typing(val userId: String, val isTyping: Boolean) : ChatEvent
    data class Error(val message: String) : ChatEvent
}

class ChatSocket(private val sessionStore: SessionStore) {
    private var socket: Socket? = null

    private val _events = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    suspend fun connect(roomId: String) {
        disconnect()
        val token = sessionStore.token() ?: throw IllegalStateException("You are not logged in")

        val options = IO.Options().apply {
            auth = mapOf("token" to token)
            reconnection = true
        }
        val newSocket = IO.socket(BuildConfig.SOCKET_URL, options)
        socket = newSocket

        newSocket.on(Socket.EVENT_CONNECT) {
            _events.tryEmit(ChatEvent.Connected)
            newSocket.emit("join_room", roomId)
        }
        newSocket.on(Socket.EVENT_DISCONNECT) {
            _events.tryEmit(ChatEvent.Disconnected)
        }
        newSocket.on(Socket.EVENT_CONNECT_ERROR) { args ->
            _events.tryEmit(ChatEvent.Error(args.firstOrNull()?.toString() ?: "Could not connect"))
        }
        newSocket.on("receive_message") { args ->
            val payload = args.firstOrNull() as? JSONObject ?: return@on
            _events.tryEmit(
                ChatEvent.Message(
                    senderId = payload.optString("senderId"),
                    message = payload.optString("message"),
                ),
            )
        }
        newSocket.on("user_typing") { args ->
            val payload = args.firstOrNull() as? JSONObject ?: return@on
            _events.tryEmit(
                ChatEvent.Typing(
                    userId = payload.optString("userId"),
                    isTyping = payload.optBoolean("isTyping"),
                ),
            )
        }
        newSocket.connect()
    }

    fun send(roomId: String, message: String, onResult: (Boolean) -> Unit) {
        val payload = JSONObject().put("roomId", roomId).put("message", message)
        socket?.emit("send_message", payload, Ack { args ->
            val ack = args.firstOrNull() as? JSONObject
            onResult(ack?.optString("status") == "success")
        })
    }

    fun setTyping(roomId: String, isTyping: Boolean) {
        socket?.emit("typing", JSONObject().put("roomId", roomId).put("isTyping", isTyping))
    }

    fun disconnect() {
        socket?.off()
        socket?.disconnect()
        socket = null
    }
}
