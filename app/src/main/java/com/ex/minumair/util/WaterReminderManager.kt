package com.ex.minumair.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.receiver.ReminderReceiver
import java.util.Calendar

object WaterReminderManager {

    private const val REQUEST_CODE_REMINDER = 2001
    const val START_HOUR = 6   // Jam 6 pagi (06:00)
    const val END_HOUR = 22    // Jam 10 malam (22:00)

    fun scheduleNextReminder(context: Context) {
        val repository = WaterRepository(context)
        if (!repository.isReminderEnabled()) {
            cancelReminder(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = getReminderPendingIntent(context)

        val intervalMillis = repository.getReminderIntervalMinutes() * 60 * 1000L
        val nextTriggerTime = calculateNextTriggerTime(intervalMillis)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTriggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    nextTriggerTime,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Jika Android 12+ menolak exact alarm tanpa permission
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                nextTriggerTime,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = getReminderPendingIntent(context)
        alarmManager.cancel(pendingIntent)
    }

    private fun getReminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Menghitung waktu pemicu berikutnya dalam rentang jam 06:00 sampai 22:00.
     */
    fun calculateNextTriggerTime(intervalMillis: Long): Long {
        val now = Calendar.getInstance()
        val currentHour = now.get(Calendar.HOUR_OF_DAY)

        val candidate = Calendar.getInstance()

        when {
            // Sebelum jam 6 pagi: jadwalkan tepat jam 6 pagi hari ini
            currentHour < START_HOUR -> {
                candidate.set(Calendar.HOUR_OF_DAY, START_HOUR)
                candidate.set(Calendar.MINUTE, 0)
                candidate.set(Calendar.SECOND, 0)
                candidate.set(Calendar.MILLISECOND, 0)
                return candidate.timeInMillis
            }
            // Sudah lewat jam 10 malam: jadwalkan jam 6 pagi besok
            currentHour >= END_HOUR -> {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
                candidate.set(Calendar.HOUR_OF_DAY, START_HOUR)
                candidate.set(Calendar.MINUTE, 0)
                candidate.set(Calendar.SECOND, 0)
                candidate.set(Calendar.MILLISECOND, 0)
                return candidate.timeInMillis
            }
            // Sedang di antara jam 6 pagi dan jam 10 malam:
            else -> {
                candidate.timeInMillis = now.timeInMillis + intervalMillis
                val candidateHour = candidate.get(Calendar.HOUR_OF_DAY)
                // Jika waktu berikutnya melampaui jam 22:00, alihkan ke jam 06:00 besok
                if (candidateHour >= END_HOUR || candidate.get(Calendar.DAY_OF_YEAR) != now.get(Calendar.DAY_OF_YEAR)) {
                    val tomorrow = Calendar.getInstance()
                    tomorrow.add(Calendar.DAY_OF_YEAR, 1)
                    tomorrow.set(Calendar.HOUR_OF_DAY, START_HOUR)
                    tomorrow.set(Calendar.MINUTE, 0)
                    tomorrow.set(Calendar.SECOND, 0)
                    tomorrow.set(Calendar.MILLISECOND, 0)
                    return tomorrow.timeInMillis
                }
                return candidate.timeInMillis
            }
        }
    }
}
