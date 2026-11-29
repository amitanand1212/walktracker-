package com.lushapp.walktracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lushapp.walktracker.data.StepStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class TrackingStatus { Idle, Checking, Unavailable, Tracking }

data class DayStat(val key: String, val label: String, val steps: Int)

/** The last [n] days, oldest first, ending today. [labelPattern] formats each label. */
fun lastDays(days: Map<String, Int>, n: Int, labelPattern: String = "EEEEE"): List<DayStat> {
    val fmt = SimpleDateFormat(labelPattern, Locale.getDefault())
    return (n - 1 downTo 0).map { back ->
        val d = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -back) }.time
        val key = StepStore.dayKey(d)
        DayStat(key, fmt.format(d), days[key] ?: 0)
    }
}

fun statusText(status: TrackingStatus): String = when (status) {
    TrackingStatus.Tracking -> "Counting 24/7, even in your pocket"
    TrackingStatus.Checking -> "Starting step sensor…"
    TrackingStatus.Unavailable -> "No step sensor on this device"
    TrackingStatus.Idle -> "Paused. Turn on to count in the background"
}

@Composable
fun WalkSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = C.Purple,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = C.Track,
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/** Returns an interaction source and a modifier that dims/shrinks while pressed. */
@Composable
fun rememberPress(): Pair<MutableInteractionSource, Modifier> {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val mod = if (pressed) Modifier.alpha(0.75f).scale(0.97f) else Modifier
    return source to mod
}

@Composable
fun IconBubble(tint: Color, size: Dp = 38.dp, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size).background(tint, CircleShape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = 26.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = inter(17.sp, FontWeight.Bold), modifier = Modifier.weight(1f))
        trailing?.let { Text(it, style = inter(12.sp, FontWeight.SemiBold, C.SubText)) }
    }
}

/** Pill-style segmented control. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(Color(0x147C3AED))
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            val bg by animateColorAsState(if (active) Color.White else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .then(if (active) Modifier.shadow(3.dp, CircleShape) else Modifier)
                    .clip(CircleShape)
                    .background(bg)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = inter(13.sp, FontWeight.SemiBold, if (active) C.Purple else C.SubText),
                )
            }
        }
    }
}

@Composable
fun RoundButton(label: String, size: Int, onClick: () -> Unit) {
    val (source, pressMod) = rememberPress()
    Box(
        Modifier
            .then(pressMod)
            .size(size.dp)
            .clip(CircleShape)
            .background(Color(0x1A7C3AED))
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = inter((size * 0.5f).sp, FontWeight.Bold, C.Purple))
    }
}

@Composable
fun ProgressBar(fraction: Float, track: Color, fill: Color, modifier: Modifier = Modifier) {
    val f = animatedFloat(fraction.coerceIn(0f, 1f), 700)
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(f.coerceAtLeast(0.02f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(fill),
        )
    }
}

@Composable
fun Chip(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = inter(12.sp, FontWeight.SemiBold, fg),
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
