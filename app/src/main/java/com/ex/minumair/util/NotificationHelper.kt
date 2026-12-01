package com.ex.minumair.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ex.minumair.MainActivity
import com.ex.minumair.R
import com.ex.minumair.data.WaterRepository
import com.ex.minumair.receiver.QuickDrinkReceiver

object NotificationHelper {

    const val CHANNEL_ID = "water_reminder_channel"
    private const val CHANNEL_NAME = "Pengingat Minum Air"
    private const val CHANNEL_DESC = "Notifikasi pengingat minum air terjadwal (06:00 - 22:00)"
    const val NOTIFICATION_ID = 1001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableVibration(true)
                enableLights(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun safeNotify(context: Context, id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    fun showReminderNotification(context: Context) {
        createNotificationChannel(context)

        val repository = WaterRepository(context)
        val todayConsumed = repository.getTodayConsumedMl()
        val target = repository.getTargetMl()
        val percent = if (target > 0) (todayConsumed * 100 / target) else 0

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val quickDrinkIntent = Intent(context, QuickDrinkReceiver::class.java)
        val quickDrinkPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            quickDrinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle("Waktunya Minum Air! 💧")
            .setContentText("Ayo minum 1 gelas (250 ml). Hari ini: $todayConsumed / $target ml ($percent%)")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Jangan biarkan tubuhmu dehidrasi! Yuk minum 1 gelas air standar (250 ml).\n" +
                            "Progress hari ini: $todayConsumed dari $target ml ($percent%)."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                R.drawable.ic_water_drop,
                "+250 ml (Minum Sekarang)",
                quickDrinkPendingIntent
            )
            .build()

        safeNotify(context, NOTIFICATION_ID, notification)
    }

    fun showDrinkConfirmedNotification(context: Context, newTotalMl: Int, targetMl: Int) {
        createNotificationChannel(context)

        val percent = if (targetMl > 0) (newTotalMl * 100 / targetMl) else 0

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle("Segelas Air Tercatat! 💧")
            .setContentText("+250 ml ditambahkan. Total hari ini: $newTotalMl / $targetMl ml ($percent%)")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .build()

        safeNotify(context, NOTIFICATION_ID, notification)
    }
}
