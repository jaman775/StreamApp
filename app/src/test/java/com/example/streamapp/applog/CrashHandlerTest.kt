package com.example.streamapp.applog

import org.junit.Assert.*
import org.junit.Test

class CrashHandlerTest {
    @Test fun logsFatalFlushesThenChainsToPrevious() {
        val log = RecordingLogger(); val order = mutableListOf<String>()
        val prev = Thread.UncaughtExceptionHandler { _, _ -> order += "prev" }
        val h = CrashHandler(log, { order += "flush" }, prev)
        h.uncaughtException(Thread.currentThread(), IllegalStateException("bad"))
        assertEquals(Level.FATAL, log.records.single().level)
        assertEquals("Crash", log.records.single().tag)
        assertEquals(listOf("flush", "prev"), order)
    }

    @Test fun loggerFailureDoesNotHidePreviousHandler() {
        var called = false
        val bad = object : Logger {
            override fun log(level: Level, tag: String, message: String, fields: Map<String, String>, throwable: Throwable?, correlationId: String?) = throw RuntimeException("log broke")
        }
        CrashHandler(bad, {}, { _, _ -> called = true }).uncaughtException(Thread.currentThread(), RuntimeException())
        assertTrue(called)
    }

    @Test fun recursiveCrashDoesNotLogTwice() {
        val log = RecordingLogger()
        val h = CrashHandler(log, {}, null)
        h.uncaughtException(Thread.currentThread(), RuntimeException("1"))
        h.uncaughtException(Thread.currentThread(), RuntimeException("2"))
        assertEquals(1, log.records.size)
    }

    @Test fun passesFlushTimeout() {
        var t = 0L
        CrashHandler(NoopLogger, { t = it }, null, flushTimeoutMs = 777).uncaughtException(Thread.currentThread(), RuntimeException())
        assertEquals(777L, t)
    }
}
