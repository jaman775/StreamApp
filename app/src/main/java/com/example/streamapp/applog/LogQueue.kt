package com.example.streamapp.applog

import java.util.concurrent.CountDownLatch
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * recorder → writer থ্রেডের মাঝের queue। কলার কখনো ব্লক হয় না (offer সবসময় সাথে সাথে ফেরে)।
 * অগ্রাধিকার: HIGH (ত্রুটি ও তার প্রসঙ্গ) আগে, তারপর NORMAL; একই অগ্রাধিকারে আগে-এলে-আগে।
 * ভরে গেলে NORMAL ফেলে দেওয়া হয় (গণনা থাকে), HIGH সবসময় নেওয়া হয়।
 */
class LogQueue(private val capacity: Int = 5000) {

    class Item(val priority: Int, val seq: Long, val line: String?, val flush: CountDownLatch?)

    private val queue = PriorityBlockingQueue<Item>(64, compareBy<Item>({ it.priority }, { it.seq }))
    private val seq = AtomicLong()
    private val droppedCount = AtomicLong()

    fun offer(priority: Int, line: String): Boolean {
        if (priority != HIGH && queue.size >= capacity) {
            droppedCount.incrementAndGet()
            return false
        }
        queue.put(Item(priority, seq.incrementAndGet(), line, null))
        return true
    }

    /** সব বর্তমান লাইন লেখা হয়ে গেলে latch ছাড়বে। */
    fun offerFlush(latch: CountDownLatch) {
        queue.put(Item(FLUSH, seq.incrementAndGet(), null, latch))
    }

    fun poll(timeoutMs: Long): Item? = queue.poll(timeoutMs, TimeUnit.MILLISECONDS)

    fun size(): Int = queue.size

    /** এ পর্যন্ত ফেলে দেওয়া লাইনের সংখ্যা নিয়ে শূন্য করে। */
    fun takeDropped(): Long = droppedCount.getAndSet(0)

    fun dropped(): Long = droppedCount.get()

    companion object {
        const val HIGH = 0
        const val NORMAL = 1
        const val FLUSH = 9
    }
}
