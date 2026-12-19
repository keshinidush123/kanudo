package com.example.ui

import com.example.alarm.AlarmDays
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object TimeFormatters {
    fun formatHourMinute(hour24: Int, minute: Int, is24Hour: Boolean): Pair<String, String> {
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", hour24, minute) to ""
        } else {
            val amPm = if (hour24 < 12) "AM" else "PM"
            val hour12 = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            String.format(Locale.US, "%d:%02d", hour12, minute) to amPm
        }
    }

    fun formatDateLabel(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val sdf = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        sdf.timeZone = timeZone
        return sdf.format(Date(epochMillis))
    }

    fun formatFullDate(epochMillis: Long): String {
        val sdf = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault())
        return sdf.format(Date(epochMillis))
    }

    fun formatZoneOffsetDiff(targetZoneId: String, nowMillis: Long, strings: ChronoStrings): String {
        val localTz = TimeZone.getDefault()
        val targetTz = TimeZone.getTimeZone(targetZoneId)
        val diffMillis = targetTz.getOffset(nowMillis) - localTz.getOffset(nowMillis)
        if (diffMillis == 0) return strings.sameTime

        val sign = if (diffMillis > 0) "+" else "-"
        val totalMinutes = abs(diffMillis) / 60_000
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (mins == 0) {
            "${sign}${hours}h"
        } else {
            "${sign}${hours}h ${mins}m"
        }
    }

    fun formatRelativeDay(targetZoneId: String, nowMillis: Long, strings: ChronoStrings): String {
        val localCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val targetCal = Calendar.getInstance(TimeZone.getTimeZone(targetZoneId)).apply {
            timeInMillis = nowMillis
        }
        val localDay = localCal.get(Calendar.YEAR) * 1000 + localCal.get(Calendar.DAY_OF_YEAR)
        val targetDay = targetCal.get(Calendar.YEAR) * 1000 + targetCal.get(Calendar.DAY_OF_YEAR)
        return when {
            targetDay > localDay -> strings.tomorrow
            targetDay < localDay -> strings.yesterday
            else -> strings.today
        }
    }

    fun isDaytimeInZone(targetZoneId: String, nowMillis: Long): Boolean {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(targetZoneId)).apply {
            timeInMillis = nowMillis
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return hour in 6..18
    }

    fun formatRepeatSummary(mask: Int, strings: ChronoStrings): String {
        return when (mask) {
            0 -> strings.once
            AlarmDays.ALL -> strings.everyDay
            AlarmDays.WEEKDAYS -> strings.weekdays
            AlarmDays.WEEKENDS -> strings.weekends
            else -> {
                val labels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                AlarmDays.orderedBits.mapIndexedNotNull { idx, bit ->
                    if ((mask and bit) != 0) labels[idx] else null
                }.joinToString(", ")
            }
        }
    }

    fun formatCountdownUntil(targetMillis: Long, nowMillis: Long): String {
        val diff = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = (diff + 59_999L) / 60_000L
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            append("${mins}m")
        }.trim()
    }

    fun formatTimerDuration(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, sec)
        } else {
            String.format(Locale.US, "%02d:%02d", m, sec)
        }
    }

    fun formatTimerMillis(millis: Long): String {
        val totalSeconds = ((millis + 999L) / 1000L).toInt().coerceAtLeast(0)
        return formatTimerDuration(totalSeconds)
    }

    fun formatStopwatch(elapsedMillis: Long): String {
        val safe = elapsedMillis.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val centis = (safe % 1_000L) / 10L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }
}
