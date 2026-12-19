package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int, // 0..23
    val minute: Int, // 0..59
    val label: String = "",
    val isEnabled: Boolean = true,
    /** Bitmask: Sun=1, Mon=2, Tue=4, Wed=8, Thu=16, Fri=32, Sat=64. 0 = one-time alarm. */
    val repeatDaysMask: Int = 0,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "Default",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "world_cities")
data class WorldCityEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cityName: String,
    val countryName: String,
    val timeZoneId: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val durationSeconds: Int,
    val createdAt: Long = System.currentTimeMillis()
)
