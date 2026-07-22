package com.chatapp.android.ui.chat

import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.repository.ChatRepository
import com.chatapp.android.data.socket.ChatEvent
import com.chatapp.android.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ChatViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<ChatRepository>()
    private val events = MutableSharedFlow<ChatEvent>(extraBufferCapacity = 16)
    private val room = "general"

    @Before
    fun setUp() {
        every { repository.events } returns events
        coEvery { repository.me() } returns User(userId = "me", username = "alice")
        coEvery { repository.connect(room) } returns Unit
        every { repository.setTyping(room, any()) } returns Unit
        every { repository.disconnect() } returns Unit
        every { repository.send(room, any(), any()) } answers {
            thirdArg<(Boolean) -> Unit>().invoke(true)
        }
    }

    @Test
    fun `events update the conversation`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        events.tryEmit(ChatEvent.Connected)
        events.tryEmit(ChatEvent.Message("bob", "hi"))
        events.tryEmit(ChatEvent.Typing("bob", true))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.connected)
        val message = state.messages.single()
        assertEquals("hi", message.text)
        assertEquals("bob", message.sender)
        assertFalse(message.mine)
        assertEquals(setOf("bob"), state.typingUsers)
    }

    @Test
    fun `typing stop removes the user`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        events.tryEmit(ChatEvent.Typing("bob", true))
        advanceUntilIdle()
        events.tryEmit(ChatEvent.Typing("bob", false))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.typingUsers.isEmpty())
    }

    @Test
    fun `sending adds an optimistic message`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        viewModel.onInputChange("hello")
        viewModel.send()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.input)
        val message = state.messages.single()
        assertEquals("hello", message.text)
        assertEquals("alice", message.sender)
        assertTrue(message.mine)
        verify { repository.send(room, "hello", any()) }
    }

    @Test
    fun `blank messages are not sent`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        viewModel.onInputChange("   ")
        viewModel.send()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.messages.isEmpty())
        verify(exactly = 0) { repository.send(any(), any(), any()) }
    }

    @Test
    fun `a failed acknowledgement is reported`() = runTest(mainDispatcherRule.dispatcher) {
        every { repository.send(room, any(), any()) } answers {
            thirdArg<(Boolean) -> Unit>().invoke(false)
        }
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        viewModel.onInputChange("hey")
        viewModel.send()
        advanceUntilIdle()

        assertEquals("Message was not delivered", viewModel.uiState.value.error)
    }

    @Test
    fun `typing is cleared after a pause`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        viewModel.onInputChange("h")
        verify { repository.setTyping(room, true) }

        advanceTimeBy(2001)
        advanceUntilIdle()

        verify { repository.setTyping(room, false) }
    }

    @Test
    fun `connect failures are reported`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.connect(room) } throws RuntimeException("no server")

        val viewModel = ChatViewModel(repository, room)
        advanceUntilIdle()

        assertEquals("no server", viewModel.uiState.value.error)
    }
}
