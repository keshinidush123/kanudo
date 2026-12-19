package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity
import java.util.Calendar

object AlarmDays {
    const val SUN = 1 shl 0 // 1
    const val MON = 1 shl 1 // 2
    const val TUE = 1 shl 2 // 4
    const val WED = 1 shl 3 // 8
    const val THU = 1 shl 4 // 16
    const val FRI = 1 shl 5 // 32
    const val SAT = 1 shl 6 // 64
    const val ALL = SUN or MON or TUE or WED or THU or FRI or SAT
    const val WEEKDAYS = MON or TUE or WED or THU or FRI
    const val WEEKENDS = SUN or SAT

    val orderedBits = listOf(SUN, MON, TUE, WED, THU, FRI, SAT)

    fun bitForCalendarDay(calendarDay: Int): Int = when (calendarDay) {
        Calendar.SUNDAY -> SUN
        Calendar.MONDAY -> MON
        Calendar.TUESDAY -> TUE
        Calendar.WEDNESDAY -> WED
        Calendar.THURSDAY -> THU
        Calendar.FRIDAY -> FRI
        Calendar.SATURDAY -> SAT
        else -> 0
    }
}

class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val bit = AlarmDays.bitForCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
            if ((repeatDaysMask and bit) != 0 && cal.timeInMillis > nowMillis) {
                return cal.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancel(alarm.id)
            return null
        }
        val triggerAt = computeNextTriggerMillis(alarm.hour, alarm.minute, alarm.repeatDaysMask)
        scheduleExact(alarm.id, triggerAt, alarm.label, alarm.vibrate, alarm.snoozeMinutes, alarm.ringtoneUri)
        return triggerAt
    }

    fun scheduleSnooze(
        alarmId: Int,
        minutes: Int,
        label: String,
        vibrate: Boolean,
        ringtoneUri: String?
    ) {
        val triggerAt = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        scheduleExact(alarmId, triggerAt, label, vibrate, minutes, ringtoneUri)
    }

    private fun scheduleExact(
        alarmId: Int,
        triggerAtMillis: Long,
        label: String,
        vibrate: Boolean,
        snoozeMinutes: Int,
        ringtoneUri: String?
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_MIN, snoozeMinutes)
            putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarmId + 50_000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancel(alarmId: Int) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_TRIGGER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}
