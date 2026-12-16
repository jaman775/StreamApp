package com.example.streamapp.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlPolicyTest {
    @Test fun allowsYouTubeAndGoogleSignIn() {
        assertTrue(UrlPolicy.isInApp("https", "m.youtube.com"))
        assertTrue(UrlPolicy.isInApp("https", "accounts.google.com"))
    }

    @Test fun rejectsLookalikesAndPlainHttp() {
        assertFalse(UrlPolicy.isInApp("https", "evilyoutube.com"))
        assertFalse(UrlPolicy.isInApp("https", "youtube.com.example.org"))
        assertFalse(UrlPolicy.isInApp("http", "youtube.com"))
    }
}
