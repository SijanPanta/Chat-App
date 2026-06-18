package com.chatapp.android

import android.app.Application
import com.chatapp.android.di.AppContainer

class ChatApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
