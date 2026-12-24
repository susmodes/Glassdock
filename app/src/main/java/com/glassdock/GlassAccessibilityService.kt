package com.glassdock
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
class GlassAccessibilityService : AccessibilityService() {
    private var dock: Dock? = null
    override fun onServiceConnected() { super.onServiceConnected(); dock = Dock(this).also { it.show() } }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* Tidak membaca isi aplikasi lain. */ }
    override fun onInterrupt() {}
    override fun onDestroy() { dock?.hide(); dock = null; super.onDestroy() }
}
