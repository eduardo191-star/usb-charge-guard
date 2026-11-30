package io.github.eduardo191.usbchargeguard

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Minimal control screen: shows Shizuku/USB state and offers the three actions
 * needed to keep Android Auto off and the port in charging-only mode.
 */
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        ShizukuBridge.bind()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (ShizukuBridge.hasPermission()) ShizukuBridge.bind()
        refresh()
    }

    private fun buildUi(): ViewGroup {
        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#121212"))
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 120, 48, 48)
        }

        val title = TextView(this).apply {
            text = "USB Charge Guard"
            textSize = 24f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
        }

        statusView = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#B8C4D0"))
            setPadding(0, 28, 0, 28)
        }

        logView = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#7F8C99"))
            setPadding(0, 24, 0, 0)
            typeface = Typeface.MONOSPACE
        }

        box.addView(title)
        box.addView(statusView)
        box.addView(
            action("Conceder permiso a Shizuku") {
                ShizukuBridge.requestPermission()
                refresh()
            }
        )
        box.addView(
            action("Forzar USB solo carga") {
                forceChargeOnly()
                refresh()
            }
        )
        box.addView(
            action("Desactivar Android Auto") {
                disableAndroidAuto()
                refresh()
            }
        )
        box.addView(action("Actualizar estado") { refresh() })
        box.addView(logView)

        root.addView(box)
        return root
    }

    private fun action(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun forceChargeOnly() {
        val guard = ShizukuBridge.guard() ?: return
        runCatching {
            val before = guard.currentFunctions()
            val after = guard.forceChargeOnly()
            GuardLog.i("Forced charge-only: '$before' -> '$after'")
        }
    }

    private fun disableAndroidAuto() {
        val guard = ShizukuBridge.guard() ?: return
        runCatching {
            guard.exec("pm disable-user --user 0 com.google.android.projection.gearhead")
            GuardLog.i("Android Auto disabled")
        }
    }

    private fun refresh() {
        val guard = ShizukuBridge.guard()

        val shizukuState = when {
            !ShizukuBridge.isShizukuReady() -> "no iniciado (abre Shizuku)"
            !ShizukuBridge.hasPermission() -> "permiso pendiente"
            guard == null -> "vinculando servicio..."
            else -> "listo"
        }

        val functions = guard?.let { runCatching { it.currentFunctions() }.getOrNull() }
        val androidAuto = guard?.let {
            runCatching {
                it.exec("pm list packages --user 0 com.google.android.projection.gearhead")
            }.getOrNull()?.contains("gearhead")
        }

        statusView.text = buildString {
            appendLine("Shizuku: $shizukuState")
            appendLine("USB: ${functions?.ifBlank { "solo carga" } ?: "desconocido"}")
            append("Android Auto: ")
            append(
                when (androidAuto) {
                    true -> "instalado"
                    false -> "desactivado"
                    null -> "desconocido"
                }
            )
        }

        logView.text = guard?.let {
            runCatching { it.exec("dumpsys usb | grep -E 'current_functions=|current_accessory='") }
                .getOrDefault("")
        } ?: ""
    }
}
