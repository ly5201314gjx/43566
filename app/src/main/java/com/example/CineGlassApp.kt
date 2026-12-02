package com.example

import android.app.Application
import com.example.data.download.VideoDownloadEngine
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.MacCmsApiClient
import com.example.data.repository.CineRepository

class CineGlassApp : Application() {

    lateinit var repository: CineRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getInstance(this)
        val settingsDataStore = SettingsDataStore(this)
        val apiClient = MacCmsApiClient()
        val downloadEngine = VideoDownloadEngine(this, database.downloadTaskDao())
        repository = CineRepository(
            db = database,
            settingsDataStore = settingsDataStore,
            apiClient = apiClient,
            downloadEngine = downloadEngine
        )
    }
}
