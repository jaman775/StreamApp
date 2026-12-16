package com.example.streamapp.applog

import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * queue থেকে লাইন নিয়ে JSONL ফাইলে লেখার একমাত্র থ্রেড ("applog-writer")।
 * ফাইল: applog-YYYYMMDD.jsonl (UTC তারিখ); একটা ফাইল maxFileBytes ছাড়ালে applog-YYYYMMDD-N.jsonl।
 * ফাইল বদলের সময় (এবং কয়েক ঘণ্টা পরপর) retention প্রয়োগ হয়।
 * ডিস্ক-ত্রুটিতে লাইন বাদ যায়, থ্রেড থামে না।
 */
class LogWriter(
    private val dir: File,
    private val queue: LogQueue,
    private val clock: WallClock,
    private val retention: RetentionPolicy,
    private val onIdle: () -> Unit = {},
    private val maxFileBytes: Long = 4L * 1024 * 1024,
    private val openSink: (File) -> LineSink = { FileSink(it) },
) {
    private val dayFmt = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    @Volatile private var running = false
    private var thread: Thread? = null

    // শুধু writer থ্রেড এগুলো ছোঁয়
    private var sink: LineSink? = null
    private var currentDay = ""
    private var part = 0
    private var lastRetentionAt = 0L

    @Volatile var writeErrors = 0
        private set

    @Synchronized
    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, THREAD_NAME).apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.interrupt()
        thread?.join(2000)
        thread = null
    }

    /** queue-র সব বর্তমান লাইন ডিস্কে লেখা হওয়া পর্যন্ত অপেক্ষা (কলার ডিস্কে লেখে না, শুধু অপেক্ষা করে)। */
    fun flushBlocking(timeoutMs: Long): Boolean {
        if (!running) return false
        val latch = CountDownLatch(1)
        queue.offerFlush(latch)
        return latch.await(timeoutMs, TimeUnit.MILLISECONDS)
    }

    private fun loop() {
        dir.mkdirs()
        runCatching { retention.apply(dir, clock.now(), null) }
        lastRetentionAt = clock.now()
        try {
            while (running) {
                val item = queue.poll(IDLE_POLL_MS)
                if (item == null) {
                    runCatching { sink?.flush() }
                    runCatching { onIdle() }
                    maybeRetention()
                    continue
                }
                if (item.flush != null) {
                    runCatching { sink?.flush() }
                    item.flush.countDown()
                    continue
                }
                writeDroppedNotice()
                write(item.line!!)
                if (item.priority == LogQueue.HIGH) runCatching { sink?.flush() } // ত্রুটি সাথে সাথে ডিস্কে
            }
        } catch (_: InterruptedException) {
            // বন্ধ হচ্ছে
        } finally {
            runCatching { sink?.flush() }
            runCatching { sink?.close() }
        }
    }

    private fun writeDroppedNotice() {
        val dropped = queue.takeDropped()
        if (dropped > 0) {
            write("""{"ts":${clock.now()},"lvl":"W","kind":"drop","tag":"AppLog","msg":"queue full, dropped $dropped lines"}""")
        }
    }

    private fun write(line: String) {
        val day = dayFmt.format(Date(clock.now()))
        val s = sink
        if (s == null || day != currentDay || s.length > maxFileBytes) roll(day)
        try {
            sink?.append(line)
        } catch (e: IOException) {
            writeErrors++
        }
    }

    private fun roll(day: String) {
        runCatching { sink?.close() }
        part = if (day == currentDay) part + 1 else 0
        currentDay = day
        val file = File(dir, if (part == 0) "applog-$day.jsonl" else "applog-$day-$part.jsonl")
        sink = try {
            openSink(file)
        } catch (e: IOException) {
            writeErrors++
            null
        }
        runCatching { retention.apply(dir, clock.now(), file) }
        lastRetentionAt = clock.now()
    }

    private fun maybeRetention() {
        val now = clock.now()
        if (now - lastRetentionAt > RETENTION_EVERY_MS) {
            runCatching { retention.apply(dir, now, null) }
            lastRetentionAt = now
        }
    }

    companion object {
        const val THREAD_NAME = "applog-writer"
        private const val IDLE_POLL_MS = 1000L
        private const val RETENTION_EVERY_MS = 6L * 60 * 60 * 1000
    }
}
