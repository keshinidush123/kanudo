package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ChronoApplication
import com.example.alarm.AlarmAlertPlayer
import com.example.alarm.NotificationHelper
import com.example.data.AlarmEntity
import com.example.data.AppLanguage
import com.example.data.ChronoSettings
import com.example.data.CityZoneOption
import com.example.data.ClockFaceConfig
import com.example.data.ClockStyle
import com.example.data.ThemeMode
import com.example.data.TimerPresetEntity
import com.example.data.WorldCityEntity
import com.example.widget.ChronoWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RunningTimer(
    val id: Int,
    val label: String,
    val totalMillis: Long,
    val remainingMillis: Long,
    val isRunning: Boolean,
    val isFinished: Boolean = false,
    val targetElapsedRealtime: Long = 0L
)

data class StopwatchLap(
    val lapNumber: Int,
    val splitMillis: Long,
    val totalMillis: Long
)

data class StopwatchState(
    val isRunning: Boolean = false,
    val elapsedMillis: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
)

class ChronoViewModel(application: Application) : AndroidViewModel(application) {
    private val chronoApp = application as ChronoApplication
    private val repository = chronoApp.repository
    private val prefsRepo = chronoApp.preferencesRepository
    val alarmScheduler = chronoApp.alarmScheduler

    val settings: StateFlow<ChronoSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChronoSettings())

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worldCities: StateFlow<List<WorldCityEntity>> = repository.worldCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timerPresets: StateFlow<List<TimerPresetEntity>> = repository.timerPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private var nextTimerId = 1
    private val _timers = MutableStateFlow<List<RunningTimer>>(emptyList())
    val timers: StateFlow<List<RunningTimer>> = _timers.asStateFlow()

    private var swBaseElapsedRealtime = 0L
    private var swAccumulatedMillis = 0L
    private val _stopwatch = MutableStateFlow(StopwatchState())
    val stopwatch: StateFlow<StopwatchState> = _stopwatch.asStateFlow()

    private var lastDeletedAlarm: AlarmEntity? = null

    init {
        // Wall clock heartbeat for crisp sweeping second hand & live world clocks
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                // 250ms cadence keeps sweeping analog clock and exact second flips smooth without waste
                delay(200L)
            }
        }

        // Active timer ticker
        viewModelScope.launch {
            while (true) {
                val current = _timers.value
                if (current.any { it.isRunning && !it.isFinished }) {
                    val nowElapsed = SystemClock.elapsedRealtime()
                    var newlyFinished: RunningTimer? = null
                    val updated = current.map { t ->
                        if (t.isRunning && !t.isFinished) {
                            val rem = (t.targetElapsedRealtime - nowElapsed).coerceAtLeast(0L)
                            if (rem == 0L) {
                                val finished = t.copy(remainingMillis = 0L, isRunning = false, isFinished = true)
                                newlyFinished = finished
                                finished
                            } else {
                                t.copy(remainingMillis = rem)
                            }
                        } else {
                            t
                        }
                    }
                    _timers.value = updated
                    newlyFinished?.let { finished ->
                        AlarmAlertPlayer.start(getApplication(), null, vibrate = true, isTimer = true)
                        NotificationHelper.showTimerFinishedNotification(
                            getApplication(),
                            finished.id,
                            finished.label
                        )
                    }
                    delay(100L)
                } else {
                    delay(250L)
                }
            }
        }

        // Stopwatch monotonic ticker
        viewModelScope.launch {
            while (true) {
                if (_stopwatch.value.isRunning) {
                    val elapsed = swAccumulatedMillis + (SystemClock.elapsedRealtime() - swBaseElapsedRealtime)
                    _stopwatch.update { it.copy(elapsedMillis = elapsed) }
                    delay(33L)
                } else {
                    delay(120L)
                }
            }
        }
    }

    // ---- Settings ----
    fun set24Hour(enabled: Boolean) = viewModelScope.launch { prefsRepo.set24Hour(enabled) }
    fun setShowSeconds(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowSeconds(enabled) }
    fun setClockStyle(style: ClockStyle) = viewModelScope.launch { prefsRepo.setClockStyle(style) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setLanguage(language: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(language) }
    fun setBedsideBrightness(value: Float) = viewModelScope.launch { prefsRepo.setBedsideBrightness(value) }
    fun updateClockFaceConfig(config: ClockFaceConfig) = viewModelScope.launch {
        prefsRepo.setClockFaceConfig(config, settings.value.is24Hour)
        ChronoWidgetProvider.refreshAll(getApplication())
    }

    // ---- World Cities ----
    fun addWorldCity(option: CityZoneOption) = viewModelScope.launch {
        repository.addWorldCity(option)
    }

    fun deleteWorldCity(city: WorldCityEntity) = viewModelScope.launch {
        repository.deleteWorldCity(city)
    }

    // ---- Alarms ----
    fun saveAlarm(alarm: AlarmEntity) = viewModelScope.launch {
        val insertedId = repository.saveAlarm(alarm).toInt()
        val persisted = if (alarm.id == 0) alarm.copy(id = insertedId) else alarm
        if (persisted.isEnabled) {
            alarmScheduler.schedule(persisted)
        } else {
            alarmScheduler.cancel(persisted.id)
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) = viewModelScope.launch {
        val updated = alarm.copy(isEnabled = enabled)
        repository.updateAlarm(updated)
        if (enabled) {
            alarmScheduler.schedule(updated)
        } else {
            alarmScheduler.cancel(updated.id)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) = viewModelScope.launch {
        lastDeletedAlarm = alarm
        alarmScheduler.cancel(alarm.id)
        repository.deleteAlarm(alarm)
    }

    fun undoDeleteAlarm() = viewModelScope.launch {
        val restored = lastDeletedAlarm ?: return@launch
        lastDeletedAlarm = null
        val newId = repository.saveAlarm(restored.copy(id = 0)).toInt()
        if (restored.isEnabled) {
            alarmScheduler.schedule(restored.copy(id = newId))
        }
    }

    fun nextScheduledAlarmMillis(): Long? {
        val now = _nowMillis.value
        return alarms.value
            .filter { it.isEnabled }
            .minOfOrNull { alarmScheduler.computeNextTriggerMillis(it.hour, it.minute, it.repeatDaysMask, now) }
    }

    // ---- Timers ----
    fun startNewTimer(durationSeconds: Int, label: String, savePreset: Boolean = false) {
        if (durationSeconds <= 0) return
        val totalMs = durationSeconds * 1000L
        val cleanLabel = label.trim().ifEmpty { "Timer" }
        val newTimer = RunningTimer(
            id = nextTimerId++,
            label = cleanLabel,
            totalMillis = totalMs,
            remainingMillis = totalMs,
            isRunning = true,
            isFinished = false,
            targetElapsedRealtime = SystemClock.elapsedRealtime() + totalMs
        )
        _timers.update { listOf(newTimer) + it }
        if (savePreset) {
            viewModelScope.launch {
                repository.addTimerPreset(cleanLabel, durationSeconds)
            }
        }
    }

    fun toggleTimer(id: Int) {
        val nowElapsed = SystemClock.elapsedRealtime()
        _timers.update { list ->
            list.map { t ->
                if (t.id == id && !t.isFinished) {
                    if (t.isRunning) {
                        val rem = (t.targetElapsedRealtime - nowElapsed).coerceAtLeast(0L)
                        t.copy(isRunning = false, remainingMillis = rem)
                    } else {
                        t.copy(isRunning = true, targetElapsedRealtime = nowElapsed + t.remainingMillis)
                    }
                } else {
                    t
                }
            }
        }
    }

    fun addMinuteToTimer(id: Int) {
        val nowElapsed = SystemClock.elapsedRealtime()
        _timers.update { list ->
            list.map { t ->
                if (t.id == id) {
                    val newRem = t.remainingMillis + 60_000L
                    val newTotal = maxOf(t.totalMillis + 60_000L, newRem)
                    if (t.isFinished) {
                        AlarmAlertPlayer.stop()
                    }
                    t.copy(
                        totalMillis = newTotal,
                        remainingMillis = newRem,
                        isFinished = false,
                        isRunning = true,
                        targetElapsedRealtime = nowElapsed + newRem
                    )
                } else t
            }
        }
    }

    fun resetTimer(id: Int) {
        _timers.update { list ->
            list.map { t ->
                if (t.id == id) {
                    if (t.isFinished) AlarmAlertPlayer.stop()
                    t.copy(
                        remainingMillis = t.totalMillis,
                        isRunning = false,
                        isFinished = false,
                        targetElapsedRealtime = 0L
                    )
                } else t
            }
        }
    }

    fun removeTimer(id: Int) {
        val removed = _timers.value.find { it.id == id }
        if (removed?.isFinished == true) {
            AlarmAlertPlayer.stop()
        }
        _timers.update { list -> list.filterNot { it.id == id } }
    }

    fun deleteTimerPreset(preset: TimerPresetEntity) = viewModelScope.launch {
        repository.deleteTimerPreset(preset)
    }

    // ---- Stopwatch ----
    fun toggleStopwatch() {
        val current = _stopwatch.value
        if (current.isRunning) {
            swAccumulatedMillis += SystemClock.elapsedRealtime() - swBaseElapsedRealtime
            _stopwatch.update { it.copy(isRunning = false, elapsedMillis = swAccumulatedMillis) }
        } else {
            swBaseElapsedRealtime = SystemClock.elapsedRealtime()
            _stopwatch.update { it.copy(isRunning = true) }
        }
    }

    fun recordLap() {
        val current = _stopwatch.value
        val total = if (current.isRunning) {
            swAccumulatedMillis + (SystemClock.elapsedRealtime() - swBaseElapsedRealtime)
        } else {
            current.elapsedMillis
        }
        if (total <= 0L) return
        val prevTotal = current.laps.firstOrNull()?.totalMillis ?: 0L
        val split = (total - prevTotal).coerceAtLeast(0L)
        val newLap = StopwatchLap(
            lapNumber = current.laps.size + 1,
            splitMillis = split,
            totalMillis = total
        )
        _stopwatch.update { it.copy(elapsedMillis = total, laps = listOf(newLap) + it.laps) }
    }

    fun resetStopwatch() {
        swAccumulatedMillis = 0L
        swBaseElapsedRealtime = 0L
        _stopwatch.value = StopwatchState()
    }
}
