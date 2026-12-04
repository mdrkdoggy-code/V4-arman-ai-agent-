package com.example

import android.app.Application
import com.example.core.di.AppContainer
import com.example.service.notification.ArmanNotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ArmanApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ArmanNotificationChannels.ensureBaseChannels(this)
        appScope.launch {
            container.localNotificationScheduler.rescheduleAllActiveNotifications()
        }
    }
}
