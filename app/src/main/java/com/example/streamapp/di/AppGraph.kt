package com.example.streamapp.di

import com.example.streamapp.BuildConfig
import com.example.streamapp.data.FeedRepository
import com.example.streamapp.data.VideoPageRepository
import com.example.streamapp.data.YouTubeFeedRepository
import com.example.streamapp.data.YouTubeVideoPageRepository
import com.example.streamapp.net.HttpClient
import com.example.streamapp.net.OkHttpClientAdapter
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** হাতে-বোনা ছোট DI: একটাই OkHttpClient, একটাই cache-সহ repository। */
object AppGraph {
    const val REGION = "BD"
    val apiKey: String get() = BuildConfig.YT_API_KEY

    private val okHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .retryOnConnectionFailure(false) // retry আমাদের adapter করে (একবার, ২৫০ms পরে)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val http: HttpClient by lazy { OkHttpClientAdapter(okHttp) }
    val feedRepository: FeedRepository by lazy { YouTubeFeedRepository(http, apiKey, region = REGION) }
    val videoPageRepository: VideoPageRepository by lazy { YouTubeVideoPageRepository(http, apiKey) }
}
