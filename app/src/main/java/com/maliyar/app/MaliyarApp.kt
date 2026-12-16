package com.maliyar.app

import android.app.Application
import com.maliyar.app.di.AppContainer
import kotlinx.coroutines.launch

class MaliyarApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch {
            container.repository.seedDefaults()
        }
    }
}
