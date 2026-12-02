package com.example

import android.app.Application
import com.example.data.local.RadioStationCatalog
import com.example.data.local.db.RadioStationDao
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class NajmApplication : Application() {

    @Inject lateinit var radioStationDao: RadioStationDao

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            runCatching {
                val existing = radioStationDao.observeStations().first()
                if (existing.isEmpty()) {
                    radioStationDao.insertAll(RadioStationCatalog.defaultStations)
                }
            }
        }
    }
}
