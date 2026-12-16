package com.example.streamapp.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Shorts ট্যাব: YouTube-এর নিজের Shorts পেইজ (m.youtube.com/shorts) WebView-তে খোলে।
 * এতে API key লাগে না, আর সোয়াইপ করে Shorts দেখা যায়।
 * (Data API-তে Shorts ফিড নেই, তাই এটাই সবচেয়ে সোজা পথ।)
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ShortsScreen() {
    val ctx = LocalContext.current
    val web = remember {
        WebView(ctx).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webViewClient = WebViewClient() // লিংক অ্যাপের ভেতরেই খুলবে
            CookieManager.getInstance().setAcceptCookie(true)
            loadUrl("https://m.youtube.com/shorts")
        }
    }
    // ট্যাব ছাড়লে ভিডিও থামে
    DisposableEffect(Unit) {
        web.onResume()
        onDispose { web.onPause() }
    }
    AndroidView(factory = { web }, modifier = Modifier.fillMaxSize())
}
