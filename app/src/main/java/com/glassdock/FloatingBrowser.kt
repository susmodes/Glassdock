package com.glassdock

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.view.inputmethod.EditorInfo
import android.view.KeyEvent
import android.text.InputType
import android.widget.Toast
import android.graphics.Color
import android.app.AlertDialog
import android.net.Uri
import android.webkit.ValueCallback

internal class FloatingBrowser(
    private val service: GlassAccessibilityService,
    private val windowManager: WindowManager,
    private val onClose: () -> Unit
) {
    private val root = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        background = FloatingRoot.glassBackground(24f)
        elevation = 24f
        clipToOutline = true
    }
    private val web = WebView(service)
    private val address = EditText(service).apply {
        setSingleLine(true)
        textSize = 13f
        setTextColor(Color.WHITE)
        setHintTextColor(0xFFB8C8D9.toInt())
        hint = "Cari atau masukkan alamat situs"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        imeOptions = EditorInfo.IME_ACTION_GO
        setPadding(dp(10), 0, dp(10), 0)
        background = FloatingRoot.glassBackground(14f)
    }
    private val content = LinearLayout(service).apply { orientation = LinearLayout.VERTICAL }
    private val lp = WindowManager.LayoutParams(
        (service.resources.displayMetrics.widthPixels * 0.92f).toInt(),
        (service.resources.displayMetrics.heightPixels * 0.68f).toInt(),
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = dp(12)
        y = dp(100)
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }
    private var expanded = true
    private var large = true
    private var attached = false

    init {
        val header = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(5), dp(5), dp(5))
            setBackgroundColor(0xFF171522.toInt())
        }
        val title = TextView(service).apply {
            text = "◈  GlassDock Browser"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(dp(4), 0, dp(4), 0)
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(42), 1f))
        header.addView(control("−") { toggleExpanded() })
        header.addView(control("□") { toggleSize() })
        header.addView(control("×") { close() })
        root.addView(header)

        val nav = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(5))
            setBackgroundColor(0xFF242334.toInt())
        }
        nav.addView(control("‹") { if (web.canGoBack()) web.goBack() })
        nav.addView(control("›") { if (web.canGoForward()) web.goForward() })
        nav.addView(address, LinearLayout.LayoutParams(0, dp(42), 1f))
        nav.addView(control("↻") { web.reload() })
        nav.addView(control("JS") { showJavaScriptDialog() })
        content.addView(nav)

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadsImagesAutomatically = true
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        web.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                address.setText(url ?: "")
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url ?: "")
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: WebChromeClient.FileChooserParams?
            ): Boolean {
                val callback = filePathCallback ?: return false
                pendingFileCallback?.onReceiveValue(null)
                pendingFileCallback = callback
                val pickerIntent = runCatching { fileChooserParams?.createIntent() }.getOrNull()
                if (pickerIntent == null || !MainActivity.launchFilePicker(service, pickerIntent)) {
                    pendingFileCallback = null
                    callback.onReceiveValue(null)
                    return false
                }
                return true
            }
        }
        content.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        address.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                navigate(address.text?.toString().orEmpty())
                true
            } else false
        }
        // Focus is acquired only while interacting with the browser. When the
        // user taps outside, release window focus so the underlying app can use IME.
        root.isFocusableInTouchMode = true
        root.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) releaseWindowFocus()
            false
        }
        address.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) acquireWindowFocus()
            false
        }
        web.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) acquireWindowFocus()
            false
        }
        address.onFocusChangeListener = View.OnFocusChangeListener { _, hasFocus ->
            if (hasFocus) acquireWindowFocus()
        }
        root.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                if (web.canGoBack()) web.goBack() else close()
                true
            } else false
        }
        web.setOnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                if (web.canGoBack()) web.goBack() else close()
                true
            } else false
        }
        attachDrag(header)
    }

    fun show(initialUrl: String = "https://www.google.com") {
        if (attached) return
        windowManager.addView(root, lp)
        attached = true
        navigate(initialUrl)
    }

    private fun acquireWindowFocus() {
        if (!attached) return
        lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        runCatching { windowManager.updateViewLayout(root, lp) }
        root.requestFocus()
    }

    private fun releaseWindowFocus() {
        if (!attached) return
        val imm = service.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(root.windowToken, 0)
        address.clearFocus()
        web.clearFocus()
        root.clearFocus()
        lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        runCatching { windowManager.updateViewLayout(root, lp) }
    }

    private fun navigate(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) return
        val url = when {
            value.startsWith("https://", true) || value.startsWith("http://", true) -> value
            value.contains(" ") || !value.contains(".") -> "https://www.google.com/search?q=" + android.net.Uri.encode(value)
            else -> "https://$value"
        }
        val uri = android.net.Uri.parse(url)
        if (uri.scheme != "https" && uri.scheme != "http") {
            Toast.makeText(service, "Hanya alamat web HTTP/HTTPS yang didukung", Toast.LENGTH_SHORT).show()
            return
        }
        web.loadUrl(url)
    }

    private fun showJavaScriptDialog() {
        val editor = EditText(service).apply {
            hint = "JavaScript untuk halaman ini"
            minLines = 3
            setSingleLine(false)
            setTextColor(Color.WHITE)
            background = FloatingRoot.glassBackground(12f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        AlertDialog.Builder(service)
            .setTitle("Jalankan JavaScript")
            .setMessage("Kode dijalankan hanya pada halaman yang sedang terbuka.")
            .setView(editor)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Jalankan") { _, _ ->
                val source = editor.text?.toString().orEmpty()
                if (source.isNotBlank()) {
                    web.evaluateJavascript(source) { result ->
                        AlertDialog.Builder(service)
                            .setTitle("Hasil JavaScript")
                            .setMessage(result ?: "null")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun toggleExpanded() {
        expanded = !expanded
        content.visibility = if (expanded) View.VISIBLE else View.GONE
        lp.height = if (expanded) (service.resources.displayMetrics.heightPixels * if (large) 0.68f else 0.48f).toInt() else dp(54)
        if (attached) windowManager.updateViewLayout(root, lp)
    }

    private fun toggleSize() {
        large = !large
        lp.width = (service.resources.displayMetrics.widthPixels * if (large) 0.92f else 0.72f).toInt()
        lp.height = (service.resources.displayMetrics.heightPixels * if (large) 0.68f else 0.48f).toInt()
        if (!expanded) {
            expanded = true
            content.visibility = View.VISIBLE
        }
        if (attached) windowManager.updateViewLayout(root, lp)
    }

    private fun attachDrag(handle: View) {
        var startX = 0
        var startY = 0
        var rawX = 0f
        var rawY = 0f
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x; startY = lp.y
                    rawX = event.rawX; rawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (event.rawX - rawX).toInt()
                    lp.y = startY + (event.rawY - rawY).toInt()
                    if (attached) windowManager.updateViewLayout(root, lp)
                    true
                }
                else -> false
            }
        }
    }

    private fun control(label: String, action: () -> Unit) = TextView(service).apply {
        text = label
        textSize = 20f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setPadding(dp(10), dp(4), dp(10), dp(4))
        isClickable = true
        setOnClickListener { action() }
    }

    fun closeFromService() = close()

    private fun close() {
        if (attached) runCatching { windowManager.removeView(root) }
        attached = false
        web.destroy()
        onClose()
    }

    companion object {
        @Volatile private var pendingFileCallback: ValueCallback<Array<Uri>>? = null

        fun completeFileChooser(resultCode: Int, data: android.content.Intent?) {
            val callback = pendingFileCallback ?: return
            pendingFileCallback = null
            val result = if (resultCode == android.app.Activity.RESULT_OK && data != null) {
                WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            } else null
            callback.onReceiveValue(result)
        }
    }

    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).toInt()
}
