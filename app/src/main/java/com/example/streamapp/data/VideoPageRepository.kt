package com.example.streamapp.data

import com.example.streamapp.net.HttpClient
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import java.io.IOException

/** ভিডিও পেজের তথ্য (শিরোনাম, বিবরণ, সংখ্যা) আনার স্তর। ভিডিও নিজে YouTube-এর IFrame প্লেয়ারে চলে। */
interface VideoPageRepository {
    suspend fun load(videoId: String, correlationId: String? = null): VideoDetail
}

class YouTubeVideoPageRepository(
    private val http: HttpClient,
    private val apiKey: String,
    private val baseUrl: HttpUrl = "https://www.googleapis.com/youtube/v3/".toHttpUrl(),
) : VideoPageRepository {

    override suspend fun load(videoId: String, correlationId: String?): VideoDetail {
        if (apiKey.isBlank()) throw MissingApiKeyException()
        val url = baseUrl.newBuilder()
            .addPathSegment("videos")
            .addQueryParameter("part", "snippet,contentDetails,statistics")
            .addQueryParameter("id", videoId)
            .addQueryParameter("key", apiKey)
            .build()
        val json = JSONObject(http.get(url, correlationId))
        val item = json.optJSONArray("items")?.optJSONObject(0) ?: throw IOException("ভিডিও পাওয়া যায়নি (id=$videoId)")
        return VideoParser.toDetail(item)
    }
}
