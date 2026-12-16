package com.example.streamapp.applog

import org.junit.Assert.*
import org.junit.Test

class SanitizerTest {
    private val s = Sanitizer("salt")

    @Test fun cookieAndAuthorizationHeadersAreRedacted() {
        val out = s.sanitize("Cookie: SID=abc123; HSID=zzz\nAuthorization: Bearer secret.token.value")
        assertFalse(out.contains("abc123")); assertFalse(out.contains("secret.token.value"))
        assertTrue(out.contains("[REDACTED]"))
    }

    @Test fun tokenAndKeyParamsAreRedacted() {
        val out = s.sanitize("failed key=AIzaSyA1234567890123456789012 token=xyz")
        assertFalse(out.contains("AIza")); assertFalse(out.contains("xyz"))
    }

    @Test fun urlsAreHashedAndStable() {
        val a = s.sanitize("GET https://www.googleapis.com/youtube/v3/videos?id=1&key=SECRETKEY1")
        val b = s.sanitize("GET https://www.googleapis.com/youtube/v3/videos?id=1&key=SECRETKEY1")
        assertEquals(a, b)
        assertTrue(a.contains("url#")); assertFalse(a.contains("googleapis")); assertFalse(a.contains("SECRETKEY1"))
    }

    @Test fun differentUrlsGiveDifferentHashes() {
        assertNotEquals(s.sanitize("https://a.example/x"), s.sanitize("https://a.example/y"))
    }

    @Test fun ipv4AndIpv6AreHashed() {
        val out = s.sanitize("peer 192.168.1.20:443 and 2001:db8:0:0:1:2:3:4")
        assertFalse(out.contains("192.168")); assertFalse(out.contains("2001:db8"))
        assertEquals(2, Regex("ip#").findAll(out).count())
    }

    @Test fun saltChangesHash() {
        assertNotEquals(Sanitizer("a").sanitize("https://x.example/1"), Sanitizer("b").sanitize("https://x.example/1"))
    }

    @Test fun sensitiveFieldKeysAreRedacted() {
        val out = s.sanitizeFields(mapOf("authToken" to "abc", "videoId" to "dQw4w9WgXcQ"))
        assertEquals("[REDACTED]", out["authToken"]); assertEquals("dQw4w9WgXcQ", out["videoId"])
    }

    @Test fun plainTextIsUntouched() = assertEquals("home load failed", s.sanitize("home load failed"))
}
