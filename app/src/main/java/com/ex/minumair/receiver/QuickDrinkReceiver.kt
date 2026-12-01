package com.ex.minumair.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.util.NotificationHelper
import com.ex.minumair.util.WaterReminderManager

class QuickDrinkReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val repository = WaterRepository(context)
        val newTotal = repository.addWater(WaterRepository.DEFAULT_GLASS_ML)
        val target = repository.getTargetMl()

        // Perbarui notifikasi konfirmasi
        NotificationHelper.showDrinkConfirmedNotification(context, newTotal, target)

        // Reschedule reminder setelah minum
        WaterReminderManager.scheduleNextReminder(context)

        Toast.makeText(
            context,
            "Segelas air (250 ml) berhasil dicatat! Total: $newTotal ml",
            Toast.LENGTH_SHORT
        ).show()
    }
}
