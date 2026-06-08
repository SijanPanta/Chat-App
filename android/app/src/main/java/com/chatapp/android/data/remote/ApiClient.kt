package com.chatapp.android.data.remote

import com.chatapp.android.BuildConfig
import com.chatapp.android.data.local.SessionStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class ApiClient(
    private val sessionStore: SessionStore,
    json: Json,
    private val sessionExpired: MutableSharedFlow<Unit>,
) {
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = runBlocking { sessionStore.token() }
            val request = chain.request().newBuilder().apply {
                if (!token.isNullOrBlank()) header("Authorization", "Bearer $token")
            }.build()
            val response = chain.proceed(request)
            if (response.code == 401 && !token.isNullOrBlank()) {
                runBlocking { sessionStore.clear() }
                sessionExpired.tryEmit(Unit)
            }
            response
        }
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            },
        )
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("${BuildConfig.BASE_URL}/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val userApi: UserApi = retrofit.create(UserApi::class.java)
    val postApi: PostApi = retrofit.create(PostApi::class.java)
}
