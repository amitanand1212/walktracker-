package com.lushapp.walktracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lushapp.walktracker.R

/**
 * First-run screen. Explains why the app needs physical-activity access before
 * the system permission dialog appears, which noticeably improves grant rates.
 */
@Composable
fun OnboardingScreen(onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(C.HeroGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.size(200.dp).background(Color(0x1FFFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(150.dp).background(Color(0x26FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.walking_man), null, Modifier.size(120.dp))
            }
        }
        Text(
            "Every step,\ncounted for you",
            style = inter(32.sp, FontWeight.Bold, Color.White),
            textAlign = TextAlign.Center, lineHeight = 38.sp,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text(
            "Walk Tracker counts your steps automatically, all day, even with the app closed.",
            style = inter(15.sp, color = Color(0xD9FFFFFF)),
            textAlign = TextAlign.Center, lineHeight = 22.sp,
            modifier = Modifier.padding(top = 12.dp),
        )

        Column(
            Modifier
                .padding(top = 28.dp)
                .fillMaxWidth()
                .background(Color(0x1FFFFFFF), RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Feature("👟", "Automatic counting", "Uses your phone's low-power step sensor. No battery drain.")
            Feature("🔥", "Goals, streaks & badges", "Stay motivated with daily goals and achievements.")
            Feature("🔒", "100% private", "No account, no cloud. Your data stays on this phone.")
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "Get started",
            style = inter(17.sp, FontWeight.Bold, C.Purple),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .clickable(onClick = onStart)
                .padding(vertical = 18.dp),
        )
        Text(
            "Next, Android will ask to allow physical activity access. It's needed to count steps.",
            style = inter(12.sp, color = Color(0xB3FFFFFF)),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

@Composable
private fun Feature(emoji: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(Color(0x26FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 20.sp)
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(title, style = inter(15.sp, FontWeight.Bold, Color.White))
            Text(body, style = inter(13.sp, color = Color(0xCCFFFFFF)), modifier = Modifier.padding(top = 2.dp))
        }
    }
}
