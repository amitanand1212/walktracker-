package com.lushapp.walktracker.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Step counts read from the hardware step counter, per day.
 *
 * TYPE_STEP_COUNTER reports the total steps since the device last booted. We
 * keep a per-day baseline so we can report "steps today", and handle the cases
 * that break a naive diff:
 *   - midnight rollover -> the finished day moves into [days] history, and a
 *                          new baseline starts for today
 *   - device reboot     -> the hardware counter restarts at 0, so we rebase
 *   - user reset        -> rebase to the last reading so today restarts at 0
 *
 * The prefs file name and keys are the same ones the previous (React Native)
 * build used, so today's count and the "tracking on" flag survive the update.
 *
 * The service and the UI run in the same process, so [days] is a plain
 * StateFlow: no broadcasts needed.
 */
object StepStore {
    private const val PREFS = "walk_tracker_step_counter"
    private const val KEY_DATE = "date"
    private const val KEY_STEPS = "steps"
    private const val KEY_BASELINE = "baseline"
    private const val KEY_LAST = "last_cumulative"
    private const val KEY_ENABLED = "tracking_enabled"
    private const val KEY_HISTORY = "history"
    private const val KEY_HOURLY = "hourly" // 24 comma-separated counts for KEY_DATE

    /** Days of history kept on disk. */
    private const val MAX_HISTORY_DAYS = 400

    private lateinit var prefs: SharedPreferences
    private val history = HashMap<String, Int>()
    private val _days = MutableStateFlow<Map<String, Int>>(emptyMap())

    /** "yyyy-MM-dd" -> sensor steps, including today. */
    val days: StateFlow<Map<String, Int>> = _days.asStateFlow()

    /** Sensor steps per hour of the day, for the date in [HourlySteps.date]. */
    data class HourlySteps(val date: String?, val hours: List<Int>)

    private val _hourly = MutableStateFlow(HourlySteps(null, List(24) { 0 }))
    val hourly: StateFlow<HourlySteps> = _hourly.asStateFlow()
    private var hours = IntArray(24)

    fun dayKey(date: Date): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun today(): String = dayKey(Date())

    private fun yesterday(): String =
        dayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }.time)

    @Synchronized
    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        history.clear()
        history.putAll(decode(prefs.getString(KEY_HISTORY, null)))
        hours = decodeHours(prefs.getString(KEY_HOURLY, null))
        publish()
    }

    private fun currentHour() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    private fun decodeHours(s: String?): IntArray {
        val parts = s?.split(',')?.mapNotNull { it.toIntOrNull() }
        return if (parts != null && parts.size == 24) parts.toIntArray() else IntArray(24)
    }

    @Synchronized
    fun getTodaySteps(): Int =
        if (prefs.getString(KEY_DATE, null) == today()) prefs.getInt(KEY_STEPS, 0) else 0

    /** Whether the user last left the live counter on (read by BootReceiver). */
    fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** Feeds one cumulative sensor reading in; returns today's steps. */
    @Synchronized
    fun update(cumulative: Float): Int {
        val today = today()
        val storedDate = prefs.getString(KEY_DATE, null)
        val last = prefs.getFloat(KEY_LAST, -1f)
        val prevSteps = prefs.getInt(KEY_STEPS, 0)

        if (storedDate != today) {
            // Close out the previous day into history.
            if (storedDate != null) {
                history[storedDate] = prevSteps
                pruneAndSaveHistory()
            }
            // Readings arrive in batches while the phone sleeps, so the first one
            // of the morning can include steps taken since the last reading. If
            // that reading was yesterday on the same boot, credit them to today
            // rather than dropping them.
            val baseline =
                if (storedDate == yesterday() && last >= 0f && cumulative >= last) last
                else cumulative
            val steps = (cumulative - baseline).toInt().coerceAtLeast(0)
            hours = IntArray(24).also { it[currentHour()] = steps }
            prefs.edit()
                .putString(KEY_DATE, today)
                .putFloat(KEY_BASELINE, baseline)
                .putFloat(KEY_LAST, cumulative)
                .putInt(KEY_STEPS, steps)
                .putString(KEY_HOURLY, hours.joinToString(","))
                .apply()
            publish()
            return steps
        }

        var baseline = prefs.getFloat(KEY_BASELINE, cumulative)
        // A reboot resets the sensor to 0: rebase so today's count keeps climbing.
        if (last >= 0f && cumulative < last) baseline = cumulative - prevSteps

        val steps = (cumulative - baseline).toInt().coerceAtLeast(0)
        val edit = prefs.edit()
            .putFloat(KEY_BASELINE, baseline)
            .putFloat(KEY_LAST, cumulative)
            .putInt(KEY_STEPS, steps)
        if (steps > prevSteps) {
            hours[currentHour()] += steps - prevSteps
            edit.putString(KEY_HOURLY, hours.joinToString(","))
        }
        edit.apply()
        if (steps != prevSteps) publish()
        return steps
    }

    /** Restarts today at 0 without the next sensor reading undoing it. */
    @Synchronized
    fun resetToday() {
        val last = prefs.getFloat(KEY_LAST, 0f)
        hours = IntArray(24)
        prefs.edit()
            .putString(KEY_DATE, today())
            .putFloat(KEY_BASELINE, last)
            .putFloat(KEY_LAST, last)
            .putInt(KEY_STEPS, 0)
            .putString(KEY_HOURLY, hours.joinToString(","))
            .apply()
        publish()
    }

    /** Clears all history and today's count. */
    @Synchronized
    fun resetAll() {
        history.clear()
        prefs.edit().remove(KEY_HISTORY).apply()
        resetToday()
    }

    /** Used once by [LegacyMigration] to bring in history from the old build. */
    @Synchronized
    fun importHistory(days: Map<String, Int>) {
        val today = prefs.getString(KEY_DATE, null)
        for ((day, steps) in days) {
            if (day == today) continue // already tracked live in KEY_STEPS
            history[day] = maxOf(history[day] ?: 0, steps)
        }
        pruneAndSaveHistory()
        publish()
    }

    private fun publish() {
        val out = HashMap(history)
        val date = prefs.getString(KEY_DATE, null)
        date?.let { out[it] = prefs.getInt(KEY_STEPS, 0) }
        _days.value = out
        _hourly.value = HourlySteps(date, hours.toList())
    }

    private fun pruneAndSaveHistory() {
        if (history.size > MAX_HISTORY_DAYS) {
            // Keys are yyyy-MM-dd, so string order is date order.
            history.keys.sorted().take(history.size - MAX_HISTORY_DAYS)
                .forEach { history.remove(it) }
        }
        prefs.edit().putString(KEY_HISTORY, encode(history)).apply()
    }

    internal fun encode(map: Map<String, Int>): String =
        JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()

    internal fun decode(json: String?): Map<String, Int> {
        if (json.isNullOrEmpty()) return emptyMap()
        return runCatching {
            val o = JSONObject(json)
            o.keys().asSequence().associateWith { o.optInt(it, 0) }
        }.getOrDefault(emptyMap())
    }
}
