package com.ex.minumair.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserProfile(
    val age: Int,
    val weightKg: Float,
    val heightCm: Float,
    val targetMl: Int
)

data class DailyRecord(
    val date: String,
    val currentMl: Int,
    val targetMl: Int,
    val completionPercentage: Int = if (targetMl > 0) ((currentMl.toFloat() / targetMl) * 100).toInt() else 0,
    val isTargetReached: Boolean = currentMl >= targetMl
)

data class DrinkLogItem(
    val id: Long,
    val amountMl: Int,
    val timeFormatted: String
)

class WaterRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "minum_air_prefs"

        private const val KEY_AGE = "user_age"
        private const val KEY_WEIGHT = "user_weight"
        private const val KEY_HEIGHT = "user_height"
        private const val KEY_TARGET_ML = "user_target_ml"

        private const val KEY_TODAY_DATE = "today_date"
        private const val KEY_TODAY_CONSUMED = "today_consumed_ml"
        private const val KEY_TODAY_LOGS = "today_logs_json"

        private const val KEY_HISTORY_JSON = "history_records_json"

        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_INTERVAL_MINUTES = "reminder_interval_minutes"

        const val DEFAULT_TARGET_ML = 2000 // 8 gelas @ 250ml
        const val DEFAULT_GLASS_ML = 250
    }

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    init {
        checkAndRotateDay()
    }

    val todayDateString: String
        get() = dateFormat.format(Date())

    /**
     * Memeriksa apakah tanggal sudah berganti. Jika sudah berganti,
     * simpan data hari kemarin ke histori lalu reset intake hari ini.
     */
    fun checkAndRotateDay() {
        val today = todayDateString
        val savedDate = prefs.getString(KEY_TODAY_DATE, null)

        if (savedDate == null) {
            // Pertama kali buka aplikasi
            prefs.edit()
                .putString(KEY_TODAY_DATE, today)
                .putInt(KEY_TODAY_CONSUMED, 0)
                .putString(KEY_TODAY_LOGS, "[]")
                .apply()
        } else if (savedDate != today) {
            // Hari baru! Arsipkan hari kemarin ke histori
            val yesterdayConsumed = prefs.getInt(KEY_TODAY_CONSUMED, 0)
            val currentTarget = getTargetMl()
            saveToHistory(DailyRecord(savedDate, yesterdayConsumed, currentTarget))

            // Reset untuk hari ini
            prefs.edit()
                .putString(KEY_TODAY_DATE, today)
                .putInt(KEY_TODAY_CONSUMED, 0)
                .putString(KEY_TODAY_LOGS, "[]")
                .apply()
        }
    }

    // --- User Profile & Target ---

    fun getUserProfile(): UserProfile {
        val age = prefs.getInt(KEY_AGE, 25)
        val weight = prefs.getFloat(KEY_WEIGHT, 60f)
        val height = prefs.getFloat(KEY_HEIGHT, 165f)
        val target = prefs.getInt(KEY_TARGET_ML, DEFAULT_TARGET_ML)
        return UserProfile(age, weight, height, target)
    }

    fun saveUserProfile(profile: UserProfile) {
        prefs.edit()
            .putInt(KEY_AGE, profile.age)
            .putFloat(KEY_WEIGHT, profile.weightKg)
            .putFloat(KEY_HEIGHT, profile.heightCm)
            .putInt(KEY_TARGET_ML, profile.targetMl)
            .apply()
    }

    fun getTargetMl(): Int {
        return prefs.getInt(KEY_TARGET_ML, DEFAULT_TARGET_ML)
    }

    fun setTargetMl(targetMl: Int) {
        prefs.edit().putInt(KEY_TARGET_ML, targetMl).apply()
    }

    // --- Intake Hari Ini ---

    fun getTodayConsumedMl(): Int {
        checkAndRotateDay()
        return prefs.getInt(KEY_TODAY_CONSUMED, 0)
    }

    /**
     * Tambah minum air hari ini (default 250 ml = 1 gelas)
     * Mengembalikan total yang sudah diminum.
     */
    fun addWater(amountMl: Int = DEFAULT_GLASS_ML): Int {
        checkAndRotateDay()
        val current = getTodayConsumedMl()
        val newTotal = (current + amountMl).coerceAtLeast(0)

        // Catat log jam minum
        val logs = getTodayLogs().toMutableList()
        if (amountMl > 0) {
            logs.add(
                0,
                DrinkLogItem(
                    id = System.currentTimeMillis(),
                    amountMl = amountMl,
                    timeFormatted = timeFormat.format(Date())
                )
            )
        } else if (amountMl < 0 && logs.isNotEmpty()) {
            logs.removeAt(0)
        }

        saveTodayLogs(logs)
        prefs.edit().putInt(KEY_TODAY_CONSUMED, newTotal).apply()
        return newTotal
    }

    /**
     * Kurangi air 250 ml (jika salah pencet)
     */
    fun removeWater(amountMl: Int = DEFAULT_GLASS_ML): Int {
        return addWater(-amountMl)
    }

    fun resetToday() {
        prefs.edit()
            .putInt(KEY_TODAY_CONSUMED, 0)
            .putString(KEY_TODAY_LOGS, "[]")
            .apply()
    }

    fun getTodayLogs(): List<DrinkLogItem> {
        val jsonString = prefs.getString(KEY_TODAY_LOGS, "[]") ?: "[]"
        val list = mutableListOf<DrinkLogItem>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    DrinkLogItem(
                        id = obj.optLong("id", 0L),
                        amountMl = obj.optInt("amountMl", DEFAULT_GLASS_ML),
                        timeFormatted = obj.optString("timeFormatted", "")
                    )
                )
            }
        } catch (_: Exception) { }
        return list
    }

    private fun saveTodayLogs(logs: List<DrinkLogItem>) {
        val jsonArray = JSONArray()
        for (item in logs) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("amountMl", item.amountMl)
                put("timeFormatted", item.timeFormatted)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_TODAY_LOGS, jsonArray.toString()).apply()
    }

    // --- Histori Data Harian ---

    fun getHistory(): List<DailyRecord> {
        val jsonString = prefs.getString(KEY_HISTORY_JSON, "[]") ?: "[]"
        val list = mutableListOf<DailyRecord>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    DailyRecord(
                        date = obj.getString("date"),
                        currentMl = obj.getInt("currentMl"),
                        targetMl = obj.getInt("targetMl")
                    )
                )
            }
        } catch (_: Exception) { }
        return list
    }

    private fun saveToHistory(record: DailyRecord) {
        val currentList = getHistory().toMutableList()
        // Hapus jika sudah ada entri dengan tanggal yang sama agar tidak duplikat
        currentList.removeAll { it.date == record.date }
        currentList.add(0, record) // masukkan di paling atas

        // Batasi histori hingga 60 hari terakhir
        val trimmed = if (currentList.size > 60) currentList.take(60) else currentList

        val jsonArray = JSONArray()
        for (item in trimmed) {
            val obj = JSONObject().apply {
                put("date", item.date)
                put("currentMl", item.currentMl)
                put("targetMl", item.targetMl)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY_JSON, jsonArray.toString()).apply()
    }

    // --- Pengaturan Pengingat ---

    fun isReminderEnabled(): Boolean {
        return prefs.getBoolean(KEY_REMINDER_ENABLED, true)
    }

    fun setReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
    }

    fun getReminderIntervalMinutes(): Int {
        return prefs.getInt(KEY_REMINDER_INTERVAL_MINUTES, 90) // default 90 menit (1.5 jam)
    }

    fun setReminderIntervalMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_REMINDER_INTERVAL_MINUTES, minutes).apply()
    }
}
