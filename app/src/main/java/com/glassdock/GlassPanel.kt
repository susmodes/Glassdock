package com.glassdock
import android.content.Context
import android.widget.LinearLayout
internal class GlassPanel(context: Context, onHome: () -> Unit, onHide: () -> Unit) : LinearLayout(context) {
    init {
        orientation = VERTICAL; gravity = android.view.Gravity.CENTER
        background = FloatingRoot.glassBackground(26f); elevation = 20f
        addView(FloatingRoot.label(context, "GLASS PANEL", 16f))
        addView(FloatingRoot.label(context, "Overlay aktif • dikendalikan pengguna", 12f))
        addView(FloatingRoot.button(context, "Buka GlassDock") { onHome() })
        addView(FloatingRoot.button(context, "Sembunyikan panel") { onHide() })
    }
}
