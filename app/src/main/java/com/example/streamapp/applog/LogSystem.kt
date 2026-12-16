package com.example.streamapp.applog

import java.io.File

/** queue + recorder + writer একসাথে। AppLog.init() এটা বানায়। */
class LogSystem(
    dir: File,
    clock: WallClock = SystemWallClock,
    sanitizer: Sanitizer = Sanitizer(),
    retention: RetentionPolicy = RetentionPolicy(),
) : Logger {
    val queue = LogQueue()
    val recorder = EventRecorder(clock, sanitizer, queue)
    val writer = LogWriter(dir, queue, clock, retention, onIdle = { recorder.drainRepeats() })

    fun start() = writer.start()

    override fun log(
        level: Level, tag: String, message: String, fields: Map<String, String>,
        throwable: Throwable?, correlationId: String?,
    ) = recorder.log(level, tag, message, fields, throwable, correlationId)

    fun flushBlocking(timeoutMs: Long): Boolean {
        recorder.drainAllRepeats()
        return writer.flushBlocking(timeoutMs)
    }
}
