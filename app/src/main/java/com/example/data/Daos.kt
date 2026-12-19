package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun count(): Int
}

@Dao
interface WorldCityDao {
    @Query("SELECT * FROM world_cities ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<WorldCityEntity>>

    @Query("SELECT COUNT(*) FROM world_cities")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM world_cities WHERE timeZoneId = :tzId AND cityName = :city")
    suspend fun exists(tzId: String, city: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(city: WorldCityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cities: List<WorldCityEntity>)

    @Delete
    suspend fun delete(city: WorldCityEntity)

    @Query("DELETE FROM world_cities WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface TimerPresetDao {
    @Query("SELECT * FROM timer_presets ORDER BY durationSeconds ASC, id ASC")
    fun observeAll(): Flow<List<TimerPresetEntity>>

    @Query("SELECT COUNT(*) FROM timer_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: TimerPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<TimerPresetEntity>)

    @Delete
    suspend fun delete(preset: TimerPresetEntity)

    @Query("DELETE FROM timer_presets WHERE id = :id")
    suspend fun deleteById(id: Int)
}
