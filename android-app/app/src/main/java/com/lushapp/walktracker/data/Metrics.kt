package com.lushapp.walktracker.data

import java.util.Locale
import kotlin.math.roundToInt

/** Body measurements used to turn steps into distance and calories. */
data class Profile(
    val heightCm: Int = DEFAULT_HEIGHT,
    val weightKg: Int = DEFAULT_WEIGHT,
    val imperial: Boolean = false,
) {
    companion object {
        const val DEFAULT_HEIGHT = 170
        const val DEFAULT_WEIGHT = 70
    }
}

/**
 * Step-derived numbers. The app and the ongoing notification both use these,
 * so they always agree. Defaults (170 cm, 70 kg) give ~0.71 m per step and
 * ~0.04 kcal per step, close to the previous build's fixed values.
 */
object Metrics {
    private const val STRIDE_PER_HEIGHT = 0.415 // walking stride ≈ 41.5% of height
    private const val KCAL_PER_STEP_PER_KG = 0.00057
    private const val STEPS_PER_MIN = 110.0
    private const val KM_PER_MILE = 1.609344

    fun strideM(p: Profile): Double = p.heightCm * STRIDE_PER_HEIGHT / 100.0

    fun distanceKm(steps: Int, p: Profile = WalkRepository.profile.value): Double =
        steps * strideM(p) / 1000.0

    /** Distance in the user's unit (km or mi). */
    fun distance(steps: Int, p: Profile = WalkRepository.profile.value): Double {
        val km = distanceKm(steps, p)
        return if (p.imperial) km / KM_PER_MILE else km
    }

    fun distanceUnit(p: Profile = WalkRepository.profile.value): String =
        if (p.imperial) "mi" else "km"

    fun formatDistance(steps: Int, decimals: Int = 2, p: Profile = WalkRepository.profile.value): String =
        String.format(Locale.getDefault(), "%.${decimals}f", distance(steps, p))

    fun calories(steps: Int, p: Profile = WalkRepository.profile.value): Int =
        (steps * p.weightKg * KCAL_PER_STEP_PER_KG).roundToInt()

    fun activeMinutes(steps: Int): Int = (steps / STEPS_PER_MIN).roundToInt()
}
