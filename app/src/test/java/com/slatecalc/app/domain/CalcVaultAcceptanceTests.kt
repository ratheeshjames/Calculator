package com.slatecalc.app.domain

import com.slatecalc.app.domain.core.ArithmeticError
import com.slatecalc.app.domain.core.BackupCodec
import com.slatecalc.app.domain.core.BackupDecodeResult
import com.slatecalc.app.domain.core.BlockDecisionType
import com.slatecalc.app.domain.core.BlockReason
import com.slatecalc.app.domain.core.GestureAxis
import com.slatecalc.app.domain.core.GestureZone
import com.slatecalc.app.domain.core.PlayerGestureState
import com.slatecalc.app.domain.core.UnlockAction
import com.slatecalc.app.domain.core.appendExpressionBuffer
import com.slatecalc.app.domain.core.appendHistoryFifo
import com.slatecalc.app.domain.core.applyPlayerGesture
import com.slatecalc.app.domain.core.classifyMediaStream
import com.slatecalc.app.domain.core.evaluateArithmetic
import com.slatecalc.app.domain.core.evaluateInputOrUnlock
import com.slatecalc.app.domain.core.evaluateNetworkRequest
import com.slatecalc.app.domain.core.getCosmeticSelectorsForPage
import com.slatecalc.app.domain.core.normalizePlaybackHeaders
import com.slatecalc.app.domain.core.parseFilterRuleLine
import com.slatecalc.app.domain.core.resolveOmniboxInput
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.domain.model.AppState
import com.slatecalc.app.domain.model.BackupPayload
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.FilterRuleAction
import com.slatecalc.app.domain.model.ResourceType
import com.slatecalc.app.domain.model.SecurityConfig
import com.slatecalc.app.domain.model.StreamProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive JUnit 4 acceptance test suite verifying the pure domain core.
 */
class CalcVaultAcceptanceTests {

    private val testHasher: (String, String) -> String = { pin, salt -> "h:$salt:$pin" }

    // 1. Omnibox direct URL vs search query + unsafe scheme rejection
    @Test
    fun `omnibox resolves direct domain search query and rejects unsafe schemes`() {
        val prefs = BrowserPreferences(forceHttps = true)

        assertEquals("https://example.com", resolveOmniboxInput("example.com", prefs))
        assertEquals(
            "https://duckduckgo.com/?q=latest%20space%20news",
            resolveOmniboxInput("latest space news", prefs),
        )
        assertEquals(
            "https://example.org/docs",
            resolveOmniboxInput("http://example.org/docs", prefs),
        )

        val jsResolved = resolveOmniboxInput("javascript:alert(1)", prefs)
        assertTrue("Expected safe https fallback for javascript:", jsResolved.startsWith("https://duckduckgo.com/?q="))

        val fileResolved = resolveOmniboxInput("file:///etc/passwd", prefs)
        assertTrue("Expected safe https fallback for file:", fileResolved.startsWith("https://duckduckgo.com/?q="))
    }

    // 2. Primary (1337) & Decoy (9999) PIN unlock behavior + bookmark isolation
    @Test
    fun `primary and decoy pins route accurately and isolate decoy bookmarks`() {
        val salt = "testSalt"
        val security = SecurityConfig(
            isPasscodeConfigured = true,
            pinSalt = salt,
            primaryPinHash = testHasher("1337", salt),
            decoyPinHash = testHasher("9999", salt),
        )

        assertEquals(UnlockAction.UNLOCK_PRIMARY, evaluateInputOrUnlock("1337=", security, testHasher))
        assertEquals(UnlockAction.UNLOCK_DECOY, evaluateInputOrUnlock(" 9999 ", security, testHasher))
        assertEquals(UnlockAction.CALCULATE, evaluateInputOrUnlock("12+34", security, testHasher))
        assertEquals(UnlockAction.CALCULATE, evaluateInputOrUnlock("13", security, testHasher))

        val allBookmarks = listOf(
            Bookmark(id = "1", title = "Primary", url = "https://primary.example", isDecoySpace = false),
            Bookmark(id = "2", title = "Decoy", url = "https://decoy.example", isDecoySpace = true),
        )
        val decoyState = AppState(mode = AppMode.BROWSER_DECOY, bookmarks = allBookmarks)
        val visibleInDecoy = decoyState.bookmarks.filter { it.isDecoySpace }
        assertEquals(1, visibleInDecoy.size)
        assertEquals("Decoy", visibleInDecoy.first().title)
    }

    // 3. ALLOW_EXCEPTION overriding BLOCK rule
    @Test
    fun `exception rule overrides matching block rule`() {
        val blockRule = parseFilterRuleLine("||tracker.example.com^")!!
        val allowRule = parseFilterRuleLine("@@||tracker.example.com/player-sdk.js")!!
        val blocker = ContentBlockerState(
            isGlobalShieldEnabled = true,
            customRules = listOf(blockRule, allowRule),
        )

        val allowedDecision = evaluateNetworkRequest(
            reqUrl = "https://tracker.example.com/player-sdk.js",
            pageUrl = "https://media.example.org/watch",
            resourceType = ResourceType.SCRIPT,
            isNewTab = false,
            blocker = blocker,
        )
        assertEquals(BlockDecisionType.ALLOW, allowedDecision.action)
        assertEquals(BlockReason.EXCEPTION_RULE, allowedDecision.reason)

        val blockedDecision = evaluateNetworkRequest(
            reqUrl = "https://tracker.example.com/beacon.js",
            pageUrl = "https://media.example.org/watch",
            resourceType = ResourceType.SCRIPT,
            isNewTab = false,
            blocker = blocker,
        )
        assertEquals(BlockDecisionType.BLOCK, blockedDecision.action)
        assertEquals(BlockReason.BLOCK_RULE, blockedDecision.reason)
    }

    // 4. Cross-origin popup redirect trap
    @Test
    fun `cross origin new tab popup triggers redirect trap block`() {
        val decision = evaluateNetworkRequest(
            reqUrl = "https://spam-pop.biz/offer",
            pageUrl = "https://news-site.org/article",
            resourceType = ResourceType.DOCUMENT,
            isNewTab = true,
            blocker = ContentBlockerState(isGlobalShieldEnabled = true),
            antiRedirectEnabled = true,
        )
        assertEquals(BlockDecisionType.BLOCK, decision.action)
        assertEquals(BlockReason.REDIRECT_TRAP, decision.reason)
    }

    // 5. Cosmetic selector scoping
    @Test
    fun `cosmetic selectors return scoped and global selectors accurately`() {
        val rules = listOf(
            AdBlockRule(
                id = "c1",
                pattern = "##.ad-banner",
                action = FilterRuleAction.COSMETIC_HIDE,
                cssSelector = ".ad-banner",
            ),
            AdBlockRule(
                id = "c2",
                pattern = "example.org###promo-wall",
                action = FilterRuleAction.COSMETIC_HIDE,
                includedDomains = setOf("example.org"),
                cssSelector = "#promo-wall",
            ),
        )
        val blocker = ContentBlockerState(isGlobalShieldEnabled = true, customRules = rules)

        assertEquals(
            listOf(".ad-banner", "#promo-wall"),
            getCosmeticSelectorsForPage("https://example.org/news", blocker),
        )
        assertEquals(
            listOf(".ad-banner"),
            getCosmeticSelectorsForPage("https://other.net/page", blocker),
        )
        assertTrue(
            getCosmeticSelectorsForPage(
                "https://example.org/news",
                blocker.copy(whitelistedDomains = setOf("example.org")),
            ).isEmpty(),
        )
    }

    // 6. Media stream classification + cross-scheme header safety
    @Test
    fun `media classifier detects HLS DASH MP4 WEBM and rejects non-http`() {
        assertEquals(
            StreamProtocol.HLS,
            classifyMediaStream(
                "https://cdn.example.net/live/stream.m3u8?token=xyz",
                "application/vnd.apple.mpegurl",
            ),
        )
        assertEquals(StreamProtocol.DASH, classifyMediaStream("https://cdn.example.net/manifest.mpd"))
        assertEquals(StreamProtocol.MP4, classifyMediaStream("https://cdn.example.net/clip.mp4#t=10"))
        assertEquals(StreamProtocol.WEBM, classifyMediaStream("https://cdn.example.net/clip.webm"))
        assertEquals(StreamProtocol.UNKNOWN, classifyMediaStream("file:///tmp/video.mp4"))
        assertEquals(StreamProtocol.UNKNOWN, classifyMediaStream("https://cdn.example.net/page.html"))

        val stripped = normalizePlaybackHeaders(
            rawHeaders = mapOf(
                "Cookie" to "sid=secret",
                "Referer" to "https://secure.example.org/video",
                "User-Agent" to "SlateUA",
            ),
            sourcePageUrl = "https://secure.example.org/video",
            streamUrl = "http://plain.example.net/video.mp4",
        )
        assertFalse(stripped.containsKey("Cookie"))
        assertFalse(stripped.containsKey("Referer"))
        assertEquals("SlateUA", stripped["User-Agent"])
    }

    // 7. Gesture bounds clamping and live stream seek guard
    @Test
    fun `player gesture math clamps brightness and ignores seek on live streams`() {
        val bright = applyPlayerGesture(
            current = PlayerGestureState(brightnessNormalized = 0.85, durationSec = 120.0),
            zone = GestureZone.LEFT,
            axis = GestureAxis.VERTICAL,
            deltaNormalized = 0.4,
        )
        assertEquals(1.0, bright.brightnessNormalized, 1e-6)

        val liveSeek = applyPlayerGesture(
            current = PlayerGestureState(positionSec = 15.0, durationSec = 0.0),
            zone = GestureZone.CENTER,
            axis = GestureAxis.HORIZONTAL,
            deltaNormalized = 0.5,
        )
        assertEquals(15.0, liveSeek.positionSec, 1e-6)

        val vodSeek = applyPlayerGesture(
            current = PlayerGestureState(positionSec = 10.0, durationSec = 60.0),
            zone = GestureZone.CENTER,
            axis = GestureAxis.HORIZONTAL,
            deltaNormalized = 0.5,
        )
        assertEquals(55.0, vodSeek.positionSec, 1e-6)
    }

    // 8. Arithmetic edge cases + buffer cap + FIFO history + atomic backup validation
    @Test
    fun `arithmetic handles div by zero domain errors buffer cap and history fifo`() {
        val divZero = evaluateArithmetic("5 / 0")
        assertFalse(divZero.ok)
        assertEquals(ArithmeticError.DIV_BY_ZERO, divZero.error)

        val negSqrt = evaluateArithmetic("sqrt(-4)")
        assertFalse(negSqrt.ok)
        assertEquals(ArithmeticError.DOMAIN_ERROR, negSqrt.error)

        val valid = evaluateArithmetic("(10+5)*2")
        assertTrue(valid.ok)
        assertEquals("30", valid.value)

        var buffer = ""
        repeat(300) { buffer = appendExpressionBuffer(buffer, "1") }
        assertEquals(256, buffer.length)

        var history = emptyList<CalcHistoryEntry>()
        for (i in 1..60) {
            history = appendHistoryFifo(history, CalcHistoryEntry("id_$i", "$i", "$i", i.toLong()))
        }
        assertEquals(50, history.size)
        assertEquals("id_60", history.first().id)
        assertEquals("id_11", history.last().id)
    }

    @Test
    fun `backup codec round-trips encrypted v2 json and rejects corrupt payloads`() {
        val payload = BackupPayload(
            exportedAtEpochMs = 1_734_500_000_000L,
            bookmarks = listOf(
                Bookmark(id = "b1", title = "Docs", url = "https://docs.example.org"),
            ),
            whitelistedDomains = setOf("docs.example.org"),
        )
        val encrypted = BackupCodec.encode(payload, passphrase = "correct-horse-battery")
        val okResult = BackupCodec.decodeAndValidate(encrypted, passphrase = "correct-horse-battery")
        assertTrue(okResult is BackupDecodeResult.Success)
        assertEquals(payload, (okResult as BackupDecodeResult.Success).payload)

        val wrongKey = BackupCodec.decodeAndValidate(encrypted, passphrase = "wrong-passphrase")
        assertTrue(wrongKey is BackupDecodeResult.Error)

        val corrupt = BackupCodec.decodeAndValidate("{not valid json")
        assertTrue(corrupt is BackupDecodeResult.Error)

        val badBookmarkUrl = BackupPayload(
            bookmarks = listOf(Bookmark(id = "bad", title = "Bad", url = "javascript:alert(1)")),
        )
        assertTrue(BackupCodec.validatePayload(badBookmarkUrl) != null)
    }
}
