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
 * Control screen: shows Shizuku/USB/Android Auto state and exposes the actions
 * needed to keep the port in charging-only mode with Android Auto disabled.
 */
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        refresh()
    }

    override fun onResume() {
        super.onResume()
        ShizukuBridge.bind()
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
        box.addView(action("Conceder permiso a Shizuku") {
            ShizukuBridge.requestPermission()
            refresh()
        })
        box.addView(action("Forzar USB solo carga") {
            ShizukuBridge.bind()
            ShizukuBridge.whenReady { guard ->
                runCatching { guard.forceChargeOnly() }
                runOnUiThread { refresh() }
            }
        })
        box.addView(action("Desactivar Android Auto") {
            ShizukuBridge.whenReady { guard ->
                runCatching {
                    guard.exec("pm disable-user --user 0 com.google.android.projection.gearhead")
                }
                runOnUiThread { refresh() }
            }
        })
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

    private fun refresh() {
        ShizukuBridge.bind()
        val guard = ShizukuBridge.guard()

        val shizukuState = when {
            !ShizukuBridge.isShizukuReady() -> "no iniciado (abre Shizuku)"
            !ShizukuBridge.hasPermission() -> "permiso pendiente"
            guard == null -> "vinculando servicio..."
            else -> "listo"
        }

        val functions = guard?.let { runCatching { it.currentFunctions() }.getOrNull() }

        statusView.text = buildString {
            appendLine("Shizuku: $shizukuState")
            appendLine("USB: ${functions?.ifBlank { "solo carga" } ?: "desconocido"}")
            append("Accesorio USB: ${if (guard != null) "handler activo" else "sin handler"}")
        }

        logView.text = guard?.let {
            runCatching {
                it.exec("dumpsys usb | grep -E 'current_functions=|current_accessory='")
            }.getOrDefault("")
        } ?: ""
    }
}
