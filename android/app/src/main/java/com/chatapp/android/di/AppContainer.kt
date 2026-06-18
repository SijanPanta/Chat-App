package com.chatapp.android.di

import android.content.Context
import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.ApiClient
import com.chatapp.android.data.repository.AuthRepository
import com.chatapp.android.data.repository.ChatRepository
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.data.repository.UserRepository
import com.chatapp.android.data.socket.ChatSocket
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.serialization.json.Json

class AppContainer(context: Context) {
    val sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    val sessionStore = SessionStore(context)

    private val apiClient = ApiClient(sessionStore, json, sessionExpired)
    private val chatSocket = ChatSocket(sessionStore)

    val authRepository = AuthRepository(apiClient.authApi, sessionStore)
    val userRepository = UserRepository(apiClient.userApi, context)
    val postRepository = PostRepository(apiClient.postApi, context)
    val chatRepository = ChatRepository(chatSocket, sessionStore)
}
