package com.lushapp.walktracker.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Streaks, badges and short insights, all computed on-device from step history. */
object Insights {

    private fun dayKey(back: Int): String =
        StepStore.dayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -back) }.time)

    /**
     * Consecutive days the goal was met, ending today. If today's goal isn't met
     * yet the streak is still alive, so counting starts from yesterday.
     */
    fun currentStreak(days: Map<String, Int>, goal: Int): Int {
        var back = if ((days[dayKey(0)] ?: 0) >= goal) 0 else 1
        var streak = 0
        while ((days[dayKey(back)] ?: 0) >= goal) {
            streak++
            back++
        }
        return streak
    }

    fun bestStreak(days: Map<String, Int>, goal: Int): Int {
        val oldest = days.keys.minOrNull() ?: return 0
        var best = 0
        var run = 0
        var back = 0
        while (true) {
            val key = dayKey(back)
            if ((days[key] ?: 0) >= goal) {
                run++
                best = maxOf(best, run)
            } else {
                run = 0
            }
            if (key <= oldest) break
            back++
        }
        return best
    }

    data class Badge(
        val emoji: String,
        val title: String,
        val detail: String,
        val unlocked: Boolean,
    )

    fun badges(days: Map<String, Int>, goal: Int, p: Profile): List<Badge> {
        val best = days.values.maxOrNull() ?: 0
        val total = days.values.sum()
        val totalKm = Metrics.distanceKm(total, p)
        val goalDays = days.values.count { it >= goal }
        val streak = bestStreak(days, goal)
        return listOf(
            Badge("👟", "First Steps", "Walk 1,000 steps in a day", best >= 1_000),
            Badge("🎯", "Goal Getter", "Hit your daily goal", goalDays >= 1),
            Badge("🔟", "10K Club", "Walk 10,000 steps in a day", best >= 10_000),
            Badge("🔥", "On Fire", "3-day goal streak", streak >= 3),
            Badge("⚡", "Week Warrior", "7-day goal streak", streak >= 7),
            Badge("🏃", "Marathoner", "Walk 42.2 km in total", totalKm >= 42.195),
            Badge("🚀", "20K Day", "Walk 20,000 steps in a day", best >= 20_000),
            Badge("🌍", "Century", "Walk 100 km in total", totalKm >= 100.0),
            Badge("👑", "Half Million", "500,000 steps in total", total >= 500_000),
        )
    }

    /** One or two short, specific observations for the Home screen. */
    fun tips(
        days: Map<String, Int>,
        goal: Int,
        hourly: List<Int>,
        hourlyIsToday: Boolean,
    ): List<String> {
        val out = mutableListOf<String>()
        val today = days[dayKey(0)] ?: 0

        // Today vs the previous 7 days' average.
        val prev = (1..7).map { days[dayKey(it)] ?: 0 }
        val activeDays = prev.filter { it > 0 }
        if (activeDays.isNotEmpty()) {
            val avg = activeDays.average().roundToInt()
            if (today >= avg && avg > 0) {
                val pct = ((today - avg) * 100f / avg).roundToInt()
                out += if (pct >= 5) "You're $pct% ahead of your daily average 💪"
                else "You've matched your daily average of ${fmt(avg)} steps"
            } else if (avg > 0) {
                out += "${fmt(avg - today)} more steps to reach your daily average of ${fmt(avg)}"
            }
        }

        // This week vs last week.
        val thisWeek = (0..6).sumOf { days[dayKey(it)] ?: 0 }
        val lastWeek = (7..13).sumOf { days[dayKey(it)] ?: 0 }
        if (lastWeek > 0 && thisWeek > 0) {
            val pct = ((thisWeek - lastWeek) * 100f / lastWeek).roundToInt()
            if (abs(pct) >= 5) {
                out += if (pct > 0) "This week is up $pct% on last week 📈"
                else "This week is ${-pct}% behind last week. A short walk helps"
            }
        }

        // Most active hour today.
        if (hourlyIsToday) {
            val peak = hourly.indices.maxByOrNull { hourly[it] }
            if (peak != null && hourly[peak] >= 300) {
                out += "Your most active hour today was ${hourLabel(peak)}–${hourLabel((peak + 1) % 24)}"
            }
        }

        if (out.isEmpty()) {
            out += if (today >= goal) "Goal done for today. Every extra step is a bonus 🎉"
            else "A 10-minute walk is about 1,100 steps. Small walks add up!"
        }
        return out.take(2)
    }

    fun hourLabel(h: Int): String = when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }

    private fun fmt(n: Int) = String.format(Locale.getDefault(), "%,d", n)
}
