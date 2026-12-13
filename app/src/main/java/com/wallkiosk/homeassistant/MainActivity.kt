package com.wallkiosk.homeassistant

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isKioskUnlocked = false
    private var cornerTapCount = 0
    private var lastCornerTapMs = 0L

    companion object {
        private const val PREFS_NAME = "wallkiosk_prefs"
        private const val KEY_DASHBOARD_URL = "dashboard_url"
        private const val DEFAULT_DASHBOARD_URL = "http://homeassistant.local/le-dashboard"
        private const val ADMIN_PIN = "2580"
        private const val REQUIRED_UNLOCK_TAPS = 3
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

        configureWindowFullscreen()
        applyKeepScreenOnAndBrightness()

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.BLACK)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            setOnLongClickListener { true }
            isLongClickable = false
            isHapticFeedbackEnabled = false
        }

        configureWebView(webView)
        rootLayout.addView(webView)

        // Invisible top-right corner touch zone for admin PIN unlock
        val unlockZoneSizePx = (72 * resources.displayMetrics.density).toInt()
        val adminUnlockHotspot = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(unlockZoneSizePx, unlockZoneSizePx, Gravity.TOP or Gravity.END)
            setBackgroundColor(Color.TRANSPARENT)
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    handleAdminCornerTap()
                }
                false // Allow underlying dashboard touches if needed
            }
        }
        rootLayout.addView(adminUnlockHotspot)

        setContentView(rootLayout)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (false || isKioskUnlocked) {
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else if (isKioskUnlocked) {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        webView.loadUrl(getDashboardUrl())
        enforceKioskLockMode()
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
            if (false) {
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
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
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
        }

        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                // Keep all navigation inside the kiosk WebView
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
                    handler?.cancel()
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectStylesAndScripts()
                mainHandler.removeCallbacks(reInjectRunnable)
                mainHandler.postDelayed(reInjectRunnable, REINJECT_INTERVAL_MS)
            }
        }
    }

    private fun injectStylesAndScripts() {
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

        webView.evaluateJavascript(bridgeScript, null)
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
            } catch (_: IllegalArgumentException) {
                // Device Owner not provisioned or user declined screen pinning
            }
        }
    }

    private fun handleAdminCornerTap() {
        val now = System.currentTimeMillis()
        if (now - lastCornerTapMs > 1500L) {
            cornerTapCount = 0
        }
        lastCornerTapMs = now
        cornerTapCount++

        if (cornerTapCount >= REQUIRED_UNLOCK_TAPS) {
            cornerTapCount = 0
            showAdminPinDialog()
        }
    }

    private fun showAdminPinDialog() {
        val dp = resources.displayMetrics.density
        val padH = (20 * dp).toInt()
        val padV = (8 * dp).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, 0)
        }

        val pinInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Enter Admin PIN"
        }
        container.addView(pinInput)

        AlertDialog.Builder(this)
            .setTitle("WallKiosk Admin")
            .setMessage("Enter unlock code to open kiosk configuration.")
            .setView(container)
            .setPositiveButton("Continue") { _, _ ->
                if (pinInput.text.toString() == ADMIN_PIN) {
                    showConfigScreenDialog()
                } else {
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    hideSystemBars()
                }
            }
            .setNegativeButton("Cancel") { _, _ ->
                hideSystemBars()
            }
            .setOnCancelListener {
                hideSystemBars()
            }
            .show()
    }

    private fun showConfigScreenDialog() {
        val dp = resources.displayMetrics.density
        val padH = (20 * dp).toInt()
        val padV = (12 * dp).toInt()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, 0)
        }

        val urlLabel = TextView(this).apply {
            text = "Home Assistant Dashboard URL"
            textSize = 13f
        }
        container.addView(urlLabel)

        val currentUrl = getDashboardUrl()
        val urlInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "http://homeassistant.local:8123/lovelace/0"
            setText(currentUrl)
            setSelection(currentUrl.length)
        }
        container.addView(urlInput)

        val helperText = TextView(this).apply {
            text = "Saved locally on this tablet and restored automatically after reboots."
            textSize = 11f
            setPadding(0, (6 * dp).toInt(), 0, 0)
        }
        container.addView(helperText)

        AlertDialog.Builder(this)
            .setTitle("Kiosk Configuration")
            .setView(container)
            .setPositiveButton("Save & Load URL") { _, _ ->
                val raw = urlInput.text.toString().trim()
                if (raw.isNotEmpty()) {
                    val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                        raw
                    } else {
                        "http://$raw"
                    }
                    saveDashboardUrl(normalized)
                    webView.loadUrl(normalized)
                    Toast.makeText(this, "Dashboard URL updated", Toast.LENGTH_SHORT).show()
                }
                hideSystemBars()
            }
            .setNeutralButton("Exit Kiosk Mode") { _, _ ->
                isKioskUnlocked = true
                try {
                    stopLockTask()
                } catch (_: Exception) {}
                Toast.makeText(this, "Kiosk unlocked", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel") { _, _ ->
                hideSystemBars()
            }
            .setOnCancelListener {
                hideSystemBars()
            }
            .show()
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
        enforceKioskLockMode()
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
