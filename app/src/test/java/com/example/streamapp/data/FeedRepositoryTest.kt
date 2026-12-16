package com.example.streamapp.data

import com.example.streamapp.applog.FakeClock
import com.example.streamapp.net.HttpClient
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import org.junit.Assert.*
import org.junit.Test

class FeedRepositoryTest {
    class FakeHttp(private val responder: (HttpUrl) -> String) : HttpClient {
        val urls = mutableListOf<HttpUrl>()
        override suspend fun get(url: HttpUrl, correlationId: String?): String { urls += url; return responder(url) }
    }

    private fun video(id: String) =
        """{"id":"$id","snippet":{"title":"t$id","channelTitle":"c","publishedAt":"2026-01-01T00:00:00Z"}}"""

    private val trendingJson = """{"nextPageToken":"P2","items":[${video("a")},${video("b")}]}"""

    private fun repo(http: HttpClient, key: String = "K", clock: FakeClock = FakeClock()) =
        YouTubeFeedRepository(http, key, cache = FeedCache(clock))

    @Test fun trendingParsesVideosAndToken() = runBlocking {
        val p = repo(FakeHttp { trendingJson }).loadPage(FeedSource.Trending(null))
        assertEquals(listOf("a", "b"), p.videos.map { it.id }); assertEquals("P2", p.nextPageToken)
    }

    @Test fun secondCallIsServedFromCache() = runBlocking {
        val http = FakeHttp { trendingJson }; val r = repo(http)
        r.loadPage(FeedSource.Trending(null)); r.loadPage(FeedSource.Trending(null))
        assertEquals(1, http.urls.size)
    }

    @Test fun forceRefreshBypassesCache() = runBlocking {
        val http = FakeHttp { trendingJson }; val r = repo(http)
        r.loadPage(FeedSource.Trending(null)); r.loadPage(FeedSource.Trending(null), forceRefresh = true)
        assertEquals(2, http.urls.size)
    }

    @Test fun cacheExpiresAfterFiveMinutes() = runBlocking {
        val http = FakeHttp { trendingJson }; val clock = FakeClock(); val r = repo(http, clock = clock)
        r.loadPage(FeedSource.Trending(null)); clock.advance(5 * 60_000L + 1)
        r.loadPage(FeedSource.Trending(null))
        assertEquals(2, http.urls.size)
    }

    @Test fun paginationSendsPageToken() = runBlocking {
        val http = FakeHttp { trendingJson }
        repo(http).loadPage(FeedSource.Trending(null), pageToken = "P2")
        assertEquals("P2", http.urls.single().queryParameter("pageToken"))
    }

    @Test fun differentPagesAreCachedSeparately() = runBlocking {
        val http = FakeHttp { trendingJson }; val r = repo(http)
        r.loadPage(FeedSource.Trending(null)); r.loadPage(FeedSource.Trending(null), "P2")
        assertEquals(2, http.urls.size)
    }

    @Test fun categoryIsSent() = runBlocking {
        val http = FakeHttp { trendingJson }
        repo(http).loadPage(FeedSource.Trending("10"))
        assertEquals("10", http.urls.single().queryParameter("videoCategoryId"))
    }

    @Test fun searchMakesTwoCallsAndKeepsOrder() = runBlocking {
        val http = FakeHttp { u ->
            if (u.encodedPath.endsWith("/search")) """{"nextPageToken":"S2","items":[{"id":{"videoId":"b"}},{"id":{"videoId":"a"}}]}"""
            else """{"items":[${video("a")},${video("b")}]}"""
        }
        val p = repo(http).loadPage(FeedSource.Search("q"))
        assertEquals(2, http.urls.size); assertEquals(listOf("b", "a"), p.videos.map { it.id }); assertEquals("S2", p.nextPageToken)
        assertEquals("b,a", http.urls[1].queryParameter("id"))
    }

    @Test fun searchWithNoResultsSkipsSecondCall() = runBlocking {
        val http = FakeHttp { """{"items":[]}""" }
        val p = repo(http).loadPage(FeedSource.Search("none"))
        assertTrue(p.videos.isEmpty()); assertEquals(1, http.urls.size)
    }

    @Test fun liveUsesEventTypeLive() = runBlocking {
        val http = FakeHttp { """{"items":[]}""" }
        repo(http).loadPage(FeedSource.Live)
        assertEquals("live", http.urls.single().queryParameter("eventType"))
    }

    @Test fun blankKeyThrowsWithoutAnyRequest() {
        val http = FakeHttp { trendingJson }
        assertThrows(MissingApiKeyException::class.java) { runBlocking { repo(http, key = " ").loadPage(FeedSource.Trending(null)) } }
        assertTrue(http.urls.isEmpty())
    }

    @Test fun failureIsNotCached() = runBlocking {
        var fail = true
        val http = FakeHttp { if (fail) throw java.io.IOException("x") else trendingJson }; val r = repo(http)
        runCatching { r.loadPage(FeedSource.Trending(null)) }
        fail = false
        assertEquals(2, r.loadPage(FeedSource.Trending(null)).videos.size)
    }
}
