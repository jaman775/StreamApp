package com.example.streamapp.data

import com.example.streamapp.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * YouTube Data API v3 (অফিসিয়াল)।
 * কোটা: দিনে ১০,০০০ ইউনিট। search = ১০০ ইউনিট, বাকি (videos, commentThreads) = ১ ইউনিট।
 * তাই ফলাফল ৫ মিনিট ক্যাশ করা হয়।
 */
object YouTubeRepo {
    private const val BASE = "https://www.googleapis.com/youtube/v3/"
    const val REGION = "BD"

    private val cache = HashMap<String, Pair<Long, Any>>()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T : Any> cached(key: String, block: suspend () -> T): T {
        val now = System.currentTimeMillis()
        synchronized(cache) { cache[key]?.let { if (now - it.first < 300_000) return it.second as T } }
        return block().also { synchronized(cache) { cache[key] = now to it } }
    }

    private suspend fun get(path: String, params: Map<String, String>): JSONObject = withContext(Dispatchers.IO) {
        if (BuildConfig.YT_API_KEY.isBlank()) {
            throw IllegalStateException("YouTube API key সেট করা নেই। README-র \"API key\" অংশ দেখুন।")
        }
        val q = params.entries.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }
        val conn = URL("$BASE$path?$q&key=${BuildConfig.YT_API_KEY}").openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(body).getJSONObject("error").getString("message") }.getOrNull()
                throw IOException(msg ?: "HTTP $code")
            }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    // ───────── ভিডিও তালিকা ─────────

    suspend fun trending(categoryId: String?): List<Video> = cached("trending:$categoryId") {
        val p = mutableMapOf(
            "part" to "snippet,contentDetails,statistics",
            "chart" to "mostPopular",
            "regionCode" to REGION,
            "maxResults" to "25",
        )
        if (categoryId != null) p["videoCategoryId"] = categoryId
        parseVideos(get("videos", p))
    }

    suspend fun search(query: String): List<Video> = cached("search:$query") {
        val j = get(
            "search",
            mapOf(
                "part" to "snippet", "type" to "video", "maxResults" to "25",
                "q" to query, "regionCode" to REGION, "safeSearch" to "moderate",
            ),
        )
        val arr = j.optJSONArray("items")
        val ids = (0 until (arr?.length() ?: 0)).mapNotNull { arr!!.getJSONObject(it).optJSONObject("id")?.optString("videoId") }
        videosByIds(ids)
    }

    /** লাইভ ভিডিও (search: ১০০ ইউনিট, ক্যাশ হয়)। */
    suspend fun live(): List<Video> = cached("live") {
        val j = get(
            "search",
            mapOf("part" to "snippet", "type" to "video", "eventType" to "live", "maxResults" to "25", "regionCode" to REGION),
        )
        val arr = j.optJSONArray("items")
        val ids = (0 until (arr?.length() ?: 0)).mapNotNull { arr!!.getJSONObject(it).optJSONObject("id")?.optString("videoId") }
        videosByIds(ids)
    }

    /** আইডির ক্রম বজায় রেখে ভিডিও আনে (হিস্টরির জন্য)। */
    suspend fun videosByIds(ids: List<String>): List<Video> {
        if (ids.isEmpty()) return emptyList()
        val list = ids.take(50)
        return cached("ids:${list.joinToString(",")}") {
            val j = get("videos", mapOf("part" to "snippet,contentDetails,statistics", "id" to list.joinToString(","), "maxResults" to "50"))
            val byId = parseVideos(j).associateBy { it.id }
            list.mapNotNull { byId[it] }
        }
    }

    suspend fun detail(id: String): VideoDetail = cached("detail:$id") {
        val j = get("videos", mapOf("part" to "snippet,contentDetails,statistics", "id" to id))
        val item = j.optJSONArray("items")?.optJSONObject(0) ?: throw IOException("ভিডিও পাওয়া যায়নি")
        val sn = item.getJSONObject("snippet")
        val st = item.optJSONObject("statistics")
        VideoDetail(
            video = toVideo(item),
            description = sn.optString("description"),
            likes = st?.optString("likeCount")?.toLongOrNull()?.let { formatCount(it) } ?: "—",
            commentCount = st?.optString("commentCount")?.toLongOrNull()?.let { formatCount(it) } ?: "—",
            published = fullDate(sn.optString("publishedAt")),
        )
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
                age = ago(s.optString("publishedAt")),
                text = s.optString("textDisplay"),
                likes = formatCount(s.optLong("likeCount")),
            )
        }
    }

    // ───────── পার্সিং ─────────

    private fun parseVideos(j: JSONObject): List<Video> {
        val arr = j.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).map { toVideo(arr.getJSONObject(it)) }
    }

    private fun toVideo(o: JSONObject): Video {
        val sn = o.getJSONObject("snippet")
        val th = sn.optJSONObject("thumbnails")
        val thumb = listOf("high", "medium", "default")
            .firstNotNullOfOrNull { th?.optJSONObject(it)?.optString("url")?.takeIf { u -> u.isNotEmpty() } } ?: ""
        val views = o.optJSONObject("statistics")?.optString("viewCount")?.toLongOrNull()
        return Video(
            id = o.optString("id"),
            title = sn.optString("title"),
            channel = sn.optString("channelTitle"),
            views = if (views != null) "${formatCount(views)} views" else "",
            age = ago(sn.optString("publishedAt")),
            duration = isoDuration(o.optJSONObject("contentDetails")?.optString("duration") ?: ""),
            thumb = thumb,
        )
    }

    fun formatCount(n: Long): String {
        val s = when {
            n >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", n / 1e9)
            n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1e6)
            n >= 1_000 -> String.format(Locale.US, "%.1fK", n / 1e3)
            else -> n.toString()
        }
        return s.replace(".0", "")
    }

    private fun parseIso(iso: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(iso)?.time
    } catch (e: Exception) { null }

    private fun ago(iso: String): String {
        val t = parseIso(iso) ?: return ""
        val d = (System.currentTimeMillis() - t) / 1000
        return when {
            d < 3600 -> "${maxOf(d / 60, 1)}m ago"
            d < 86_400 -> "${d / 3600}h ago"
            d < 86_400L * 30 -> "${d / 86_400}d ago"
            d < 86_400L * 365 -> "${d / (86_400L * 30)}mo ago"
            else -> "${d / (86_400L * 365)}y ago"
        }
    }

    private fun fullDate(iso: String): String {
        val t = parseIso(iso) ?: return ""
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(t)
    }

    private fun isoDuration(iso: String): String {
        val m = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").matchEntire(iso) ?: return ""
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val s = m.groupValues[3].toIntOrNull() ?: 0
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, min, s) else String.format(Locale.US, "%d:%02d", min, s)
    }
}
