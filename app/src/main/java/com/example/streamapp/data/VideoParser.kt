package com.example.streamapp.data

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** YouTube Data API-র JSON থেকে অ্যাপের মডেল বানায় (বিশুদ্ধ ফাংশন, সহজে টেস্ট হয়)। */
object VideoParser {

    fun parseVideos(json: JSONObject): List<Video> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).map { toVideo(arr.getJSONObject(it)) }
    }

    fun nextPageToken(json: JSONObject): String? = json.optString("nextPageToken").takeIf { it.isNotEmpty() }

    /** search রেসপন্স থেকে videoId তালিকা। */
    fun searchIds(json: JSONObject): List<String> {
        val arr = json.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull {
            arr.getJSONObject(it).optJSONObject("id")?.optString("videoId")?.takeIf { id -> id.isNotEmpty() }
        }
    }

    fun toVideo(o: JSONObject, now: Long = System.currentTimeMillis()): Video {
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
            age = ago(sn.optString("publishedAt"), now),
            duration = isoDuration(o.optJSONObject("contentDetails")?.optString("duration") ?: ""),
            thumb = thumb,
        )
    }

    fun toDetail(item: JSONObject, now: Long = System.currentTimeMillis()): VideoDetail {
        val sn = item.getJSONObject("snippet")
        val st = item.optJSONObject("statistics")
        return VideoDetail(
            video = toVideo(item, now),
            description = sn.optString("description"),
            likes = st?.optString("likeCount")?.toLongOrNull()?.let { formatCount(it) } ?: "—",
            commentCount = st?.optString("commentCount")?.toLongOrNull()?.let { formatCount(it) } ?: "—",
            published = fullDate(sn.optString("publishedAt")),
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
    } catch (e: Exception) {
        null
    }

    fun ago(iso: String, now: Long = System.currentTimeMillis()): String {
        val t = parseIso(iso) ?: return ""
        val d = (now - t) / 1000
        return when {
            d < 3600 -> "${maxOf(d / 60, 1)}m ago"
            d < 86_400 -> "${d / 3600}h ago"
            d < 86_400L * 30 -> "${d / 86_400}d ago"
            d < 86_400L * 365 -> "${d / (86_400L * 30)}mo ago"
            else -> "${d / (86_400L * 365)}y ago"
        }
    }

    fun fullDate(iso: String): String {
        val t = parseIso(iso) ?: return ""
        return SimpleDateFormat("MMM d, yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(t)
    }

    fun isoDuration(iso: String): String {
        val m = Regex("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").matchEntire(iso) ?: return ""
        val h = m.groupValues[1].toIntOrNull() ?: 0
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val s = m.groupValues[3].toIntOrNull() ?: 0
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, min, s) else String.format(Locale.US, "%d:%02d", min, s)
    }
}
