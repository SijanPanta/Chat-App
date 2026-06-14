package com.chatapp.android.data.repository

import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.AuthApi
import com.chatapp.android.data.remote.dto.LoginRequest
import com.chatapp.android.data.remote.dto.RegisterRequest
import com.chatapp.android.data.remote.dto.User

class AuthRepository(
    private val authApi: AuthApi,
    private val sessionStore: SessionStore,
) {
    suspend fun login(email: String, password: String): User {
        val response = authApi.login(LoginRequest(email.trim(), password))
        sessionStore.save(response.token, response.user)
        return response.user
    }

    suspend fun register(username: String, email: String, password: String): User {
        val response = authApi.register(RegisterRequest(username.trim(), email.trim(), password))
        sessionStore.save(response.token, response.user)
        return response.user
    }

    suspend fun restoreSession(): User? {
        if (sessionStore.token() == null) return null
        val cached = sessionStore.user()
        return try {
            authApi.me().also { sessionStore.saveUser(it) }
        } catch (e: Exception) {
            if (sessionStore.token() == null) null else cached
        }
    }

    suspend fun logout() {
        runCatching { authApi.logout() }
        sessionStore.clear()
    }
}
