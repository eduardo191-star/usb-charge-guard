package io.github.eduardo191.usbchargeguard

import android.Manifest
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

/**
 * Binds [UsbGuardService] through Shizuku, which runs it as uid 2000 (shell)
 * or uid 0 (root). That is the supported way for a non-rooted app to run
 * `svc` / `pm` commands with elevated privileges.
 */
object ShizukuBridge {

    const val REQUEST_CODE = 4242

    @Volatile
    private var guard: IUsbGuard? = null

    private var bound = false

    private fun serviceArgs() = Shizuku.UserServiceArgs(
        ComponentName(BuildConfig.APPLICATION_ID, UsbGuardService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("guard")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            guard = binder?.let { IUsbGuard.Stub.asInterface(it) }
            GuardLog.i("UsbGuardService connected: guard=$guard")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            guard = null
            bound = false
            GuardLog.i("UsbGuardService disconnected")
        }
    }

    fun isShizukuReady(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasPermission(): Boolean =
        isShizukuReady() && runCatching { Shizuku.checkSelfPermission() == 0 }.getOrDefault(false)

    fun requestPermission() {
        if (isShizukuReady() && !hasPermission()) {
            runCatching { Shizuku.requestPermission(REQUEST_CODE) }
        }
    }

    fun bind() {
        if (!hasPermission()) return
        if (bound && guard != null) return
        runCatching {
            Shizuku.bindUserService(serviceArgs(), connection)
            bound = true
        }.onFailure { GuardLog.e("bindUserService failed", it) }
    }

    fun guard(): IUsbGuard? = guard

    /** Runtime notification permission is only cosmetic; ignore failures. */
    fun requestNotificationPermission(activity: android.app.Activity, code: Int) {
        runCatching {
            @Suppress("DEPRECATION")
            if (activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                activity.requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), code
                )
            }
        }
    }
}
