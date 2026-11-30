package io.github.eduardo191.usbchargeguard

import android.util.Log

object GuardLog {
    private const val TAG = "UsbChargeGuard"

    fun i(msg: String) = Log.i(TAG, msg)
    fun e(msg: String, t: Throwable? = null) = Log.e(TAG, msg, t)
}
