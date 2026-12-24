package com.glassdock

import android.accessibilityservice.AccessibilityService
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Display
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.io.OutputStream
import java.util.concurrent.Executors

internal object GlassTools {
    private val executor = Executors.newSingleThreadExecutor()

    fun captureScreen(service: AccessibilityService) {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(service, "Screenshot aksesibilitas memerlukan Android 11+", Toast.LENGTH_LONG).show()
            return
        }
        service.takeScreenshot(
            Display.DEFAULT_DISPLAY,
            executor,
            object : AccessibilityService.TakeScreenshotCallback() {
                override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                    val buffer = result.hardwareBuffer
                    val bitmap = Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)
                    if (bitmap == null) {
                        buffer.close()
                        Toast.makeText(service, "Gagal memproses screenshot", Toast.LENGTH_SHORT).show()
                        return
                    }
                    saveBitmap(service, bitmap)
                    bitmap.recycle()
                    buffer.close()
                }
                override fun onFailure(errorCode: Int) {
                    Toast.makeText(service, "Screenshot gagal (kode $errorCode)", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun saveBitmap(service: AccessibilityService, bitmap: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "GlassDock-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GlassDock")
        }
        val uri = service.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            Toast.makeText(service, "Tidak dapat menyimpan screenshot", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            service.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            Toast.makeText(service, "Screenshot tersimpan di Pictures/GlassDock", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            service.contentResolver.delete(uri, null, null)
            Toast.makeText(service, "Gagal menyimpan screenshot", Toast.LENGTH_SHORT).show()
        }
    }

    fun tap(service: AccessibilityService, x: Float, y: Float, count: Int) {
        if (Build.VERSION.SDK_INT < 24) {
            Toast.makeText(service, "Gesture memerlukan Android 7+", Toast.LENGTH_SHORT).show()
            return
        }
        if (x < 0 || y < 0 || x >= service.resources.displayMetrics.widthPixels || y >= service.resources.displayMetrics.heightPixels) {
            Toast.makeText(service, "Koordinat berada di luar layar", Toast.LENGTH_SHORT).show()
            return
        }
        val path = android.graphics.Path().apply { moveTo(x, y); lineTo(x + 1f, y + 1f) }
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 90))
            .build()
        service.dispatchGesture(gesture, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: android.accessibilityservice.GestureDescription?) {
                if (count > 1) {
                    android.os.Handler(service.mainLooper).postDelayed({ tap(service, x, y, count - 1) }, 220)
                } else {
                    Toast.makeText(service, "Aksi sentuh selesai", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onCancelled(gestureDescription: android.accessibilityservice.GestureDescription?) {
                Toast.makeText(service, "Aksi sentuh dibatalkan", Toast.LENGTH_SHORT).show()
            }
        }, null)
    }
}
