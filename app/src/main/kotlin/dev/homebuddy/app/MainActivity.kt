package dev.homebuddy.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.net.http.SslError
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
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
import android.widget.TextView
import android.window.OnBackInvokedDispatcher
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature

/** The board: one web view with homeBuddy's pages, and a screen of its own when they cannot be opened. */
class MainActivity : Activity() {
    private val rules = AddressRules(BuildConfig.DOMAIN)
    private lateinit var address: AddressStore
    private lateinit var language: LanguageStore
    private var proxy: ConnectProxy? = null
    private var web: WebView? = null
    private lateinit var holder: ViewGroup
    private lateinit var failure: FailureScreen
    private lateinit var dimmer: Dimmer
    private var microphoneRequest: PermissionRequest? = null

    /** The page the app is showing or trying to show. */
    private var wanted = rules.start
    private var failed = false

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val powered = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            dimmer.powered = powered
            if (powered) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    @SuppressLint("RequiresFeature") // Both features are checked below; lint does not follow the early return.
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(R.layout.main)
        val root = findViewById<ViewGroup>(R.id.root)
        keepAboveKeyboard(root)
        dimmer = Dimmer(this, findViewById(R.id.shade))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
        holder = findViewById(R.id.web)
        address = AddressStore(this)
        failure = FailureScreen(root, address) { load(wanted) }
        language = LanguageStore(this)
        failure.speak(language.current())

        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) ||
            !WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE_REVERSE_BYPASS)
        ) {
            failure.show(FailureScreen.Reason.OLD_ENGINE)
            return
        }
        val started = ConnectProxy(BuildConfig.DOMAIN, address::current).apply { start() }
        proxy = started
        failure.port = started.port
        failure.start = rules.start
        createWeb()
        val config = ProxyConfig.Builder()
            .addProxyRule("127.0.0.1:${started.port}")
            .addBypassRule("*.${BuildConfig.DOMAIN}")
            .setReverseBypassEnabled(true)
            .build()
        ProxyController.getInstance().setProxyOverride(config, { runOnUiThread(it) }) { load(rules.start) }
    }

    /**
     * Opens a page once homeBuddy answers with its own certificate. The engine would otherwise show a
     * page from its cache, which then reports the trouble in its own words or not at all.
     */
    private fun load(url: String) {
        wanted = url
        failed = false
        failure.check { why -> if (why == null) web?.loadUrl(url) else fail(why) }
    }

    private fun fail(reason: FailureScreen.Reason) {
        // A certificate that cannot be verified stays the reason, whatever the engine reports next.
        if (failed && failure.reason == FailureScreen.Reason.CERTIFICATE) return
        failed = true
        holder.visibility = View.INVISIBLE
        failure.show(reason)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWeb() {
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        val view = WebView(this)
        with(view.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        view.webViewClient = client
        view.webChromeClient = chrome
        PageLanguage.listen(view, rules.languageOrigin) { heard ->
            if (heard != language.current()) {
                language.choose(heard)
                failure.speak(heard)
            }
        }
        web = view
        holder.addView(view)
    }

    private val client = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            val target = rules.decide(url)
            if (target == Target.APP) {
                if (request.isForMainFrame) {
                    wanted = url
                    failed = false
                }
                return false
            }
            if (target == Target.BROWSER && request.isForMainFrame && request.hasGesture()) openInBrowser(request.url)
            return true
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            if (rules.decide(url) == Target.APP) wanted = url
        }

        override fun onPageFinished(view: WebView, url: String) {
            CookieManager.getInstance().flush()
            if (!failed) {
                holder.visibility = View.VISIBLE
                failure.hide()
            }
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) fail(FailureScreen.Reason.UNREACHABLE)
        }

        override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
            if (request.isForMainFrame && FailureScreen.unavailable(response.statusCode)) {
                fail(FailureScreen.Reason.UNREACHABLE)
            }
        }

        override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
            handler.cancel()
            if (error.url.substringBefore('#') == wanted.substringBefore('#')) fail(FailureScreen.Reason.CERTIFICATE)
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            holder.removeView(view)
            view.destroy()
            microphoneRequest = null
            createWeb()
            load(rules.start)
            return true
        }
    }

    private val chrome = object : WebChromeClient() {
        override fun onPermissionRequest(request: PermissionRequest) {
            val audio = PermissionRequest.RESOURCE_AUDIO_CAPTURE
            if (audio !in request.resources || !rules.mayUseMicrophone(request.origin.toString())) {
                request.deny()
            } else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                request.grant(arrayOf(audio))
            } else {
                microphoneRequest = request
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MICROPHONE)
            }
        }

        override fun onPermissionRequestCanceled(request: PermissionRequest) {
            if (microphoneRequest == request) microphoneRequest = null
        }

        /** Pages' console lines could name appointments, so release builds keep them out of the device log. */
        override fun onConsoleMessage(message: ConsoleMessage) = !BuildConfig.DEBUG
    }

    private fun openInBrowser(url: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: ActivityNotFoundException) {
            // A device without a browser has nothing to show the page with.
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        val request = microphoneRequest ?: return
        microphoneRequest = null
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
        } else {
            request.deny()
        }
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(powerReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onStop() {
        unregisterReceiver(powerReceiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        web?.onResume()
        failure.resume()
        dimmer.resume()
    }

    override fun onPause() {
        dimmer.pause()
        failure.pause()
        web?.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        proxy?.close()
        web?.destroy()
        super.onDestroy()
    }

    override fun dispatchTouchEvent(event: MotionEvent) = dimmer.takes(event) || super.dispatchTouchEvent(event)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        dimmer.wake()
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Ends the web engine on purpose, to check the recovery from it in a debug build.
        if (BuildConfig.DEBUG && intent.getBooleanExtra("crashEngine", false)) web?.loadUrl("chrome://crash")
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    /** The flags work on every version; their successor does not exist on Android 8. */
    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }

    /** With hidden system bars Android 8 does not resize the window for the keyboard, so the app does. */
    private fun keepAboveKeyboard(root: View) {
        val visible = Rect()
        val location = IntArray(2)
        root.viewTreeObserver.addOnGlobalLayoutListener {
            root.getWindowVisibleDisplayFrame(visible)
            root.getLocationOnScreen(location)
            val covered = location[1] + root.height - visible.bottom
            // Less than this is a system bar shown for a moment, not a keyboard.
            val keyboard = if (covered > KEYBOARD_AT_LEAST_DP * resources.displayMetrics.density) covered else 0
            if (root.paddingBottom != keyboard) {
                root.setPadding(0, 0, 0, keyboard)
                // The keyboard brought the status bar back; Android 8 leaves it there.
                if (keyboard == 0) hideSystemBars()
            }
        }
    }

    private fun back() {
        val view = web
        when {
            failure.closeAddress() -> Unit
            view != null && view.canGoBack() -> {
                failed = false
                view.goBack()
            }
            else -> moveTaskToBack(true)
        }
    }

    @SuppressLint("GestureBackNavigation", "MissingSuperCall")
    @Deprecated("Android 8 has only this way to back")
    override fun onBackPressed() = back()

    private companion object {
        const val MICROPHONE = 1
        const val KEYBOARD_AT_LEAST_DP = 100
    }
}
