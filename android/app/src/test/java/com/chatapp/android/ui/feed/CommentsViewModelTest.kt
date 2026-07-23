package com.chatapp.android.ui.feed

import com.chatapp.android.data.remote.dto.Comment
import com.chatapp.android.data.remote.dto.CommentsResponse
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CommentsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<PostRepository>()
    private val postId = 7

    private fun comment(id: Int) = Comment(id = id, postId = postId, content = "text $id")

    @Test
    fun `loads comments on init`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } returns
            CommentsResponse(comments = listOf(comment(1), comment(2)))

        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), viewModel.uiState.value.comments.map { it.id })
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun `blank drafts are ignored`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } returns CommentsResponse()
        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        viewModel.onDraftChange("   ")
        viewModel.submit()
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.addComment(any(), any()) }
        coVerify(exactly = 0) { repository.addReply(any(), any(), any()) }
    }

    @Test
    fun `submitting a comment posts it and reloads`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } returns CommentsResponse()
        coEvery { repository.addComment(postId, "hello") } returns comment(3)
        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        viewModel.onDraftChange(" hello ")
        viewModel.submit()
        advanceUntilIdle()

        coVerify { repository.addComment(postId, "hello") }
        assertEquals("", viewModel.uiState.value.draft)
        coVerify(exactly = 2) { repository.comments(postId) }
    }

    @Test
    fun `replying targets the selected comment`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } returns CommentsResponse()
        coEvery { repository.addReply(postId, 1, "hey") } returns comment(4)
        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        viewModel.onReplyTarget(comment(1))
        viewModel.onDraftChange("hey")
        viewModel.submit()
        advanceUntilIdle()

        coVerify { repository.addReply(postId, 1, "hey") }
        assertNull(viewModel.uiState.value.replyTarget)
    }

    @Test
    fun `deleting a comment reloads the list`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } returns CommentsResponse()
        coEvery { repository.deleteComment(1) } returns Unit
        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        viewModel.delete(comment(1))
        advanceUntilIdle()

        coVerify { repository.deleteComment(1) }
        coVerify(exactly = 2) { repository.comments(postId) }
    }

    @Test
    fun `load errors are reported`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.comments(postId) } throws RuntimeException("boom")

        val viewModel = CommentsViewModel(repository, postId)
        advanceUntilIdle()

        assertEquals("boom", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.loading)
    }
}
