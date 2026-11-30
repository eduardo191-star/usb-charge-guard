package io.github.eduardo191.usbchargeguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * After a reboot, re-apply charging-only mode when Shizuku is already running.
 * If Shizuku is not started yet this is a no-op; the guard is re-applied the
 * next time the car connects (see [AccessorySinkActivity]).
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        GuardLog.i("Boot received: ${intent.action}")

        if (!ShizukuBridge.isShizukuReady() || !ShizukuBridge.hasPermission()) {
            GuardLog.i("Shizuku not ready at boot, skipping")
            return
        }

        ShizukuBridge.bind()
        val guard = ShizukuBridge.guard() ?: return
        runCatching {
            GuardLog.i("USB functions at boot: ${guard.currentFunctions()}")
            if (guard.currentFunctions().contains("accessory")) {
                guard.forceChargeOnly()
            }
        }
    }
}
