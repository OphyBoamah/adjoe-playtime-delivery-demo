package com.adjoetest.app

import android.app.Application
import android.content.Context
import com.adjoetest.app.playtime.AdjoePlaytimeGateway
import com.adjoetest.app.playtime.PlaytimeGateway
import com.adjoetest.app.user.UserIdStore
import io.adjoe.sdk.InitOptions
import io.adjoe.sdk.Playtime
import io.adjoe.sdk.PlaytimeException
import io.adjoe.sdk.PlaytimeInitListener

class QuickBiteApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        initPlaytimeSdk()
    }

    private fun initPlaytimeSdk() {
        val userId = container.userIdStore.getOrCreateUserId()
        val gateway = container.adjoeGateway
        val options = InitOptions(
            sdkHash = BuildConfig.ADJOE_SDK_HASH,
            userId = userId,
        )

        try {
            Playtime.initPlaytime(
                applicationContext,
                options,
                object : PlaytimeInitListener {
                    override fun onSuccess() {
                        gateway.onInitSuccess()
                    }

                    override fun onError(error: PlaytimeException) {
                        gateway.onInitError(error)
                    }
                },
            )
        } catch (error: PlaytimeException) {
            gateway.onInitError(error)
        }
    }
}

class AppContainer(context: Context) {
    val applicationContext: Context = context.applicationContext
    val userIdStore: UserIdStore = UserIdStore(applicationContext)
    internal val adjoeGateway: AdjoePlaytimeGateway = AdjoePlaytimeGateway()
    val playtimeGateway: PlaytimeGateway = adjoeGateway
}
