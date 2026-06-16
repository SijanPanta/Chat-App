package com.chatapp.android.data.repository

import android.content.Context
import android.net.Uri
import com.chatapp.android.data.remote.Multipart
import com.chatapp.android.data.remote.UserApi
import com.chatapp.android.data.remote.dto.PasswordResetRequest
import com.chatapp.android.data.remote.dto.UpdateUserRequest
import com.chatapp.android.data.remote.dto.User

class UserRepository(
    private val userApi: UserApi,
    private val context: Context,
) {
    suspend fun users(): List<User> = userApi.getUsers()

    suspend fun search(query: String): List<User> = userApi.searchUsers(query)

    suspend fun update(id: String, username: String?, email: String?): User? =
        userApi.updateUser(id, UpdateUserRequest(username, email)).user

    suspend fun uploadProfilePicture(id: String, uri: Uri): User? =
        userApi.uploadProfilePicture(id, Multipart.part(context, uri, "profilePicture")).user

    suspend fun deleteProfilePicture(id: String) = userApi.deleteProfilePicture(id)

    suspend fun changePassword(oldPassword: String, newPassword: String) =
        userApi.resetPassword(PasswordResetRequest(oldPassword, newPassword))
}
