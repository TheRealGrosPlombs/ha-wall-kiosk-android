package com.wallkiosk.homeassistant

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.webkit.ConsoleMessage
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewCompat

class MainActivity : AppCompatActivity() {

    private lateinit var rootLayout: FrameLayout
    private var webView: WebView? = null
    private var errorOverlay: LinearLayout? = null
    private var errorTitleText: TextView? = null
    private var errorDetailText: TextView? = null
    private var pinOverlay: FrameLayout? = null
    private var configOverlay: FrameLayout? = null
    private var activeConfigLayoutUpdater: ((Int) -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isKioskUnlocked = false
    private var activeCornerId = -1
    private var cornerTapCount = 0
    private var lastCornerTapMs = 0L
    private var lastWebErrorMessage: String? = null

    companion object {
        private const val PREFS_NAME = "wallkiosk_prefs"
        private const val KEY_DASHBOARD_URL = "dashboard_url"
        private const val KEY_ADMIN_PIN = "admin_pin"
        private const val KEY_UNLOCK_TAPS = "unlock_taps"
        private const val KEY_ORIENTATION = "orientation_mode"
        private const val KEY_SOFTWARE_LAYER = "software_layer"
        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val DEFAULT_DASHBOARD_URL = ""
        private const val DEFAULT_ADMIN_PIN = "0000"
        private const val DEFAULT_UNLOCK_TAPS = 3
        private const val DEFAULT_ORIENTATION = "fullSensor"
        private const val DEFAULT_SOFTWARE_LAYER = false
        private const val REINJECT_INTERVAL_MS = 1500L
        private const val CUSTOM_CSS_B64 = "LyogV2FsbC1tb3VudGVkIHRhYmxldCBvcHRpbWl6YXRpb24gZm9yIEhvbWUgQXNzaXN0YW50ICovCmh0bWwsIGJvZHkgewogIG92ZXJzY3JvbGwtYmVoYXZpb3I6IG5vbmUgIWltcG9ydGFudDsKICAtd2Via2l0LXVzZXItc2VsZWN0OiBub25lICFpbXBvcnRhbnQ7CiAgdXNlci1zZWxlY3Q6IG5vbmUgIWltcG9ydGFudDsKICAtd2Via2l0LXRvdWNoLWNhbGxvdXQ6IG5vbmUgIWltcG9ydGFudDsKICBzY3JvbGxiYXItd2lkdGg6IG5vbmUgIWltcG9ydGFudDsKfQoKOjotd2Via2l0LXNjcm9sbGJhciB7CiAgZGlzcGxheTogbm9uZSAhaW1wb3J0YW50Owp9CgovKiBIaWRlIExvdmVsYWNlIHRvcCB0b29sYmFyICYgbWVudSBkcmF3ZXIgYnV0dG9uIGZvciBwdXJlIGtpb3NrIGRpc3BsYXkgKi8KLmhhLWhlYWRlciwKYXBwLWhlYWRlciwKaGEtbWVudS1idXR0b24gewogIGRpc3BsYXk6IG5vbmUgIWltcG9ydGFudDsKfQoKLyogRW5sYXJnZSBjYXJkIHRvdWNoIHRhcmdldHMgJiBzaGFycGVuIGNvbnRyYXN0IGZvciB3YWxsIHZpZXdpbmcgKi8KaGEtY2FyZCB7CiAgYm9yZGVyLXJhZGl1czogMTZweCAhaW1wb3J0YW50OwogIHRyYW5zaXRpb246IHRyYW5zZm9ybSAxNDBtcyBjdWJpYy1iZXppZXIoMC4xNiwgMSwgMC4zLCAxKSAhaW1wb3J0YW50Owp9CgpoYS1jYXJkOmFjdGl2ZSB7CiAgdHJhbnNmb3JtOiBzY2FsZSgwLjk4NSkgIWltcG9ydGFudDsKfQ=="
        private const val CUSTOM_JS_B64 = "Ly8gV2FsbEtpb3NrIHJ1bnRpbWUgc2NyaXB0IChleGVjdXRlcyBhZnRlciBwYWdlIGxvYWQgJiBTUEEgbmF2aWdhdGlvbikKKGZ1bmN0aW9uICgpIHsKICBpZiAod2luZG93Ll9fd2FsbEtpb3NrSW5pdGlhbGl6ZWQpIHJldHVybjsKICB3aW5kb3cuX193YWxsS2lvc2tJbml0aWFsaXplZCA9IHRydWU7CgogIGNvbnNvbGUubG9nKCdbV2FsbEtpb3NrXSBSdW50aW1lIHNjcmlwdCBhdHRhY2hlZCcpOwoKICAvLyBBdXRvLXJldHVybiB0byBtYWluIGRhc2hib2FyZCBhZnRlciA5MHMgb2YgdG91Y2ggaW5hY3Rpdml0eQogIGNvbnN0IElETEVfVElNRU9VVF9NUyA9IDkwMDAwOwogIGxldCBpZGxlVGltZXIgPSBudWxsOwoKICBmdW5jdGlvbiByZXNldElkbGVUaW1lcigpIHsKICAgIGNsZWFyVGltZW91dChpZGxlVGltZXIpOwogICAgaWRsZVRpbWVyID0gc2V0VGltZW91dCgoKSA9PiB7CiAgICAgIGlmICh3aW5kb3cubG9jYXRpb24ucGF0aG5hbWUgIT09ICcvbG92ZWxhY2UvMCcgJiYgd2luZG93LmxvY2F0aW9uLnBhdGhuYW1lICE9PSAnLycpIHsKICAgICAgICBjb25zb2xlLmxvZygnW1dhbGxLaW9za10gSWRsZSB0aW1lb3V0IHJlYWNoZWQsIHJldHVybmluZyB0byBwcmltYXJ5IHZpZXcnKTsKICAgICAgICB3aW5kb3cuZGlzcGF0Y2hFdmVudChuZXcgQ3VzdG9tRXZlbnQoJ3dhbGxraW9zazppZGxlLXJlc2V0JykpOwogICAgICB9CiAgICB9LCBJRExFX1RJTUVPVVRfTVMpOwogIH0KCiAgWydwb2ludGVyZG93bicsICd0b3VjaHN0YXJ0JywgJ2tleWRvd24nXS5mb3JFYWNoKChldnQpID0+IHsKICAgIHdpbmRvdy5hZGRFdmVudExpc3RlbmVyKGV2dCwgcmVzZXRJZGxlVGltZXIsIHsgcGFzc2l2ZTogdHJ1ZSB9KTsKICB9KTsKCiAgcmVzZXRJZGxlVGltZXIoKTsKfSkoKTs="
    }

    private val reInjectRunnable = object : Runnable {
        override fun run() {
            injectStylesAndScripts()
            mainHandler.postDelayed(this, REINJECT_INTERVAL_MS)
        }
    }

    @SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        applyRequestedOrientation(getOrientationMode())
        configureWindowFullscreen()
        applyKeepScreenOnAndBrightness()

        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0F172A"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        buildErrorOverlay()
        initWebView()

        // Invisible touch zones in all four corners to open admin config screen
        val unlockZoneSizePx = (72 * resources.displayMetrics.density).toInt()
        val cornerGravities = listOf(
            Gravity.TOP or Gravity.START,
            Gravity.TOP or Gravity.END,
            Gravity.BOTTOM or Gravity.START,
            Gravity.BOTTOM or Gravity.END
        )
        cornerGravities.forEachIndexed { cornerId, gravity ->
            val hotspot = View(this).apply {
                layoutParams = FrameLayout.LayoutParams(unlockZoneSizePx, unlockZoneSizePx, gravity)
                setBackgroundColor(Color.TRANSPARENT)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        handleAdminCornerTap(cornerId)
                    }
                    false // Allow underlying dashboard touches if needed
                }
            }
            rootLayout.addView(hotspot)
        }

        setContentView(rootLayout)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (pinOverlay != null) {
                    dismissPinOverlay()
                    return
                }
                if (configOverlay != null && isSetupCompleted()) {
                    dismissConfigOverlay()
                    return
                }
                if (false || isKioskUnlocked) {
                    val wv = webView
                    if (wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else if (isKioskUnlocked) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        val initialUrl = getDashboardUrl().trim()
        if (!isSetupCompleted() || initialUrl.isBlank()) {
            webView?.loadUrl("about:blank")
            showConfigOverlay(isFirstSetup = true)
        } else {
            loadDashboardUrl(initialUrl)
            enforceKioskLockMode()
        }
    }

    private fun initWebView() {
        try {
            val wv = WebView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.parseColor("#111622"))
                overScrollMode = View.OVER_SCROLL_NEVER
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                setOnLongClickListener { true }
                isLongClickable = false
                isHapticFeedbackEnabled = false
            }
            applyWebViewLayerMode(wv)
            configureWebView(wv)
            webView = wv
            rootLayout.addView(wv, 0)
        } catch (t: Throwable) {
            lastWebErrorMessage = "WebView failed to initialize: " + (t.message ?: t.javaClass.simpleName)
            showWebErrorOverlay("Android System WebView Unavailable", lastWebErrorMessage ?: "Missing WebView package")
        }
    }

    private fun applyWebViewLayerMode(wv: WebView) {
        val layerType = if (isSoftwareLayerEnabled()) View.LAYER_TYPE_SOFTWARE else View.LAYER_TYPE_NONE
        wv.setLayerType(layerType, null)
    }

    private fun isMdnsLocalUrl(url: String): Boolean {
        return try {
            val host = Uri.parse(url).host ?: return false
            host.equals("local", ignoreCase = true) || host.endsWith(".local", ignoreCase = true)
        } catch (_: Throwable) {
            url.contains(".local", ignoreCase = true)
        }
    }

    private fun loadDashboardUrl(url: String) {
        val trimmed = url.trim()
        webView?.stopLoading()
        hideWebErrorOverlay()
        lastWebErrorMessage = null

        if (trimmed.isEmpty()) {
            webView?.loadUrl("about:blank")
            if (configOverlay == null) {
                showWebErrorOverlay(
                    "No Dashboard URL Configured",
                    "Tap Open Configuration to enter your Home Assistant LAN IP (e.g. http://192.168.1.50:8123)."
                )
            }
            return
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && isMdnsLocalUrl(trimmed)) {
            lastWebErrorMessage = "mDNS .local URL blocked on Android " + Build.VERSION.RELEASE
            webView?.loadUrl("about:blank")
            showWebErrorOverlay(
                "mDNS (.local) Unsupported on Android " + Build.VERSION.RELEASE,
                "Loading .local hostnames hangs Android 8.1 WebView. Tap Open Configuration and enter your Home Assistant LAN IP (e.g. http://192.168.1.50:8123)."
            )
            return
        }

        webView?.loadUrl(trimmed)
    }

    private fun getDashboardUrl(): String {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DASHBOARD_URL, DEFAULT_DASHBOARD_URL) ?: DEFAULT_DASHBOARD_URL
    }

    private fun saveDashboardUrl(url: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DASHBOARD_URL, url)
            .apply()
    }

    private fun getAdminPin(): String {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ADMIN_PIN, DEFAULT_ADMIN_PIN) ?: DEFAULT_ADMIN_PIN
    }

    private fun saveAdminPin(pin: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ADMIN_PIN, pin)
            .apply()
    }

    private fun getUnlockTaps(): Int {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_UNLOCK_TAPS, DEFAULT_UNLOCK_TAPS).coerceIn(1, 12)
    }

    private fun saveUnlockTaps(taps: Int) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_UNLOCK_TAPS, taps.coerceIn(1, 12))
            .apply()
    }

    private fun isSoftwareLayerEnabled(): Boolean {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SOFTWARE_LAYER, DEFAULT_SOFTWARE_LAYER)
    }

    private fun saveSoftwareLayerEnabled(enabled: Boolean) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOFTWARE_LAYER, enabled)
            .apply()
        webView?.let { applyWebViewLayerMode(it) }
    }

    private fun isSetupCompleted(): Boolean {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_SETUP_COMPLETED, false)
    }

    private fun markSetupCompleted() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SETUP_COMPLETED, true)
            .apply()
    }

    private fun getOrientationMode(): String {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ORIENTATION, DEFAULT_ORIENTATION) ?: DEFAULT_ORIENTATION
    }

    private fun saveOrientationMode(mode: String) {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORIENTATION, mode)
            .apply()
        applyRequestedOrientation(mode)
    }

    private fun applyRequestedOrientation(mode: String) {
        requestedOrientation = when (mode) {
            "fullSensor" -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            "user" -> ActivityInfo.SCREEN_ORIENTATION_USER
            "sensorLandscape" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "landscape" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            "portrait" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
    }

    private fun configureWindowFullscreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
        controller.hide(WindowInsetsCompat.Type.navigationBars())

        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            if (true) {
                flags = flags or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            }
            if (true) {
                flags = flags or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            }
            if (true) {
                flags = flags or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }
            window.decorView.systemUiVisibility = flags
        }
    }

    private fun applyKeepScreenOnAndBrightness() {
        if (true) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        val targetBrightness = 85
        if (targetBrightness > 0) {
            window.attributes = window.attributes.apply {
                screenBrightness = (targetBrightness.coerceIn(10, 100) / 100f)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(wv: WebView) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            // Using default Android System WebView User-Agent
        }

        wv.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                if (true) {
                    runOnUiThread { request.grant(request.resources) }
                } else {
                    request.deny()
                }
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                if (consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    lastWebErrorMessage = "JS Error: " + consoleMessage.message()
                }
                return super.onConsoleMessage(consoleMessage)
            }
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                return false
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                if (false) {
                    handler?.proceed()
                } else {
                    lastWebErrorMessage = "SSL certificate error for " + (error?.url ?: getDashboardUrl())
                    handler?.cancel()
                    runOnUiThread {
                        showWebErrorOverlay(
                            "HTTPS Certificate Untrusted",
                            "Local HTTPS certificate rejected. Enable 'Ignore Self-Signed SSL Errors' or use http:// LAN IP."
                        )
                    }
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString() ?: "Network error"
                    val failedUrl = request.url?.toString() ?: getDashboardUrl()
                    lastWebErrorMessage = "$desc ($failedUrl)"
                    val hint = if (failedUrl.contains(".local", ignoreCase = true) && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        "Android " + Build.VERSION.RELEASE + " does not resolve .local mDNS hostnames in WebView. Use your Home Assistant LAN IP (e.g. http://192.168.1.50:8123)."
                    } else {
                        "Could not load $failedUrl: $desc"
                    }
                    runOnUiThread {
                        showWebErrorOverlay("Dashboard Load Failed", hint)
                    }
                }
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?
            ) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                    val code = errorResponse?.statusCode ?: 0
                    lastWebErrorMessage = "HTTP $code loading " + (request.url?.toString() ?: "")
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                lastWebErrorMessage = "WebView renderer stopped (didCrash=" + (detail?.didCrash() ?: false) + ")"
                runOnUiThread {
                    showWebErrorOverlay(
                        "WebView Renderer Crashed",
                        "Try enabling 'Software WebView Layer' in Kiosk Configuration for Rockchip / Android 8.1 frames."
                    )
                }
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url.isNullOrBlank() || url == "about:blank") {
                    mainHandler.removeCallbacks(reInjectRunnable)
                    return
                }
                injectStylesAndScripts()
                mainHandler.removeCallbacks(reInjectRunnable)
                mainHandler.postDelayed(reInjectRunnable, REINJECT_INTERVAL_MS)
            }
        }
    }

    private fun injectStylesAndScripts() {
        val wv = webView ?: return
        val bridgeScript = """
            (function() {
              try {
                var cssDecoded = decodeURIComponent(escape(atob('$CUSTOM_CSS_B64')));
                var styleId = 'wallkiosk-injected-css';
                var el = document.getElementById(styleId);
                if (!el) {
                  el = document.createElement('style');
                  el.id = styleId;
                  (document.head || document.documentElement).appendChild(el);
                }
                if (el.textContent !== cssDecoded) el.textContent = cssDecoded;

                function applyToShadows(node) {
                  if (!node) return;
                  if (node.shadowRoot) {
                    var srStyle = node.shadowRoot.getElementById(styleId);
                    if (!srStyle) {
                      srStyle = document.createElement('style');
                      srStyle.id = styleId;
                      node.shadowRoot.appendChild(srStyle);
                    }
                    if (srStyle.textContent !== cssDecoded) {
                      srStyle.textContent = cssDecoded;
                    }
                    node.shadowRoot.querySelectorAll('*').forEach(applyToShadows);
                  }
                }
                document.querySelectorAll('home-assistant, ha-panel-lovelace, hui-root, ha-card').forEach(applyToShadows);
              } catch (e) {}
              try {
                var jsDecoded = decodeURIComponent(escape(atob('$CUSTOM_JS_B64')));
                (0, eval)(jsDecoded);
              } catch (e) {}
            })();
        """.trimIndent()

        wv.evaluateJavascript(bridgeScript, null)
        syncWebOrientation(resources.configuration.orientation)
    }

    private fun syncWebOrientation(androidOrientation: Int) {
        val wv = webView ?: return
        val mode = if (androidOrientation == Configuration.ORIENTATION_PORTRAIT) "portrait" else "landscape"
        val script = """
            (function() {
              try {
                var root = document.documentElement;
                var prev = root.dataset.orientation;
                root.dataset.orientation = '$mode';
                root.classList.toggle('wallkiosk-landscape', '$mode' === 'landscape');
                root.classList.toggle('wallkiosk-portrait', '$mode' === 'portrait');
                if (prev && prev !== '$mode') {
                  window.dispatchEvent(new CustomEvent('wallkiosk:orientationchange', { detail: { orientation: '$mode' } }));
                }
              } catch (e) {}
            })();
        """.trimIndent()
        wv.evaluateJavascript(script, null)
    }

    private fun buildErrorOverlay() {
        val dp = resources.displayMetrics.density
        val pad = (24 * dp).toInt()
        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(pad, pad, pad, pad)
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardDrawable("#1E293B", "#334155", 14f * dp)
            setPadding((20 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt(), (20 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                minOf((resources.displayMetrics.widthPixels * 0.88).toInt(), (520 * dp).toInt()),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val title = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        val detail = TextView(this).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            setPadding(0, (8 * dp).toInt(), 0, (16 * dp).toInt())
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        val retryBtn = createStyledButton("Retry", "#334155") {
            loadDashboardUrl(getDashboardUrl())
        }
        val cfgBtn = createStyledButton("Open Configuration", "#0284C7") {
            showConfigOverlay(isFirstSetup = false)
        }
        btnRow.addView(retryBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = (10 * dp).toInt() })
        btnRow.addView(cfgBtn)

        card.addView(title)
        card.addView(detail)
        card.addView(btnRow)
        overlay.addView(card)

        errorTitleText = title
        errorDetailText = detail
        errorOverlay = overlay
        rootLayout.addView(overlay)
    }

    private fun showWebErrorOverlay(title: String, detail: String) {
        errorTitleText?.text = title
        errorDetailText?.text = detail + "\n\n" + getDiagnosticSummary()
        errorOverlay?.visibility = View.VISIBLE
        errorOverlay?.bringToFront()
        pinOverlay?.bringToFront()
        configOverlay?.bringToFront()
    }

    private fun hideWebErrorOverlay() {
        errorOverlay?.visibility = View.GONE
    }

    private fun getDiagnosticSummary(): String {
        val pkgInfo = try {
            WebViewCompat.getCurrentWebViewPackage(this)
        } catch (_: Throwable) {
            null
        }
        val wvName = pkgInfo?.packageName ?: "Unknown WebView"
        val wvVersion = pkgInfo?.versionName ?: "N/A"
        val major = wvVersion.split(".").firstOrNull()?.toIntOrNull() ?: 0
        val wvNote = if (major in 1..89) {
            " (Old WebView: update System WebView to 90+ for Home Assistant ES2020)"
        } else {
            ""
        }
        return "Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ") · WebView: " + wvName + " " + wvVersion + wvNote
    }

    private fun createCardDrawable(fillHex: String, strokeHex: String, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = radiusPx
            setStroke((1.5f * resources.displayMetrics.density).toInt(), Color.parseColor(strokeHex))
        }
    }

    private fun createStyledInput(hintText: String, initialText: String, inputTypeFlags: Int): EditText {
        val dp = resources.displayMetrics.density
        return EditText(this).apply {
            inputType = inputTypeFlags
            hint = hintText
            setText(initialText)
            if (initialText.isNotEmpty()) setSelection(initialText.length)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#64748B"))
            textSize = 13f
            background = createCardDrawable("#020617", "#334155", 8f * dp)
            val padH = (12 * dp).toInt()
            val padV = (10 * dp).toInt()
            setPadding(padH, padV, padH, padV)
        }
    }

    private fun createStyledButton(label: String, fillHex: String, onClick: () -> Unit): Button {
        val dp = resources.displayMetrics.density
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            textSize = 12.5f
            background = createCardDrawable(fillHex, fillHex, 8f * dp)
            val padH = (14 * dp).toInt()
            val padV = (8 * dp).toInt()
            setPadding(padH, padV, padH, padV)
            setOnClickListener { onClick() }
        }
    }

    private fun hideSoftKeyboard(view: View?) {
        if (view == null) return
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun enforceKioskLockMode() {
        if (isKioskUnlocked) return
        val mode = "deviceOwner"
        if (mode == "launcherOnly") return

        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, KioskDeviceAdminReceiver::class.java)

        if (dpm.isDeviceOwnerApp(packageName)) {
            dpm.setLockTaskPackages(adminComponent, arrayOf(packageName))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dpm.setLockTaskFeatures(adminComponent, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
            }
            startLockTaskSafe()
        } else if (mode == "screenPinning") {
            startLockTaskSafe()
        }
    }

    private fun startLockTaskSafe() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
            try {
                startLockTask()
            } catch (_: Throwable) {
                // Device Owner not provisioned or Screen Pinning unavailable on ROM
            }
        }
    }

    private fun handleAdminCornerTap(cornerId: Int) {
        val now = System.currentTimeMillis()
        if (cornerId != activeCornerId || now - lastCornerTapMs > 1500L) {
            activeCornerId = cornerId
            cornerTapCount = 0
        }
        lastCornerTapMs = now
        cornerTapCount++

        if (cornerTapCount >= getUnlockTaps()) {
            cornerTapCount = 0
            activeCornerId = -1
            showAdminPinOverlay()
        }
    }

    private fun dismissPinOverlay() {
        pinOverlay?.let {
            hideSoftKeyboard(it)
            rootLayout.removeView(it)
        }
        pinOverlay = null
        hideSystemBars()
    }

    private fun showAdminPinOverlay() {
        if (pinOverlay != null || configOverlay != null) return
        webView?.stopLoading()
        val dp = resources.displayMetrics.density

        val scrim = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#CC000000"))
            isClickable = true
            isFocusable = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardDrawable("#0F172A", "#334155", 14f * dp)
            val pad = (20 * dp).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = FrameLayout.LayoutParams(
                minOf((resources.displayMetrics.widthPixels * 0.88).toInt(), (360 * dp).toInt()),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val title = TextView(this).apply {
            text = "WallKiosk Admin"
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Enter unlock code to open kiosk configuration."
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12.5f
            setPadding(0, (4 * dp).toInt(), 0, (12 * dp).toInt())
        }
        val pinInput = createStyledInput(
            "Admin PIN",
            "",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        )
        val errorLabel = TextView(this).apply {
            setTextColor(Color.parseColor("#FB7185"))
            textSize = 12f
            visibility = View.GONE
            setPadding(0, (6 * dp).toInt(), 0, 0)
        }

        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, (16 * dp).toInt(), 0, 0)
        }
        val cancelBtn = createStyledButton("Cancel", "#1E293B") {
            dismissPinOverlay()
        }
        val continueBtn = createStyledButton("Continue", "#0284C7") {
            if (pinInput.text.toString() == getAdminPin()) {
                dismissPinOverlay()
                showConfigOverlay(isFirstSetup = false)
            } else {
                errorLabel.text = "Incorrect PIN"
                errorLabel.visibility = View.VISIBLE
            }
        }
        actionsRow.addView(cancelBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = (10 * dp).toInt() })
        actionsRow.addView(continueBtn)

        card.addView(title)
        card.addView(subtitle)
        card.addView(pinInput)
        card.addView(errorLabel)
        card.addView(actionsRow)
        scrim.addView(card)

        pinOverlay = scrim
        rootLayout.addView(scrim)
        scrim.bringToFront()
        hideSystemBars()
    }

    private fun dismissConfigOverlay() {
        configOverlay?.let {
            hideSoftKeyboard(it)
            rootLayout.removeView(it)
        }
        configOverlay = null
        activeConfigLayoutUpdater = null
        hideSystemBars()
    }

    private fun showConfigOverlay(isFirstSetup: Boolean = false) {
        if (configOverlay != null) return
        webView?.stopLoading()
        val dp = resources.displayMetrics.density

        val scrim = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#D9000000"))
            isClickable = true
            isFocusable = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding((16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt())
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = createCardDrawable("#0F172A", "#334155", 14f * dp)
            val pad = (20 * dp).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val scrollView = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
        }
        val contentCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scrollView.addView(contentCol)
        card.addView(scrollView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val title = TextView(this).apply {
            text = if (isFirstSetup) "WallKiosk Initial Setup" else "Kiosk Configuration"
            setTextColor(Color.WHITE)
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        contentCol.addView(title)

        val diagText = TextView(this).apply {
            val errSuffix = lastWebErrorMessage?.let { "\nLast Error: $it" } ?: ""
            text = getDiagnosticSummary() + errSuffix
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11.5f
            setPadding(0, (4 * dp).toInt(), 0, (12 * dp).toInt())
        }
        contentCol.addView(diagText)

        if (isFirstSetup) {
            val setupBanner = TextView(this).apply {
                text = "Confirm your Home Assistant URL (use LAN IP like http://192.168.1.50:8123 on Android 8.1), corner taps, and PIN (default: " + getAdminPin() + ")."
                setTextColor(Color.parseColor("#E2E8F0"))
                textSize = 12f
                background = createCardDrawable("#1E293B", "#334155", 8f * dp)
                val bPad = (10 * dp).toInt()
                setPadding(bPad, bPad, bPad, bPad)
            }
            contentCol.addView(setupBanner, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (12 * dp).toInt() })
        }

        val leftPane = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rightPane = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val fieldsRow = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        fieldsRow.addView(leftPane)
        fieldsRow.addView(rightPane)
        contentCol.addView(fieldsRow)

        val urlLabel = TextView(this).apply {
            text = "Home Assistant Dashboard URL"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, 0, 0, (4 * dp).toInt())
        }
        leftPane.addView(urlLabel)

        val urlInput = createStyledInput(
            "http://192.168.1.50:8123/lovelace/0",
            getDashboardUrl(),
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        )
        leftPane.addView(urlInput)

        val orientationLabel = TextView(this).apply {
            text = "Screen Orientation Mode"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, (12 * dp).toInt(), 0, (4 * dp).toInt())
        }
        leftPane.addView(orientationLabel)

        val orientationValues = listOf("fullSensor", "user", "sensorLandscape", "portrait")
        val orientationLabels = listOf(
            "Auto-Switch (Device Orientation)",
            "System Auto-Rotate",
            "Locked Landscape",
            "Locked Portrait"
        )
        val orientationSpinner = Spinner(this).apply {
            background = createCardDrawable("#020617", "#334155", 8f * dp)
            val adapter = object : ArrayAdapter<String>(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                orientationLabels
            ) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(Color.WHITE)
                    v.textSize = 13f
                    v.setPadding((10 * dp).toInt(), (10 * dp).toInt(), (10 * dp).toInt(), (10 * dp).toInt())
                    return v
                }

                override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val v = super.getDropDownView(position, convertView, parent) as TextView
                    v.setBackgroundColor(Color.parseColor("#0F172A"))
                    v.setTextColor(Color.WHITE)
                    v.textSize = 13f
                    v.setPadding((14 * dp).toInt(), (12 * dp).toInt(), (14 * dp).toInt(), (12 * dp).toInt())
                    return v
                }
            }
            setAdapter(adapter)
            val currentIdx = orientationValues.indexOf(getOrientationMode()).let {
                if (it >= 0) it else 0
            }
            setSelection(currentIdx)
        }
        leftPane.addView(orientationSpinner)

        val softwareCheckbox = CheckBox(this).apply {
            text = "Software WebView Layer (Android 8.1 / Frameo Fix)"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
            isChecked = isSoftwareLayerEnabled()
            setPadding((4 * dp).toInt(), (10 * dp).toInt(), 0, 0)
        }
        leftPane.addView(softwareCheckbox)

        val tapsLabel = TextView(this).apply {
            text = "Corner Taps to Open Config (1–12)"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, 0, 0, (4 * dp).toInt())
        }
        rightPane.addView(tapsLabel)

        val tapsInput = createStyledInput(
            "3",
            getUnlockTaps().toString(),
            InputType.TYPE_CLASS_NUMBER
        )
        rightPane.addView(tapsInput)

        var isPinChangeMode = false
        val pinChangeContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, (8 * dp).toInt(), 0, 0)
        }

        val newPinLabel = TextView(this).apply {
            text = "New Admin PIN (digits)"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
            setPadding(0, 0, 0, (4 * dp).toInt())
        }
        val newPinInput = createStyledInput(
            "Enter new PIN",
            "",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        )
        val confirmPinLabel = TextView(this).apply {
            text = "Confirm New PIN"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12f
            setPadding(0, (8 * dp).toInt(), 0, (4 * dp).toInt())
        }
        val confirmPinInput = createStyledInput(
            "Re-enter new PIN",
            "",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        )
        pinChangeContainer.addView(newPinLabel)
        pinChangeContainer.addView(newPinInput)
        pinChangeContainer.addView(confirmPinLabel)
        pinChangeContainer.addView(confirmPinInput)

        val togglePinBtn = createStyledButton("Change Admin PIN", "#1E293B") {}
        togglePinBtn.setOnClickListener {
            isPinChangeMode = !isPinChangeMode
            pinChangeContainer.visibility = if (isPinChangeMode) View.VISIBLE else View.GONE
            togglePinBtn.text = if (isPinChangeMode) "Cancel PIN Change" else "Change Admin PIN"
        }
        rightPane.addView(togglePinBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (12 * dp).toInt() })
        rightPane.addView(pinChangeContainer)

        val errorMsg = TextView(this).apply {
            setTextColor(Color.parseColor("#FB7185"))
            textSize = 12f
            visibility = View.GONE
            setPadding(0, (10 * dp).toInt(), 0, 0)
        }
        contentCol.addView(errorMsg)

        val actionsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, (16 * dp).toInt(), 0, 0)
        }

        val exitBtn = createStyledButton("Exit Kiosk", "#92400E") {
            markSetupCompleted()
            isKioskUnlocked = true
            try {
                stopLockTask()
            } catch (_: Throwable) {}
            dismissConfigOverlay()
            if (getDashboardUrl().isBlank()) {
                showWebErrorOverlay(
                    "No Dashboard URL Configured",
                    "Tap Open Configuration to enter your Home Assistant LAN IP (e.g. http://192.168.1.50:8123)."
                )
            }
            Toast.makeText(this, "Kiosk unlocked", Toast.LENGTH_SHORT).show()
        }
        actionsBar.addView(exitBtn, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginEnd = (8 * dp).toInt() })

        if (!isFirstSetup) {
            val cancelBtn = createStyledButton("Cancel", "#1E293B") {
                dismissConfigOverlay()
            }
            actionsBar.addView(cancelBtn, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (8 * dp).toInt() })
        }

        val saveBtn = createStyledButton("Save & Apply", "#0284C7") {
            val rawUrl = urlInput.text.toString().trim()
            if (rawUrl.isEmpty()) {
                errorMsg.text = "Enter your Home Assistant URL (e.g. http://192.168.1.50:8123) or tap Exit Kiosk."
                errorMsg.visibility = View.VISIBLE
                return@createStyledButton
            }
            val normalizedUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "http://$rawUrl"
            }
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && isMdnsLocalUrl(normalizedUrl)) {
                errorMsg.text = "Android " + Build.VERSION.RELEASE + " does not resolve .local mDNS — enter your LAN IP (e.g. http://192.168.1.50:8123)."
                errorMsg.visibility = View.VISIBLE
                return@createStyledButton
            }

            if (isPinChangeMode) {
                val p1 = newPinInput.text.toString().trim()
                val p2 = confirmPinInput.text.toString().trim()
                if (p1.isEmpty()) {
                    errorMsg.text = "Enter a new PIN or cancel PIN change."
                    errorMsg.visibility = View.VISIBLE
                    return@createStyledButton
                }
                if (p1 != p2) {
                    errorMsg.text = "New PINs do not match."
                    errorMsg.visibility = View.VISIBLE
                    return@createStyledButton
                }
                saveAdminPin(p1)
            }

            val parsedTaps = tapsInput.text.toString().trim().toIntOrNull()
            if (parsedTaps != null) {
                saveUnlockTaps(parsedTaps)
            }

            saveSoftwareLayerEnabled(softwareCheckbox.isChecked)

            val selectedOrientation = orientationValues.getOrElse(orientationSpinner.selectedItemPosition) { "fullSensor" }
            saveOrientationMode(selectedOrientation)

            saveDashboardUrl(normalizedUrl)
            markSetupCompleted()
            dismissConfigOverlay()
            loadDashboardUrl(normalizedUrl)
            enforceKioskLockMode()
            Toast.makeText(this, "Kiosk configuration saved", Toast.LENGTH_SHORT).show()
        }
        actionsBar.addView(saveBtn)
        contentCol.addView(actionsBar)

        fun updateConfigLayoutForOrientation(orientation: Int) {
            val isLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE
            if (isLandscape) {
                fieldsRow.orientation = LinearLayout.HORIZONTAL
                leftPane.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { marginEnd = (16 * dp).toInt() }
                rightPane.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            } else {
                fieldsRow.orientation = LinearLayout.VERTICAL
                leftPane.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                rightPane.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (12 * dp).toInt() }
            }
            val dm = resources.displayMetrics
            val maxW = if (isLandscape) minOf((dm.widthPixels * 0.90).toInt(), (780 * dp).toInt())
            else minOf((dm.widthPixels * 0.94).toInt(), (480 * dp).toInt())
            card.layoutParams = FrameLayout.LayoutParams(
                maxW,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            scrollView.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        scrim.addView(card)
        configOverlay = scrim
        activeConfigLayoutUpdater = ::updateConfigLayoutForOrientation
        rootLayout.addView(scrim)
        scrim.bringToFront()
        updateConfigLayoutForOrientation(resources.configuration.orientation)
        hideSystemBars()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hideSystemBars()
        syncWebOrientation(newConfig.orientation)
        if (configOverlay != null) {
            activeConfigLayoutUpdater?.invoke(newConfig.orientation)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        if (isSetupCompleted()) {
            enforceKioskLockMode()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(reInjectRunnable)
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (!isKioskUnlocked && (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            return true // Prevent accidental hardware volume overlays in kiosk mode
        }
        return super.onKeyDown(keyCode, event)
    }
}
