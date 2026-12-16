package com.example.streamapp.ui.watch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.streamapp.applog.Level
import com.example.streamapp.applog.Logger
import com.example.streamapp.data.VideoDetail
import com.example.streamapp.data.VideoPageRepository
import com.example.streamapp.data.userMessage
import com.example.streamapp.di.AppGraph
import com.example.streamapp.ui.home.AppLogLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

sealed interface VideoPageState {
    data object Loading : VideoPageState
    data class Ready(val detail: VideoDetail) : VideoPageState
    data class Failed(val message: String) : VideoPageState
}

class VideoPageViewModel(
    private val videoId: String,
    private val repo: VideoPageRepository,
    private val log: Logger,
    private val timeoutMs: Long = LOAD_TIMEOUT_MS,
) : ViewModel() {

    private val _state = MutableStateFlow<VideoPageState>(VideoPageState.Loading)
    val state: StateFlow<VideoPageState> = _state.asStateFlow()
    private var job: Job? = null

    init { load() }

    fun retry() = load()

    private fun load() {
        job?.cancel()
        val cid = "video-" + UUID.randomUUID().toString().take(8)
        _state.value = VideoPageState.Loading
        job = viewModelScope.launch {
            try {
                val d = withTimeout(timeoutMs) { repo.load(videoId, cid) }
                _state.value = VideoPageState.Ready(d)
            } catch (e: TimeoutCancellationException) {
                fail(e, cid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e, cid)
            }
        }
    }

    private fun fail(e: Exception, cid: String) {
        log.log(Level.ERROR, "VideoPage", "video page load failed", mapOf("videoId" to videoId), e, cid)
        _state.value = VideoPageState.Failed(userMessage(e))
    }

    companion object {
        const val LOAD_TIMEOUT_MS = 45_000L

        fun factory(videoId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { VideoPageViewModel(videoId, AppGraph.videoPageRepository, AppLogLogger) }
        }
    }
}
