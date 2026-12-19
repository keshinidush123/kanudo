package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object AlarmAlertPlayer {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    fun start(context: Context, ringtoneUriString: String?, vibrate: Boolean, isTimer: Boolean = false) {
        stop()
        val appContext = context.applicationContext

        runCatching {
            val defaultType = if (isTimer) RingtoneManager.TYPE_NOTIFICATION else RingtoneManager.TYPE_ALARM
            val fallbackUri = RingtoneManager.getDefaultUri(defaultType)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val chosenUri = ringtoneUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: fallbackUri
            val rt = RingtoneManager.getRingtone(appContext, chosenUri)
            rt?.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && !isTimer) {
                rt?.isLooping = true
            }
            rt?.play()
            ringtone = rt
        }

        if (vibrate) {
            runCatching {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    manager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }
                if (vib.hasVibrator()) {
                    val pattern = if (isTimer) longArrayOf(0, 350, 200, 350) else longArrayOf(0, 500, 350, 500, 350)
                    val repeat = if (isTimer) -1 else 0
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(pattern, repeat))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(pattern, repeat)
                    }
                    vibrator = vib
                }
            }
        }
    }

    fun stop() {
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
