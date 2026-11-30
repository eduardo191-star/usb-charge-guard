package io.github.eduardo191.usbchargeguard

import android.content.ComponentName
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import rikka.shizuku.Shizuku

/**
 * Binds [UsbGuardService] through Shizuku.
 *
 * Shizuku runs the service as uid 2000 (or 0), which is what makes `svc usb
 * setFunctions` work without root. The binder arrives asynchronously, so
 * callers use [whenReady] instead of assuming [guard] is already bound.
 */
object ShizukuBridge {

    const val REQUEST_CODE = 4242

    @Volatile
    private var guard: IUsbGuard? = null

    private var binding = false
    private val main = Handler(Looper.getMainLooper())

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
            binding = false
            GuardLog.i("UsbGuardService connected (binder=${binder != null})")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            guard = null
            binding = false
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
        if (guard != null || binding) return
        binding = true
        runCatching {
            Shizuku.bindUserService(serviceArgs(), connection)
        }.onFailure {
            binding = false
            GuardLog.e("bindUserService failed", it)
        }
    }

    /**
     * Calls [block] as soon as the guard binder is available.
     * Gives up after [attempts] * [delayMs] and invokes [onFailure].
     */
    fun whenReady(
        attempts: Int = 12,
        delayMs: Long = 400L,
        onFailure: (() -> Unit)? = null,
        block: (IUsbGuard) -> Unit
    ) {
        whenReadyInternal(attempts, delayMs, onFailure, block)
    }

    private fun whenReadyInternal(
        remaining: Int,
        delayMs: Long,
        onFailure: (() -> Unit)?,
        block: (IUsbGuard) -> Unit
    ) {
        val current = guard
        if (current != null) {
            runCatching { block(current) }
            return
        }

        if (remaining <= 0) {
            GuardLog.e("Guard binder never arrived")
            onFailure?.invoke()
            return
        }

        bind()
        main.postDelayed({
            whenReadyInternal(remaining - 1, delayMs, onFailure, block)
        }, delayMs)
    }

    fun guard(): IUsbGuard? = guard
}
