package com.lushapp.walktracker.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lushapp.walktracker.data.StepStore

/**
 * Brings step tracking back after a reboot or an app update, but only if the
 * user left the live counter on. The OS can still refuse to start a foreground
 * service from a broadcast, so the start is guarded rather than allowed to crash.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        if (!StepStore.isEnabled()) return
        runCatching { StepCounterService.start(context) }
    }
}
