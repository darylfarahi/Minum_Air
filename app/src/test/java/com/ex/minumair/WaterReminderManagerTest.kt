package com.ex.minumair

import com.ex.minumair.util.WaterReminderManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WaterReminderManagerTest {

    @Test
    fun reminderConstants_areSixAmToTenPm() {
        assertEquals("Jam mulai pengingat harus jam 6 pagi", 6, WaterReminderManager.START_HOUR)
        assertEquals("Jam selesai pengingat harus jam 10 malam (22:00)", 22, WaterReminderManager.END_HOUR)
    }

    @Test
    fun calculateNextTriggerTime_alwaysWithinAllowedWindowOrNextMorning() {
        val intervalMillis = 90 * 60 * 1000L // 90 menit
        val triggerTime = WaterReminderManager.calculateNextTriggerTime(intervalMillis)

        val cal = Calendar.getInstance().apply { timeInMillis = triggerTime }
        val hour = cal.get(Calendar.HOUR_OF_DAY)

        assertTrue(
            "Waktu pemicu harus berada di antara jam 06:00 sampai 22:00",
            hour in WaterReminderManager.START_HOUR until WaterReminderManager.END_HOUR
        )
    }
}
