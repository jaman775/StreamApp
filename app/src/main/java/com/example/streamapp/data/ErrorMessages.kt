package com.example.streamapp.data

import com.example.streamapp.net.HttpStatusException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.UnknownHostException

class MissingApiKeyException :
    IllegalStateException("YouTube API key সেট করা নেই। README-র \"API key\" অংশ দেখুন।")

/** ব্যবহারকারীকে দেখানোর জন্য সংক্ষিপ্ত বার্তা (বিস্তারিত AppLog-এ যায়)। */
fun userMessage(e: Throwable): String = when (e) {
    is MissingApiKeyException -> e.message ?: "API key নেই"
    is TimeoutCancellationException -> "সময় শেষ হয়ে গেছে, আবার চেষ্টা করুন"
    is HttpStatusException -> when (e.code) {
        403 -> "YouTube API অনুমতি/কোটা সমস্যা (${e.message})"
        400 -> "অনুরোধ সঠিক নয় (${e.message})"
        404 -> "পাওয়া যায়নি"
        else -> "সার্ভার সমস্যা (HTTP ${e.code})"
    }
    is UnknownHostException -> "ইন্টারনেট সংযোগ নেই"
    is IOException -> "নেটওয়ার্ক সমস্যা, আবার চেষ্টা করুন"
    else -> e.message ?: "কিছু একটা ভুল হয়েছে"
}
