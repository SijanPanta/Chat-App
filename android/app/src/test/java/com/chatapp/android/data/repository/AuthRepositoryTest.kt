package com.chatapp.android.data.repository

import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.AuthApi
import com.chatapp.android.data.remote.dto.AuthResponse
import com.chatapp.android.data.remote.dto.LoginRequest
import com.chatapp.android.data.remote.dto.RegisterRequest
import com.chatapp.android.data.remote.dto.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException

class AuthRepositoryTest {
    private val authApi = mockk<AuthApi>()
    private val sessionStore = mockk<SessionStore>(relaxed = true)
    private val repository = AuthRepository(authApi, sessionStore)
    private val user = User(userId = "u1", username = "alice", email = "alice@example.com")

    @Test
    fun `login trims the email and stores the session`() = runTest {
        coEvery { authApi.login(LoginRequest("alice@example.com", "secret")) } returns
            AuthResponse(token = "token", user = user)

        val result = repository.login("  alice@example.com ", "secret")

        assertEquals(user, result)
        coVerify { sessionStore.save("token", user) }
    }

    @Test
    fun `register trims username and email`() = runTest {
        coEvery {
            authApi.register(RegisterRequest("alice", "alice@example.com", "secret"))
        } returns AuthResponse(token = "token", user = user)

        repository.register(" alice ", " alice@example.com ", "secret")

        coVerify { sessionStore.save("token", user) }
    }

    @Test
    fun `restore without a token returns null and never calls the api`() = runTest {
        coEvery { sessionStore.token() } returns null

        assertNull(repository.restoreSession())
        coVerify(exactly = 0) { authApi.me() }
    }

    @Test
    fun `restore refreshes the cached user from the api`() = runTest {
        coEvery { sessionStore.token() } returns "token"
        coEvery { authApi.me() } returns user

        assertEquals(user, repository.restoreSession())
        coVerify { sessionStore.saveUser(user) }
    }

    @Test
    fun `restore keeps the cached user when the api is unreachable`() = runTest {
        coEvery { sessionStore.token() } returns "token"
        coEvery { sessionStore.user() } returns user
        coEvery { authApi.me() } throws IOException("offline")

        assertEquals(user, repository.restoreSession())
    }

    @Test
    fun `restore returns null when the token was cleared during the failed call`() = runTest {
        coEvery { sessionStore.token() } returnsMany listOf("token", null)
        coEvery { sessionStore.user() } returns user
        coEvery { authApi.me() } throws IOException("expired")

        assertNull(repository.restoreSession())
    }

    @Test
    fun `logout clears the session even when the api fails`() = runTest {
        coEvery { authApi.logout() } throws IOException("offline")

        repository.logout()

        coVerify { sessionStore.clear() }
    }
}
