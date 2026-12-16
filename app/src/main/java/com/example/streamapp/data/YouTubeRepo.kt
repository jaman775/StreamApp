package com.example.streamapp.data

import com.example.streamapp.di.AppGraph
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject

/**
 * Home/Video পেজ ছাড়া বাকি স্ক্রিনের (Search, History, Subscriptions, Comments) পাতলা ডেটা-সোর্স।
 * সব রিকোয়েস্ট AppGraph.http (OkHttp, ক্যানসেলযোগ্য, AppLog-সহ) দিয়ে যায়।
 * কোটা: দিনে ১০,০০০ ইউনিট। search = ১০০, বাকি = ১। তাই ফলাফল ৫ মিনিট ক্যাশ হয়।
 */
object YouTubeRepo {
    private val BASE = "https://www.googleapis.com/youtube/v3/".toHttpUrl()
    private const val TTL = 300_000L

    private val cache = HashMap<String, Pair<Long, Any>>()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> cached(key: String, block: suspend () -> T): T {
        val now = System.currentTimeMillis()
        synchronized(cache) { cache[key]?.let { if (now - it.first < TTL) return it.second as T } }
        return block().also { synchronized(cache) { cache[key] = now to it } }
    }

    private suspend fun get(path: String, params: Map<String, String>): JSONObject {
        val key = AppGraph.apiKey
        if (key.isBlank()) throw MissingApiKeyException()
        val b: HttpUrl.Builder = BASE.newBuilder().addPathSegment(path)
        params.forEach { (k, v) -> b.addQueryParameter(k, v) }
        b.addQueryParameter("key", key)
        return JSONObject(AppGraph.http.get(b.build(), null))
    }

    suspend fun trending(categoryId: String?): List<Video> = cached("trending:$categoryId") {
        val p = mutableMapOf(
            "part" to "snippet,contentDetails,statistics",
            "chart" to "mostPopular",
            "regionCode" to AppGraph.REGION,
            "maxResults" to "25",
        )
        if (categoryId != null) p["videoCategoryId"] = categoryId
        VideoParser.parseVideos(get("videos", p))
    }

    suspend fun search(query: String): List<Video> = cached("search:$query") {
        val j = get(
            "search",
            mapOf(
                "part" to "snippet", "type" to "video", "maxResults" to "25",
                "q" to query, "regionCode" to AppGraph.REGION, "safeSearch" to "moderate",
            ),
        )
        videosByIds(VideoParser.searchIds(j))
    }

    suspend fun live(): List<Video> = cached("live") {
        val j = get(
            "search",
            mapOf("part" to "snippet", "type" to "video", "eventType" to "live", "maxResults" to "25", "regionCode" to AppGraph.REGION),
        )
        videosByIds(VideoParser.searchIds(j))
    }

    /** আইডির ক্রম বজায় রেখে ভিডিও আনে (হিস্টরির জন্য)। */
    suspend fun videosByIds(ids: List<String>): List<Video> {
        if (ids.isEmpty()) return emptyList()
        val list = ids.take(50)
        return cached("ids:${list.joinToString(",")}") {
            val j = get("videos", mapOf("part" to "snippet,contentDetails,statistics", "id" to list.joinToString(","), "maxResults" to "50"))
            val byId = VideoParser.parseVideos(j).associateBy { it.id }
            list.mapNotNull { byId[it] }
        }
    }

    suspend fun comments(videoId: String, order: String = "relevance"): List<Comment> = cached("comments:$videoId:$order") {
        val j = get(
            "commentThreads",
            mapOf("part" to "snippet", "videoId" to videoId, "order" to order, "maxResults" to "20", "textFormat" to "plainText"),
        )
        val arr = j.optJSONArray("items")
        (0 until (arr?.length() ?: 0)).map {
            val s = arr!!.getJSONObject(it).getJSONObject("snippet").getJSONObject("topLevelComment").getJSONObject("snippet")
            Comment(
                author = s.optString("authorDisplayName"),
                age = VideoParser.ago(s.optString("publishedAt")),
                text = s.optString("textDisplay"),
                likes = VideoParser.formatCount(s.optLong("likeCount")),
            )
        }
    }
}
