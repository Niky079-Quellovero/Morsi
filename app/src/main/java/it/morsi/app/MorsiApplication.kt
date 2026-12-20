package it.morsi.app

import android.app.Application
import it.morsi.app.di.AppContainer

class MorsiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
