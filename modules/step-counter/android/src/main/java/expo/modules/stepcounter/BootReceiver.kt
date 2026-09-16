package expo.modules.stepcounter

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Brings step tracking back after a reboot (or an app update), so the ongoing
 * notification and live counting survive a restart instead of staying dead
 * until the user next opens the app.
 *
 * Only restarts when the user actually left the live counter on. Starting a
 * foreground service from a broadcast can still be refused by the OS (Doze,
 * OEM policies), so the call is guarded rather than allowed to crash.
 */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) return

    val ctx = context ?: return
    if (!StepStore.isEnabled(ctx)) return

    runCatching {
      ContextCompat.startForegroundService(
        ctx, Intent(ctx, StepCounterService::class.java)
      )
    }
  }
}
