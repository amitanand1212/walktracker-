package expo.modules.stepcounter

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class StepCounterModule : Module() {

  private val context: Context
    get() = appContext.reactContext ?: throw Exceptions.ReactContextLost()

  private var receiver: BroadcastReceiver? = null

  override fun definition() = ModuleDefinition {
    Name("StepCounter")

    Events("onStepUpdate")

    OnCreate {
      receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          sendEvent(
            "onStepUpdate",
            mapOf(
              "steps" to (intent?.getIntExtra(StepCounterService.EXTRA_STEPS, 0) ?: 0),
              "date" to (intent?.getStringExtra(StepCounterService.EXTRA_DATE) ?: "")
            )
          )
        }
      }
      // RECEIVER_NOT_EXPORTED on every API level — without it, pre-Android 13
      // registers an implicitly exported receiver that another app could spoof
      // step updates into.
      ContextCompat.registerReceiver(
        context,
        receiver,
        IntentFilter(StepCounterService.ACTION_STEP_UPDATE),
        ContextCompat.RECEIVER_NOT_EXPORTED
      )
    }

    OnDestroy {
      receiver?.let { runCatching { context.unregisterReceiver(it) } }
      receiver = null
    }

    Function("isAvailable") {
      val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
      sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    Function("isRunning") {
      StepCounterService.isRunning
    }

    AsyncFunction("getTodaySteps") {
      StepStore.getTodaySteps(context)
    }

    // Starting requires the ACTIVITY_RECOGNITION runtime permission, which JS
    // requests via PermissionsAndroid before calling this. We re-check here.
    AsyncFunction("start") { promise: Promise ->
      if (!hasActivityRecognition()) {
        promise.resolve(false)
        return@AsyncFunction
      }
      val started = runCatching {
        ContextCompat.startForegroundService(
          context, Intent(context, StepCounterService::class.java)
        )
      }.isSuccess
      // Remembered so BootReceiver can bring tracking back after a reboot.
      if (started) StepStore.setEnabled(context, true)
      promise.resolve(started)
    }

    AsyncFunction("stop") { promise: Promise ->
      StepStore.setEnabled(context, false)
      context.stopService(Intent(context, StepCounterService::class.java))
      promise.resolve(null)
    }

    // Rebases the service's running total so "Reset progress" isn't undone by
    // the next sensor reading.
    AsyncFunction("resetToday") { promise: Promise ->
      StepStore.resetToday(context)
      promise.resolve(null)
    }
  }

  private fun hasActivityRecognition(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
    return ContextCompat.checkSelfPermission(
      context, Manifest.permission.ACTIVITY_RECOGNITION
    ) == PackageManager.PERMISSION_GRANTED
  }
}
