package io.github.eduardo191.usbchargeguard

import android.app.Activity
import android.content.Intent
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle

/**
 * Absorbs the AOA accessory requested by the car and forces the port into
 * charging-only mode through Shizuku.
 *
 * This activity is the reason the "No installed apps work with this USB
 * accessory" dialog no longer appears: Android now has a handler for
 * android.hardware.usb.action.USB_ACCESSORY_ATTACHED.
 *
 * It draws nothing (transparent theme) and finishes as soon as the guard runs.
 */
class AccessorySinkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val accessory = extractAccessory(intent)
        GuardLog.i(
            "Accessory attached: manufacturer=${accessory?.manufacturer} " +
                "model=${accessory?.model} uri=${accessory?.uri}"
        )

        ShizukuBridge.bind()

        ShizukuBridge.whenReady(
            onFailure = { finishSafely() }
        ) { guard ->
            val before = runCatching { guard.currentFunctions() }.getOrDefault("?")
            val after = runCatching { guard.forceChargeOnly() }.getOrDefault("?")
            GuardLog.i("USB functions: '$before' -> '$after'")
            finishSafely()
        }
    }

    private fun finishSafely() {
        if (!isFinishing) {
            finishAndRemoveTask()
        }
    }

    private fun extractAccessory(intent: Intent?): UsbAccessory? {
        if (intent == null) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY, UsbAccessory::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY) as? UsbAccessory
            }
        }.getOrNull()
    }
}
