package com.glassdock
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(28,32,28,32); setBackgroundColor(0xFF101827.toInt()) }
        val title = TextView(this).apply { text = "GlassDock"; textSize = 30f; setTextColor(0xFFEAF4FF.toInt()); gravity = Gravity.CENTER }
        val subtitle = TextView(this).apply { text = "Floating glass dock untuk Android"; textSize = 15f; setTextColor(0xFFB8C8D9.toInt()); gravity = Gravity.CENTER; setPadding(0,12,0,28) }
        val enable = Button(this).apply { text = "Open Accessibility Settings"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        val note = TextView(this).apply { text = "Aktifkan layanan GlassDock secara manual. Overlay hanya menampilkan kontrol milik GlassDock."; textSize = 13f; setTextColor(0xFFB8C8D9.toInt()); gravity = Gravity.CENTER; setPadding(0,24,0,0) }
        layout.addView(title); layout.addView(subtitle); layout.addView(enable); layout.addView(note); setContentView(layout)
    }
}
