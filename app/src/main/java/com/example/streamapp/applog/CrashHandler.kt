package com.example.streamapp.applog

import java.util.concurrent.atomic.AtomicBoolean

/**
 * ধরা-না-পড়া exception: FATAL হিসেবে লগ করে, writer থ্রেডকে ডিস্কে লেখা শেষ করতে (সর্বোচ্চ flushTimeoutMs)
 * অপেক্ষা করে, তারপর আগের হ্যান্ডলারকে (সিস্টেমের ক্র্যাশ ডায়ালগ ইত্যাদি) ডাকে।
 */
class CrashHandler(
    private val logger: Logger,
    private val flush: (timeoutMs: Long) -> Unit,
    private val previous: Thread.UncaughtExceptionHandler?,
    private val flushTimeoutMs: Long = 1500L,
) : Thread.UncaughtExceptionHandler {

    private val handling = AtomicBoolean(false)

    override fun uncaughtException(t: Thread, e: Throwable) {
        if (handling.compareAndSet(false, true)) {
            try {
                logger.log(
                    Level.FATAL, "Crash", "Uncaught exception in thread ${t.name}",
                    mapOf("thread" to t.name), e, null,
                )
                flush(flushTimeoutMs)
            } catch (_: Throwable) {
                // লগিং-এর ত্রুটিতে মূল ক্র্যাশ ঢাকা পড়বে না
            }
        }
        previous?.uncaughtException(t, e)
    }
}
