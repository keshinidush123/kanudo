package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.AlarmAlertActivity
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_ALARMS = "chrono_alarms_channel"
    const val CHANNEL_TIMERS = "chrono_timers_channel"
    const val ALARM_NOTIFICATION_BASE = 2000
    const val TIMER_NOTIFICATION_BASE = 4000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Offline scheduled alarm alerts"
            setSound(alarmSound, alarmAttributes)
            enableVibration(true)
            setBypassDnd(true)
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMERS,
            "Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Countdown timer completion alerts"
            enableVibration(true)
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(timerChannel)
    }

    fun showAlarmNotification(
        context: Context,
        alarmId: Int,
        label: String,
        vibrate: Boolean,
        snoozeMinutes: Int,
        ringtoneUri: String?
    ) {
        createChannels(context)
        val displayLabel = label.ifBlank { "Alarm" }

        val fullScreenIntent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, displayLabel)
            putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_MIN, snoozeMinutes)
            putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId + 10_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_SNOOZE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_ALARM_LABEL, displayLabel)
            putExtra(AlarmReceiver.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(AlarmReceiver.EXTRA_ALARM_SNOOZE_MIN, snoozeMinutes)
            putExtra(AlarmReceiver.EXTRA_ALARM_RINGTONE_URI, ringtoneUri)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_DISMISS
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId + 30_000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_chrono_notif)
            .setContentTitle(displayLabel)
            .setContentText("Chrono Alarm")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ALARM_NOTIFICATION_BASE + alarmId, notification)
        }
    }

    fun showTimerFinishedNotification(context: Context, timerId: Int, label: String) {
        createChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            timerId + 40_000,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", 2)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_TIMERS)
            .setSmallIcon(R.drawable.ic_chrono_notif)
            .setContentTitle(label.ifBlank { "Timer" })
            .setContentText("Time is up!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(TIMER_NOTIFICATION_BASE + timerId, notification)
        }
    }

    fun cancelAlarmNotification(context: Context, alarmId: Int) {
        NotificationManagerCompat.from(context).cancel(ALARM_NOTIFICATION_BASE + alarmId)
    }
}
