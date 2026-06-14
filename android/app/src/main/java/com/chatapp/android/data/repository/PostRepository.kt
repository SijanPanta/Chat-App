package com.chatapp.android.data.repository

import android.content.Context
import android.net.Uri
import com.chatapp.android.data.remote.Multipart
import com.chatapp.android.data.remote.PostApi
import com.chatapp.android.data.remote.dto.Comment
import com.chatapp.android.data.remote.dto.CommentsResponse
import com.chatapp.android.data.remote.dto.CreateCommentRequest
import com.chatapp.android.data.remote.dto.Post
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray

class PostRepository(
    private val postApi: PostApi,
    private val context: Context,
) {
    suspend fun posts(page: Int, limit: Int = 10): List<Post> =
        postApi.getPosts(page, limit).posts.rows

    suspend fun toggleLike(postId: Int): Boolean? = postApi.toggleLike(postId).liked

    suspend fun delete(postId: Int) {
        postApi.deletePost(postId)
    }

    suspend fun comments(postId: Int, page: Int = 1): CommentsResponse =
        postApi.getComments(postId, page)

    suspend fun addComment(postId: Int, content: String): Comment? =
        postApi.addComment(postId, CreateCommentRequest(content)).comment

    suspend fun addReply(postId: Int, commentId: Int, content: String): Comment? =
        postApi.addReply(postId, commentId, CreateCommentRequest(content)).comment

    suspend fun deleteComment(commentId: Int) {
        postApi.deleteComment(commentId)
    }

    suspend fun create(content: String, categories: List<String>, imageUri: Uri?): Post? {
        val categoriesBody = if (categories.isEmpty()) {
            null
        } else {
            Multipart.text(buildJsonArray { categories.forEach { add(it) } }.toString())
        }
        val imagePart = imageUri?.let { Multipart.part(context, it, "postImage") }
        return postApi.createPost(Multipart.text(content), imagePart, categoriesBody).post
    }
}
