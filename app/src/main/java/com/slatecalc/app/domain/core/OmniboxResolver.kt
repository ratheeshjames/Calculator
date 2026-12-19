package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.BrowserPreferences
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private val IPV4_REGEX = Regex("""^(\d{1,3}\.){3}\d{1,3}(:\d{1,5})?(/.*)?$""")
private val DOMAIN_REGEX = Regex("""^[a-zA-Z0-9-]+(\.[a-zA-Z0-9-]+)+(\:\d{1,5})?(/.*)?$""")
private val LOCALHOST_REGEX = Regex("""^localhost(:\d{1,5})?(/.*)?$""", RegexOption.IGNORE_CASE)
private val BLOCKED_SCHEMES = listOf("javascript:", "file:", "data:", "content:", "blob:", "vbscript:", "intent:")

/**
 * Resolves raw omnibox text into a safe http:// or https:// URL string.
 * Rejects javascript:, file:, data:, and other non-HTTP(S) schemes by safely routing to search.
 */
fun resolveOmniboxInput(
    rawInput: String,
    prefs: BrowserPreferences = BrowserPreferences(),
): String {
    val trimmed = rawInput.trim()
    val safeTemplate = prefs.searchEngineTemplate
        .takeIf { it.startsWith("https://") && it.contains("{query}") }
        ?: BrowserPreferences.DEFAULT_SEARCH_ENGINE_TEMPLATE

    if (trimmed.isEmpty()) {
        return "about:blank"
    }

    val lower = trimmed.lowercase()

    // Strictly reject unsafe or non-HTTP(S) schemes by routing to safe search fallback
    if (BLOCKED_SCHEMES.any { lower.startsWith(it) }) {
        return buildSearchUrl(trimmed, safeTemplate)
    }

    if (lower.startsWith("http://") || lower.startsWith("https://")) {
        val upgraded = if (prefs.forceHttps && lower.startsWith("http://")) {
            "https://" + trimmed.substring(7)
        } else {
            trimmed
        }
        return if (isValidHttpUri(upgraded)) upgraded else buildSearchUrl(trimmed, safeTemplate)
    }

    // Any other explicit unknown scheme (e.g., ftp:, custom:) routes safely to search
    val schemeColon = trimmed.indexOf(':')
    if (schemeColon > 0 && trimmed.substring(0, schemeColon).all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) {
        val afterColon = trimmed.substring(schemeColon + 1)
        val looksLikePort = afterColon.substringBefore('/').all { it.isDigit() } && afterColon.substringBefore('/').isNotEmpty()
        if (!looksLikePort) {
            return buildSearchUrl(trimmed, safeTemplate)
        }
    }

    // Domain, localhost, or IPv4 without explicit scheme
    if (!trimmed.contains(' ') && (isDomainLike(trimmed) || isValidIpv4(trimmed) || LOCALHOST_REGEX.matches(trimmed))) {
        val scheme = if (prefs.forceHttps) "https://" else "http://"
        val candidate = scheme + trimmed
        if (isValidHttpUri(candidate)) {
            return candidate
        }
    }

    return buildSearchUrl(trimmed, safeTemplate)
}

private fun buildSearchUrl(query: String, template: String): String {
    val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name()).replace("+", "%20")
    return template.replace("{query}", encoded)
}

private fun isDomainLike(value: String): Boolean {
    if (!DOMAIN_REGEX.matches(value)) return false
    val hostOnly = value.substringBefore('/').substringBefore(':')
    val tld = hostOnly.substringAfterLast('.')
    return tld.length in 2..24 && tld.all { it.isLetter() }
}

private fun isValidIpv4(value: String): Boolean {
    if (!IPV4_REGEX.matches(value)) return false
    val hostOnly = value.substringBefore('/').substringBefore(':')
    val octets = hostOnly.split('.')
    return octets.size == 4 && octets.all { it.toIntOrNull() in 0..255 }
}

private fun isValidHttpUri(url: String): Boolean {
    return try {
        val uri = URI(url)
        val scheme = uri.scheme?.lowercase()
        (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
    } catch (_: Exception) {
        false
    }
}
