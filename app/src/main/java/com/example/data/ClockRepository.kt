package com.example.data

import kotlinx.coroutines.flow.Flow

class ClockRepository(
    private val alarmDao: AlarmDao,
    private val worldCityDao: WorldCityDao,
    private val timerPresetDao: TimerPresetDao
) {
    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()
    val worldCities: Flow<List<WorldCityEntity>> = worldCityDao.observeAll()
    val timerPresets: Flow<List<TimerPresetEntity>> = timerPresetDao.observeAll()

    suspend fun seedDefaultsIfEmpty() {
        if (worldCityDao.count() == 0) {
            worldCityDao.insertAll(
                listOf(
                    WorldCityEntity(cityName = "Ahmedabad", countryName = "India", timeZoneId = "Asia/Kolkata", sortOrder = 0),
                    WorldCityEntity(cityName = "London", countryName = "United Kingdom", timeZoneId = "Europe/London", sortOrder = 1),
                    WorldCityEntity(cityName = "New York", countryName = "United States", timeZoneId = "America/New_York", sortOrder = 2),
                    WorldCityEntity(cityName = "Dubai", countryName = "UAE", timeZoneId = "Asia/Dubai", sortOrder = 3),
                    WorldCityEntity(cityName = "Tokyo", countryName = "Japan", timeZoneId = "Asia/Tokyo", sortOrder = 4)
                )
            )
        }
        if (timerPresetDao.count() == 0) {
            timerPresetDao.insertAll(
                listOf(
                    TimerPresetEntity(label = "Tea", durationSeconds = 180),
                    TimerPresetEntity(label = "Boil Egg", durationSeconds = 420),
                    TimerPresetEntity(label = "Quick Break", durationSeconds = 300),
                    TimerPresetEntity(label = "Stretch", durationSeconds = 600),
                    TimerPresetEntity(label = "Focus", durationSeconds = 1500)
                )
            )
        }
    }

    suspend fun getAlarmById(id: Int): AlarmEntity? = alarmDao.getById(id)
    suspend fun getEnabledAlarms(): List<AlarmEntity> = alarmDao.getEnabledAlarms()
    suspend fun saveAlarm(alarm: AlarmEntity): Long = alarmDao.insert(alarm)
    suspend fun updateAlarm(alarm: AlarmEntity) = alarmDao.update(alarm)
    suspend fun deleteAlarm(alarm: AlarmEntity) = alarmDao.delete(alarm)

    suspend fun addWorldCity(city: CityZoneOption) {
        if (worldCityDao.exists(city.timeZoneId, city.city) == 0) {
            val nextOrder = worldCityDao.count()
            worldCityDao.insert(
                WorldCityEntity(
                    cityName = city.city,
                    countryName = city.country,
                    timeZoneId = city.timeZoneId,
                    sortOrder = nextOrder
                )
            )
        }
    }

    suspend fun deleteWorldCity(city: WorldCityEntity) = worldCityDao.delete(city)

    suspend fun addTimerPreset(label: String, durationSeconds: Int) {
        timerPresetDao.insert(
            TimerPresetEntity(
                label = label.trim().ifEmpty { "Timer" },
                durationSeconds = durationSeconds
            )
        )
    }

    suspend fun deleteTimerPreset(preset: TimerPresetEntity) = timerPresetDao.delete(preset)
}
