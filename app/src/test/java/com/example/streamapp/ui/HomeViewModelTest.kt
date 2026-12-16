package com.example.streamapp.ui

import com.example.streamapp.applog.Level
import com.example.streamapp.applog.RecordingLogger
import com.example.streamapp.data.*
import com.example.streamapp.ui.home.HomeState
import com.example.streamapp.ui.home.HomeViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val log = RecordingLogger()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    private fun v(id: String) = Video(id, "t$id", "c", "", "", "", "")

    class FakeRepo(val handler: suspend (FeedSource, String?, Boolean) -> FeedPage) : FeedRepository {
        val calls = mutableListOf<Triple<FeedSource, String?, Boolean>>()
        override suspend fun loadPage(source: FeedSource, pageToken: String?, forceRefresh: Boolean, correlationId: String?): FeedPage {
            calls += Triple(source, pageToken, forceRefresh); return handler(source, pageToken, forceRefresh)
        }
    }

    @Test fun loadingThenFeed() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeRepo { _, _, _ -> FeedPage(listOf(v("a")), "N") }, log)
        assertEquals(HomeState.Loading, vm.state.value)
        advanceUntilIdle()
        val s = vm.state.value as HomeState.Feed
        assertEquals(listOf("a"), s.videos.map { it.id }); assertEquals("N", s.nextPageToken)
    }

    @Test fun emptyResultGivesEmptyState() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeRepo { _, _, _ -> FeedPage(emptyList(), null) }, log)
        advanceUntilIdle(); assertEquals(HomeState.Empty, vm.state.value)
    }

    @Test fun failureGivesFailedAndIsLoggedToAppLog() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeRepo { _, _, _ -> throw java.net.UnknownHostException("x") }, log)
        advanceUntilIdle()
        assertTrue(vm.state.value is HomeState.Failed)
        val r = log.records.single()
        assertEquals(Level.ERROR, r.level); assertEquals("HomeFeed", r.tag); assertNotNull(r.t); assertNotNull(r.cid)
    }

    @Test fun staleResultIsIgnoredWhenSourceChanges() = runTest(dispatcher) {
        val repo = FakeRepo { src, _, _ ->
            if (src is FeedSource.Live) withContext(NonCancellable) { delay(1000); FeedPage(listOf(v("old")), null) }
            else FeedPage(listOf(v("new")), null)
        }
        val vm = HomeViewModel(repo, log, initial = FeedSource.Live)
        advanceTimeBy(10)
        vm.select(FeedSource.Trending(null))
        advanceUntilIdle()
        assertEquals(listOf("new"), (vm.state.value as HomeState.Feed).videos.map { it.id })
    }

    @Test fun staleFailureIsNotShownOrLogged() = runTest(dispatcher) {
        val repo = FakeRepo { src, _, _ ->
            if (src is FeedSource.Live) withContext(NonCancellable) { delay(1000); throw java.io.IOException("late") }
            else FeedPage(listOf(v("new")), null)
        }
        val vm = HomeViewModel(repo, log, initial = FeedSource.Live)
        advanceTimeBy(10); vm.select(FeedSource.Trending(null)); advanceUntilIdle()
        assertTrue(vm.state.value is HomeState.Feed); assertTrue(log.records.isEmpty())
    }

    @Test fun loadMoreAppendsAndDeduplicates() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeRepo { _, t, _ -> if (t == null) FeedPage(listOf(v("a"), v("b")), "P2") else FeedPage(listOf(v("b"), v("c")), null) }, log)
        advanceUntilIdle(); vm.loadMore(); advanceUntilIdle()
        val s = vm.state.value as HomeState.Feed
        assertEquals(listOf("a", "b", "c"), s.videos.map { it.id }); assertNull(s.nextPageToken)
    }

    @Test fun loadMoreFailureKeepsListAndLogs() = runTest(dispatcher) {
        val vm = HomeViewModel(FakeRepo { _, t, _ -> if (t == null) FeedPage(listOf(v("a")), "P2") else throw java.io.IOException("x") }, log)
        advanceUntilIdle(); vm.loadMore(); advanceUntilIdle()
        val s = vm.state.value as HomeState.Feed
        assertEquals(1, s.videos.size); assertTrue(s.loadMoreFailed); assertFalse(s.loadingMore)
        assertEquals(1, log.records.size)
    }

    @Test fun loadMoreWithoutTokenDoesNothing() = runTest(dispatcher) {
        val repo = FakeRepo { _, _, _ -> FeedPage(listOf(v("a")), null) }
        val vm = HomeViewModel(repo, log); advanceUntilIdle(); vm.loadMore(); advanceUntilIdle()
        assertEquals(1, repo.calls.size)
    }

    @Test fun refreshForcesNetwork() = runTest(dispatcher) {
        val repo = FakeRepo { _, _, _ -> FeedPage(listOf(v("a")), null) }
        val vm = HomeViewModel(repo, log); advanceUntilIdle(); vm.refresh(); advanceUntilIdle()
        assertFalse(repo.calls[0].third); assertTrue(repo.calls[1].third)
    }

    @Test fun retryAfterFailureRecovers() = runTest(dispatcher) {
        var fail = true
        val vm = HomeViewModel(FakeRepo { _, _, _ -> if (fail) throw java.io.IOException("x") else FeedPage(listOf(v("a")), null) }, log)
        advanceUntilIdle(); fail = false; vm.refresh(); advanceUntilIdle()
        assertTrue(vm.state.value is HomeState.Feed)
    }
}
