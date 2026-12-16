package com.example.streamapp.applog

/**
 * বারবার আসা একই ত্রুটি (একই level + tag + পরিষ্কার-করা বার্তা + exception) একত্র করে।
 * প্রথমটা সাথে সাথে লেখা হয়; সময়-জানালার (windowMs) মধ্যে পরেরগুলো শুধু গোনা হয়,
 * জানালা শেষে "আরও N বার" এই মর্মে একটা সারাংশ ইভেন্ট দেয়।
 */
class RepeatAggregator(
    private val nextId: () -> Long,
    private val windowMs: Long = 10_000L,
) {
    private class State(val first: LogEvent, var count: Int, var lastTs: Long)

    private val states = HashMap<String, State>()

    private fun key(e: LogEvent) = "${e.level}|${e.tag}|${e.message}|${e.exception?.lineSequence()?.firstOrNull().orEmpty()}"

    /** true হলে ইভেন্টটা আগের একটার পুনরাবৃত্তি, লিখো না (গোনা হয়ে গেছে)। */
    @Synchronized
    fun shouldSuppress(e: LogEvent): Boolean {
        val k = key(e)
        val st = states[k]
        if (st != null && e.ts - st.first.ts <= windowMs) {
            st.count++
            st.lastTs = e.ts
            return true
        }
        states[k] = State(e, 1, e.ts)
        return false
    }

    /** জানালা পেরোনো গ্রুপগুলোর সারাংশ (যেগুলোর একাধিক ঘটনা ছিল) ফেরত দেয় ও সরিয়ে ফেলে। */
    @Synchronized
    fun drainExpired(now: Long): List<LogEvent> {
        val out = mutableListOf<LogEvent>()
        val it = states.entries.iterator()
        while (it.hasNext()) {
            val st = it.next().value
            if (now - st.first.ts > windowMs) {
                if (st.count > 1) out += summary(st)
                it.remove()
            }
        }
        return out
    }

    @Synchronized
    fun drainAll(): List<LogEvent> {
        val out = states.values.filter { it.count > 1 }.map { summary(it) }
        states.clear()
        return out
    }

    private fun summary(st: State): LogEvent {
        val more = st.count - 1
        return LogEvent(
            id = nextId(),
            ts = st.lastTs,
            level = st.first.level,
            tag = st.first.tag,
            message = "repeated $more more times in ${st.lastTs - st.first.ts}ms: ${st.first.message}",
            fields = st.first.fields + ("repeats" to more.toString()),
            correlationId = st.first.correlationId,
            kind = Kind.REPEAT,
        )
    }
}
