package com.example.streamapp.applog

enum class Level(val code: String) { DEBUG("D"), INFO("I"), WARN("W"), ERROR("E"), FATAL("F") }

/** EVENT = সরাসরি ঘটনা, CONTEXT = ত্রুটির আগের সম্পর্কিত ঘটনা, REPEAT = বারবার আসা ত্রুটির সারাংশ, EXIT = আগের প্রসেস বন্ধের কারণ */
enum class Kind(val code: String) { EVENT("event"), CONTEXT("context"), REPEAT("repeat"), EXIT("exit") }

data class LogEvent(
    val id: Long,
    val ts: Long,
    val level: Level,
    val tag: String,
    val message: String,
    val fields: Map<String, String> = emptyMap(),
    val exception: String? = null,
    val correlationId: String? = null,
    val kind: Kind = Kind.EVENT,
) {
    /** ডিস্কে লেখার জন্য queue-তে দেওয়া হয়েছে কি না (দ্বিতীয়বার লেখা এড়াতে)। */
    @Volatile
    var persisted: Boolean = false

    /** একটা JSONL লাইন (শেষে নতুন লাইন ছাড়া)। */
    val line: String by lazy(LazyThreadSafetyMode.PUBLICATION) { buildLine() }

    val approxBytes: Int get() = line.length + 1

    private fun buildLine(): String {
        val sb = StringBuilder(192)
        sb.append("{\"ts\":").append(ts)
        sb.append(",\"id\":").append(id)
        sb.append(",\"lvl\":").append(JsonEscape.quote(level.code))
        sb.append(",\"kind\":").append(JsonEscape.quote(kind.code))
        sb.append(",\"tag\":").append(JsonEscape.quote(tag))
        sb.append(",\"msg\":").append(JsonEscape.quote(message))
        if (correlationId != null) sb.append(",\"cid\":").append(JsonEscape.quote(correlationId))
        if (fields.isNotEmpty()) {
            sb.append(",\"fields\":{")
            var first = true
            for ((k, v) in fields) {
                if (!first) sb.append(',')
                first = false
                sb.append(JsonEscape.quote(k)).append(':').append(JsonEscape.quote(v))
            }
            sb.append('}')
        }
        if (exception != null) sb.append(",\"exc\":").append(JsonEscape.quote(exception))
        sb.append('}')
        return sb.toString()
    }
}
