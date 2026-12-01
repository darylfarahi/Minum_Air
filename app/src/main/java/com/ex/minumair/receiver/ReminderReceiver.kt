package com.ex.minumair.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.util.NotificationHelper
import com.ex.minumair.util.WaterReminderManager
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val repository = WaterRepository(context)
        if (!repository.isReminderEnabled()) return

        val now = Calendar.getInstance()
        val currentHour = now.get(Calendar.HOUR_OF_DAY)

        // Hanya tampilkan notifikasi di rentang jam 06:00 sampai 22:00
        if (currentHour in WaterReminderManager.START_HOUR until WaterReminderManager.END_HOUR) {
            NotificationHelper.showReminderNotification(context)
        }

        // Selalu jadwalkan pemicu berikutnya
        WaterReminderManager.scheduleNextReminder(context)
    }
}
