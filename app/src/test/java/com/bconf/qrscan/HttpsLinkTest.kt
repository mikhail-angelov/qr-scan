package com.bconf.qrscan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HttpsLinkTest {
    @Test
    fun normalizesOnlySchemeAndHost() {
        val suffix = ":443/A%2fb?Key=%2B#Part"
        val result = ScanState.Result("HtTpS://ExAmPlE.org$suffix")
        assertEquals("example.org", result.link?.host)
        assertEquals("https://example.org$suffix", result.link?.address)
        assertEquals("HtTpS://ExAmPlE.org$suffix", result.text)
        assertEquals("https://example.org", HttpsLink.parse("HTTPS://Example.org")?.address)
    }

    @Test
    fun ambiguousAndNonHttpsInputsRemainText() {
        listOf(
            "http://example.org", "javascript:alert(1)", "https://example.org:8080",
            "https://example.org@evil.com", "https://a%40b.org", "https://evil.com\\@example.org",
            " https://example.org", "https://example.org/a b", "https://example.org/\u202e",
            "https://127.0.0.1", "https://localhost", "https://example.org/%",
        ).forEach { assertNull(it, HttpsLink.parse(it)) }
    }
}
