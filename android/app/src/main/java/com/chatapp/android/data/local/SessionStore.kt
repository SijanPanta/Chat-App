package com.chatapp.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chatapp.android.data.remote.dto.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.sessionDataStore by preferencesDataStore(name = "session")

class SessionStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val TOKEN = stringPreferencesKey("token")
        val USER = stringPreferencesKey("user")
    }

    val tokenFlow: Flow<String?> = context.sessionDataStore.data.map { it[Keys.TOKEN] }

    val userFlow: Flow<User?> = context.sessionDataStore.data.map { prefs ->
        prefs[Keys.USER]?.let { raw ->
            runCatching { json.decodeFromString(User.serializer(), raw) }.getOrNull()
        }
    }

    suspend fun token(): String? = tokenFlow.first()

    suspend fun user(): User? = userFlow.first()

    suspend fun save(token: String, user: User) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER] = json.encodeToString(User.serializer(), user)
        }
    }

    suspend fun saveUser(user: User) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.USER] = json.encodeToString(User.serializer(), user)
        }
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }
}
