package ca.eyeeh.app

import android.app.Application
import ca.eyeeh.app.di.AppContainer
import ca.eyeeh.app.worker.OutageNotificationHelper

class EyeEhApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        OutageNotificationHelper.ensureChannel(this)
    }
}
