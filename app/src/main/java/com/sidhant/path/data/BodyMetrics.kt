package com.sidhant.path.data

/**
 * Distance and calorie estimates scaled to the user's body.
 *
 * The app's original constants (0.705 m and 0.042 kcal per step) correspond to a person of about
 * 170 cm and 70 kg, so they are kept as the reference point. A value of 0 means "not set".
 */
object BodyMetrics {
    const val REFERENCE_HEIGHT_CM = 170
    const val REFERENCE_WEIGHT_KG = 70
    val HEIGHT_RANGE_CM = 100..250
    val WEIGHT_RANGE_KG = 25..300

    private const val REFERENCE_STEP_METERS = 0.705f
    private const val REFERENCE_STEP_KCAL = 0.042f

    fun stepLengthMeters(heightCm: Int): Float =
        REFERENCE_STEP_METERS * heightRatio(heightCm)

    /** Energy grows with the weight moved and with the distance covered by each step. */
    fun kcalPerStep(heightCm: Int, weightKg: Int): Float {
        val weight = if (weightKg in WEIGHT_RANGE_KG) weightKg else REFERENCE_WEIGHT_KG
        return REFERENCE_STEP_KCAL * heightRatio(heightCm) * weight / REFERENCE_WEIGHT_KG
    }

    private fun heightRatio(heightCm: Int): Float {
        val height = if (heightCm in HEIGHT_RANGE_CM) heightCm else REFERENCE_HEIGHT_CM
        return height.toFloat() / REFERENCE_HEIGHT_CM
    }
}
