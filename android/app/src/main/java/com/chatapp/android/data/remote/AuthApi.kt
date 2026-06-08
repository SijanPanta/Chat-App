package com.chatapp.android.data.remote

import com.chatapp.android.data.remote.dto.AuthResponse
import com.chatapp.android.data.remote.dto.LoginRequest
import com.chatapp.android.data.remote.dto.RegisterRequest
import com.chatapp.android.data.remote.dto.User
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout()

    @GET("api/auth/me")
    suspend fun me(): User
}
