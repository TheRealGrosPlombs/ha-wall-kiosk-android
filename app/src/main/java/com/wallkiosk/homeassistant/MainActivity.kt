package com.wallkiosk.homeassistant

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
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
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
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
    private var activeCornerId = -1
    private var cornerTapCount = 0
    private var lastCornerTapMs = 0L
    private var activeConfigDialog: AlertDialog? = null
    private var activeConfigLayoutUpdater: ((Int) -> Unit)? = null

    companion object {
        private const val PREFS_NAME = "wallkiosk_prefs"
        private const val KEY_DASHBOARD_URL = "dashboard_url"
        private const val KEY_ADMIN_PIN = "admin_pin"
        private const val KEY_UNLOCK_TAPS = "unlock_taps"
        private const val KEY_ORIENTATION = "orientation_mode"
        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val DEFAULT_DASHBOARD_URL = "http://homeassistant.local/le-dashboard"
        private const val DEFAULT_ADMIN_PIN = "0000"
        private const val DEFAULT_UNLOCK_TAPS = 3
        private const val DEFAULT_ORIENTATION = "fullSensor"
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

        if (!isSetupCompleted()) {
            rootLayout.post {
                showConfigScreenDialog(isFirstSetup = true)
            }
        }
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
        syncWebOrientation(resources.configuration.orientation)
    }

    private fun syncWebOrientation(androidOrientation: Int) {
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
        webView.evaluateJavascript(script, null)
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
            showAdminPinDialog()
        }
    }

    private fun showFullscreenDialog(dialog: AlertDialog) {
        dialog.window?.let { win ->
            WindowCompat.setDecorFitsSystemWindows(win, false)
            val controller = WindowInsetsControllerCompat(win, win.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (true) controller.hide(WindowInsetsCompat.Type.statusBars())
            if (true) controller.hide(WindowInsetsCompat.Type.navigationBars())
        }
        dialog.show()
        hideSystemBars()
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

        val dialog = AlertDialog.Builder(this)
            .setTitle("WallKiosk Admin")
            .setMessage("Enter unlock code to open kiosk configuration.")
            .setView(container)
            .setPositiveButton("Continue") { _, _ ->
                if (pinInput.text.toString() == getAdminPin()) {
                    showConfigScreenDialog(isFirstSetup = false)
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
            .create()

        showFullscreenDialog(dialog)
    }

    private fun showConfigScreenDialog(isFirstSetup: Boolean = false) {
        val dp = resources.displayMetrics.density
        val padH = (20 * dp).toInt()
        val padV = (12 * dp).toInt()

        val scrollView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, 0)
        }
        scrollView.addView(container)

        if (isFirstSetup) {
            val setupBanner = TextView(this).apply {
                text = "First-time setup: Confirm your Home Assistant URL, corner tap count, and admin PIN (default: " + getAdminPin() + ")."
                textSize = 12f
                setPadding(0, 0, 0, (12 * dp).toInt())
            }
            container.addView(setupBanner)
        }

        val leftPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val rightPane = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val fieldsRow = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        fieldsRow.addView(leftPane)
        fieldsRow.addView(rightPane)
        container.addView(fieldsRow)

        val urlLabel = TextView(this).apply {
            text = "Home Assistant Dashboard URL"
            textSize = 13f
        }
        leftPane.addView(urlLabel)

        val currentUrl = getDashboardUrl()
        val urlInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "http://homeassistant.local:8123/lovelace/0"
            setText(currentUrl)
            setSelection(currentUrl.length)
        }
        leftPane.addView(urlInput)

        val orientationLabel = TextView(this).apply {
            text = "Screen Orientation Mode"
            textSize = 13f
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
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                orientationLabels
            )
            val currentIdx = orientationValues.indexOf(getOrientationMode()).let {
                if (it >= 0) it else 0
            }
            setSelection(currentIdx)
        }
        leftPane.addView(orientationSpinner)

        val tapsLabel = TextView(this).apply {
            text = "Corner Taps to Open Config (1–12)"
            textSize = 13f
        }
        rightPane.addView(tapsLabel)

        val tapsInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(getUnlockTaps().toString())
        }
        rightPane.addView(tapsInput)

        var isPinChangeMode = false
        val pinChangeContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(0, (8 * dp).toInt(), 0, 0)
        }

        val newPinLabel = TextView(this).apply {
            text = "New Admin PIN (digits)"
            textSize = 13f
        }
        val newPinInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Enter new PIN"
        }
        val confirmPinLabel = TextView(this).apply {
            text = "Confirm New PIN"
            textSize = 13f
            setPadding(0, (8 * dp).toInt(), 0, 0)
        }
        val confirmPinInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Re-enter new PIN"
        }
        pinChangeContainer.addView(newPinLabel)
        pinChangeContainer.addView(newPinInput)
        pinChangeContainer.addView(confirmPinLabel)
        pinChangeContainer.addView(confirmPinInput)

        val togglePinBtn = Button(this).apply {
            text = "Change Admin PIN"
            setOnClickListener {
                isPinChangeMode = !isPinChangeMode
                pinChangeContainer.visibility = if (isPinChangeMode) View.VISIBLE else View.GONE
                text = if (isPinChangeMode) "Cancel PIN Change" else "Change Admin PIN"
            }
        }
        val toggleWrap = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = (10 * dp).toInt()
        }
        rightPane.addView(togglePinBtn, toggleWrap)
        rightPane.addView(pinChangeContainer)

        val builder = AlertDialog.Builder(this)
            .setTitle(if (isFirstSetup) "WallKiosk Initial Setup" else "Kiosk Configuration")
            .setView(scrollView)
            .setCancelable(!isFirstSetup)
            .setPositiveButton("Save & Apply", null)
            .setNeutralButton("Exit Kiosk Mode") { _, _ ->
                markSetupCompleted()
                isKioskUnlocked = true
                try {
                    stopLockTask()
                } catch (_: Exception) {}
                Toast.makeText(this, "Kiosk unlocked", Toast.LENGTH_SHORT).show()
            }

        if (!isFirstSetup) {
            builder.setNegativeButton("Cancel") { _, _ ->
                hideSystemBars()
            }
        }

        val dialog = builder.create()

        fun updateConfigLayoutForOrientation(orientation: Int) {
            val isLandscape = orientation == Configuration.ORIENTATION_LANDSCAPE
            if (isLandscape) {
                fieldsRow.orientation = LinearLayout.HORIZONTAL
                leftPane.layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginEnd = (16 * dp).toInt()
                }
                rightPane.layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            } else {
                fieldsRow.orientation = LinearLayout.VERTICAL
                leftPane.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                rightPane.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (10 * dp).toInt()
                }
            }
            val dm = resources.displayMetrics
            val targetW = if (isLandscape) {
                minOf((dm.widthPixels * 0.88).toInt(), (780 * dp).toInt())
            } else {
                minOf((dm.widthPixels * 0.92).toInt(), (480 * dp).toInt())
            }
            dialog.window?.setLayout(targetW, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        activeConfigDialog = dialog
        activeConfigLayoutUpdater = ::updateConfigLayoutForOrientation
        dialog.setOnDismissListener {
            activeConfigDialog = null
            activeConfigLayoutUpdater = null
            hideSystemBars()
        }
        showFullscreenDialog(dialog)
        updateConfigLayoutForOrientation(resources.configuration.orientation)

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            if (isPinChangeMode) {
                val p1 = newPinInput.text.toString().trim()
                val p2 = confirmPinInput.text.toString().trim()
                if (p1.isEmpty()) {
                    Toast.makeText(this, "Enter a new PIN or cancel PIN change", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (p1 != p2) {
                    Toast.makeText(this, "New PINs do not match", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                saveAdminPin(p1)
            }

            val parsedTaps = tapsInput.text.toString().trim().toIntOrNull()
            if (parsedTaps != null) {
                saveUnlockTaps(parsedTaps)
            }

            val selectedOrientation = orientationValues.getOrElse(orientationSpinner.selectedItemPosition) { "fullSensor" }
            saveOrientationMode(selectedOrientation)

            val raw = urlInput.text.toString().trim()
            if (raw.isNotEmpty()) {
                val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                    raw
                } else {
                    "http://$raw"
                }
                saveDashboardUrl(normalized)
                webView.loadUrl(normalized)
            }

            markSetupCompleted()
            Toast.makeText(this, "Kiosk configuration saved", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
            hideSystemBars()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        hideSystemBars()
        syncWebOrientation(newConfig.orientation)
        if (activeConfigDialog?.isShowing == true) {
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
