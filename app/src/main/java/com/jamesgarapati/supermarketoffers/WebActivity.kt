package com.jamesgarapati.supermarketoffers

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast

/** Shows a publisher's live offers page inside the app. */
class WebActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var progress: ProgressBar
    // Held as Any so this class loads on Android versions without OnBackInvokedCallback.
    private var backCallback: Any? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_web)

        val url = intent.getStringExtra(EXTRA_URL) ?: run { finish(); return }
        val plz = intent.getStringExtra(EXTRA_PLZ)
        actionBar?.apply {
            title = intent.getStringExtra(EXTRA_TITLE)
            subtitle = plz?.let { getString(R.string.web_subtitle, it) }
            setDisplayHomeAsUpEnabled(true)
        }

        // Most sites ask for a postal code; put it on the clipboard so it can be pasted.
        if (plz != null) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("PLZ", plz))
        }

        progress = findViewById(R.id.progress)
        webView = findViewById(R.id.web_view)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true // keeps the site's saved location between visits
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                updateBackHandling()
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val scheme = request.url.scheme ?: return true
                if (scheme == "http" || scheme == "https") return false
                // mailto:, tel:, intent:, app links -> hand to the system
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, request.url))
                } catch (e: ActivityNotFoundException) { /* ignore */ }
                return true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        if (savedInstanceState != null) webView.restoreState(savedInstanceState)
        else webView.loadUrl(url)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.web, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> { finish(); true }
        R.id.action_reload -> { webView.reload(); true }
        R.id.action_browser -> {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webView.url ?: intent.getStringExtra(EXTRA_URL))))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
            }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    /**
     * Android 13+ with predictive back (always on when targeting Android 16) no longer
     * calls onBackPressed(). Register a callback only while the page has history, so
     * Back first steps back in the page and then leaves the screen.
     */
    private fun updateBackHandling() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val canGoBack = webView.canGoBack()
        val current = backCallback
        if (canGoBack && current == null) {
            val cb = OnBackInvokedCallback { webView.goBack() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb
            )
            backCallback = cb
        } else if (!canGoBack && current != null) {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(current as OnBackInvokedCallback)
            backCallback = null
        }
    }

    // Used on Android 12 and older.
    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val EXTRA_PLZ = "plz"
    }
}
