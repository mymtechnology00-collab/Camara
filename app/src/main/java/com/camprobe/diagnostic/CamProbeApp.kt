package com.camprobe.diagnostic

import android.app.Application
import com.camprobe.diagnostic.di.AppContainer

class CamProbeApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
