package com.example.streamapp.applog

/**
 * শেষ ৩০ সেকেন্ডের ইভেন্ট মেমরিতে রাখে; সর্বোচ্চ ১০০০টি বা ২ MB (যেটা আগে পূর্ণ হয়)।
 * সীমা পেরোলে সবচেয়ে পুরনোগুলো আগে বাদ যায়।
 */
class RecentBuffer(
    private val clock: WallClock,
    private val windowMs: Long = 30_000L,
    private val maxEvents: Int = 1000,
    private val maxBytes: Long = 2L * 1024 * 1024,
) {
    private val deque = ArrayDeque<LogEvent>()
    private var bytes = 0L

    @Synchronized
    fun add(e: LogEvent) {
        deque.addLast(e)
        bytes += e.approxBytes
        evict()
    }

    @Synchronized
    fun snapshot(): List<LogEvent> {
        evict()
        return deque.toList()
    }

    @Synchronized
    fun totalBytes(): Long = bytes

    private fun evict() {
        val cutoff = clock.now() - windowMs
        while (deque.isNotEmpty() &&
            (deque.first().ts < cutoff || deque.size > maxEvents || bytes > maxBytes)
        ) {
            bytes -= deque.removeFirst().approxBytes
        }
    }
}
