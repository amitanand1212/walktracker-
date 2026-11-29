package com.lushapp.walktracker.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lushapp.walktracker.MainActivity
import com.lushapp.walktracker.R
import com.lushapp.walktracker.data.StepStore
import com.lushapp.walktracker.data.Metrics
import java.util.Calendar
import java.util.Locale

/**
 * Foreground service (type "health") that keeps reading the hardware step
 * counter with the app closed or the screen off, and shows today's steps in an
 * ongoing notification.
 */
class StepCounterService : Service(), SensorEventListener {

    companion object {
        private const val CHANNEL_ID = "walk_tracker_steps"
        private const val NOTIF_ID = 4815

        // The sensor can fire several times a second while walking. Redrawing
        // the notification that often only drains the battery.
        private const val NOTIF_MIN_INTERVAL_MS = 2_000L

        @Volatile
        var isRunning = false
            private set

        fun isSensorAvailable(ctx: Context): Boolean =
            (ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
                ?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

        fun hasActivityPermission(ctx: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                ContextCompat.checkSelfPermission(
                    ctx, Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED

        /** Starts tracking. Returns false if the OS refused to start the service. */
        fun start(ctx: Context): Boolean {
            if (!hasActivityPermission(ctx)) return false
            val ok = runCatching {
                ContextCompat.startForegroundService(
                    ctx, Intent(ctx, StepCounterService::class.java)
                )
            }.isSuccess
            // Remembered so BootReceiver can bring tracking back after a reboot.
            if (ok) StepStore.setEnabled(true)
            return ok
        }

        fun stop(ctx: Context) {
            StepStore.setEnabled(false)
            ctx.stopService(Intent(ctx, StepCounterService::class.java))
        }
    }

    private var sensorManager: SensorManager? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastNotifiedSteps = -1
    private var lastNotifiedAt = 0L

    // With no steps after midnight there would be no sensor event, and the
    // notification would keep showing yesterday's total. Refresh it at midnight.
    private val midnightTick = object : Runnable {
        override fun run() {
            updateNotification(StepStore.getTodaySteps())
            handler.postDelayed(this, msUntilMidnight() + 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()

        val startedForeground = runCatching {
            startForegroundWithNotif(StepStore.getTodaySteps())
        }.isSuccess
        if (!startedForeground) {
            // e.g. ACTIVITY_RECOGNITION was revoked: a "health" foreground
            // service is not allowed without it.
            stopSelf()
            return
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) {
            stopSelf()
            return
        }
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        handler.postDelayed(midnightTick, msUntilMidnight() + 1_000L)
        isRunning = true
    }

    // Restart if the OS kills us for memory; onCreate re-registers the listener.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onSensorChanged(event: SensorEvent?) {
        val cumulative = event?.values?.firstOrNull() ?: return
        val steps = StepStore.update(cumulative)
        if (steps == lastNotifiedSteps) return

        val wait = NOTIF_MIN_INTERVAL_MS - (SystemClock.elapsedRealtime() - lastNotifiedAt)
        if (wait <= 0) {
            drawNow(steps)
        } else {
            // Throttled: draw the latest count once the interval is up, so the
            // final steps of a walk aren't left out of the notification.
            pendingSteps = steps
            if (!trailingScheduled) {
                trailingScheduled = true
                handler.postDelayed(trailingDraw, wait)
            }
        }
    }

    private var pendingSteps = -1
    private var trailingScheduled = false
    private val trailingDraw = Runnable {
        trailingScheduled = false
        if (pendingSteps >= 0) drawNow(pendingSteps)
        pendingSteps = -1
    }

    private fun drawNow(steps: Int) {
        lastNotifiedAt = SystemClock.elapsedRealtime()
        lastNotifiedSteps = steps
        updateNotification(steps)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        sensorManager?.unregisterListener(this)
        handler.removeCallbacksAndMessages(null)
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(CHANNEL_ID) != null) return
        mgr.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, "Step tracking", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Keeps counting your steps in the background" }
        )
    }

    private fun buildNotification(steps: Int): Notification {
        val pi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = String.format(Locale.getDefault(), "👟 %,d steps today", steps)
        val text = String.format(
            Locale.getDefault(), "🔥 %d kcal   ·   📍 %s %s",
            Metrics.calories(steps), Metrics.formatDistance(steps), Metrics.distanceUnit()
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            // Small icons must be a white silhouette; the colourful launcher
            // icon would render as a solid white square.
            .setSmallIcon(R.drawable.ic_step_notification)
            .setColor(0xFF7C3AED.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(pi)
            .build()
    }

    private fun startForegroundWithNotif(steps: Int) {
        val notif = buildNotification(steps)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun updateNotification(steps: Int) {
        runCatching {
            getSystemService(NotificationManager::class.java)
                .notify(NOTIF_ID, buildNotification(steps))
        }
    }

    private fun msUntilMidnight(): Long {
        val now = Calendar.getInstance()
        val midnight = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return midnight.timeInMillis - now.timeInMillis
    }
}
