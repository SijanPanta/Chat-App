package com.chatapp.android.ui.feed

import com.chatapp.android.data.remote.dto.Post
import com.chatapp.android.data.repository.PostRepository
import com.chatapp.android.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FeedViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mockk<PostRepository>()

    private fun post(id: Int, liked: Boolean = false, likes: Int = 0) =
        Post(postId = id, isLiked = liked, likesCount = likes)

    @Test
    fun `loads the first page on init`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns listOf(post(1), post(2))

        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), viewModel.uiState.value.posts.map { it.postId })
        assertFalse(viewModel.uiState.value.loading)
        assertFalse(viewModel.uiState.value.refreshing)
    }

    @Test
    fun `load more appends the next page`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns listOf(post(1))
        coEvery { repository.posts(2) } returns listOf(post(2))
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(listOf(1, 2), viewModel.uiState.value.posts.map { it.postId })
    }

    @Test
    fun `an empty page ends the feed`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns emptyList()
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.endReached)
        viewModel.loadMore()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.posts(any()) }
    }

    @Test
    fun `toggle like updates the post`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns listOf(post(1))
        coEvery { repository.toggleLike(1) } returns true
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        viewModel.toggleLike(post(1))
        advanceUntilIdle()

        val updated = viewModel.uiState.value.posts.single()
        assertTrue(updated.isLiked)
        assertEquals(1, updated.likesCount)
    }

    @Test
    fun `toggle like flips state when the server gives no answer`() =
        runTest(mainDispatcherRule.dispatcher) {
            coEvery { repository.posts(1) } returns listOf(post(1, liked = true, likes = 5))
            coEvery { repository.toggleLike(1) } returns null
            val viewModel = FeedViewModel(repository)
            advanceUntilIdle()

            viewModel.toggleLike(post(1, liked = true, likes = 5))
            advanceUntilIdle()

            val updated = viewModel.uiState.value.posts.single()
            assertFalse(updated.isLiked)
            assertEquals(4, updated.likesCount)
        }

    @Test
    fun `delete removes the post`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns listOf(post(1), post(2))
        coEvery { repository.delete(1) } returns Unit
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        viewModel.delete(post(1))
        advanceUntilIdle()

        assertEquals(listOf(2), viewModel.uiState.value.posts.map { it.postId })
    }

    @Test
    fun `a failed load is reported`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } throws RuntimeException("boom")

        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()

        assertEquals("boom", viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.loading)
    }

    @Test
    fun `creating a post refreshes the feed`() = runTest(mainDispatcherRule.dispatcher) {
        coEvery { repository.posts(1) } returns listOf(post(1))
        coEvery { repository.create("hello", emptyList(), null) } returns post(3)
        val viewModel = FeedViewModel(repository)
        advanceUntilIdle()
        var done = false

        viewModel.createPost("hello", emptyList(), null) { done = true }
        advanceUntilIdle()

        assertTrue(done)
        coVerify(exactly = 2) { repository.posts(1) }
    }
}
