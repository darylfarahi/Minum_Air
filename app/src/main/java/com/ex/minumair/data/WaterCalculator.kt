package com.ex.minumair.data

import kotlin.math.roundToInt

object WaterCalculator {

    const val STANDARD_GLASS_ML = 250

    /**
     * Menghitung rekomendasi kebutuhan air harian (ml)
     * berdasarkan usia, berat badan (kg), dan tinggi badan (cm).
     *
     * Standar medis/gizi (WHO/EFSA):
     * - Dasar BB: 30-40 ml/kg tergantung kelompok usia.
     * - Koreksi TB: Menyesuaikan luas permukaan tubuh (Body Surface Area).
     *
     * Hasil dibulatkan ke kelipatan 250 ml (satuan gelas standar).
     */
    fun calculateDailyTargetMl(age: Int, weightKg: Float, heightCm: Float): Int {
        if (weightKg <= 0f) return 2000 // default standar 8 gelas

        // 1. Kebutuhan dasar per kg berat badan berdasarkan usia
        val mlPerKg = when {
            age < 18 -> 40f
            age in 18..30 -> 38f
            age in 31..55 -> 35f
            else -> 30f
        }
        var targetMl = weightKg * mlPerKg

        // 2. Koreksi tinggi badan (deviasi dari tinggi rata-rata 165 cm)
        if (heightCm > 0f) {
            val heightDiff = heightCm - 165f
            targetMl += (heightDiff / 5f) * 40f
        }

        // 3. Batas wajar (minimal 1250 ml / 5 gelas, maksimal 4500 ml / 18 gelas)
        val clampedMl = targetMl.coerceIn(1250f, 4500f)

        // 4. Pembulatan ke kelipatan 250 ml (satuan 1 gelas standar)
        val glasses = (clampedMl / STANDARD_GLASS_ML).roundToInt().coerceAtLeast(5)
        return glasses * STANDARD_GLASS_ML
    }

    fun mlToGlasses(ml: Int): Int {
        return (ml.toFloat() / STANDARD_GLASS_ML).roundToInt()
    }
}
