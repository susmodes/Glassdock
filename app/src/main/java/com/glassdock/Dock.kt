package com.glassdock

import android.app.ActivityOptions
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.net.Uri
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast

internal class Dock(private val service: GlassAccessibilityService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var bubble: View? = null
    private var panel: View? = null
    private var floatingBrowser: FloatingBrowser? = null

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = 18; y = 220 }

    fun show() {
        if (bubble != null) return
        val v = GlassDock(service)
        val lp = params(-2, -2)
        attachDrag(v, lp)
        wm.addView(v, lp)
        bubble = v
    }

    private fun hideBubble() { bubble?.let { runCatching { wm.removeView(it) } }; bubble = null }

    private fun attachDrag(v: View, lp: WindowManager.LayoutParams) {
        var sx = 0; var sy = 0; var dx = 0f; var dy = 0f
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = lp.x; sy = lp.y; dx = e.rawX; dy = e.rawY; true }
                MotionEvent.ACTION_MOVE -> { lp.x = sx + (e.rawX - dx).toInt(); lp.y = sy + (e.rawY - dy).toInt(); wm.updateViewLayout(v, lp); true }
                MotionEvent.ACTION_UP -> { if (kotlin.math.abs(e.rawX-dx)<8 && kotlin.math.abs(e.rawY-dy)<8) togglePanel(); true }
                else -> false
            }
        }
    }

    private fun installedApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return service.packageManager.queryIntentActivities(intent, 0).mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = info.loadLabel(service.packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            AppEntry(label, pkg, info.loadIcon(service.packageManager))
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    private fun launchApp(app: AppEntry) {
        val intent = service.packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val metrics = service.resources.displayMetrics
        val bounds = Rect(0, 0, (metrics.widthPixels*.72f).toInt().coerceAtLeast(320), (metrics.heightPixels*.62f).toInt().coerceAtLeast(480))
        runCatching { service.startActivity(intent, ActivityOptions.makeBasic().setLaunchBounds(bounds).toBundle()) }
            .onFailure { Toast.makeText(service, "Mode jendela tidak didukung atau gagal dibuka", Toast.LENGTH_LONG).show() }
    }

    private fun openBrowser(url: String? = null) {
        removePanel()
        hideBubble()
        floatingBrowser?.closeFromService()
        hideBubble()
        floatingBrowser = FloatingBrowser(service, wm) {
            floatingBrowser = null
            show()
        }.also { browser ->
            runCatching { browser.show(url ?: "https://www.google.com") }
                .onFailure {
                    floatingBrowser = null
                    show()
                    Toast.makeText(service, "Browser floating gagal dibuka", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun togglePanel() {
        if (panel != null) { removePanel(); return }
        val v = LauncherPanel(
            service, installedApps(),
            onLaunch = { launchApp(it) },
            onHome = {
                service.packageManager.getLaunchIntentForPackage(service.packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { runCatching { service.startActivity(it) } }
            },
            onBrowser = { openBrowser() },
            onAsk = { openBrowser("https://www.google.com/search?q=" + Uri.encode(it)) },
            onTranslate = { openBrowser("https://translate.google.com/") },
            onScreenshot = { GlassTools.captureScreen(service) },
            onRecord = {
                removePanel()
                val intent = Intent(service, RecorderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { service.startActivity(intent) }.onFailure { Toast.makeText(service, "Perekam gagal dibuka", Toast.LENGTH_LONG).show() }
            },
            onHide = { removePanel() }
        )
        wm.addView(v, params(-2, -2).apply { x = 18; y = 300 })
        panel = v
    }

    private fun removePanel() { panel?.let { runCatching { wm.removeView(it) } }; panel = null }
    fun restoreDock() = show()
    fun hide() { floatingBrowser?.closeFromService(); floatingBrowser = null; removePanel(); hideBubble() }
}
