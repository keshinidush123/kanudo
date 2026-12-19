package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.example.ChronoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(EXTRA_ALARM_LABEL).orEmpty()
        val vibrate = intent.getBooleanExtra(EXTRA_ALARM_VIBRATE, true)
        val snoozeMin = intent.getIntExtra(EXTRA_ALARM_SNOOZE_MIN, 10)
        val ringtoneUri = intent.getStringExtra(EXTRA_ALARM_RINGTONE_URI)

        val app = context.applicationContext as? ChronoApplication ?: return

        when (intent.action) {
            ACTION_ALARM_TRIGGER -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = powerManager.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "chrono:alarm_wakelock"
                )
                wakeLock.acquire(10_000L)

                AlarmAlertPlayer.start(context, ringtoneUri, vibrate, isTimer = false)
                NotificationHelper.showAlarmNotification(
                    context = context,
                    alarmId = alarmId,
                    label = label,
                    vibrate = vibrate,
                    snoozeMinutes = snoozeMin,
                    ringtoneUri = ringtoneUri
                )

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val alarm = app.repository.getAlarmById(alarmId)
                        if (alarm != null) {
                            if (alarm.repeatDaysMask == 0) {
                                app.repository.updateAlarm(alarm.copy(isEnabled = false))
                            } else {
                                app.alarmScheduler.schedule(alarm)
                            }
                        }
                    } finally {
                        if (wakeLock.isHeld) wakeLock.release()
                        pendingResult.finish()
                    }
                }
            }

            ACTION_ALARM_SNOOZE -> {
                AlarmAlertPlayer.stop()
                NotificationHelper.cancelAlarmNotification(context, alarmId)
                app.alarmScheduler.scheduleSnooze(alarmId, snoozeMin, label, vibrate, ringtoneUri)
            }

            ACTION_ALARM_DISMISS -> {
                AlarmAlertPlayer.stop()
                NotificationHelper.cancelAlarmNotification(context, alarmId)
            }
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.example.chrono.ACTION_ALARM_TRIGGER"
        const val ACTION_ALARM_SNOOZE = "com.example.chrono.ACTION_ALARM_SNOOZE"
        const val ACTION_ALARM_DISMISS = "com.example.chrono.ACTION_ALARM_DISMISS"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_LABEL = "extra_alarm_label"
        const val EXTRA_ALARM_VIBRATE = "extra_alarm_vibrate"
        const val EXTRA_ALARM_SNOOZE_MIN = "extra_alarm_snooze_min"
        const val EXTRA_ALARM_RINGTONE_URI = "extra_alarm_ringtone_uri"
    }
}
