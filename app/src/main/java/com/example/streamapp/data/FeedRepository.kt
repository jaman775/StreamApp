package com.example.streamapp.data

import com.example.streamapp.applog.SystemWallClock
import com.example.streamapp.applog.WallClock
import com.example.streamapp.net.HttpClient
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject

/** ফিডের উৎস। */
sealed interface FeedSource {
    data class Trending(val categoryId: String?) : FeedSource
    data class Search(val query: String) : FeedSource
    data object Live : FeedSource
}

data class FeedPage(val videos: List<Video>, val nextPageToken: String?)

/** Repository স্তর: UI/ViewModel শুধু এটা চেনে, HTTP নয়। */
interface FeedRepository {
    suspend fun loadPage(
        source: FeedSource,
        pageToken: String? = null,
        forceRefresh: Boolean = false,
        correlationId: String? = null,
    ): FeedPage
}

/** সময়-সীমাযুক্ত (TTL) ও আকার-সীমাযুক্ত LRU cache। */
class FeedCache(
    private val clock: WallClock = SystemWallClock,
    private val ttlMs: Long = 5 * 60_000L,
    private val maxEntries: Int = 30,
) {
    private class Entry(val at: Long, val page: FeedPage)

    private val map = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?) = size > maxEntries
    }

    @Synchronized
    fun get(key: String): FeedPage? {
        val e = map[key] ?: return null
        if (clock.now() - e.at > ttlMs) {
            map.remove(key)
            return null
        }
        return e.page
    }

    @Synchronized
    fun put(key: String, page: FeedPage) {
        map[key] = Entry(clock.now(), page)
    }

    @Synchronized
    fun clear() = map.clear()
}

class YouTubeFeedRepository(
    private val http: HttpClient,
    private val apiKey: String,
    private val baseUrl: HttpUrl = "https://www.googleapis.com/youtube/v3/".toHttpUrl(),
    private val region: String = "BD",
    private val cache: FeedCache = FeedCache(),
    private val pageSize: Int = 25,
) : FeedRepository {

    override suspend fun loadPage(
        source: FeedSource,
        pageToken: String?,
        forceRefresh: Boolean,
        correlationId: String?,
    ): FeedPage {
        if (apiKey.isBlank()) throw MissingApiKeyException()
        val key = "$source|$pageToken"
        if (!forceRefresh) cache.get(key)?.let { return it }

        val page = when (source) {
            is FeedSource.Trending -> trending(source.categoryId, pageToken, correlationId)
            is FeedSource.Search -> search(mapOf("q" to source.query), pageToken, correlationId)
            FeedSource.Live -> search(mapOf("eventType" to "live"), pageToken, correlationId)
        }
        cache.put(key, page)
        return page
    }

    private suspend fun trending(categoryId: String?, pageToken: String?, cid: String?): FeedPage {
        val params = linkedMapOf(
            "part" to "snippet,contentDetails,statistics",
            "chart" to "mostPopular",
            "regionCode" to region,
            "maxResults" to pageSize.toString(),
        )
        if (categoryId != null) params["videoCategoryId"] = categoryId
        if (pageToken != null) params["pageToken"] = pageToken
        val json = JSONObject(http.get(url("videos", params), cid))
        return FeedPage(VideoParser.parseVideos(json), VideoParser.nextPageToken(json))
    }

    /** search (১০০ কোটা-ইউনিট) → আইডি, তারপর videos (১ ইউনিট) → পূর্ণ তথ্য। */
    private suspend fun search(extra: Map<String, String>, pageToken: String?, cid: String?): FeedPage {
        val params = linkedMapOf(
            "part" to "snippet", "type" to "video", "maxResults" to pageSize.toString(), "regionCode" to region,
        )
        params.putAll(extra)
        if (pageToken != null) params["pageToken"] = pageToken
        val searchJson = JSONObject(http.get(url("search", params), cid))
        val ids = VideoParser.searchIds(searchJson)
        val next = VideoParser.nextPageToken(searchJson)
        if (ids.isEmpty()) return FeedPage(emptyList(), next)

        val videosJson = JSONObject(
            http.get(
                url("videos", mapOf("part" to "snippet,contentDetails,statistics", "id" to ids.joinToString(","), "maxResults" to ids.size.toString())),
                cid,
            ),
        )
        val byId = VideoParser.parseVideos(videosJson).associateBy { it.id }
        return FeedPage(ids.mapNotNull { byId[it] }, next)
    }

    private fun url(path: String, params: Map<String, String>): HttpUrl {
        val b = baseUrl.newBuilder().addPathSegment(path)
        params.forEach { (k, v) -> b.addQueryParameter(k, v) }
        b.addQueryParameter("key", apiKey)
        return b.build()
    }
}
