package com.slatecalc.app.domain.core

import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.FilterRuleAction
import com.slatecalc.app.domain.model.ResourceType
import java.net.URI
import java.util.UUID

enum class BlockDecisionType {
    ALLOW,
    BLOCK,
}

enum class BlockReason {
    DISABLED,
    ALLOWLISTED,
    REDIRECT_TRAP,
    EXCEPTION_RULE,
    BLOCK_RULE,
    DEFAULT_ALLOW,
}

data class NetworkDecision(
    val action: BlockDecisionType,
    val reason: BlockReason,
    val matchedRuleId: String? = null,
)

/**
 * Parses an EasyList / EasyPrivacy / uBlock-style line into a typed [AdBlockRule],
 * or returns null for comments, headers, or unsupported syntax.
 */
fun parseFilterRuleLine(
    rawLine: String,
    subscriptionId: String? = null,
    id: String = UUID.nameUUIDFromBytes(rawLine.toByteArray()).toString(),
): AdBlockRule? {
    val line = rawLine.trim()
    if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) {
        return null
    }

    // Cosmetic element hiding rule: optional domains + "##" + CSS selector
    val cosmeticIndex = line.indexOf("##")
    if (cosmeticIndex >= 0 && !line.contains("#@#")) {
        val domainPart = line.substring(0, cosmeticIndex).trim()
        val selector = line.substring(cosmeticIndex + 2).trim()
        if (selector.isEmpty()) return null
        val included = mutableSetOf<String>()
        val excluded = mutableSetOf<String>()
        if (domainPart.isNotEmpty()) {
            domainPart.split(',').forEach { entry ->
                val token = entry.trim().lowercase()
                if (token.startsWith("~") && token.length > 1) {
                    excluded += token.substring(1)
                } else if (token.isNotEmpty()) {
                    included += token
                }
            }
        }
        return AdBlockRule(
            id = id,
            pattern = line,
            action = FilterRuleAction.COSMETIC_HIDE,
            includedDomains = included,
            excludedDomains = excluded,
            cssSelector = selector,
            subscriptionId = subscriptionId,
        )
    }

    val isException = line.startsWith("@@")
    val body = if (isException) line.substring(2) else line

    val dollarIndex = body.lastIndexOf('$')
    val patternPart = if (dollarIndex >= 0) body.substring(0, dollarIndex).trim() else body.trim()
    val optionsPart = if (dollarIndex >= 0) body.substring(dollarIndex + 1).trim() else ""

    if (patternPart.isEmpty()) return null

    var thirdPartyOnly = false
    val resourceTypes = mutableSetOf<ResourceType>()
    val includedDomains = mutableSetOf<String>()
    val excludedDomains = mutableSetOf<String>()

    if (optionsPart.isNotEmpty()) {
        optionsPart.split(',').forEach { rawOpt ->
            val opt = rawOpt.trim().lowercase()
            when {
                opt == "third-party" || opt == "3p" -> thirdPartyOnly = true
                opt == "script" -> resourceTypes += ResourceType.SCRIPT
                opt == "image" || opt == "img" -> resourceTypes += ResourceType.IMAGE
                opt == "stylesheet" || opt == "css" -> resourceTypes += ResourceType.STYLESHEET
                opt == "subdocument" || opt == "frame" -> resourceTypes += ResourceType.SUBDOCUMENT
                opt == "xmlhttprequest" || opt == "xhr" -> resourceTypes += ResourceType.XHR
                opt == "media" -> resourceTypes += ResourceType.MEDIA
                opt == "websocket" -> resourceTypes += ResourceType.WEBSOCKET
                opt == "document" || opt == "doc" -> resourceTypes += ResourceType.DOCUMENT
                opt.startsWith("domain=") -> {
                    opt.removePrefix("domain=").split('|').forEach { d ->
                        val domain = d.trim().lowercase()
                        if (domain.startsWith("~") && domain.length > 1) {
                            excludedDomains += domain.substring(1)
                        } else if (domain.isNotEmpty()) {
                            includedDomains += domain
                        }
                    }
                }
            }
        }
    }

    return AdBlockRule(
        id = id,
        pattern = patternPart,
        action = if (isException) FilterRuleAction.ALLOW_EXCEPTION else FilterRuleAction.BLOCK,
        resourceTypes = resourceTypes,
        includedDomains = includedDomains,
        excludedDomains = excludedDomains,
        subscriptionId = subscriptionId,
        isThirdPartyOnly = thirdPartyOnly,
    )
}

/**
 * Pure multi-layer network evaluation following exact precedence:
 * DISABLED -> ALLOWLISTED -> REDIRECT_TRAP -> EXCEPTION_RULE -> BLOCK_RULE -> DEFAULT_ALLOW.
 */
fun evaluateNetworkRequest(
    reqUrl: String,
    pageUrl: String,
    resourceType: ResourceType,
    isNewTab: Boolean,
    blocker: ContentBlockerState,
    antiRedirectEnabled: Boolean = true,
    activeRules: List<AdBlockRule> = blocker.customRules,
): NetworkDecision {
    if (!blocker.isGlobalShieldEnabled) {
        return NetworkDecision(BlockDecisionType.ALLOW, BlockReason.DISABLED)
    }

    val pageHost = extractNormalizedHost(pageUrl)
    val reqHost = extractNormalizedHost(reqUrl)

    if (pageHost != null && isHostInSet(pageHost, blocker.whitelistedDomains)) {
        return NetworkDecision(BlockDecisionType.ALLOW, BlockReason.ALLOWLISTED)
    }

    val isThirdParty = isThirdPartyRequest(reqHost, pageHost)

    if (isNewTab && antiRedirectEnabled && isThirdParty) {
        return NetworkDecision(BlockDecisionType.BLOCK, BlockReason.REDIRECT_TRAP)
    }

    val enabledSubIds = blocker.subscriptions
        .filter { it.enabled }
        .map { it.id }
        .toSet()

    val candidateRules = activeRules.filter { rule ->
        rule.subscriptionId == null || rule.subscriptionId in enabledSubIds
    }

    // Exceptions always override block rules
    val matchedException = candidateRules.firstOrNull { rule ->
        rule.action == FilterRuleAction.ALLOW_EXCEPTION &&
            matchesNetworkRule(rule, reqUrl, reqHost, pageHost, resourceType, isThirdParty)
    }
    if (matchedException != null) {
        return NetworkDecision(
            action = BlockDecisionType.ALLOW,
            reason = BlockReason.EXCEPTION_RULE,
            matchedRuleId = matchedException.id,
        )
    }

    val matchedBlock = candidateRules.firstOrNull { rule ->
        rule.action == FilterRuleAction.BLOCK &&
            matchesNetworkRule(rule, reqUrl, reqHost, pageHost, resourceType, isThirdParty)
    }
    if (matchedBlock != null) {
        return NetworkDecision(
            action = BlockDecisionType.BLOCK,
            reason = BlockReason.BLOCK_RULE,
            matchedRuleId = matchedBlock.id,
        )
    }

    return NetworkDecision(BlockDecisionType.ALLOW, BlockReason.DEFAULT_ALLOW)
}

/**
 * Returns deduplicated global and suffix-matched cosmetic CSS selectors for the current page.
 * Returns empty list when shield is disabled or the page host is allowlisted.
 */
fun getCosmeticSelectorsForPage(
    pageUrl: String,
    blocker: ContentBlockerState,
    activeRules: List<AdBlockRule> = blocker.customRules,
    cosmeticFilteringEnabled: Boolean = true,
): List<String> {
    if (!blocker.isGlobalShieldEnabled || !cosmeticFilteringEnabled) return emptyList()
    val pageHost = extractNormalizedHost(pageUrl) ?: return emptyList()
    if (isHostInSet(pageHost, blocker.whitelistedDomains)) return emptyList()

    val enabledSubIds = blocker.subscriptions
        .filter { it.enabled }
        .map { it.id }
        .toSet()

    val result = LinkedHashSet<String>()
    for (rule in activeRules) {
        if (rule.action != FilterRuleAction.COSMETIC_HIDE) continue
        if (rule.subscriptionId != null && rule.subscriptionId !in enabledSubIds) continue
        val selector = rule.cssSelector?.trim()
        if (selector.isNullOrEmpty()) continue

        val isExcluded = rule.excludedDomains.any { hostMatchesSuffix(pageHost, it) }
        if (isExcluded) continue

        val matchesScope = rule.includedDomains.isEmpty() ||
            rule.includedDomains.any { hostMatchesSuffix(pageHost, it) }
        if (matchesScope) {
            result += selector
        }
    }
    return result.toList()
}

fun extractNormalizedHost(url: String?): String? {
    if (url.isNullOrBlank() || url == "about:blank") return null
    return try {
        val normalized = if (url.contains("://")) url else "https://$url"
        URI(normalized).host?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

private fun isThirdPartyRequest(reqHost: String?, pageHost: String?): Boolean {
    if (reqHost == null || pageHost == null) return false
    return reqHost != pageHost && !reqHost.endsWith(".$pageHost")
}

private fun isHostInSet(host: String, domainSet: Set<String>): Boolean =
    domainSet.any { hostMatchesSuffix(host, it.lowercase().removePrefix("www.")) }

private fun hostMatchesSuffix(host: String, domain: String): Boolean {
    val cleanDomain = domain.lowercase().removePrefix("www.")
    return host == cleanDomain || host.endsWith(".$cleanDomain")
}

private fun matchesNetworkRule(
    rule: AdBlockRule,
    reqUrl: String,
    reqHost: String?,
    pageHost: String?,
    resourceType: ResourceType,
    isThirdParty: Boolean,
): Boolean {
    if (rule.isThirdPartyOnly && !isThirdParty) return false
    if (rule.resourceTypes.isNotEmpty() && resourceType !in rule.resourceTypes) return false
    if (rule.excludedDomains.isNotEmpty() && pageHost != null &&
        rule.excludedDomains.any { hostMatchesSuffix(pageHost, it) }
    ) {
        return false
    }
    if (rule.includedDomains.isNotEmpty() &&
        (pageHost == null || rule.includedDomains.none { hostMatchesSuffix(pageHost, it) })
    ) {
        return false
    }

    val pattern = rule.pattern.trim()
    val urlLower = reqUrl.lowercase()

    // Regex rule: /.../
    if (pattern.length >= 2 && pattern.startsWith("/") && pattern.endsWith("/")) {
        val body = pattern.substring(1, pattern.length - 1)
        return try {
            Regex(body, RegexOption.IGNORE_CASE).containsMatchIn(reqUrl)
        } catch (_: Exception) {
            false
        }
    }

    // Domain anchor rule: ||example.com/path^
    if (pattern.startsWith("||")) {
        val clean = pattern.removePrefix("||").trimEnd('^').lowercase()
        val domainPart = clean.substringBefore('/')
        val pathPart = if (clean.contains('/')) "/" + clean.substringAfter('/') else null

        val hostMatches = reqHost != null && hostMatchesSuffix(reqHost, domainPart)
        if (!hostMatches) return false
        if (pathPart != null) {
            val reqPath = extractPathAndQueryLower(urlLower)
            return reqPath.startsWith(pathPart) || urlLower.contains(pathPart)
        }
        return true
    }

    // Plain substring / wildcard match
    val needle = pattern.trimEnd('^').lowercase()
    return if (needle.contains('*')) {
        val regexBody = needle.split('*').joinToString(".*") { Regex.escape(it) }
        Regex(regexBody).containsMatchIn(urlLower)
    } else {
        urlLower.contains(needle)
    }
}

private fun extractPathAndQueryLower(urlLower: String): String {
    val withoutScheme = urlLower.substringAfter("://", urlLower)
    val slashIdx = withoutScheme.indexOf('/')
    return if (slashIdx >= 0) withoutScheme.substring(slashIdx) else "/"
}
