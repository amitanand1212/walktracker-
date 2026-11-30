package com.lushapp.walktracker.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lushapp.walktracker.data.Insights
import com.lushapp.walktracker.data.Metrics
import com.lushapp.walktracker.data.Profile
import com.lushapp.walktracker.data.StepStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    steps: Int,
    goal: Int,
    days: Map<String, Int>,
    hourly: StepStore.HourlySteps,
    today: String,
    profile: Profile,
    tracking: Boolean,
    status: TrackingStatus,
    onToggleTracking: (Boolean) -> Unit,
    onAddSteps: (Int) -> Unit,
    onOpenHistory: () -> Unit,
    contentPadding: PaddingValues,
) {
    val haptic = LocalHapticFeedback.current
    var showLog by rememberSaveable { mutableStateOf(false) }

    val week = remember(days, today) { lastDays(days, 7) }
    val streak = remember(days, goal, today) { Insights.currentStreak(days, goal) }
    val hourlyToday = hourly.date == today
    val hours = if (hourlyToday) hourly.hours else List(24) { 0 }
    val tips = remember(days, goal, hours, today) { Insights.tips(days, goal, hours, hourlyToday) }
    val badges = remember(days, goal, profile) { Insights.badges(days, goal, profile) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting(), style = inter(14.sp, FontWeight.SemiBold, C.SubText))
                Text(
                    if (steps >= goal) "Goal reached. Nice work! 🎉" else "Let's hit ${goal.grouped()} today",
                    style = inter(22.sp, FontWeight.Bold),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            StreakPill(streak)
        }

        Spacer(Modifier.height(18.dp))
        HeroCard(steps, goal, profile, tracking, status)

        // Live counter + manual log
        Row(
            Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .card(radius = 22.dp)
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBubble(Color(0x1A7C3AED), size = 40.dp) {
                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, null, tint = C.Purple, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Live step counter", style = inter(15.sp, FontWeight.SemiBold))
                Text(statusText(status), style = inter(12.sp, color = C.SubText), modifier = Modifier.padding(top = 2.dp))
            }
            WalkSwitch(
                checked = tracking,
                enabled = status != TrackingStatus.Unavailable,
                onChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onToggleTracking(it)
                },
            )
        }

        // This week
        val goalDays = week.count { it.steps >= goal }
        SectionTitle("This week", trailing = "$goalDays/7 goals met")
        Column(
            Modifier
                .fillMaxWidth()
                .card(radius = 22.dp)
                .clickable(onClick = onOpenHistory)
                .padding(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                week.forEach { d ->
                    val isToday = d.key == today
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.Center) {
                            MiniRing(if (goal > 0) d.steps.toFloat() / goal else 0f, isToday)
                            if (d.steps >= goal) Text("✓", style = inter(13.sp, FontWeight.Bold, C.Green))
                        }
                        Text(
                            d.label,
                            style = inter(12.sp, if (isToday) FontWeight.Bold else FontWeight.Normal, if (isToday) C.Purple else C.SubText),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            val weekTotal = week.sumOf { it.steps }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${weekTotal.grouped()} steps · ${Metrics.formatDistance(weekTotal, 1, profile)} ${Metrics.distanceUnit(profile)}",
                    style = inter(13.sp, FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                )
                Text("See history →", style = inter(12.sp, FontWeight.SemiBold, C.Purple))
            }
        }

        // Today by hour
        val peak = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
        SectionTitle("Today's activity", trailing = peak?.let { "Peak at ${Insights.hourLabel(it)}" })
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(16.dp)) {
            if (hours.sum() == 0) {
                Text(
                    "Your hour-by-hour walking will show up here as you move.",
                    style = inter(13.sp, color = C.SubText),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            HourlyChart(hours, Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        }

        // Insights
        SectionTitle("Smart insights")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFF3E8FF), Color(0xFFFCE7F3))))
                .border(1.dp, Color(0x1A7C3AED), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tips.forEach { tip ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(Color.White, size = 34.dp) { Text("💡", fontSize = 15.sp) }
                    Text(tip, style = inter(14.sp, FontWeight.SemiBold), modifier = Modifier.padding(start = 12.dp))
                }
            }
        }

        // Achievements
        SectionTitle("Achievements", trailing = "${badges.count { it.unlocked }}/${badges.size} unlocked")
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Unlocked first, so progress is visible without scrolling.
            badges.sortedByDescending { it.unlocked }.forEach { BadgeTile(it) }
        }

        // Manual log
        Text(
            "＋ Log steps manually",
            style = inter(13.sp, FontWeight.SemiBold, C.Purple),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 22.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showLog = true }
                .padding(vertical = 10.dp),
        )
    }

    if (showLog) {
        LogStepsSheet(
            onDismiss = { showLog = false },
            onAdd = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onAddSteps(it)
                showLog = false
            },
        )
    }
}

@Composable
private fun HeroCard(steps: Int, goal: Int, profile: Profile, tracking: Boolean, status: TrackingStatus) {
    val progress = if (goal > 0) steps.toFloat() / goal else 0f
    val shown = animatedFloat(steps.toFloat()).roundToInt()
    val shape = RoundedCornerShape(30.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = Color(0x806D28D9), spotColor = Color(0x806D28D9))
            .background(C.HeroGradient, shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Chip(
                "Today · " + SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
                bg = Color(0x26FFFFFF), fg = Color.White,
            )
            Spacer(Modifier.weight(1f))
            LiveBadge(live = tracking && status == TrackingStatus.Tracking)
        }

        GoalRing(progress, Modifier.padding(top = 18.dp, bottom = 18.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👟", fontSize = 26.sp)
                Text(shown.grouped(), style = inter(46.sp, FontWeight.Bold, Color.White), lineHeight = 50.sp)
                Text("of ${goal.grouped()} steps", style = inter(13.sp, color = Color(0xCCFFFFFF)))
                val pct = (progress * 100).roundToInt()
                Chip(
                    if (steps >= goal) "🎉 $pct% of goal" else "${(goal - steps).grouped()} to go",
                    bg = Color(0x33FFFFFF), fg = Color.White,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(Color(0x1FFFFFFF), RoundedCornerShape(20.dp))
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeroMetric(Icons.AutoMirrored.Filled.DirectionsWalk, Metrics.formatDistance(steps, 2, profile), Metrics.distanceUnit(profile), Modifier.weight(1f))
            HeroDivider()
            HeroMetric(Icons.Filled.LocalFireDepartment, Metrics.calories(steps, profile).grouped(), "kcal", Modifier.weight(1f))
            HeroDivider()
            HeroMetric(Icons.Filled.Timer, Metrics.activeMinutes(steps).toString(), "min active", Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeroMetric(icon: ImageVector, value: String, unit: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFFFBCFE8), modifier = Modifier.size(18.dp))
        Text(value, style = inter(18.sp, FontWeight.Bold, Color.White), modifier = Modifier.padding(top = 4.dp), maxLines = 1)
        Text(unit, style = inter(11.sp, color = Color(0xB3FFFFFF)), maxLines = 1)
    }
}

@Composable
private fun HeroDivider() {
    Box(Modifier.width(1.dp).height(40.dp).background(Color(0x33FFFFFF)))
}

@Composable
private fun LiveBadge(live: Boolean) {
    val pulse = rememberInfiniteTransition(label = "live")
    val a by pulse.animateFloat(
        1f, 0.25f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot",
    )
    Row(
        Modifier
            .background(Color(0x26FFFFFF), CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .alpha(if (live) a else 1f)
                .background(if (live) Color(0xFF4ADE80) else Color(0xFFCBD5E1), CircleShape),
        )
        Text(
            if (live) "Live" else "Paused",
            style = inter(12.sp, FontWeight.SemiBold, Color.White),
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun StreakPill(streak: Int) {
    Column(
        Modifier
            .card(radius = 18.dp, elevation = 4.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "🔥 $streak",
            style = inter(17.sp, FontWeight.Bold, if (streak > 0) C.Orange else C.Muted),
        )
        Text("day streak", style = inter(10.sp, color = C.SubText))
    }
}

@Composable
private fun BadgeTile(b: Insights.Badge) {
    Column(
        Modifier
            .width(112.dp)
            .card(radius = 20.dp, elevation = 4.dp)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(
                    if (b.unlocked) Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFFBCFE8)))
                    else Brush.linearGradient(listOf(C.Track, C.Track)),
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(b.emoji, fontSize = 24.sp, modifier = Modifier.alpha(if (b.unlocked) 1f else 0.35f))
        }
        Text(
            b.title, style = inter(12.sp, FontWeight.Bold, if (b.unlocked) C.Text else C.Muted),
            textAlign = TextAlign.Center, maxLines = 1,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            if (b.unlocked) "Unlocked" else b.detail,
            style = inter(10.sp, color = if (b.unlocked) C.Green else C.Muted),
            textAlign = TextAlign.Center, maxLines = 2, minLines = 2,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogStepsSheet(onDismiss: () -> Unit, onAdd: (Int) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Log steps", style = inter(20.sp, FontWeight.Bold))
            Text(
                "Walked without your phone? Add those steps to today.",
                style = inter(13.sp, color = C.SubText),
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
            )
            listOf(listOf(500, 1000, 2000), listOf(3000, 5000, 10000)).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { n ->
                        val (source, pressMod) = rememberPress()
                        Row(
                            Modifier
                                .weight(1f)
                                .then(pressMod)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x147C3AED))
                                .clickable(interactionSource = source, indication = null) { onAdd(n) }
                                .padding(vertical = 16.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Add, null, tint = C.Purple, modifier = Modifier.size(16.dp))
                            Text(n.grouped(), style = inter(15.sp, FontWeight.Bold, C.Purple))
                        }
                    }
                }
            }
        }
    }
}

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        h < 5 -> "Good night 🌙"
        h < 12 -> "Good morning ☀️"
        h < 17 -> "Good afternoon 👋"
        else -> "Good evening 🌆"
    }
}
