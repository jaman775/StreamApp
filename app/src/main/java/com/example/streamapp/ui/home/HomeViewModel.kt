package com.example.streamapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.streamapp.applog.AppLog
import com.example.streamapp.applog.Level
import com.example.streamapp.applog.Logger
import com.example.streamapp.data.FeedRepository
import com.example.streamapp.data.FeedSource
import com.example.streamapp.data.Video
import com.example.streamapp.data.userMessage
import com.example.streamapp.di.AppGraph
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface HomeState {
    data object Loading : HomeState
    data class Feed(
        val videos: List<Video>,
        val nextPageToken: String?,
        val loadingMore: Boolean = false,
        val loadMoreFailed: Boolean = false,
    ) : HomeState
    data object Empty : HomeState
    data class Failed(val message: String) : HomeState
}

class HomeViewModel(
    private val repo: FeedRepository,
    private val log: Logger,
    initial: FeedSource = FeedSource.Trending(null),
) : ViewModel() {

    private val _state = MutableStateFlow<HomeState>(HomeState.Loading)
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private var source: FeedSource = initial
    private var job: Job? = null
    private var generation = 0

    init { load(force = false) }

    fun select(newSource: FeedSource) {
        if (newSource == source && _state.value !is HomeState.Failed) return
        source = newSource
        load(force = false)
    }

    fun refresh() = load(force = true)

    private fun load(force: Boolean) {
        job?.cancel() // coroutine cancel ⇒ OkHttp call cancel
        val gen = ++generation
        val cid = newCid()
        val src = source
        _state.value = HomeState.Loading
        job = viewModelScope.launch {
            try {
                val page = repo.loadPage(src, null, force, cid)
                if (gen != generation) return@launch // পুরনো রেজাল্ট নতুন UI-তে ঢুকবে না
                _state.value = if (page.videos.isEmpty()) HomeState.Empty
                else HomeState.Feed(page.videos, page.nextPageToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (gen != generation) return@launch
                log.log(Level.ERROR, "HomeFeed", "home load failed", mapOf("source" to src.toString()), e, cid)
                _state.value = HomeState.Failed(userMessage(e))
            }
        }
    }

    fun loadMore() {
        val cur = _state.value as? HomeState.Feed ?: return
        val token = cur.nextPageToken ?: return
        if (cur.loadingMore) return
        val gen = generation
        val cid = newCid()
        val src = source
        _state.value = cur.copy(loadingMore = true, loadMoreFailed = false)
        job = viewModelScope.launch {
            try {
                val page = repo.loadPage(src, token, false, cid)
                if (gen != generation) return@launch
                val now = _state.value as? HomeState.Feed ?: return@launch
                val seen = now.videos.mapTo(HashSet()) { it.id }
                _state.value = HomeState.Feed(now.videos + page.videos.filter { seen.add(it.id) }, page.nextPageToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (gen != generation) return@launch
                log.log(Level.ERROR, "HomeFeed", "home load-more failed", mapOf("source" to src.toString()), e, cid)
                (_state.value as? HomeState.Feed)?.let { _state.value = it.copy(loadingMore = false, loadMoreFailed = true) }
            }
        }
    }

    private fun newCid() = "home-" + UUID.randomUUID().toString().take(8)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(AppGraph.feedRepository, AppLogLogger) }
        }
    }
}

/** AppLog object-কে Logger ইন্টারফেসে মোড়ানো (টেস্টে নকল দেওয়া যায়)। */
object AppLogLogger : Logger {
    override fun log(
        level: Level, tag: String, message: String,
        fields: Map<String, String>, throwable: Throwable?, correlationId: String?,
    ) = AppLog.log(level, tag, message, fields, throwable, correlationId)
}
