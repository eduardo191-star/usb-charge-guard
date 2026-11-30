package io.github.eduardo191.usbchargeguard

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Remote side of the guard.
 *
 * Instantiated by Shizuku inside a process running as uid 2000 (shell) or
 * uid 0 (root), so `svc`, `pm` and `dumpsys` behave exactly as over ADB.
 */
class UsbGuardService : IUsbGuard.Stub() {

    override fun forceChargeOnly(): String {
        // An empty argument is what "No data transfer" does in the UI.
        exec("svc usb setFunctions")

        var state = currentFunctions()

        // Some OEM firmwares keep the AOA gadget until it is explicitly reset.
        if (state.contains("accessory") || state.contains("adb") ||
            state.contains("mtp") || state.contains("ptp")
        ) {
            exec("svc usb setFunctions ''")
            state = currentFunctions()
        }

        Log.i(TAG, "forceChargeOnly() -> '$state'")
        return state
    }

    override fun currentFunctions(): String = exec("svc usb getFunctions").trim()

    override fun exec(command: String): String = try {
        val process = ProcessBuilder("sh", "-c", command)
            .redirectErrorStream(true)
            .start()

        val output = StringBuilder()
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            reader.forEachLine { line -> output.append(line).append('\n') }
        }
        process.waitFor(5, TimeUnit.SECONDS)
        output.toString()
    } catch (e: Exception) {
        Log.e(TAG, "exec failed: $command", e)
        "ERROR: ${e.message}"
    }

    companion object {
        private const val TAG = "UsbGuardService"
    }
}
