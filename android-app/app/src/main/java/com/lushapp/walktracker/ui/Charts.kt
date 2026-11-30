package com.lushapp.walktracker.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Animates from 0 on first show, then smoothly to each new value. */
@Composable
fun animatedFloat(target: Float, durationMs: Int = 900): Float {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(target) {
        anim.animateTo(target, tween(durationMs, easing = FastOutSlowInEasing))
    }
    return anim.value
}

/**
 * Thick progress ring with a sweep gradient. Goes past 100% by drawing a
 * second lap on top, so overachievers still see movement.
 */
@Composable
fun GoalRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 236.dp,
    stroke: Dp = 20.dp,
    track: Color = Color(0x26FFFFFF),
    colors: List<Color> = C.RingColors,
    content: @Composable () -> Unit,
) {
    val p = animatedFloat(progress.coerceAtLeast(0f), 1100)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            val topLeft = Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
            val brush = Brush.sweepGradient(colors)
            rotate(-90f) {
                val first = (p.coerceAtMost(1f) * 360f)
                if (first > 0.5f) {
                    drawArc(brush, 0f, first, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
                val extra = ((p - 1f).coerceIn(0f, 1f) * 360f)
                if (extra > 0.5f) {
                    drawArc(Color.White, 0f, extra, false, topLeft, arcSize, style = Stroke(sw * 0.45f, cap = StrokeCap.Round))
                }
            }
        }
        content()
    }
}

/** Small ring for the weekly strip. */
@Composable
fun MiniRing(progress: Float, highlight: Boolean, modifier: Modifier = Modifier, size: Dp = 34.dp) {
    val p = animatedFloat(progress.coerceIn(0f, 1f))
    Canvas(modifier.size(size)) {
        val sw = 4.dp.toPx()
        val arc = Size(this.size.width - sw, this.size.height - sw)
        val tl = Offset(sw / 2, sw / 2)
        drawArc(Color(0x1A7C3AED), 0f, 360f, false, tl, arc, style = Stroke(sw))
        if (p > 0.005f) {
            drawArc(
                color = if (p >= 1f) C.Green else if (highlight) C.Purple else Color(0xFFA78BFA),
                startAngle = -90f, sweepAngle = p * 360f, useCenter = false,
                topLeft = tl, size = arc, style = Stroke(sw, cap = StrokeCap.Round),
            )
        }
    }
}

/** 24 bars, one per hour, with the current hour highlighted. */
@Composable
fun HourlyChart(hours: List<Int>, currentHour: Int, modifier: Modifier = Modifier) {
    val max = (hours.maxOrNull() ?: 0).coerceAtLeast(1)
    val grow = animatedFloat(1f, 800)
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val slot = size.width / 24
            val barW = slot * 0.55f
            val r = CornerRadius(barW / 2)
            hours.forEachIndexed { h, v ->
                val x = h * slot + (slot - barW) / 2
                // Faint stub so empty hours still read as a timeline.
                drawRoundRect(Color(0x0F7C3AED), Offset(x, size.height - 4.dp.toPx()), Size(barW, 4.dp.toPx()), r)
                if (v <= 0) return@forEachIndexed
                val bh = (size.height * v / max * grow).coerceAtLeast(4.dp.toPx())
                drawRoundRect(
                    brush = if (h == currentHour) Brush.verticalGradient(listOf(C.Pink, C.Purple))
                    else Brush.verticalGradient(listOf(Color(0xFFC4B5FD), Color(0xFFA78BFA))),
                    topLeft = Offset(x, size.height - bh),
                    size = Size(barW, bh),
                    cornerRadius = r,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            listOf("12 AM", "6 AM", "12 PM", "6 PM").forEach {
                Text(it, style = inter(10.sp, color = C.Muted), modifier = Modifier.weight(1f))
            }
        }
    }
}

data class Bar(val label: String, val value: Int, val highlight: Boolean)

/**
 * Bar chart with a dashed goal line. Bars that reach the goal are green.
 * With many bars (month view) only every fifth label is shown.
 */
@Composable
fun RangeBarChart(bars: List<Bar>, goal: Int, modifier: Modifier = Modifier) {
    val best = bars.maxOfOrNull { it.value } ?: 0
    val maxValue = maxOf(goal, best, 1000) * 1.1f
    val grow = animatedFloat(1f, 700)
    val dense = bars.size > 10
    Column(modifier.fillMaxWidth()) {
        Box {
            Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                val h = size.height
                val slot = size.width / bars.size
                val barW = if (dense) slot * 0.62f else minOf(22.dp.toPx(), slot * 0.55f)
                bars.forEachIndexed { i, b ->
                    val bh = h * (b.value / maxValue) * grow
                    if (b.value <= 0) return@forEachIndexed
                    val color = when {
                        b.value >= goal -> Brush.verticalGradient(listOf(Color(0xFF4ADE80), C.Green))
                        b.highlight -> Brush.verticalGradient(listOf(C.Pink, C.Purple))
                        else -> Brush.verticalGradient(listOf(Color(0xFFC4B5FD), Color(0xFFA78BFA)))
                    }
                    drawRoundRect(
                        brush = color,
                        topLeft = Offset(i * slot + (slot - barW) / 2, h - bh),
                        size = Size(barW, bh.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(if (dense) 3.dp.toPx() else 7.dp.toPx()),
                    )
                }
                val gy = h - h * (goal / maxValue)
                drawLine(
                    color = C.Pink.copy(alpha = 0.7f),
                    start = Offset(0f, gy), end = Offset(size.width, gy),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )
            }
            Text(
                "Goal " + compact(goal),
                style = inter(10.sp, FontWeight.Bold, C.Pink),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = ((160 - 160 * (goal / maxValue)) - 9f).coerceAtLeast(0f).dp)
                    .background(Color.White, RoundedCornerShape(50))
                    .border(1.dp, C.Pink.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            bars.forEachIndexed { i, b ->
                val show = !dense || i % 5 == 0 || i == bars.lastIndex
                Text(
                    if (show) b.label else "",
                    style = inter(10.sp, color = if (b.highlight) C.Purple else C.Muted),
                    textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

fun compact(n: Int): String = when {
    n >= 1000 && n % 1000 == 0 -> "${n / 1000}k"
    n >= 1000 -> String.format(Locale.US, "%.1fk", n / 1000f)
    else -> n.toString()
}
