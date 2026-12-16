package com.example.streamapp.ui

import com.example.streamapp.applog.Level
import com.example.streamapp.applog.RecordingLogger
import com.example.streamapp.data.*
import com.example.streamapp.ui.watch.VideoPageState
import com.example.streamapp.ui.watch.VideoPageViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VideoPageViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val log = RecordingLogger()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private val detail = VideoDetail(Video("vid", "t", "c", "", "", "", ""), "d", "1", "2", "Jan 1, 2026")

    private class Repo(val h: suspend (String) -> VideoDetail) : VideoPageRepository {
        var calls = 0
        override suspend fun load(videoId: String, correlationId: String?): VideoDetail { calls++; return h(videoId) }
    }

    @Test fun loadingThenReady() = runTest(dispatcher) {
        val vm = VideoPageViewModel("vid", Repo { detail }, log)
        assertEquals(VideoPageState.Loading, vm.state.value); advanceUntilIdle()
        assertEquals(VideoPageState.Ready(detail), vm.state.value)
    }

    @Test fun failureIsLoggedWithVideoId() = runTest(dispatcher) {
        val vm = VideoPageViewModel("vid", Repo { throw java.io.IOException("boom") }, log)
        advanceUntilIdle()
        assertTrue(vm.state.value is VideoPageState.Failed)
        val r = log.records.single()
        assertEquals(Level.ERROR, r.level); assertEquals("VideoPage", r.tag); assertEquals("vid", r.fields["videoId"])
    }

    @Test fun timeoutIs45SecondsAndIsLogged() = runTest(dispatcher) {
        assertEquals(45_000L, VideoPageViewModel.LOAD_TIMEOUT_MS)
        val vm = VideoPageViewModel("vid", Repo { delay(Long.MAX_VALUE); detail }, log)
        advanceTimeBy(44_000); runCurrent()
        assertEquals(VideoPageState.Loading, vm.state.value)
        advanceTimeBy(2_000); runCurrent()
        assertTrue(vm.state.value is VideoPageState.Failed)
        assertEquals(1, log.records.size)
    }

    @Test fun retryReloads() = runTest(dispatcher) {
        var fail = true
        val repo = Repo { if (fail) throw java.io.IOException("x") else detail }
        val vm = VideoPageViewModel("vid", repo, log)
        advanceUntilIdle(); fail = false; vm.retry(); advanceUntilIdle()
        assertTrue(vm.state.value is VideoPageState.Ready); assertEquals(2, repo.calls)
    }

    @Test fun missingKeyShowsFriendlyMessage() = runTest(dispatcher) {
        val vm = VideoPageViewModel("vid", Repo { throw MissingApiKeyException() }, log)
        advanceUntilIdle()
        assertTrue((vm.state.value as VideoPageState.Failed).message.contains("API key"))
    }
}
