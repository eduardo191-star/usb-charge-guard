package io.github.eduardo191.usbchargeguard

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * Remote side of the guard. Runs inside Shizuku's process as uid 2000 (shell)
 * or uid 0 (root), so `svc`, `settings` and `pm` work exactly as over ADB.
 */
class UsbGuardService : IUsbGuard.Stub() {

    override fun forceChargeOnly(): String {
        // Empty argument == "No data transfer" (charging only).
        exec("svc usb setFunctions")

        var state = exec("svc usb getFunctions").trim()

        // Some OEM firmwares keep the AOA gadget alive until it is explicitly
        // reset; try the explicit empty-string form and re-read.
        if (state.contains("accessory") || state.contains("adb")) {
            exec("svc usb setFunctions ''")
            state = exec("svc usb getFunctions").trim()
        }

        GuardLog.i("forceChargeOnly() -> '$state'")
        return state
    }

    override fun currentFunctions(): String =
        exec("svc usb getFunctions").trim()

    override fun exec(command: String): String {
        return try {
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
            "ERROR: ${e.message}"
        }
    }
}
