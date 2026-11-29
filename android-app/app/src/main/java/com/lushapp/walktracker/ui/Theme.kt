package com.lushapp.walktracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.lushapp.walktracker.R
import kotlin.math.roundToInt

object C {
    val Text = Color(0xFF1E293B)
    val SubText = Color(0xFF64748B)
    val Muted = Color(0xFF94A3B8)
    val Purple = Color(0xFF7C3AED)
    val Orange = Color(0xFFF97316)
    val Green = Color(0xFF22C55E)
    val Blue = Color(0xFF3B82F6)
    val Red = Color(0xFFEF4444)
    val Card = Color.White
    val Lavender = Color(0xFFEDE9FE)
    val Track = Color(0xFFE2E8F0)
    val Divider = Color(0x0F0F172A)
    val Magenta = Color(0xFFC026D3)
    val Pink = Color(0xFFF43F6E)
    val Indigo = Color(0xFF4F46E5)
    val Amber = Color(0xFFF59E0B)
    val Bg = Color(0xFFF6F5FB)

    val BgGradient = Brush.verticalGradient(
        0f to Color(0xFFEDE9FE), 0.35f to Color(0xFFF6F5FB), 1f to Color(0xFFF6F5FB)
    )
    val GoalGradient = listOf(Color(0xFFF43F6E), Color(0xFF9333EA))

    /** Deep hero card behind the main ring. */
    val HeroGradient = Brush.linearGradient(
        listOf(Color(0xFF3B0764), Color(0xFF6D28D9), Color(0xFFC026D3))
    )
    /** Progress ring on the hero card: soft pink to white. */
    val RingColors = listOf(Color(0xFFF9A8D4), Color(0xFFFBCFE8), Color.White, Color(0xFFF9A8D4))
}

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

fun inter(size: TextUnit, weight: FontWeight = FontWeight.Normal, color: Color = C.Text) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size, color = color)

/** White rounded card with the soft shadow used everywhere. */
fun Modifier.card(radius: Dp = 18.dp, elevation: Dp = 6.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(
            elevation, shape,
            ambientColor = Color(0x331E293B),
            spotColor = Color(0x331E293B),
        )
        .background(C.Card, shape)
}

@Composable
fun WalkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.Purple,
            onPrimary = Color.White,
            background = Color(0xFFF4F4FB),
            surface = Color.White,
            onSurface = C.Text,
        ),
        content = content,
    )
}

fun Int.grouped(): String = String.format(java.util.Locale.getDefault(), "%,d", this)
