package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.GoogleSheetsClientFactory
import com.example.data.remote.NetworkMonitor
import com.example.data.repository.FinanceRepository

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val preferencesManager: PreferencesManager = PreferencesManager(application)
    val networkMonitor: NetworkMonitor = NetworkMonitor(application)
    val sheetsService = GoogleSheetsClientFactory.create()

    val financeRepository: FinanceRepository = FinanceRepository(
        context = application,
        dao = database.financeDao(),
        preferencesManager = preferencesManager,
        networkMonitor = networkMonitor,
        sheetsService = sheetsService
    )
}

class ArusKasApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
