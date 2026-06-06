package com.chatapp.android.data.remote

import com.chatapp.android.BuildConfig

object Urls {
    fun image(path: String?): String? = when {
        path.isNullOrBlank() -> null
        path.startsWith("http://") || path.startsWith("https://") -> path
        else -> BuildConfig.BASE_URL + path
    }
}
