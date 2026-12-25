package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.FinanceRepository
import com.example.util.NotificationHelper

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: FinanceRepository by lazy { FinanceRepository(database) }
    val preferences: PreferencesManager by lazy { PreferencesManager(application) }
}

class HomeMoneyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
    }
}
