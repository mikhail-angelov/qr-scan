package com.bconf.qrscan

import java.net.URI
import java.net.URISyntaxException

class HttpsLink private constructor(val host: String, val address: String) {
    companion object {
        fun parse(text: String): HttpsLink? {
            if (!text.startsWith("https://", ignoreCase = true) || text.any { it !in '!'..'~' }) return null
            val uri = try {
                URI(text)
            } catch (_: URISyntaxException) {
                return null
            }
            val host = uri.host ?: return null
            // Require a literal DNS authority without credentials, escapes or a custom port.
            if (uri.rawAuthority != host && uri.rawAuthority != "$host:443") return null
            if ('.' !in host || host.substringAfterLast('.').firstOrNull()?.isLetter() != true) return null
            val domain = host.lowercase()
            val suffix = text.substring("https://".length + host.length)
            return HttpsLink(domain, "https://$domain$suffix")
        }
    }
}
