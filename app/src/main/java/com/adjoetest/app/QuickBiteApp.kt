package com.adjoetest.app

import android.app.Application
import android.content.Context
import com.adjoetest.app.user.UserIdStore

class QuickBiteApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    val userIdStore: UserIdStore = UserIdStore(applicationContext)
}
