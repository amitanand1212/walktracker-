package com.lushapp.walktracker.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lushapp.walktracker.BuildConfig
import com.lushapp.walktracker.R
import com.lushapp.walktracker.data.Metrics
import com.lushapp.walktracker.data.Profile
import java.util.Locale
import kotlin.math.roundToInt

private val PRESETS = listOf(5000, 8000, 10000, 12000)

@Composable
fun SettingsScreen(
    goal: Int,
    onGoalChange: (Int) -> Unit,
    profile: Profile,
    onProfileChange: (Profile) -> Unit,
    tracking: Boolean,
    status: TrackingStatus,
    onToggleTracking: (Boolean) -> Unit,
    onReset: () -> Unit,
    showPrivacyChoices: Boolean,
    onPrivacyChoices: () -> Unit,
    contentPadding: PaddingValues,
) {
    val haptic = LocalHapticFeedback.current
    var legal by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var editProfile by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 28.dp),
    ) {
        Text("Settings", style = inter(28.sp, FontWeight.Bold))
        Text(
            "Make Walk Tracker yours", style = inter(14.sp, color = C.SubText),
            modifier = Modifier.padding(top = 2.dp),
        )

        // Profile
        Row(
            Modifier
                .padding(top = 18.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(C.HeroGradient)
                .clickable { editProfile = true }
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(58.dp).background(Color(0x33FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.walking_man), null, Modifier.size(44.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Your profile", style = inter(18.sp, FontWeight.Bold, Color.White))
                Text(
                    "${heightLabel(profile)} · ${weightLabel(profile)}",
                    style = inter(13.sp, color = Color(0xCCFFFFFF)),
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    "Stride ≈ ${strideLabel(profile)} for accurate distance & calories",
                    style = inter(11.sp, color = Color(0xB3FFFFFF)),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            IconBubble(Color(0x33FFFFFF), size = 36.dp) {
                Icon(Icons.Filled.Edit, "Edit profile", tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        // Daily goal
        SectionTitle("Daily goal")
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RoundButton("−", 44) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onGoalChange(goal - 1000)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(goal.grouped(), style = inter(28.sp, FontWeight.Bold))
                    Text("steps / day", style = inter(12.sp, color = C.Muted))
                }
                RoundButton("+", 44) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    onGoalChange(goal + 1000)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PRESETS.forEach { n ->
                    val active = goal == n
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(if (active) C.Purple else Color(0x0F7C3AED))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onGoalChange(n)
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${n / 1000}k",
                            style = inter(14.sp, FontWeight.SemiBold, if (active) Color.White else C.SubText),
                        )
                    }
                }
            }
        }

        // Units
        SectionTitle("Units")
        Segmented(
            listOf("Kilometres", "Miles"),
            if (profile.imperial) 1 else 0,
            { onProfileChange(profile.copy(imperial = it == 1)) },
            Modifier.fillMaxWidth(),
        )

        // Tracking
        SectionTitle("Tracking")
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(horizontal = 16.dp)) {
            SettingRow(Icons.AutoMirrored.Filled.DirectionsWalk, C.Purple, "Live step counter", statusText(status)) {
                WalkSwitch(
                    checked = tracking,
                    enabled = status != TrackingStatus.Unavailable,
                    onChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onToggleTracking(it)
                    },
                )
            }
        }

        // Data
        SectionTitle("Data & privacy")
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(horizontal = 16.dp)) {
            SettingRow(
                Icons.Filled.VerifiedUser, C.Green, "Stored only on this phone",
                "No account, no cloud. Your steps never leave your device.",
            ) {}
            HorizontalDivider(color = C.Divider)
            SettingRow(
                Icons.Filled.Delete, C.Red, "Reset progress", "Clear all recorded steps",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    confirmReset = true
                },
            ) { Chevron() }
        }

        // About
        SectionTitle("About")
        Column(Modifier.fillMaxWidth().card(radius = 22.dp).padding(horizontal = 16.dp)) {
            SettingRow(Icons.Filled.Info, C.Blue, "About Walk Tracker", "What this app does", onClick = { legal = "about" }) { Chevron() }
            HorizontalDivider(color = C.Divider)
            SettingRow(Icons.Filled.Straighten, C.Indigo, "How we calculate", "Distance, calories & active time", onClick = { legal = "calc" }) { Chevron() }
            HorizontalDivider(color = C.Divider)
            SettingRow(Icons.Filled.PrivacyTip, C.Green, "Privacy Policy", "How your data is handled", onClick = { legal = "privacy" }) { Chevron() }
            if (showPrivacyChoices) {
                HorizontalDivider(color = C.Divider)
                SettingRow(Icons.Filled.PrivacyTip, C.Orange, "Ad privacy choices", "Change your ad consent", onClick = onPrivacyChoices) { Chevron() }
            }
            HorizontalDivider(color = C.Divider)
            SettingRow(Icons.Filled.LocalOffer, C.Purple, "Version", "Walk Tracker") {
                Text(BuildConfig.VERSION_NAME, style = inter(14.sp, FontWeight.SemiBold, C.Muted))
            }
        }

        Text(
            "Made for a healthier you ❤️", style = inter(12.sp, color = C.Muted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        )
    }

    if (editProfile) {
        ProfileDialog(profile, onSave = { onProfileChange(it); editProfile = false }, onDismiss = { editProfile = false })
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?", style = inter(18.sp, FontWeight.Bold)) },
            text = {
                Text(
                    "This clears all your recorded steps, streaks and achievements. This can't be undone.",
                    style = inter(14.sp, color = C.SubText),
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) {
                    Text("Reset", style = inter(14.sp, FontWeight.SemiBold, C.Red))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel", style = inter(14.sp, FontWeight.SemiBold, C.SubText))
                }
            },
            containerColor = Color.White,
        )
    }

    legal?.let { kind ->
        when (kind) {
            "privacy" -> LegalDialog(Legal.PRIVACY_TITLE, Legal.PRIVACY_UPDATED, Legal.PRIVACY) { legal = null }
            "calc" -> LegalDialog(Legal.CALC_TITLE, null, Legal.calc(profile)) { legal = null }
            else -> LegalDialog(Legal.ABOUT_TITLE, null, Legal.ABOUT) { legal = null }
        }
    }
}

private fun heightLabel(p: Profile): String = if (p.imperial) {
    val inches = (p.heightCm / 2.54).roundToInt()
    "${inches / 12}′${inches % 12}″"
} else "${p.heightCm} cm"

private fun weightLabel(p: Profile): String =
    if (p.imperial) "${(p.weightKg * 2.20462).roundToInt()} lb" else "${p.weightKg} kg"

private fun strideLabel(p: Profile): String {
    val m = Metrics.strideM(p)
    return if (p.imperial) String.format(Locale.getDefault(), "%.1f ft", m * 3.28084)
    else String.format(Locale.getDefault(), "%.2f m", m)
}

@Composable
private fun ProfileDialog(initial: Profile, onSave: (Profile) -> Unit, onDismiss: () -> Unit) {
    var height by rememberSaveable { mutableStateOf(initial.heightCm) }
    var weight by rememberSaveable { mutableStateOf(initial.weightKg) }
    val draft = initial.copy(heightCm = height, weightKg = weight)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Your profile", style = inter(20.sp, FontWeight.Bold)) },
        text = {
            Column {
                Text(
                    "Used only on this phone to estimate stride length and calories.",
                    style = inter(13.sp, color = C.SubText),
                )
                Stepper("Height", heightLabel(draft), { height = (height - 1).coerceAtLeast(100) }, { height = (height + 1).coerceAtMost(230) })
                Stepper("Weight", weightLabel(draft), { weight = (weight - 1).coerceAtLeast(30) }, { weight = (weight + 1).coerceAtMost(250) })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text("Save", style = inter(14.sp, FontWeight.Bold, C.Purple)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", style = inter(14.sp, FontWeight.SemiBold, C.SubText)) }
        },
    )
}

@Composable
private fun Stepper(label: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = inter(15.sp, FontWeight.SemiBold), modifier = Modifier.weight(1f))
        RoundButton("−", 36, onMinus)
        Text(
            value, style = inter(16.sp, FontWeight.Bold), textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp).size(width = 76.dp, height = 22.dp),
        )
        RoundButton("+", 36, onPlus)
    }
}

@Composable
private fun Chevron() {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = C.Muted, modifier = Modifier.size(20.dp))
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    color: Color,
    label: String,
    sub: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBubble(color.copy(alpha = 0.12f)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = inter(15.sp, FontWeight.SemiBold))
            Text(sub, style = inter(12.sp, color = C.SubText), modifier = Modifier.padding(top = 2.dp))
        }
        trailing()
    }
}

@Composable
private fun LegalDialog(title: String, updated: String?, blocks: List<LegalBlock>, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(Modifier.fillMaxSize().background(C.Bg)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = inter(18.sp, FontWeight.Bold), modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x0D0F172A))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Close, "Close", tint = C.Text, modifier = Modifier.size(22.dp))
                }
            }
            HorizontalDivider(color = Color(0x140F172A))
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(20.dp)
                    .padding(bottom = 12.dp),
            ) {
                updated?.let {
                    Text(it, style = inter(12.sp, color = C.Muted), modifier = Modifier.padding(bottom = 12.dp))
                }
                blocks.forEach { b ->
                    b.heading?.let {
                        Text(it, style = inter(15.sp, FontWeight.SemiBold, C.Purple), modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
                    }
                    Text(b.body, style = inter(14.sp), lineHeight = 21.sp)
                }
            }
        }
    }
}
