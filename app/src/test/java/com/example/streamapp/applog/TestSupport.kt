package com.example.streamapp.applog

import java.util.concurrent.CopyOnWriteArrayList

class FakeClock(var t: Long = 1_700_000_000_000L) : WallClock {
    override fun now() = t
    fun advance(ms: Long) { t += ms }
}

class RecordingLogger : Logger {
    data class Rec(val level: Level, val tag: String, val message: String, val fields: Map<String, String>, val t: Throwable?, val cid: String?)
    val records = CopyOnWriteArrayList<Rec>()
    override fun log(level: Level, tag: String, message: String, fields: Map<String, String>, throwable: Throwable?, correlationId: String?) {
        records += Rec(level, tag, message, fields, throwable, correlationId)
    }
}
