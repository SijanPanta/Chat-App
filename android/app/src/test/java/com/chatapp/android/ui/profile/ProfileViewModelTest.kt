package com.chatapp.android.ui.profile

import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.remote.dto.UserResponse
import com.chatapp.android.data.repository.AuthRepository
import com.chatapp.android.data.repository.UserRepository
import com.chatapp.android.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userRepository = mockk<UserRepository>()
    private val authRepository = mockk<AuthRepository>()
    private val sessionStore = mockk<SessionStore>(relaxed = true)
    private val user = User(userId = "u1", username = "alice", email = "alice@example.com")

    @Before
    fun setUp() {
        coEvery { sessionStore.user() } returns user
        every { sessionStore.userFlow } returns flowOf(user)
    }

    private fun newViewModel() = ProfileViewModel(userRepository, authRepository, sessionStore)

    @Test
    fun `save rejects an invalid email`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = newViewModel()
        advanceUntilIdle()

        viewModel.onEmailChange("nope")
        viewModel.save()
        advanceUntilIdle()

        assertEquals("Enter a valid email address", viewModel.uiState.value.error)
        coVerify(exactly = 0) { userRepository.update(any(), any(), any()) }
    }

    @Test
    fun `save stores the updated user`() = runTest(mainDispatcherRule.dispatcher) {
        val updated = user.copy(username = "alice2")
        coEvery { userRepository.update("u1", "alice2", "alice@example.com") } returns updated
        val viewModel = newViewModel()
        advanceUntilIdle()

        viewModel.onUsernameChange("alice2")
        viewModel.save()
        advanceUntilIdle()

        coVerify { sessionStore.saveUser(updated) }
        assertEquals("Profile updated", viewModel.uiState.value.message)
    }

    @Test
    fun `change password validates the new password`() =
        runTest(mainDispatcherRule.dispatcher) {
            val viewModel = newViewModel()
            advanceUntilIdle()

            viewModel.onOldPasswordChange("old")
            viewModel.onNewPasswordChange("short")
            viewModel.changePassword { }
            advanceUntilIdle()

            assertEquals(
                "Password must be at least 8 characters",
                viewModel.uiState.value.error,
            )
            coVerify(exactly = 0) { userRepository.changePassword(any(), any()) }
        }

    @Test
    fun `change password logs out after success`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { userRepository.changePassword("old", "NewPass1!") } returns UserResponse()
        coEvery { authRepository.logout() } returns Unit
        val viewModel = newViewModel()
        advanceUntilIdle()
        var loggedOut = false

        viewModel.onOldPasswordChange("old")
        viewModel.onNewPasswordChange("NewPass1!")
        viewModel.changePassword { loggedOut = true }
        advanceUntilIdle()

        assertTrue(loggedOut)
        coVerify { authRepository.logout() }
    }
}
