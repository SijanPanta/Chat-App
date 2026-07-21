package com.chatapp.android.ui.common

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.ConnectException
import java.net.UnknownHostException

class ErrorsTest {
    private fun httpException(code: Int, body: String): HttpException =
        HttpException(
            Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())),
        )

    @Test
    fun `http error body error field wins`() {
        val message = httpException(409, """{"error":"User is already registered"}""").userMessage()
        assertEquals("User is already registered", message)
    }

    @Test
    fun `http error body message field is the fallback`() {
        val message = httpException(400, """{"message":"Bad request"}""").userMessage()
        assertEquals("Bad request", message)
    }

    @Test
    fun `unreadable http error body falls back to the status code`() {
        val message = httpException(500, "not json").userMessage()
        assertEquals("Request failed (500)", message)
    }

    @Test
    fun `network failures get a friendly message`() {
        assertEquals(
            "Cannot reach the server. Is the backend running?",
            ConnectException().userMessage(),
        )
        assertEquals(
            "Cannot reach the server. Is the backend running?",
            UnknownHostException("api").userMessage(),
        )
    }

    @Test
    fun `other exceptions keep their message`() {
        assertEquals("boom", IllegalStateException("boom").userMessage())
        assertEquals("Something went wrong", RuntimeException().userMessage())
    }
}
