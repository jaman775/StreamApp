package com.example.streamapp.web

/** WebView-এর ভেতরে শুধু YouTube ও Google-এর HTTPS পেজ খুলবে। */
object UrlPolicy {
    private val domains = listOf("youtube.com", "youtu.be", "google.com", "google.com.bd")

    fun isInApp(scheme: String?, host: String?): Boolean {
        if (!"https".equals(scheme, ignoreCase = true) || host == null) return false
        val h = host.lowercase()
        return domains.any { h == it || h.endsWith(".$it") }
    }
}
