package com.example.streamapp.net

import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

class OkHttpClientAdapterTest {
    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient
    private lateinit var http: OkHttpClientAdapter

    @Before fun setUp() {
        server = MockWebServer().also { it.start() }
        client = OkHttpClient.Builder().retryOnConnectionFailure(false).readTimeout(10, TimeUnit.SECONDS).build()
        http = OkHttpClientAdapter(client, retryDelayMs = 0)
    }

    @After fun tearDown() { server.shutdown() }

    private fun url() = server.url("/x")

    @Test fun returnsBodyOnSuccess() = runBlocking {
        server.enqueue(MockResponse().setBody("hello"))
        assertEquals("hello", http.get(url(), "c"))
    }

    @Test fun retriesOnceOnNetworkError() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setBody("ok"))
        assertEquals("ok", http.get(url(), null))
        assertEquals(2, server.requestCount)
    }

    @Test fun givesUpAfterSecondNetworkError() {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setBody("never"))
        assertThrows(IOException::class.java) { runBlocking { http.get(url(), null) } }
        assertEquals(2, server.requestCount)
    }

    @Test fun doesNotRetryOnServerError() {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setBody("never"))
        val e = assertThrows(HttpStatusException::class.java) { runBlocking { http.get(url(), null) } }
        assertEquals(503, e.code); assertEquals(1, server.requestCount)
    }

    @Test fun usesApiErrorMessage() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"message":"quotaExceeded"}}"""))
        val e = assertThrows(HttpStatusException::class.java) { runBlocking { http.get(url(), null) } }
        assertEquals("quotaExceeded", e.message)
    }

    @Test fun coroutineCancelCancelsHttpCall() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val job = launch(Dispatchers.Default) { http.get(url(), null) }
        server.takeRequest(5, TimeUnit.SECONDS)!!
        job.cancelAndJoin()
        var waited = 0
        while (client.dispatcher.runningCallsCount() > 0 && waited < 2000) { delay(20); waited += 20 }
        assertEquals(0, client.dispatcher.runningCallsCount())
    }

    @Test fun retryDelayIs250ms() = assertEquals(250L, OkHttpClientAdapter.RETRY_DELAY_MS)
}
