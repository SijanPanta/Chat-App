package com.chatapp.android.data.remote

import com.chatapp.android.data.remote.dto.MessageResponse
import com.chatapp.android.data.remote.dto.PasswordResetRequest
import com.chatapp.android.data.remote.dto.UpdateUserRequest
import com.chatapp.android.data.remote.dto.UploadResponse
import com.chatapp.android.data.remote.dto.User
import com.chatapp.android.data.remote.dto.UserResponse
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface UserApi {
    @GET("api/users")
    suspend fun getUsers(): List<User>

    @GET("api/users/search-user")
    suspend fun searchUsers(@Query("q") query: String): List<User>

    @PUT("api/users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body request: UpdateUserRequest): UserResponse

    @Multipart
    @POST("api/users/{id}/profile-picture")
    suspend fun uploadProfilePicture(
        @Path("id") id: String,
        @Part file: MultipartBody.Part,
    ): UploadResponse

    @DELETE("api/users/{id}/profile-picture")
    suspend fun deleteProfilePicture(@Path("id") id: String): MessageResponse

    @PUT("api/users/password/reset")
    suspend fun resetPassword(@Body request: PasswordResetRequest): UserResponse
}
