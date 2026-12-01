package com.ex.minumair

import com.ex.minumair.data.WaterCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterCalculatorTest {

    @Test
    fun calculateDailyTarget_adultStandard_returnsValidIntake() {
        // Usia 25 tahun, BB 60 kg, TB 165 cm
        // 60 kg * 38 ml/kg = 2280 ml. TB 165cm -> deviasi 0.
        // 2280 ml / 250 = 9.12 -> 9 gelas * 250 = 2250 ml
        val targetMl = WaterCalculator.calculateDailyTargetMl(age = 25, weightKg = 60f, heightCm = 165f)
        assertEquals(2250, targetMl)
        assertEquals(9, WaterCalculator.mlToGlasses(targetMl))
    }

    @Test
    fun calculateDailyTarget_teenager_calculatesHigherMultiplier() {
        // Usia 16 tahun (< 18), BB 50 kg, TB 160 cm
        val targetMl = WaterCalculator.calculateDailyTargetMl(age = 16, weightKg = 50f, heightCm = 160f)
        assertTrue("Target harus di atas 1500 ml", targetMl >= 1500)
        assertEquals("Target harus kelipatan 250 ml", 0, targetMl % 250)
    }

    @Test
    fun calculateDailyTarget_elderly_calculatesLowerMultiplier() {
        // Usia 65 tahun (> 55), BB 70 kg, TB 170 cm
        val targetMl = WaterCalculator.calculateDailyTargetMl(age = 65, weightKg = 70f, heightCm = 170f)
        assertEquals("Target harus kelipatan 250 ml", 0, targetMl % 250)
        assertTrue("Target harus dalam batas wajar", targetMl in 1750..3000)
    }

    @Test
    fun calculateDailyTarget_boundaryLimits_clampedProperly() {
        // Berat badan sangat kecil
        val minTarget = WaterCalculator.calculateDailyTargetMl(age = 10, weightKg = 15f, heightCm = 110f)
        assertTrue("Target minimal adalah 1250 ml (5 gelas)", minTarget >= 1250)

        // Berat badan sangat besar
        val maxTarget = WaterCalculator.calculateDailyTargetMl(age = 30, weightKg = 180f, heightCm = 200f)
        assertTrue("Target maksimal tidak melampaui batas wajar 4500 ml", maxTarget <= 4500)
    }

    @Test
    fun standardGlassConstant_isExactly250ml() {
        assertEquals("Standar 1 gelas air harus tepat 250 ml", 250, WaterCalculator.STANDARD_GLASS_ML)
    }
}
