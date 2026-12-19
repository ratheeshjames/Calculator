package com.slatecalc.app.data.mock

import com.slatecalc.app.domain.core.parseFilterRuleLine
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.FilterListSubscription
import com.slatecalc.app.ui.screens.SandboxDownloadItem
import com.slatecalc.app.ui.screens.SandboxDownloadStatus

/**
 * Offline starter filter subscriptions, neutral bookmarks, and preview state fixtures.
 */
object StarterSeedData {

    fun defaultSubscriptions(nowEpochMs: Long = 1_734_500_000_000L): List<FilterListSubscription> = listOf(
        FilterListSubscription(
            id = "easylist",
            name = "EasyList",
            sourceUrl = "https://filters.example.org/easylist.txt",
            enabled = true,
            ruleCount = starterRules.count { it.subscriptionId == "easylist" },
            lastUpdatedEpochMs = nowEpochMs,
        ),
        FilterListSubscription(
            id = "easyprivacy",
            name = "EasyPrivacy",
            sourceUrl = "https://filters.example.org/easyprivacy.txt",
            enabled = true,
            ruleCount = starterRules.count { it.subscriptionId == "easyprivacy" },
            lastUpdatedEpochMs = nowEpochMs,
        ),
        FilterListSubscription(
            id = "annoyances",
            name = "Annoyances",
            sourceUrl = "https://filters.example.org/annoyances.txt",
            enabled = true,
            ruleCount = starterRules.count { it.subscriptionId == "annoyances" },
            lastUpdatedEpochMs = nowEpochMs,
        ),
    )

    val starterRules: List<AdBlockRule> = listOfNotNull(
        parseFilterRuleLine("||ads.example.net^", subscriptionId = "easylist"),
        parseFilterRuleLine("||doubleclick-sim.example.org^\$third-party", subscriptionId = "easylist"),
        parseFilterRuleLine("||banner-cdn.example.com/ad/^", subscriptionId = "easylist"),
        parseFilterRuleLine("||telemetry.example.org^\$script,xhr", subscriptionId = "easyprivacy"),
        parseFilterRuleLine("||metrics-pixel.example.net^\$image,third-party", subscriptionId = "easyprivacy"),
        parseFilterRuleLine("@@||player-cdn.example.org/sdk.js", subscriptionId = "easyprivacy"),
        parseFilterRuleLine("##.ad-banner", subscriptionId = "annoyances"),
        parseFilterRuleLine("##.sponsored-slot", subscriptionId = "annoyances"),
        parseFilterRuleLine("example.org###promo-wall", subscriptionId = "annoyances"),
    )

    fun defaultBookmarks(nowEpochMs: Long = 1_734_500_000_000L): List<Bookmark> = listOf(
        // Harmless decoy bookmarks
        Bookmark(
            id = "decoy_1",
            title = "Encyclopedia",
            url = "https://www.wikipedia.org",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = true,
        ),
        Bookmark(
            id = "decoy_2",
            title = "Weather Forecast",
            url = "https://forecast.weather.gov",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = true,
        ),
        Bookmark(
            id = "decoy_3",
            title = "Recipe Archive",
            url = "https://www.bbcgoodfood.com",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = true,
        ),
        // Starter primary bookmarks
        Bookmark(
            id = "primary_1",
            title = "Private Search",
            url = "https://duckduckgo.com",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = false,
        ),
        Bookmark(
            id = "primary_2",
            title = "Open Documentation",
            url = "https://developer.mozilla.org",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = false,
        ),
        Bookmark(
            id = "primary_3",
            title = "Public Archive",
            url = "https://archive.org",
            createdAtEpochMs = nowEpochMs,
            isDecoySpace = false,
        ),
    )

    fun previewDownloads(): List<SandboxDownloadItem> = listOf(
        SandboxDownloadItem(
            id = "dl_sample_1",
            fileName = "reference_notes.pdf",
            sourceHost = "docs.example.org",
            downloadedBytes = 2_450_000L,
            totalBytes = 2_450_000L,
            status = SandboxDownloadStatus.COMPLETED,
            mimeType = "application/pdf",
        ),
        SandboxDownloadItem(
            id = "dl_sample_2",
            fileName = "lecture_clip.mp4",
            sourceHost = "media.example.net",
            downloadedBytes = 8_200_000L,
            totalBytes = 14_600_000L,
            status = SandboxDownloadStatus.PAUSED,
            mimeType = "video/mp4",
        ),
    )

    fun previewCalcHistory(nowEpochMs: Long = System.currentTimeMillis()): List<CalcHistoryEntry> = listOf(
        CalcHistoryEntry(
            id = "hist_1",
            expression = "(24+16)×3",
            result = "120",
            timestampEpochMs = nowEpochMs - 60_000L,
        ),
        CalcHistoryEntry(
            id = "hist_2",
            expression = "sqrt(144)",
            result = "12",
            timestampEpochMs = nowEpochMs - 300_000L,
        ),
    )
}
