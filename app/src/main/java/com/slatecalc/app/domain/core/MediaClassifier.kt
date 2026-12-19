package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.StreamProtocol
import java.net.URI

/**
 * Classifies a candidate media URL and optional MIME type into a [StreamProtocol].
 * Rejects non-HTTP(S) URLs and strips query/fragment strings before matching extensions.
 */
fun classifyMediaStream(
    url: String,
    mimeType: String? = null,
): StreamProtocol {
    val trimmed = url.trim()
    val scheme = try {
        URI(trimmed).scheme?.lowercase()
    } catch (_: Exception) {
        null
    }
    if (scheme != "http" && scheme != "https") {
        return StreamProtocol.UNKNOWN
    }

    val pathOnly = trimmed
        .substringBefore('?')
        .substringBefore('#')
        .lowercase()

    val mime = mimeType?.trim()?.lowercase().orEmpty()

    return when {
        pathOnly.endsWith(".m3u8") || mime.contains("mpegurl") -> StreamProtocol.HLS
        pathOnly.endsWith(".mpd") || mime.contains("dash+xml") -> StreamProtocol.DASH
        pathOnly.endsWith(".mp4") || mime.contains("video/mp4") -> StreamProtocol.MP4
        pathOnly.endsWith(".webm") || mime.contains("video/webm") -> StreamProtocol.WEBM
        else -> StreamProtocol.UNKNOWN
    }
}

/**
 * Propagates only safe playback headers (`Referer`, `Origin`, `User-Agent`, `Cookie`)
 * and strips credentialed headers when downgrading across schemes (https -> http).
 */
fun normalizePlaybackHeaders(
    rawHeaders: Map<String, String>,
    sourcePageUrl: String?,
    streamUrl: String,
): Map<String, String> {
    val allowedKeys = setOf("referer", "origin", "user-agent", "cookie")
    val sourceScheme = extractScheme(sourcePageUrl)
    val streamScheme = extractScheme(streamUrl)
    val isCrossSchemeDowngrade = sourceScheme == "https" && streamScheme == "http"

    val result = LinkedHashMap<String, String>()
    for ((key, value) in rawHeaders) {
        val lower = key.trim().lowercase()
        if (lower !in allowedKeys) continue
        if (value.isBlank()) continue
        if (isCrossSchemeDowngrade && (lower == "cookie" || lower == "referer" || lower == "origin")) {
            continue
        }
        val canonicalKey = when (lower) {
            "referer" -> "Referer"
            "origin" -> "Origin"
            "user-agent" -> "User-Agent"
            "cookie" -> "Cookie"
            else -> continue
        }
        result[canonicalKey] = value.trim()
    }
    return result
}

private fun extractScheme(url: String?): String? {
    if (url.isNullOrBlank()) return null
    return try {
        URI(url).scheme?.lowercase()
    } catch (_: Exception) {
        null
    }
}
