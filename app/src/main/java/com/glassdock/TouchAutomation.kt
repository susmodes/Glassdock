package com.glassdock

import android.accessibilityservice.AccessibilityService
import android.widget.Toast

/** User-confirmed touch automation; no hidden loops or background input. */
internal class TouchAutomation(private val service: AccessibilityService) {
    fun tap(x: Float, y: Float, count: Int = 1) {
        if (count !in 1..5) {
            Toast.makeText(service, "Jumlah ketukan harus 1–5", Toast.LENGTH_SHORT).show()
            return
        }
        if (x < 0 || y < 0 || x >= service.resources.displayMetrics.widthPixels || y >= service.resources.displayMetrics.heightPixels) {
            Toast.makeText(service, "Koordinat berada di luar layar", Toast.LENGTH_SHORT).show()
            return
        }
        val path = android.graphics.Path().apply { moveTo(x, y); lineTo(x + 1f, y + 1f) }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 90))
            .build()
        service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: android.accessibilityservice.GestureDescription?) {
                if (count > 1) android.os.Handler(service.mainLooper).postDelayed({ tap(x, y, count - 1) }, 220)
                else Toast.makeText(service, "Aksi sentuh selesai", Toast.LENGTH_SHORT).show()
            }
            override fun onCancelled(gestureDescription: android.accessibilityservice.GestureDescription?) {
                Toast.makeText(service, "Aksi sentuh dibatalkan", Toast.LENGTH_SHORT).show()
            }
        }, null)
    }
}

internal class Controls(private val host: GlassAccessibilityService) {
    fun showTouchControls() {
        val xField = android.widget.EditText(host).apply { hint = "Koordinat X (piksel)"; inputType = 2 }
        val yField = android.widget.EditText(host).apply { hint = "Koordinat Y (piksel)"; inputType = 2 }
        val countField = android.widget.EditText(host).apply { hint = "Jumlah ketukan (1–5)"; inputType = 2; setText("1") }
        val form = android.widget.LinearLayout(host).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(20, 8, 20, 0)
            addView(xField); addView(yField); addView(countField)
        }
        android.app.AlertDialog.Builder(host)
            .setTitle("Auto • Touch Controls")
            .setMessage("Tentukan titik layar. Tidak ada aksi sebelum kamu mengonfirmasi.")
            .setView(form)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Lanjut") { _, _ ->
                val x = xField.text.toString().toFloatOrNull()
                val y = yField.text.toString().toFloatOrNull()
                val count = countField.text.toString().toIntOrNull() ?: 1
                if (x == null || y == null || count !in 1..5) {
                    android.widget.Toast.makeText(host, "Koordinat/jumlah tidak valid", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.app.AlertDialog.Builder(host)
                        .setTitle("Konfirmasi sentuhan")
                        .setMessage("Kirim $count ketukan ke titik ($x, $y)?")
                        .setNegativeButton("Batal", null)
                        .setPositiveButton("Konfirmasi") { _, _ -> TouchAutomation(host).tap(x, y, count) }
                        .show()
                }
            }.show()
    }
}