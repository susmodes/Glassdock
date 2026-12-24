package com.glassdock
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == ACTION_WEB_FILE_PICKER) {
            val picker = intent.getParcelableExtra<Intent>(EXTRA_PICKER_INTENT)
            if (picker == null) {
                FloatingBrowser.completeFileChooser(RESULT_CANCELED, null)
                finish()
            } else {
                @Suppress("DEPRECATION")
                startActivityForResult(picker, REQUEST_WEB_FILE)
            }
            return
        }
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(28,32,28,32); setBackgroundColor(0xFF101827.toInt()) }
        val title = TextView(this).apply { text = "GlassDock"; textSize = 30f; setTextColor(0xFFEAF4FF.toInt()); gravity = Gravity.CENTER }
        val subtitle = TextView(this).apply { text = "Floating glass dock untuk Android"; textSize = 15f; setTextColor(0xFFB8C8D9.toInt()); gravity = Gravity.CENTER; setPadding(0,12,0,28) }
        val enable = Button(this).apply { text = "Open Accessibility Settings"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }
        val note = TextView(this).apply { text = "Aktifkan layanan GlassDock secara manual. Overlay hanya menampilkan kontrol milik GlassDock."; textSize = 13f; setTextColor(0xFFB8C8D9.toInt()); gravity = Gravity.CENTER; setPadding(0,24,0,0) }
        layout.addView(title); layout.addView(subtitle); layout.addView(enable); layout.addView(note); setContentView(layout)
    }
    @Deprecated("Uses the platform activity result contract for WebView file chooser compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_WEB_FILE) {
            FloatingBrowser.completeFileChooser(resultCode, data)
            finish()
        }
    }

    companion object {
        private const val REQUEST_WEB_FILE = 7042
        private const val ACTION_WEB_FILE_PICKER = "com.glassdock.action.WEB_FILE_PICKER"
        private const val EXTRA_PICKER_INTENT = "picker_intent"

        fun launchFilePicker(context: android.content.Context, picker: Intent): Boolean {
            return runCatching {
                val relay = Intent(context, MainActivity::class.java).apply {
                    action = ACTION_WEB_FILE_PICKER
                    putExtra(EXTRA_PICKER_INTENT, picker)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
                }
                context.startActivity(relay)
            }.isSuccess
        }
    }
}
