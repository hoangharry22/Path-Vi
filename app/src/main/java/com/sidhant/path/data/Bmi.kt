package com.sidhant.path.data

import kotlin.math.roundToInt

/**
 * Adult BMI with the WHO cut-offs for Asian populations (overweight from 23, obese from 25),
 * which are also the ones used in Vietnam.
 */
enum class BmiCategory(val from: Float) {
    UNDERWEIGHT(0f),
    NORMAL(18.5f),
    OVERWEIGHT(23f),
    OBESE(25f)
}

data class Bmi(val value: Float) {
    val category: BmiCategory = BmiCategory.entries.last { value >= it.from }

    /** Position on the displayed scale, from 0 (left end) to 1 (right end). */
    val scalePosition: Float = scalePositionOf(value)

    companion object {
        const val SCALE_MIN = 15f
        const val SCALE_MAX = 30f

        fun scalePositionOf(value: Float): Float =
            ((value - SCALE_MIN) / (SCALE_MAX - SCALE_MIN)).coerceIn(0f, 1f)

        /** Null until both measurements are known. */
        fun of(heightCm: Int, weightKg: Int): Bmi? {
            if (heightCm !in BodyMetrics.HEIGHT_RANGE_CM || weightKg !in BodyMetrics.WEIGHT_RANGE_KG) return null
            val meters = heightCm / 100f
            // Rounded first so that the category always matches the number on screen.
            return Bmi((weightKg / (meters * meters) * 10).roundToInt() / 10f)
        }
    }
}
