package com.example.streamapp.applog

/** লগ লেখার ইন্টারফেস। বাস্তবে LogSystem, টেস্টে নকল। */
interface Logger {
    fun log(
        level: Level,
        tag: String,
        message: String,
        fields: Map<String, String> = emptyMap(),
        throwable: Throwable? = null,
        correlationId: String? = null,
    )
}

object NoopLogger : Logger {
    override fun log(
        level: Level, tag: String, message: String, fields: Map<String, String>,
        throwable: Throwable?, correlationId: String?,
    ) = Unit
}
