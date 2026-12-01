package com.ex.minumair.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.util.WaterReminderManager

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val repository = WaterRepository(context)
            if (repository.isReminderEnabled()) {
                WaterReminderManager.scheduleNextReminder(context)
            }
        }
    }
}
