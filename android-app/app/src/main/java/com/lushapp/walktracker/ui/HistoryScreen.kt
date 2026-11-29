package com.lushapp.walktracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lushapp.walktracker.data.Insights
import com.lushapp.walktracker.data.Metrics
import com.lushapp.walktracker.data.Profile
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    days: Map<String, Int>,
    goal: Int,
    today: String,
    profile: Profile,
    contentPadding: PaddingValues,
) {
    var range by rememberSaveable { mutableIntStateOf(0) } // 0 = week, 1 = month
    val n = if (range == 0) 7 else 30
    val list = remember(days, today, n) { lastDays(days, n, if (n == 7) "EEEEE" else "d") }
    val streak = remember(days, goal, today) { Insights.currentStreak(days, goal) }
    val best = remember(days, goal) { Insights.bestStreak(days, goal) }

    val total = list.sumOf { it.steps }
    val avg = (total / n.toFloat()).roundToInt()
    val bestDay = list.maxOfOrNull { it.steps } ?: 0
    val goalDays = list.count { it.steps >= goal }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
    ) {
        Text("History", style = inter(28.sp, FontWeight.Bold))
        Text(
            "Your walking journey", style = inter(14.sp, color = C.SubText),
            modifier = Modifier.padding(top = 2.dp),
        )

        Segmented(
            listOf("Week", "Month"), range, { range = it },
            Modifier.fillMaxWidth().padding(top = 18.dp),
        )

        // Summary grid
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.AutoMirrored.Filled.DirectionsWalk, C.Purple, "Total steps", total.grouped(), Modifier.weight(1f))
            StatTile(Icons.AutoMirrored.Filled.TrendingUp, C.Blue, "Daily average", avg.grouped(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.Filled.EmojiEvents, C.Orange, "Best day", bestDay.grouped(), Modifier.weight(1f))
            StatTile(Icons.Filled.TaskAlt, C.Green, "Goals met", "$goalDays / $n", Modifier.weight(1f))
        }

        // Chart
        SectionTitle(
            if (range == 0) "Last 7 days" else "Last 30 days",
            trailing = "${Metrics.formatDistance(total, 1, profile)} ${Metrics.distanceUnit(profile)} · ${Metrics.calories(total, profile).grouped()} kcal",
        )
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(16.dp)) {
            RangeBarChart(list.map { Bar(it.label, it.steps, it.key == today) }, goal)
        }

        // Streaks
        Row(
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFFFFEDD5), Color(0xFFFCE7F3))),
                    RoundedCornerShape(22.dp),
                )
                .padding(vertical = 18.dp),
        ) {
            StreakStat("🔥", "$streak", "Current streak", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(48.dp).background(Color(0x1A000000)).align(Alignment.CenterVertically))
            StreakStat("🏆", "$best", "Best streak", Modifier.weight(1f))
        }

        // Breakdown, newest first
        SectionTitle("Daily breakdown")
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(horizontal = 16.dp)) {
            val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dayName = SimpleDateFormat("EEE", Locale.getDefault())
            val dayDate = SimpleDateFormat("d MMM", Locale.getDefault())
            list.reversed().forEachIndexed { i, d ->
                if (i > 0) HorizontalDivider(color = C.Divider)
                val date = parse.parse(d.key)!!
                val pct = if (goal > 0) (d.steps * 100f / goal).roundToInt() else 0
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(58.dp)) {
                        Text(
                            if (d.key == today) "Today" else dayName.format(date),
                            style = inter(13.sp, FontWeight.SemiBold),
                        )
                        Text(dayDate.format(date), style = inter(11.sp, color = C.Muted))
                    }
                    ProgressBar(
                        fraction = pct / 100f,
                        track = Color(0x147C3AED),
                        fill = if (pct >= 100) C.Green else C.Purple,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Column(Modifier.width(70.dp), horizontalAlignment = Alignment.End) {
                        Text(d.steps.grouped(), style = inter(14.sp, FontWeight.Bold))
                        Text(
                            if (pct >= 100) "✓ goal" else "$pct%",
                            style = inter(11.sp, if (pct >= 100) FontWeight.SemiBold else FontWeight.Normal, if (pct >= 100) C.Green else C.SubText),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(icon: ImageVector, color: Color, label: String, value: String, modifier: Modifier) {
    Row(
        modifier.card(radius = 20.dp).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBubble(color.copy(alpha = 0.12f), size = 40.dp) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(value, style = inter(17.sp, FontWeight.Bold), maxLines = 1)
            Text(label, style = inter(11.sp, color = C.SubText), maxLines = 1)
        }
    }
}

@Composable
private fun StreakStat(emoji: String, value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$emoji $value", style = inter(24.sp, FontWeight.Bold))
        Text("$label (days)", style = inter(12.sp, color = C.SubText), modifier = Modifier.padding(top = 2.dp))
    }
}
