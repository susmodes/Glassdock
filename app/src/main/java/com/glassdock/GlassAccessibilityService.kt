package com.glassdock

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.view.accessibility.AccessibilityEvent

class GlassAccessibilityService : AccessibilityService() {
    private var dock: Dock? = null
    private val restoreReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == BrowserActivity.ACTION_RESTORE_DOCK) dock?.restoreDock()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        dock = Dock(this).also { it.show() }
        val filter = IntentFilter(BrowserActivity.ACTION_RESTORE_DOCK)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(restoreReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(restoreReceiver, filter)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Tidak membaca isi aplikasi lain. */ }
    override fun onInterrupt() {}

    override fun onDestroy() {
        runCatching { unregisterReceiver(restoreReceiver) }
        dock?.hide()
        dock = null
        super.onDestroy()
    }
}