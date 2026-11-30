package io.github.eduardo191.usbchargeguard

import android.app.Activity
import android.content.Intent
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/**
 * Absorbs the AOA accessory requested by the car, forces the port into
 * charging-only mode through Shizuku and finishes without drawing anything.
 *
 * This activity is the reason the "No installed apps work with this USB
 * accessory" dialog no longer appears: Android now has a handler.
 */
class AccessorySinkActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var attempts = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent == null) return

        val accessory = extractAccessory(intent)
        GuardLog.i(
            "Accessory: model=${accessory?.model ?: intent.getStringExtra("model")} " +
                "uri=${accessory?.uri ?: intent.getStringExtra("uri")}"
        )

        attempts = 0
        handler.postDelayed({ enforce() }, 350)
    }

    private fun extractAccessory(intent: Intent): UsbAccessory? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY, UsbAccessory::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY) as? UsbAccessory
            }
        }.getOrNull()
    }

    private fun enforce() {
        val guard = ShizukuBridge.guard()

        if (guard == null) {
            ShizukuBridge.bind()
            if (attempts++ < 6) {
                handler.postDelayed({ enforce() }, 500)
            } else {
                GuardLog.e("Shizuku guard unavailable, finishing")
                finishAndRemoveTask()
            }
            return
        }

        runCatching {
            val before = guard.currentFunctions()
            val after = guard.forceChargeOnly()
            GuardLog.i("USB functions: '$before' -> '$after'")
        }.onFailure { GuardLog.e("forceChargeOnly failed", it) }

        finishAndRemoveTask()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
