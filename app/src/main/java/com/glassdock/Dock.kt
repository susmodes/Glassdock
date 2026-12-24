package com.glassdock
import android.content.Intent
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
internal class Dock(private val service: GlassAccessibilityService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var bubble: View? = null
    private var panel: View? = null
    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.START; x = 18; y = 220
    }
    fun show() {
        if (bubble != null) return
        val v = GlassDock(service); val lp = params(-2, -2); attachDrag(v, lp); wm.addView(v, lp); bubble = v
    }
    private fun attachDrag(v: View, lp: WindowManager.LayoutParams) {
        var sx = 0; var sy = 0; var dx = 0f; var dy = 0f
        v.setOnTouchListener { _, e -> when (e.action) {
            MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; dx = e.rawX; dy = e.rawY; true }
            MotionEvent.ACTION_MOVE -> { lp.x = sx + (e.rawX-dx).toInt(); lp.y = sy + (e.rawY-dy).toInt(); wm.updateViewLayout(v, lp); true }
            MotionEvent.ACTION_UP -> { if (kotlin.math.abs(e.rawX-dx)<8 && kotlin.math.abs(e.rawY-dy)<8) togglePanel(); true }
            else -> false
        } }
    }
    private fun togglePanel() {
        if (panel != null) { removePanel(); return }
        val v = GlassPanel(service, onHome = {
            service.packageManager.getLaunchIntentForPackage(service.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let(service::startActivity)
        }, onHide = { removePanel() })
        val lp = params(-2, -2); lp.x = 18; lp.y = 300; wm.addView(v, lp); panel = v
    }
    private fun removePanel() { panel?.let { runCatching { wm.removeView(it) } }; panel = null }
    fun hide() { removePanel(); bubble?.let { runCatching { wm.removeView(it) } }; bubble = null }
}
