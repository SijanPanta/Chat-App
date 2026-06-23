package com.chatapp.android.ui.common

import com.chatapp.android.data.remote.dto.ApiError
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.net.ConnectException
import java.net.UnknownHostException

private val errorJson = Json { ignoreUnknownKeys = true }

fun Throwable.userMessage(): String = when (this) {
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        val parsed = body?.let {
            runCatching { errorJson.decodeFromString(ApiError.serializer(), it) }.getOrNull()
        }
        parsed?.error ?: parsed?.message ?: "Request failed (${code()})"
    }
    is UnknownHostException, is ConnectException -> "Cannot reach the server. Is the backend running?"
    else -> message ?: "Something went wrong"
}
