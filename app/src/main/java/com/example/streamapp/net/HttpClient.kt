package com.example.streamapp.net

import com.example.streamapp.applog.AppLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

/** HTTP স্তরের চুক্তি: শুধু পড়ার (GET) রিকোয়েস্ট। */
interface HttpClient {
    suspend fun get(url: HttpUrl, correlationId: String? = null): String
}

/** সার্ভার সাড়া দিয়েছে কিন্তু স্ট্যাটাস সফল নয় (নেটওয়ার্ক ত্রুটি নয়, তাই রিট্রাই হয় না)। */
class HttpStatusException(val code: Int, message: String) : Exception(message)

/**
 * OkHttp-ভিত্তিক বাস্তবায়ন।
 *  - সব কাজ ব্যাকগ্রাউন্ড dispatcher-এ (ডিফল্ট Dispatchers.IO)।
 *  - coroutine বাতিল → HTTP কল বাতিল (Call.await)।
 *  - নেটওয়ার্ক ত্রুটিতে (IOException) শুধু পড়ার রিকোয়েস্ট retryDelayMs (ডিফল্ট ২৫০ ms) পরে একবার রিট্রাই।
 *    HTTP 4xx/5xx রিট্রাই হয় না।
 *  - প্রতিটি প্রচেষ্টা AppLog-এ (সফল = DEBUG, রিট্রাই = WARN)।
 * OkHttp-র নিজস্ব অটো-রিট্রাই বন্ধ রাখতে client-এ retryOnConnectionFailure(false) দিন।
 */
class OkHttpClientAdapter(
    private val client: OkHttpClient,
    private val retryDelayMs: Long = RETRY_DELAY_MS,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HttpClient {

    override suspend fun get(url: HttpUrl, correlationId: String?): String = withContext(dispatcher) {
        val request = Request.Builder().url(url).get().build()
        var attempt = 0
        while (true) {
            attempt++
            AppLog.d("Http", "GET start", mapOf("url" to url.toString(), "attempt" to attempt.toString()), correlationId)
            try {
                client.newCall(request).await().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw HttpStatusException(resp.code, errorMessage(body, resp.code))
                    AppLog.d("Http", "GET ok", mapOf("code" to resp.code.toString(), "bytes" to body.length.toString()), correlationId)
                    return@withContext body
                }
            } catch (e: IOException) {
                if (attempt >= 2) {
                    AppLog.w("Http", "network error, giving up", e, mapOf("url" to url.toString(), "attempt" to attempt.toString()), correlationId)
                    throw e
                }
                AppLog.w("Http", "network error, retrying once", e, mapOf("url" to url.toString()), correlationId)
                delay(retryDelayMs)
            }
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }

    private fun errorMessage(body: String, code: Int): String =
        runCatching { JSONObject(body).getJSONObject("error").getString("message") }.getOrNull() ?: "HTTP $code"

    companion object {
        const val RETRY_DELAY_MS = 250L
    }
}
