package com.glassdock

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView

internal data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable?
)

internal class GlassPanel(
    context: Context,
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onHome: () -> Unit,
    onBrowser: () -> Unit,
    onHide: () -> Unit
) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        background = FloatingRoot.glassBackground(26f)
        elevation = 20f
        setPadding(dp(10), dp(8), dp(10), dp(10))

        addView(FloatingRoot.label(context, "GLASS PANEL", 16f))
        addView(FloatingRoot.label(context, "Pilih aplikasi atau buka situs", 12f))
        addView(FloatingRoot.button(context, "Buka Browser Mini") { onBrowser() })
        addView(FloatingRoot.button(context, "Buka GlassDock") { onHome() })

        val list = LinearLayout(context).apply { orientation = VERTICAL }
        if (apps.isEmpty()) {
            list.addView(FloatingRoot.label(context, "Tidak ada aplikasi yang ditemukan", 12f))
        } else {
            apps.forEach { app ->
                val item = FloatingRoot.horizontal(context).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(4), dp(2), dp(4), dp(2))
                }
                val icon = android.widget.ImageView(context).apply {
                    setImageDrawable(app.icon)
                    layoutParams = LayoutParams(dp(36), dp(36))
                }
                item.addView(icon)
                val button = FloatingRoot.button(context, app.label) { onLaunch(app) }.apply {
                    gravity = Gravity.CENTER_VERTICAL
                    maxLines = 1
                }
                item.addView(button, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
                list.addView(item)
            }
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = false
            addView(list)
        }
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, dp(260)))
        addView(FloatingRoot.button(context, "Sembunyikan panel") { onHide() })
        addView(FloatingRoot.label(context, "Ketuk gelembung ◈ untuk menampilkan panel lagi", 11f))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
