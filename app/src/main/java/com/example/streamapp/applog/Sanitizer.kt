package com.example.streamapp.applog

import java.security.MessageDigest

/**
 * লগে ঢোকার আগে গোপন তথ্য সরায়:
 *  - কুকি/Authorization হেডার, টোকেন, API key, পাসওয়ার্ড → [REDACTED]
 *  - URL ও IP → লবণসহ SHA-256 হ্যাশ (একই URL সবসময় একই হ্যাশ, কিন্তু মূল URL ফেরানো যায় না)
 */
class Sanitizer(private val salt: String = "applog") {

    private val headerRe = Regex(
        """(?i)\b(cookie|set-cookie|authorization|proxy-authorization|x-goog-api-key|x-goog-visitor-id)\s*[:=]\s*[^\r\n]*""",
    )
    private val bearerRe = Regex("""(?i)\bbearer\s+[A-Za-z0-9._~+/=-]+""")
    private val jwtRe = Regex("""\beyJ[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]{5,}\.[A-Za-z0-9_-]*""")
    private val googleKeyRe = Regex("""\bAIza[0-9A-Za-z_-]{20,}""")
    private val paramRe = Regex(
        """(?i)\b(access_token|refresh_token|id_token|token|api[_-]?key|key|sapisid|apisid|sid|hsid|ssid|psid|sidcc|visitor_info1_live|password|passwd|pwd|secret)=([^&\s;,"']+)""",
    )
    private val urlRe = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val ipv4Re = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}(?::\d+)?\b""")
    private val ipv6Re = Regex("""\b(?:[0-9a-fA-F]{1,4}:){2,7}[0-9a-fA-F]{1,4}\b""")

    private val sensitiveKeyRe = Regex("""(?i)cookie|token|authorization|password|passwd|secret|api[_-]?key|sapisid|session""")

    fun sanitize(text: String): String {
        var s = text
        s = headerRe.replace(s) { "${it.groupValues[1]}: [REDACTED]" }
        s = bearerRe.replace(s, "Bearer [REDACTED]")
        s = jwtRe.replace(s, "[REDACTED]")
        s = googleKeyRe.replace(s, "[REDACTED]")
        s = paramRe.replace(s) { "${it.groupValues[1]}=[REDACTED]" }
        // গোপন তথ্য সরানোর পর URL হ্যাশ হয়, তাই টোকেন আলাদা হলেও একই URL-এর হ্যাশ এক থাকে
        s = urlRe.replace(s) { "url#" + hash(it.value) }
        s = ipv4Re.replace(s) { "ip#" + hash(it.value.substringBefore(':')) }
        s = ipv6Re.replace(s) { "ip#" + hash(it.value) }
        return s
    }

    fun sanitizeFields(fields: Map<String, String>): Map<String, String> {
        if (fields.isEmpty()) return fields
        val out = LinkedHashMap<String, String>(fields.size)
        for ((k, v) in fields) {
            out[k] = if (sensitiveKeyRe.containsMatchIn(k)) "[REDACTED]" else sanitize(v)
        }
        return out
    }

    private fun hash(s: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest((salt + s).toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}
