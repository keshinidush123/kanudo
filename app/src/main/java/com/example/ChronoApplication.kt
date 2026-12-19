package com.example

import android.app.Application
import com.example.alarm.AlarmScheduler
import com.example.alarm.NotificationHelper
import com.example.data.ChronoDatabase
import com.example.data.ClockRepository
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ChronoApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ChronoDatabase
        private set
    lateinit var repository: ClockRepository
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var alarmScheduler: AlarmScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        database = ChronoDatabase.getInstance(this)
        repository = ClockRepository(
            alarmDao = database.alarmDao(),
            worldCityDao = database.worldCityDao(),
            timerPresetDao = database.timerPresetDao()
        )
        preferencesRepository = PreferencesRepository(this)
        alarmScheduler = AlarmScheduler(this)
        NotificationHelper.createChannels(this)

        applicationScope.launch {
            repository.seedDefaultsIfEmpty()
        }
    }
}
