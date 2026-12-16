package com.example.streamapp.applog

import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

class LogWriterTest {
    @get:Rule val tmp = TemporaryFolder()
    private val clock = FakeClock()
    private val queue = LogQueue()
    private var writer: LogWriter? = null

    @After fun tearDown() { writer?.stop() }

    private fun dir() = File(tmp.root, "applog")
    private fun lines() = dir().listFiles()!!.sortedBy { it.name }.flatMap { it.readLines() }.filter { it.isNotBlank() }

    @Test fun writesJsonlLinesToDatedFile() {
        writer = LogWriter(dir(), queue, clock, RetentionPolicy()).also { it.start() }
        queue.offer(LogQueue.HIGH, """{"a":1}""")
        queue.offer(LogQueue.NORMAL, """{"b":2}""")
        assertTrue(writer!!.flushBlocking(3000))
        assertEquals(listOf("""{"a":1}""", """{"b":2}"""), lines())
        assertTrue(dir().listFiles()!!.single().name.matches(Regex("applog-\\d{8}\\.jsonl")))
    }

    @Test fun allDiskIoHappensOnWriterThreadOnly() {
        val threads = CopyOnWriteArrayList<String>()
        val sink = object : LineSink {
            override var length = 0L
            override fun append(line: String) { threads += Thread.currentThread().name; length += line.length }
            override fun flush() { threads += Thread.currentThread().name }
            override fun close() {}
        }
        writer = LogWriter(dir(), queue, clock, RetentionPolicy(), openSink = { sink }).also { it.start() }
        val mainName = Thread.currentThread().name
        queue.offer(LogQueue.HIGH, "x")
        assertTrue(writer!!.flushBlocking(3000))
        assertTrue(threads.isNotEmpty())
        assertTrue(threads.all { it == LogWriter.THREAD_NAME }); assertFalse(threads.contains(mainName))
    }

    @Test fun rollsToNewFileWhenTooBig() {
        writer = LogWriter(dir(), queue, clock, RetentionPolicy(), maxFileBytes = 50).also { it.start() }
        repeat(5) { queue.offer(LogQueue.NORMAL, "x".repeat(40)) }
        assertTrue(writer!!.flushBlocking(3000))
        assertTrue(dir().listFiles()!!.size > 1)
        assertEquals(5, lines().size)
    }

    @Test fun rollsWhenDayChanges() {
        writer = LogWriter(dir(), queue, clock, RetentionPolicy()).also { it.start() }
        queue.offer(LogQueue.HIGH, "one"); assertTrue(writer!!.flushBlocking(3000))
        clock.advance(24L * 3600 * 1000)
        queue.offer(LogQueue.HIGH, "two"); assertTrue(writer!!.flushBlocking(3000))
        assertEquals(2, dir().listFiles()!!.size)
    }

    @Test fun writesDropNoticeWhenQueueOverflowed() {
        val q = LogQueue(capacity = 1)
        q.offer(LogQueue.NORMAL, "keep"); q.offer(LogQueue.NORMAL, "lost1"); q.offer(LogQueue.NORMAL, "lost2")
        writer = LogWriter(dir(), q, clock, RetentionPolicy()).also { it.start() }
        q.offerFlush(java.util.concurrent.CountDownLatch(1))
        assertTrue(writer!!.flushBlocking(3000))
        assertTrue(lines().any { it.contains("\"kind\":\"drop\"") && it.contains("dropped 2") })
    }

    @Test fun diskErrorDoesNotKillWriter() {
        var fail = true
        val sink = object : LineSink {
            override var length = 0L
            override fun append(line: String) { if (fail) { fail = false; throw java.io.IOException("disk") } }
            override fun flush() {}
            override fun close() {}
        }
        writer = LogWriter(dir(), queue, clock, RetentionPolicy(), openSink = { sink }).also { it.start() }
        queue.offer(LogQueue.NORMAL, "a"); queue.offer(LogQueue.NORMAL, "b")
        assertTrue(writer!!.flushBlocking(3000))
        assertEquals(1, writer!!.writeErrors)
    }

    @Test fun flushBlockingReturnsFalseWhenNotStarted() {
        assertFalse(LogWriter(dir(), queue, clock, RetentionPolicy()).flushBlocking(10))
    }
}
