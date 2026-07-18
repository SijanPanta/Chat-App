package com.chatapp.android.data.remote

import com.chatapp.android.data.remote.dto.LoginRequest
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ApiContractTest {
    private lateinit var server: MockWebServer
    private lateinit var retrofit: Retrofit

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }
        retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun jsonResponse(body: String): MockResponse =
        MockResponse().setHeader("Content-Type", "application/json").setBody(body)

    @Test
    fun `login posts credentials to the auth endpoint`() = runBlocking {
        server.enqueue(jsonResponse("""{"token":"t","user":{"userId":"u1"}}"""))
        val api = retrofit.create(AuthApi::class.java)

        api.login(LoginRequest("alice@example.com", "secret"))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/auth/login", request.path)
        assertTrue(request.body.readUtf8().contains("\"email\":\"alice@example.com\""))
    }

    @Test
    fun `comments are fetched with paging`() = runBlocking {
        server.enqueue(jsonResponse("""{"comments":[],"totalPages":1,"currentPage":2}"""))
        val api = retrofit.create(PostApi::class.java)

        api.getComments(postId = 5, page = 2)

        assertEquals("/api/posts/comments/5?page=2&limit=5", server.takeRequest().path)
    }

    @Test
    fun `deleting a comment uses only the comment id`() = runBlocking {
        server.enqueue(jsonResponse("""{"message":"ok"}"""))
        val api = retrofit.create(PostApi::class.java)

        api.deleteComment(commentId = 9)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/posts/comments/9", request.path)
    }
}
