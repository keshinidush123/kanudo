package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmEntity::class,
        WorldCityEntity::class,
        TimerPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChronoDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun worldCityDao(): WorldCityDao
    abstract fun timerPresetDao(): TimerPresetDao

    companion object {
        @Volatile
        private var INSTANCE: ChronoDatabase? = null

        fun getInstance(context: Context): ChronoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChronoDatabase::class.java,
                    "chrono_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
