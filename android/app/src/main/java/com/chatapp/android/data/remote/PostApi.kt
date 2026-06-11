package com.chatapp.android.data.remote

import com.chatapp.android.data.remote.dto.CommentCreatedResponse
import com.chatapp.android.data.remote.dto.CommentsResponse
import com.chatapp.android.data.remote.dto.CreateCommentRequest
import com.chatapp.android.data.remote.dto.CreatePostResponse
import com.chatapp.android.data.remote.dto.LikeResponse
import com.chatapp.android.data.remote.dto.MessageResponse
import com.chatapp.android.data.remote.dto.PostsResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PostApi {
    @GET("api/posts")
    suspend fun getPosts(
        @Query("page") page: Int,
        @Query("limit") limit: Int = 10,
    ): PostsResponse

    @Multipart
    @POST("api/posts")
    suspend fun createPost(
        @Part("content") content: RequestBody,
        @Part postImage: MultipartBody.Part? = null,
        @Part("categories") categories: RequestBody? = null,
    ): CreatePostResponse

    @DELETE("api/posts/{id}")
    suspend fun deletePost(@Path("id") postId: Int): MessageResponse

    @POST("api/posts/{postId}/like")
    suspend fun toggleLike(@Path("postId") postId: Int): LikeResponse

    @GET("api/posts/comments/{postId}")
    suspend fun getComments(
        @Path("postId") postId: Int,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 5,
    ): CommentsResponse

    @POST("api/posts/comments/{postId}")
    suspend fun addComment(
        @Path("postId") postId: Int,
        @Body request: CreateCommentRequest,
    ): CommentCreatedResponse

    @POST("api/posts/comments/{postId}/{commentId}")
    suspend fun addReply(
        @Path("postId") postId: Int,
        @Path("commentId") commentId: Int,
        @Body request: CreateCommentRequest,
    ): CommentCreatedResponse

    @DELETE("api/posts/comments/{commentId}")
    suspend fun deleteComment(@Path("commentId") commentId: Int): MessageResponse
}
