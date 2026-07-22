package com.chatapp.android.ui.chat

import com.chatapp.android.data.local.SessionStore
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.repository.UserRepository
import com.chatapp.android.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChatHubViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val userRepository = mockk<UserRepository>()
    private val sessionStore = mockk<SessionStore>()
    private val me = User(userId = "me", username = "alice")
    private val bob = User(userId = "b", username = "bob")
    private val carol = User(userId = "c", username = "carol")

    @Test
    fun `loads everyone except me`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { sessionStore.user() } returns me
        coEvery { userRepository.users() } returns listOf(me, bob, carol)

        val viewModel = ChatHubViewModel(userRepository, sessionStore)
        advanceUntilIdle()

        assertEquals("me", viewModel.uiState.value.meId)
        assertEquals(listOf("bob", "carol"), viewModel.uiState.value.users.map { it.username })
    }

    @Test
    fun `query filters users case-insensitively`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { sessionStore.user() } returns me
        coEvery { userRepository.users() } returns listOf(me, bob, carol)
        val viewModel = ChatHubViewModel(userRepository, sessionStore)
        advanceUntilIdle()

        viewModel.onQueryChange("BO")
        assertEquals(listOf("bob"), viewModel.uiState.value.filtered.map { it.username })

        viewModel.onQueryChange("")
        assertEquals(2, viewModel.uiState.value.filtered.size)
    }

    @Test
    fun `load errors are reported`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { sessionStore.user() } returns me
        coEvery { userRepository.users() } throws RuntimeException("boom")

        val viewModel = ChatHubViewModel(userRepository, sessionStore)
        advanceUntilIdle()

        assertEquals("boom", viewModel.uiState.value.error)
    }
}
