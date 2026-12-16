package com.example.streamapp.web

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.streamapp.applog.AppLog
import com.example.streamapp.ui.screens.LogExportRows

private const val HOME = "https://m.youtube.com/"

@Composable
fun YouTubeScreen() {
    // রেন্ডারার বন্ধ হলে নতুন WebView বানানো হয়
    var instance by remember { mutableIntStateOf(0) }
    key(instance) { Browser(onRendererGone = { instance++ }) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Browser(onRendererGone: () -> Unit) {
    val activity = LocalContext.current as ComponentActivity
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf<View?>(null) }
    var fullscreenDone by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun leaveFullscreen() {
        val view = fullscreen ?: return
        (view.parent as? ViewGroup)?.removeView(view)
        fullscreen = null
        fullscreenDone?.onCustomViewHidden()
        fullscreenDone = null
    }

    val web = remember {
        WebView(activity).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            CookieManager.getInstance().setAcceptCookie(true)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val url = request.url
                    if (UrlPolicy.isInApp(url.scheme, url.host)) return false
                    if (request.isForMainFrame && (url.scheme == "https" || url.scheme == "http")) {
                        try {
                            activity.startActivity(Intent(Intent.ACTION_VIEW, url))
                        } catch (e: ActivityNotFoundException) {
                            AppLog.w("Web", "no browser for external link", e)
                        }
                    }
                    return true
                }

                override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                    error = false
                }

                override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                    canGoBack = view.canGoBack()
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, e: WebResourceError) {
                    if (!request.isForMainFrame) return
                    error = true
                    AppLog.e("Web", "page load failed", null, mapOf("url" to request.url.toString(), "code" to e.errorCode.toString()))
                }

                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                    if (!request.isForMainFrame) return
                    AppLog.e("Web", "page http error", null, mapOf("url" to request.url.toString(), "code" to response.statusCode.toString()))
                }

                override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                    AppLog.e("Web", "renderer gone", null, mapOf("crashed" to detail.didCrash().toString()))
                    onRendererGone()
                    return true
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    progress = newProgress
                }

                override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                    leaveFullscreen()
                    fullscreen = view
                    fullscreenDone = callback
                    (activity.window.decorView as FrameLayout).addView(view, FrameLayout.LayoutParams(-1, -1))
                }

                override fun onHideCustomView() = leaveFullscreen()
            }

            loadUrl(HOME)
        }
    }

    // অ্যাপ আড়ালে গেলে ভিডিও থামে, কুকি ডিস্কে লেখা হয়
    DisposableEffect(web) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> web.onPause()
                Lifecycle.Event.ON_RESUME -> web.onResume()
                Lifecycle.Event.ON_STOP -> CookieManager.getInstance().flush()
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            leaveFullscreen()
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        }
    }

    BackHandler(enabled = fullscreen != null || canGoBack) {
        if (fullscreen != null) leaveFullscreen() else web.goBack()
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Box(Modifier.fillMaxWidth()) {
            TextButton(onClick = { menu = true }, modifier = Modifier.align(Alignment.CenterEnd)) { Text("লগ") }
            if (error) {
                TextButton(onClick = { web.reload() }, modifier = Modifier.align(Alignment.CenterStart)) {
                    Text("লোড হয়নি, আবার চেষ্টা করুন")
                }
            }
            Box(Modifier.align(Alignment.BottomEnd)) {
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) { LogExportRows() }
            }
        }
        if (progress < 100) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
        AndroidView(factory = { web }, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}
