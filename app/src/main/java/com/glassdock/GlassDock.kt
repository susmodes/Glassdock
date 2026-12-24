package com.glassdock
import android.content.Context
import android.view.Gravity
import android.widget.TextView
internal class GlassDock(context: Context) : TextView(context) {
    init {
        text = "◈"; textSize = 25f; gravity = Gravity.CENTER; setTextColor(0xFFF1F7FF.toInt())
        setPadding(18, 10, 18, 10); background = FloatingRoot.glassBackground(28f); elevation = 18f
        contentDescription = "GlassDock. Ketuk untuk membuka panel, geser untuk memindahkan."
    }
}
