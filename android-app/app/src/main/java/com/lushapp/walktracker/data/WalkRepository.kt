package com.lushapp.walktracker.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User settings plus steps added by hand. Sensor steps live in [StepStore];
 * a day's total is manual + sensor (see [mergeDays]).
 */
object WalkRepository {
    private const val PREFS = "walk_tracker_app"
    private const val KEY_GOAL = "goal"
    private const val KEY_TRACKING = "tracking"
    private const val KEY_MANUAL = "manual"
    private const val KEY_HEIGHT = "height_cm"
    private const val KEY_WEIGHT = "weight_kg"
    private const val KEY_IMPERIAL = "imperial"
    private const val KEY_ONBOARDED = "onboarded"

    const val DEFAULT_GOAL = 8000
    const val MIN_GOAL = 1000
    const val MAX_GOAL = 100_000

    private lateinit var prefs: SharedPreferences

    private val _goal = MutableStateFlow(DEFAULT_GOAL)
    val goal: StateFlow<Int> = _goal.asStateFlow()

    /** Live step counter on/off. On by default, like the previous build. */
    private val _tracking = MutableStateFlow(true)
    val tracking: StateFlow<Boolean> = _tracking.asStateFlow()

    private val _manual = MutableStateFlow<Map<String, Int>>(emptyMap())
    val manual: StateFlow<Map<String, Int>> = _manual.asStateFlow()

    private val _profile = MutableStateFlow(Profile())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private val _onboarded = MutableStateFlow(false)
    val onboarded: StateFlow<Boolean> = _onboarded.asStateFlow()

    @Synchronized
    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _goal.value = prefs.getInt(KEY_GOAL, DEFAULT_GOAL)
        _tracking.value = prefs.getBoolean(KEY_TRACKING, true)
        _manual.value = StepStore.decode(prefs.getString(KEY_MANUAL, null))
        _profile.value = Profile(
            heightCm = prefs.getInt(KEY_HEIGHT, Profile.DEFAULT_HEIGHT),
            weightKg = prefs.getInt(KEY_WEIGHT, Profile.DEFAULT_WEIGHT),
            imperial = prefs.getBoolean(KEY_IMPERIAL, false),
        )
        _onboarded.value = prefs.getBoolean(KEY_ONBOARDED, false)
    }

    fun setProfile(p: Profile) {
        val clean = p.copy(
            heightCm = p.heightCm.coerceIn(100, 230),
            weightKg = p.weightKg.coerceIn(30, 250),
        )
        _profile.value = clean
        prefs.edit()
            .putInt(KEY_HEIGHT, clean.heightCm)
            .putInt(KEY_WEIGHT, clean.weightKg)
            .putBoolean(KEY_IMPERIAL, clean.imperial)
            .apply()
    }

    fun setOnboarded() {
        _onboarded.value = true
        prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
    }

    fun setGoal(goal: Int) {
        val g = goal.coerceIn(MIN_GOAL, MAX_GOAL)
        _goal.value = g
        prefs.edit().putInt(KEY_GOAL, g).apply()
    }

    fun setTracking(on: Boolean) {
        _tracking.value = on
        prefs.edit().putBoolean(KEY_TRACKING, on).apply()
    }

    @Synchronized
    fun addSteps(amount: Int) {
        val key = StepStore.today()
        val next = HashMap(_manual.value)
        next[key] = ((next[key] ?: 0) + amount).coerceAtLeast(0)
        saveManual(next)
    }

    /** Clears every recorded step: manual and sensor, today and history. */
    @Synchronized
    fun resetProgress() {
        saveManual(emptyMap())
        StepStore.resetAll()
    }

    /** Used once by [LegacyMigration]. */
    @Synchronized
    fun importLegacy(goal: Int?, tracking: Boolean?, manual: Map<String, Int>) {
        goal?.let { setGoal(it) }
        tracking?.let { setTracking(it) }
        if (manual.isNotEmpty()) {
            val next = HashMap(_manual.value)
            manual.forEach { (k, v) -> next[k] = (next[k] ?: 0) + v }
            saveManual(next)
        }
    }

    private fun saveManual(map: Map<String, Int>) {
        _manual.value = map
        prefs.edit().putString(KEY_MANUAL, StepStore.encode(map)).apply()
    }
}

fun mergeDays(manual: Map<String, Int>, sensor: Map<String, Int>): Map<String, Int> {
    val out = HashMap(manual)
    sensor.forEach { (k, v) -> out[k] = (out[k] ?: 0) + v }
    return out
}
