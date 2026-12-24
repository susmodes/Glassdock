package com.glassdock

import android.app.ActivityOptions
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast

internal class Dock(private val service: GlassAccessibilityService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var bubble: View? = null
    private var panel: View? = null
    private var browser: FloatingBrowser? = null

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = 18
        y = 220
    }

    fun show() {
        if (bubble != null) return
        val v = GlassDock(service)
        val lp = params(-2, -2)
        attachDrag(v, lp)
        wm.addView(v, lp)
        bubble = v
    }

    private fun hideBubble() {
        bubble?.let { runCatching { wm.removeView(it) } }
        bubble = null
    }

    private fun attachDrag(v: View, lp: WindowManager.LayoutParams) {
        var sx = 0
        var sy = 0
        var dx = 0f
        var dy = 0f
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = lp.x; sy = lp.y; dx = e.rawX; dy = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = sx + (e.rawX - dx).toInt()
                    lp.y = sy + (e.rawY - dy).toInt()
                    wm.updateViewLayout(v, lp)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(e.rawX - dx) < 8 && kotlin.math.abs(e.rawY - dy) < 8) togglePanel()
                    true
                }
                else -> false
            }
        }
    }

    private fun installedApps(): List<AppEntry> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return service.packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(service.packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: packageName
                AppEntry(label, packageName, info.loadIcon(service.packageManager))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchApp(app: AppEntry) {
        val intent = service.packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val metrics = service.resources.displayMetrics
        val width = (metrics.widthPixels * 0.72f).toInt().coerceAtLeast(320)
        val height = (metrics.heightPixels * 0.62f).toInt().coerceAtLeast(480)
        val bounds = Rect(0, 0, width, height)
        val options = ActivityOptions.makeBasic().setLaunchBounds(bounds)
        runCatching { service.startActivity(intent, options.toBundle()) }
            .onFailure { Toast.makeText(service, "Mode jendela aplikasi tidak didukung atau gagal dibuka", Toast.LENGTH_LONG).show() }
    }

    private fun openBrowser() {
        removePanel()
        browser?.let { return }
        hideBubble()
        val intent = Intent(service, BrowserActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        runCatching { service.startActivity(intent) }
            .onFailure {
                show()
                Toast.makeText(service, "Browser gagal dibuka", Toast.LENGTH_LONG).show()
            }
    }

    private fun togglePanel() {
        if (panel != null) { removePanel(); return }
        val v = GlassPanel(
            service,
            apps = installedApps(),
            onLaunch = { launchApp(it) },
            onHome = {
                service.packageManager.getLaunchIntentForPackage(service.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { runCatching { service.startActivity(it) } }
            },
            onBrowser = { openBrowser() },
            onHide = { removePanel() }
        )
        val lp = params(-2, -2).apply { x = 18; y = 300 }
        wm.addView(v, lp)
        panel = v
    }

    private fun removePanel() {
        panel?.let { runCatching { wm.removeView(it) } }
        panel = null
    }

    fun restoreDock() {
        show()
    }

    fun hide() {
        removePanel()
        browser?.let { runCatching { it.closeFromService() } }
        browser = null
        hideBubble()
    }
}