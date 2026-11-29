package com.lushapp.walktracker

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.lushapp.walktracker.ui.OnboardingScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lushapp.walktracker.ads.AdsManager
import com.lushapp.walktracker.ads.BannerAd
import com.lushapp.walktracker.data.StepStore
import com.lushapp.walktracker.data.WalkRepository
import com.lushapp.walktracker.data.mergeDays
import com.lushapp.walktracker.service.StepCounterService
import com.lushapp.walktracker.ui.C
import com.lushapp.walktracker.ui.HistoryScreen
import com.lushapp.walktracker.ui.HomeScreen
import com.lushapp.walktracker.ui.SettingsScreen
import com.lushapp.walktracker.ui.TrackingStatus
import com.lushapp.walktracker.ui.WalkTheme
import com.lushapp.walktracker.ui.inter
import kotlinx.coroutines.delay
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(transparent, transparent),
            navigationBarStyle = SystemBarStyle.light(transparent, transparent),
        )
        // Users upgrading from the old build already granted the permission:
        // they don't need the welcome screen.
        if (StepCounterService.hasActivityPermission(this) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        ) WalkRepository.setOnboarded()
        AdsManager.gatherConsent(this)
        setContent {
            WalkTheme {
                val onboarded by WalkRepository.onboarded.collectAsStateWithLifecycle()
                // Light icons on the dark welcome screen, dark icons elsewhere.
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = onboarded
                }
                AnimatedContent(
                    targetState = onboarded,
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
                    label = "onboarding",
                ) { done ->
                    if (done) WalkAppUi(this@MainActivity)
                    else OnboardingScreen(onStart = WalkRepository::setOnboarded)
                }
            }
        }
    }
}

private enum class Tab { Home, History, Settings }

@Composable
private fun WalkAppUi(activity: Activity) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val goal by WalkRepository.goal.collectAsStateWithLifecycle()
    val tracking by WalkRepository.tracking.collectAsStateWithLifecycle()
    val manual by WalkRepository.manual.collectAsStateWithLifecycle()
    val sensor by StepStore.days.collectAsStateWithLifecycle()
    val hourly by StepStore.hourly.collectAsStateWithLifecycle()
    val profile by WalkRepository.profile.collectAsStateWithLifecycle()
    val privacyChoices by AdsManager.privacyOptionsRequired.collectAsStateWithLifecycle()

    val today = rememberToday()
    val days = remember(manual, sensor) { mergeDays(manual, sensor) }
    val steps = days[today] ?: 0

    val sensorAvailable = remember { StepCounterService.isSensorAvailable(ctx) }
    var status by remember {
        mutableStateOf(if (sensorAvailable) TrackingStatus.Idle else TrackingStatus.Unavailable)
    }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }

    fun startService() {
        status = if (StepCounterService.start(ctx)) {
            TrackingStatus.Tracking
        } else {
            WalkRepository.setTracking(false)
            TrackingStatus.Idle
        }
    }

    // True while the system permission dialog is up, so the resume check below
    // doesn't mistake "not granted yet" for "revoked".
    var requesting by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        requesting = false
        if (StepCounterService.hasActivityPermission(ctx)) {
            startService()
        } else {
            WalkRepository.setTracking(false)
            status = TrackingStatus.Idle
            permissionDenied = true
        }
    }

    LaunchedEffect(tracking, sensorAvailable) {
        when {
            !sensorAvailable -> status = TrackingStatus.Unavailable
            !tracking -> {
                StepCounterService.stop(ctx)
                status = TrackingStatus.Idle
            }
            else -> {
                status = TrackingStatus.Checking
                if (StepCounterService.hasActivityPermission(ctx)) startService()
                val missing = missingPermissions(ctx)
                if (missing.isNotEmpty() && !requesting) {
                    requesting = true
                    permissionLauncher.launch(missing.toTypedArray())
                }
            }
        }
    }

    // Permission can be revoked from system settings while we're away. The
    // effect fires once immediately on first composition, before the request
    // above has even started, so only act on later resumes.
    var seenFirstResume by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!seenFirstResume) {
            seenFirstResume = true
        } else if (!requesting && tracking && sensorAvailable && !StepCounterService.hasActivityPermission(ctx)) {
            WalkRepository.setTracking(false)
        }
    }

    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    // Tabs aren't a back stack: Back from History/Settings goes Home instead of
    // closing the app.
    BackHandler(enabled = tab != Tab.Home) { tab = Tab.Home }

    val topPadding = WindowInsets.statusBars.asPaddingValues()

    Column(Modifier.fillMaxSize().background(C.Bg).background(C.BgGradient)) {
      Box(Modifier.weight(1f)) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 24 }) togetherWith
                    fadeOut(tween(160))
            },
            modifier = Modifier.fillMaxSize(),
            label = "tabs",
        ) { t ->
            when (t) {
                Tab.Home -> HomeScreen(
                    steps = steps,
                    goal = goal,
                    days = days,
                    hourly = hourly,
                    today = today,
                    profile = profile,
                    tracking = tracking,
                    status = status,
                    onToggleTracking = WalkRepository::setTracking,
                    onAddSteps = WalkRepository::addSteps,
                    onOpenHistory = { tab = Tab.History },
                    contentPadding = topPadding,
                )
                Tab.History -> HistoryScreen(
                    days = days,
                    goal = goal,
                    today = today,
                    profile = profile,
                    contentPadding = topPadding,
                )
                Tab.Settings -> SettingsScreen(
                    goal = goal,
                    onGoalChange = WalkRepository::setGoal,
                    profile = profile,
                    onProfileChange = WalkRepository::setProfile,
                    tracking = tracking,
                    status = status,
                    onToggleTracking = WalkRepository::setTracking,
                    onReset = WalkRepository::resetProgress,
                    showPrivacyChoices = privacyChoices,
                    onPrivacyChoices = { AdsManager.showPrivacyOptions(activity) },
                    contentPadding = topPadding,
                )
            }
        }
        // Frosted strip behind the status bar so scrolled content doesn't
        // collide with the clock and icons.
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color(0xF0F3F0FC)),
        )
      }

        BannerAd()

        // Floating pill tab bar.
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x401E293B), spotColor = Color(0x401E293B))
                .background(Color.White, RoundedCornerShape(28.dp))
                .padding(6.dp),
        ) {
            listOf(
                Triple(Tab.Home, Icons.Filled.Home, "Home"),
                Triple(Tab.History, Icons.Filled.BarChart, "History"),
                Triple(Tab.Settings, Icons.Filled.Settings, "Settings"),
            ).forEach { (t, icon, label) ->
                TabItem(icon, label, active = tab == t, modifier = Modifier.weight(1f)) {
                    if (tab != t) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    tab = t
                }
            }
        }
    }

    if (permissionDenied) {
        AlertDialog(
            onDismissRequest = { permissionDenied = false },
            title = { Text("Permission needed", style = inter(18.sp, FontWeight.Bold)) },
            text = {
                Text(
                    "Allow physical activity access so Walk Tracker can count your steps in the background.",
                    style = inter(14.sp, color = C.SubText),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    permissionDenied = false
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", ctx.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }) { Text("Open settings", style = inter(14.sp, FontWeight.SemiBold, C.Purple)) }
            },
            dismissButton = {
                TextButton(onClick = { permissionDenied = false }) {
                    Text("Not now", style = inter(14.sp, FontWeight.SemiBold, C.SubText))
                }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun TabItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (active) Color(0x1A7C3AED) else Color.Transparent, label = "tabBg")
    val color by animateColorAsState(if (active) C.Purple else C.Muted, label = "tabFg")
    Row(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, label, tint = color, modifier = Modifier.size(22.dp))
        AnimatedVisibility(active) {
            Text(label, style = inter(13.sp, FontWeight.Bold, color), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** Today's "yyyy-MM-dd", kept fresh across midnight and when returning to the app. */
@Composable
private fun rememberToday(): String {
    var today by remember { mutableStateOf(StepStore.today()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = Calendar.getInstance()
            val midnight = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 500)
            }
            delay(midnight.timeInMillis - now.timeInMillis)
            today = StepStore.today()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { today = StepStore.today() }
    return today
}

private fun missingPermissions(ctx: Context): List<String> {
    val wanted = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(Manifest.permission.ACTIVITY_RECOGNITION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return wanted.filter {
        ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED
    }
}
