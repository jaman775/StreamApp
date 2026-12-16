package com.example.streamapp.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class VideoParserTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z").toEpochMilli()

    private val item = """
      {"id":"abc","snippet":{"title":"T","channelTitle":"Ch","publishedAt":"2026-12-15T10:00:00Z","description":"D",
        "thumbnails":{"medium":{"url":"http://m"},"high":{"url":"http://h"}}},
       "contentDetails":{"duration":"PT1H2M3S"},
       "statistics":{"viewCount":"1500","likeCount":"20","commentCount":"3"}}"""

    @Test fun parsesVideo() {
        val v = VideoParser.toVideo(JSONObject(item), now)
        assertEquals("abc", v.id); assertEquals("T", v.title); assertEquals("Ch", v.channel)
        assertEquals("1.5K views", v.views); assertEquals("2h ago", v.age)
        assertEquals("1:02:03", v.duration); assertEquals("http://h", v.thumb)
    }

    @Test fun missingStatsAndThumbsAreTolerated() {
        val v = VideoParser.toVideo(JSONObject("""{"id":"x","snippet":{"title":"t","channelTitle":"c","publishedAt":"bad"}}"""), now)
        assertEquals("", v.views); assertEquals("", v.thumb); assertEquals("", v.duration); assertEquals("", v.age)
    }

    @Test fun parsesDetail() {
        val d = VideoParser.toDetail(JSONObject(item), now)
        assertEquals("D", d.description); assertEquals("20", d.likes); assertEquals("3", d.commentCount)
        assertEquals("Dec 15, 2026", d.published)
    }

    @Test fun detailWithoutStatsUsesDash() {
        val d = VideoParser.toDetail(JSONObject("""{"id":"x","snippet":{"title":"t","channelTitle":"c","publishedAt":"2026-01-01T00:00:00Z"}}"""), now)
        assertEquals("—", d.likes)
    }

    @Test fun searchIdsAndNextToken() {
        val j = JSONObject("""{"nextPageToken":"N","items":[{"id":{"videoId":"a"}},{"id":{"channelId":"c"}},{"id":{"videoId":"b"}}]}""")
        assertEquals(listOf("a", "b"), VideoParser.searchIds(j)); assertEquals("N", VideoParser.nextPageToken(j))
        assertNull(VideoParser.nextPageToken(JSONObject("{}")))
    }

    @Test fun emptyItems() = assertTrue(VideoParser.parseVideos(JSONObject("{}")).isEmpty())

    @Test fun formatCount() {
        assertEquals("999", VideoParser.formatCount(999)); assertEquals("1K", VideoParser.formatCount(1000))
        assertEquals("1.5K", VideoParser.formatCount(1500)); assertEquals("2M", VideoParser.formatCount(2_000_000))
        assertEquals("1.2B", VideoParser.formatCount(1_200_000_000))
    }

    @Test fun durations() {
        assertEquals("4:05", VideoParser.isoDuration("PT4M5S")); assertEquals("0:30", VideoParser.isoDuration("PT30S"))
        assertEquals("", VideoParser.isoDuration("P0D"))
    }

    @Test fun agoBuckets() {
        fun a(iso: String) = VideoParser.ago(iso, now)
        assertEquals("1m ago", a("2026-12-15T11:59:50Z")); assertEquals("5m ago", a("2026-12-15T11:55:00Z"))
        assertEquals("3d ago", a("2026-12-12T12:00:00Z")); assertEquals("2y ago", a("2024-12-01T12:00:00Z"))
    }
}
