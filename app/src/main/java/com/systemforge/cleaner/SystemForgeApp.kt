package com.systemforge.cleaner

import android.app.Application
import com.systemforge.cleaner.data.AppContainer

class SystemForgeApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
