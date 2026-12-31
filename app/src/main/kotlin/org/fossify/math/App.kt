package org.fossify.math

import org.fossify.commons.FossifyApp
import org.fossify.math.di.AppContainer

class App : FossifyApp() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
