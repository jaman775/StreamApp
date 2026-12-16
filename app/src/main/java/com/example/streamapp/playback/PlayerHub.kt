package com.example.streamapp.playback

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.streamapp.data.LocalStore

/**
 * YouTube IFrame Player API, একটা WebView-এর ভেতরে। অ্যাপজুড়ে একটাই WebView,
 * তাই Watch স্ক্রিন ↔ মিনি প্লেয়ার ↔ PiP-তে গেলে ভিডিও থামে না।
 *
 * নীতি মেনে: প্লেয়ারের উপর কোনো কিছু ওভারলে করা হয় না, YouTube-এর নিজস্ব কন্ট্রোলই ব্যবহার হয়।
 */
object PlayerHub {
    /** এমবেডের Referer/origin। Error 153 এলে এখানে নিজের (https) ডোমেইন দিন। */
    private const val ORIGIN = "https://www.youtube.com"

    private var web: WebView? = null
    private val main = Handler(Looper.getMainLooper())

    var currentId by mutableStateOf<String?>(null)
    var currentTitle by mutableStateOf("")
    var currentChannel by mutableStateOf("")
    var isPlaying by mutableStateOf(false)
    var error by mutableStateOf<Int?>(null)    // YouTube প্লেয়ারের এরর কোড
    var miniVisible by mutableStateOf(false)   // অ্যাপের ভেতরে মিনি প্লেয়ার
    var inPip by mutableStateOf(false)         // সিস্টেম PiP চালু কি না
    var onWatchScreen by mutableStateOf(false) // PiP-তে যাওয়ার শর্ত
    var pipEnabled by mutableStateOf(true)
    var loop by mutableStateOf(false)          // Loop video
    var sleepMinutes by mutableStateOf(0)      // Sleep timer (0 = Off)

    private class Bridge {
        @JavascriptInterface fun onReady() {}

        @JavascriptInterface
        fun onState(state: Int) = main.post {
            // YT.PlayerState: 1 = playing, 3 = buffering, 2 = paused, 0 = ended
            isPlaying = state == 1 || state == 3
            if (isPlaying) error = null
            if (state == 0 && loop) { seekTo(0); resume() }
        }

        @JavascriptInterface
        fun onError(code: Int) = main.post {
            error = code; isPlaying = false
            com.example.streamapp.applog.AppLog.e("Player", "embed error", null, mapOf("code" to code.toString(), "videoId" to (currentId ?: "")))
        }
    }

    private val HTML = """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#p{position:absolute;top:0;left:0;width:100%;height:100%}</style>
        </head><body><div id="p"></div>
        <script src="https://www.youtube.com/iframe_api"></script>
        <script>
        var player, ready = false, pending = null;
        function onYouTubeIframeAPIReady() {
          player = new YT.Player('p', {
            height: '100%', width: '100%',
            playerVars: { playsinline: 1, rel: 0, fs: 0, autoplay: 1, origin: '$ORIGIN' },
            events: {
              onReady: function () { ready = true; Android.onReady(); if (pending) { player.loadVideoById(pending); pending = null; } },
              onStateChange: function (e) { Android.onState(e.data); },
              onError: function (e) { Android.onError(e.data); }
            }
          });
        }
        function load(id) { if (ready) { player.loadVideoById(id); } else { pending = id; } }
        </script></body></html>
    """.trimIndent()

    @SuppressLint("SetJavaScriptEnabled")
    fun webView(ctx: Context): WebView {
        web?.let { return it }
        val w = WebView(ctx.applicationContext).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            addJavascriptInterface(Bridge(), "Android")
            loadDataWithBaseURL(ORIGIN, HTML, "text/html", "utf-8", null)
        }
        web = w
        return w
    }

    private fun js(code: String) { main.post { web?.evaluateJavascript(code, null) } }

    fun play(ctx: Context, videoId: String) {
        webView(ctx)
        if (currentId == videoId) return // একই ভিডিও, আবার লোড নয়
        currentId = videoId
        currentTitle = ""
        currentChannel = ""
        error = null
        js("load('$videoId')")
    }

    fun setMeta(title: String, channel: String) { currentTitle = title; currentChannel = channel }

    fun resume() = js("if(ready)player.playVideo()")
    fun pause() = js("if(ready)player.pauseVideo()")
    fun togglePlay() { if (isPlaying) pause() else resume() }
    fun seekBy(seconds: Int) = js("if(ready)player.seekTo(player.getCurrentTime()+($seconds),true)")
    fun seekTo(seconds: Int) = js("if(ready)player.seekTo($seconds,true)")

    private val sleepTask = Runnable { pause(); sleepMinutes = 0 }
    fun setSleep(minutes: Int) {
        main.removeCallbacks(sleepTask)
        sleepMinutes = minutes
        if (minutes > 0) main.postDelayed(sleepTask, minutes * 60_000L)
    }

    fun setSpeed(rate: Float) = js("if(ready)player.setPlaybackRate($rate)")

    /** X চাপলে: ভিডিও বন্ধ। */
    fun close() {
        js("if(ready)player.stopVideo()")
        currentId = null
        miniVisible = false
        isPlaying = false
        error = null
    }

    // ── সেটিংস ──
    fun loadPrefs(ctx: Context) {
        pipEnabled = ctx.getSharedPreferences("stream_prefs", Context.MODE_PRIVATE).getBoolean("pip", true)
    }

    fun setPip(ctx: Context, v: Boolean) {
        pipEnabled = v
        ctx.getSharedPreferences("stream_prefs", Context.MODE_PRIVATE).edit().putBoolean("pip", v).apply()
    }

    fun recordWatched(ctx: Context, id: String) = LocalStore.push(ctx, LocalStore.WATCH, id)
}
