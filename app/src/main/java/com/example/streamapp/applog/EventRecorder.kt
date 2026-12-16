package com.example.streamapp.applog

import java.util.concurrent.atomic.AtomicLong

/**
 * event → recorder → queue। কলার থ্রেডে শুধু মেমরির কাজ (পরিষ্কার করা, buffer, queue-তে রাখা); ডিস্কে লেখা হয় না।
 *
 * নিয়ম:
 *  - সব ইভেন্ট শেষ ৩০ সেকেন্ডের buffer-এ থাকে।
 *  - DEBUG/INFO শুধু buffer-এ (ডিস্কে যায় না, যদি না কোনো ত্রুটির প্রসঙ্গ হয়)।
 *  - WARN সাধারণ অগ্রাধিকারে ডিস্কে যায়।
 *  - ERROR/FATAL উচ্চ অগ্রাধিকারে যায়, সঙ্গে buffer-এর সম্পর্কিত (একই correlationId বা একই tag) আগের ইভেন্ট
 *    CONTEXT হিসেবে আগে লেখা হয় (একবারের বেশি নয়)।
 *  - একই ত্রুটি বারবার এলে একত্র হয় (RepeatAggregator)।
 */
class EventRecorder(
    private val clock: WallClock,
    private val sanitizer: Sanitizer,
    private val queue: LogQueue,
    private val buffer: RecentBuffer = RecentBuffer(clock),
) : Logger {

    private val ids = AtomicLong()
    private val aggregator = RepeatAggregator(nextId = { ids.incrementAndGet() })
    private val lock = Any()

    override fun log(
        level: Level,
        tag: String,
        message: String,
        fields: Map<String, String>,
        throwable: Throwable?,
        correlationId: String?,
    ) {
        val e = LogEvent(
            id = ids.incrementAndGet(),
            ts = clock.now(),
            level = level,
            tag = tag,
            message = sanitizer.sanitize(message),
            fields = sanitizer.sanitizeFields(fields),
            exception = throwable?.let { sanitizer.sanitize(summarize(it)) },
            correlationId = correlationId,
        )
        synchronized(lock) {
            buffer.add(e)
            if (level < Level.WARN) return
            flushExpiredRepeats(e.ts)
            if (aggregator.shouldSuppress(e)) return
            if (level >= Level.ERROR) {
                for (ctx in buffer.snapshot()) {
                    if (ctx.id != e.id && !ctx.persisted && isRelated(ctx, e)) {
                        ctx.persisted = true
                        queue.offer(LogQueue.HIGH, ctx.copy(kind = Kind.CONTEXT).line)
                    }
                }
                e.persisted = true
                queue.offer(LogQueue.HIGH, e.line)
            } else {
                e.persisted = true
                queue.offer(LogQueue.NORMAL, e.line)
            }
        }
    }

    /** writer থ্রেড অলস থাকলে ডাকে: জানালা-শেষ হওয়া পুনরাবৃত্তির সারাংশ queue-তে দেয়। */
    fun drainRepeats() {
        synchronized(lock) { flushExpiredRepeats(clock.now()) }
    }

    /** বন্ধ করার আগে সব বাকি সারাংশ দেয়। */
    fun drainAllRepeats() {
        synchronized(lock) { aggregator.drainAll().forEach { queue.offer(LogQueue.NORMAL, it.line) } }
    }

    /** buffer-এর বর্তমান ছবি (ডিবাগ/টেস্টের জন্য)। */
    fun recent(): List<LogEvent> = buffer.snapshot()

    private fun flushExpiredRepeats(now: Long) {
        aggregator.drainExpired(now).forEach { queue.offer(LogQueue.NORMAL, it.line) }
    }

    private fun isRelated(candidate: LogEvent, error: LogEvent): Boolean =
        (error.correlationId != null && candidate.correlationId == error.correlationId) ||
            candidate.tag == error.tag

    companion object {
        internal fun summarize(t: Throwable, maxFrames: Int = 8): String {
            val sb = StringBuilder()
            sb.append(t.javaClass.name)
            t.message?.let { sb.append(": ").append(it) }
            t.stackTrace.take(maxFrames).forEach { sb.append("\n  at ").append(it) }
            val cause = t.cause
            if (cause != null && cause !== t) {
                sb.append("\nCaused by: ").append(cause.javaClass.name)
                cause.message?.let { sb.append(": ").append(it) }
                cause.stackTrace.take(3).forEach { sb.append("\n  at ").append(it) }
            }
            return sb.toString()
        }
    }
}
