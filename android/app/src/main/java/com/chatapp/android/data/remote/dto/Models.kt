package com.chatapp.android.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class User(
    val userId: String,
    val username: String = "",
    val email: String = "",
    val role: String? = null,
    val profilePicture: String? = null,
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegisterRequest(val username: String, val email: String, val password: String)

@Serializable
data class AuthResponse(val message: String? = null, val token: String, val user: User)

@Serializable
data class Category(val id: Int = 0, val name: String = "")

@Serializable
data class Author(
    val userId: String = "",
    val username: String = "",
    val profilePicture: String? = null,
)

@Serializable
data class Post(
    val postId: Int,
    val userId: String = "",
    val userName: String = "",
    val content: String = "",
    val images: JsonElement? = null,
    val likesCount: Int = 0,
    val isLiked: Boolean = false,
    val createdAt: String? = null,
    val categories: List<Category> = emptyList(),
    val author: Author? = null,
) {
    val imageUrl: String?
        get() = (images as? JsonPrimitive)?.contentOrNull
}

@Serializable
data class PostPage(val count: Int = 0, val rows: List<Post> = emptyList())

@Serializable
data class PostsResponse(val posts: PostPage = PostPage())

@Serializable
data class Comment(
    val id: Int = 0,
    val postId: Int? = null,
    val userId: String = "",
    val content: String = "",
    val parentId: Int? = null,
    val createdAt: String? = null,
    val user: Author? = null,
    val reply: List<Comment> = emptyList(),
)

@Serializable
data class CommentsResponse(
    val comments: List<Comment> = emptyList(),
    val totalPages: Int = 1,
    val currentPage: Int = 1,
)

@Serializable
data class CreateCommentRequest(val content: String)

@Serializable
data class CommentCreatedResponse(
    val postId: Int? = null,
    val userId: String? = null,
    val comment: Comment? = null,
)

@Serializable
data class LikeResponse(val liked: Boolean? = null, val message: String? = null)

@Serializable
data class MessageResponse(val message: String? = null)

@Serializable
data class ApiError(val error: String? = null, val message: String? = null)

@Serializable
data class UserResponse(val message: String? = null, val user: User? = null)

@Serializable
data class UploadResponse(
    val message: String? = null,
    val user: User? = null,
    val url: String? = null,
    val profilePicture: String? = null,
)

@Serializable
data class UpdateUserRequest(val username: String? = null, val email: String? = null)

@Serializable
data class PasswordResetRequest(val oldPassword: String, val newPassword: String)

@Serializable
data class CreatePostResponse(val message: String? = null, val post: Post? = null)
