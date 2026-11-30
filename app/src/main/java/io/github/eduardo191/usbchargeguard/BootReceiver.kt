package io.github.eduardo191.usbchargeguard

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-applies charging-only mode after a reboot when Shizuku is already up.
 * If the Shizuku server is not running yet this is a harmless no-op; the guard
 * is applied again the next time the car is plugged in.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        GuardLog.i("Boot received: $action")

        if (!ShizukuBridge.hasPermission()) {
            GuardLog.i("Shizuku not ready at boot, skipping")
            return
        }

        ShizukuBridge.bind()
        ShizukuBridge.whenReady(attempts = 5, onFailure = null) { guard ->
            runCatching {
                val state = guard.currentFunctions()
                GuardLog.i("USB functions at boot: '$state'")
                if (state.isNotBlank() && !state.contains("accessory")) {
                    guard.forceChargeOnly()
                }
            }
        }
    }
}
