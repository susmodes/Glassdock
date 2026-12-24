package com.glassdock

import android.app.AlertDialog
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

internal data class AppEntry(val label: String, val packageName: String, val icon: Drawable?)

internal class GlassPanel(
    private val host: GlassAccessibilityService,
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onHome: () -> Unit,
    onBrowser: () -> Unit,
    onAsk: (String) -> Unit,
    onTranslate: () -> Unit,
    onScreenshot: () -> Unit,
    onRecord: () -> Unit,
    onHide: () -> Unit
) : LinearLayout(host) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = FloatingRoot.glassBackground(26f)
        elevation = 24f
        setPadding(dp(10), dp(8), dp(10), dp(10))

        addView(FloatingRoot.label(host, "GLASSDOCK • GLASS PANEL", 16f))
        addView(FloatingRoot.label(host, "ASK  •  AUTO  •  TRANSLATE", 12f))
        val tools = FloatingRoot.horizontal(host)
        tools.addView(FloatingRoot.button(host, "Ask") { askDialog(onAsk) }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        tools.addView(FloatingRoot.button(host, "Auto") { autoDialog() }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        tools.addView(FloatingRoot.button(host, "Translate") { onTranslate() }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(tools)
        addView(FloatingRoot.button(host, "Screenshot layar") { onScreenshot() })
        addView(FloatingRoot.button(host, "Mulai screen recorder") { onRecord() })
        addView(FloatingRoot.button(host, "Buka Browser Mini") { onBrowser() })
        addView(FloatingRoot.button(host, "Buka GlassDock") { onHome() })

        val list = LinearLayout(host).apply { orientation = VERTICAL }
        if (apps.isEmpty()) list.addView(FloatingRoot.label(host, "Tidak ada aplikasi yang ditemukan", 12f))
        else apps.forEach { app ->
            val item = FloatingRoot.horizontal(host).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), dp(2), dp(4), dp(2)) }
            val icon = android.widget.ImageView(host).apply { setImageDrawable(app.icon); layoutParams = LayoutParams(dp(36), dp(36)) }
            item.addView(icon)
            val button = FloatingRoot.button(host, app.label) { onLaunch(app) }.apply { gravity = Gravity.CENTER_VERTICAL; maxLines = 1 }
            item.addView(button, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            list.addView(item)
        }
        val scroll = ScrollView(host).apply { isFillViewport = false; addView(list) }
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, dp(220)))
        addView(FloatingRoot.button(host, "Sembunyikan panel") { onHide() })
        addView(FloatingRoot.label(host, "Semua aksi berjalan setelah kamu memilihnya.", 11f))
    }

    private fun askDialog(onAsk: (String) -> Unit) {
        val input = EditText(host).apply { hint = "Tulis pertanyaan untuk dicari"; setSingleLine(false) }
        AlertDialog.Builder(host)
            .setTitle("Ask • pencarian web")
            .setMessage("Pertanyaan akan dibuka sebagai pencarian web.")
            .setView(input)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Cari") { _, _ -> input.text.toString().trim().takeIf { it.isNotEmpty() }?.let(onAsk) }
            .show()
    }

    private fun autoDialog() {
        val xField = EditText(host).apply { hint = "Koordinat X (piksel)"; inputType = 2 }
        val yField = EditText(host).apply { hint = "Koordinat Y (piksel)"; inputType = 2 }
        val countField = EditText(host).apply { hint = "Jumlah ketukan (1–5)"; inputType = 2; setText("1") }
        val form = LinearLayout(host).apply { orientation = VERTICAL; setPadding(dp(20), dp(8), dp(20), 0); addView(xField); addView(yField); addView(countField) }
        AlertDialog.Builder(host)
            .setTitle("Auto • sentuhan manual")
            .setMessage("Masukkan titik layar. GlassDock hanya mengetuk setelah kamu menekan Jalankan.")
            .setView(form)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Jalankan") { _, _ ->
                val x = xField.text.toString().toFloatOrNull()
                val y = yField.text.toString().toFloatOrNull()
                val count = countField.text.toString().toIntOrNull() ?: 1
                if (x == null || y == null || count !in 1..5) Toast.makeText(host, "Koordinat/jumlah tidak valid", Toast.LENGTH_SHORT).show()
                else AlertDialog.Builder(host).setTitle("Konfirmasi sentuhan")
                    .setMessage("Kirim $count ketukan ke titik ($x, $y)?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Konfirmasi") { _, _ -> GlassTools.tap(host, x, y, count) }.show()
            }.show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
