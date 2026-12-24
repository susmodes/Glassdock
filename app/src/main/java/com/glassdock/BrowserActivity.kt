package com.glassdock

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.text.InputType

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var address: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(16, 18, 30))
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "◈  GlassDock Browser"
            textSize = 17f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }
        val minimize = action("Minimize") { minimizeBrowser() }
        val close = action("Tutup") { finish() }
        header.addView(title)
        header.addView(minimize)
        header.addView(close)
        root.addView(header)

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nav.addView(action("‹") { if (::web.isInitialized && web.canGoBack()) web.goBack() })
        nav.addView(action("›") { if (::web.isInitialized && web.canGoForward()) web.goForward() })
        address = EditText(this).apply {
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFFB8C8D9.toInt())
            hint = "Cari atau masukkan alamat situs"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(10), 0, dp(10), 0)
            setBackgroundColor(0xFF292B3B.toInt())
        }
        nav.addView(address, LinearLayout.LayoutParams(0, dp(46), 1f))
        nav.addView(action("↻") { if (::web.isInitialized) web.reload() })
        root.addView(nav)

        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    address.setText(url.orEmpty())
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    address.setText(url.orEmpty())
                }
            }
            webChromeClient = WebChromeClient()
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        address.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                navigate(address.text?.toString().orEmpty())
                true
            } else false
        }
        if (savedInstanceState == null) {
            navigate(intent.getStringExtra(EXTRA_URL) ?: "https://www.google.com")
        }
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
            Toast.makeText(this, "Hanya alamat web HTTP/HTTPS yang didukung", Toast.LENGTH_SHORT).show()
            return
        }
        web.loadUrl(url)
    }

    private fun minimizeBrowser() {
        sendBroadcast(Intent(ACTION_RESTORE_DOCK).setPackage(packageName))
        moveTaskToBack(true)
    }

    private fun action(label: String, callback: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setPadding(dp(10), dp(8), dp(10), dp(8))
        setOnClickListener { callback() }
    }

    override fun onDestroy() {
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_RESTORE_DOCK = "com.glassdock.action.RESTORE_DOCK"
        const val EXTRA_URL = "extra_url"
    }
}