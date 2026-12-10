package com.example

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.network.YouTubeApiClient
import com.example.data.remote.UserFirebaseRepository
import com.example.data.repository.ChannelRepository
import com.example.data.repository.StudioRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    val preferencesManager: PreferencesManager by lazy {
        PreferencesManager(appContext)
    }

    val youTubeApiClient: YouTubeApiClient by lazy {
        YouTubeApiClient()
    }

    val channelRepository: ChannelRepository by lazy {
        ChannelRepository(
            context = appContext,
            channelDao = database.channelDao(),
            apiClient = youTubeApiClient
        )
    }

    val studioRepository: StudioRepository by lazy {
        StudioRepository(
            context = appContext,
            db = database,
            prefs = preferencesManager,
            channelRepository = channelRepository
        )
    }

    val userFirebaseRepository: UserFirebaseRepository by lazy {
        UserFirebaseRepository(context = appContext)
    }
}

fun Context.appContainer(): AppContainer {
    val app = applicationContext
    return if (app is Cast5Application) {
        app.container
    } else {
        AppContainer(app)
    }
}
