package com.slatecalc.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AppMode {
    CALCULATOR,
    BROWSER_PRIMARY,
    BROWSER_DECOY,
    PLAYER_FULLSCREEN,
}

@Serializable
enum class SecurityLockReason {
    MANUAL,
    PANIC_GESTURE,
    BACKGROUND_TIMEOUT,
    APP_INIT,
}

@Serializable
enum class ResourceType {
    DOCUMENT,
    SCRIPT,
    IMAGE,
    STYLESHEET,
    SUBDOCUMENT,
    XHR,
    MEDIA,
    WEBSOCKET,
    OTHER,
}

@Serializable
enum class FilterRuleAction {
    BLOCK,
    ALLOW_EXCEPTION,
    COSMETIC_HIDE,
}

@Serializable
enum class StreamProtocol {
    HLS,
    DASH,
    MP4,
    WEBM,
    UNKNOWN,
}

@Serializable
enum class VideoResolution(
    val label: String,
    val maxHeightPx: Int?,
) {
    @SerialName("AUTO")
    AUTO(label = "Auto", maxHeightPx = null),

    @SerialName("480P")
    RES_480P(label = "480p", maxHeightPx = 480),

    @SerialName("720P")
    RES_720P(label = "720p", maxHeightPx = 720),

    @SerialName("1080P")
    RES_1080P(label = "1080p", maxHeightPx = 1080),

    @SerialName("2160P")
    RES_2160P(label = "2160p", maxHeightPx = 2160),
}

@Serializable
data class CalcHistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val timestampEpochMs: Long,
)

@Serializable
data class CalculatorState(
    val expression: String = "",
    val displayResult: String = "0",
    val isResultEvaluated: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val isDegreeMode: Boolean = true,
    val memoryValue: String? = null,
    val errorMessage: String? = null,
    val history: List<CalcHistoryEntry> = emptyList(),
)

@Serializable
data class SecurityConfig(
    val isPasscodeConfigured: Boolean = false,
    val primaryPinHash: String? = null,
    val decoyPinHash: String? = null,
    val pinSalt: String? = null,
    val autoLockTimeoutSeconds: Int = 60,
    val lockOnBackground: Boolean = true,
    val maskRecentAppsSnapshot: Boolean = true,
    val panicFlipEnabled: Boolean = false,
    val failedAttemptCount: Int = 0,
    val lastLockReason: SecurityLockReason = SecurityLockReason.APP_INIT,
)

@Serializable
data class FilterListSubscription(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val enabled: Boolean = true,
    val ruleCount: Int = 0,
    val lastUpdatedEpochMs: Long? = null,
    val etag: String? = null,
)

@Serializable
data class AdBlockRule(
    val id: String,
    val pattern: String,
    val action: FilterRuleAction = FilterRuleAction.BLOCK,
    val resourceTypes: Set<ResourceType> = emptySet(),
    val includedDomains: Set<String> = emptySet(),
    val excludedDomains: Set<String> = emptySet(),
    val cssSelector: String? = null,
    val subscriptionId: String? = null,
    val isThirdPartyOnly: Boolean = false,
)

@Serializable
data class ContentBlockerState(
    val isGlobalShieldEnabled: Boolean = true,
    val sessionBlockedCount: Int = 0,
    val lifetimeBlockedCount: Long = 0L,
    val whitelistedDomains: Set<String> = emptySet(),
    val subscriptions: List<FilterListSubscription> = emptyList(),
    val customRules: List<AdBlockRule> = emptyList(),
    val isUpdatingLists: Boolean = false,
    val lastError: String? = null,
)

@Serializable
data class DetectedMedia(
    val id: String,
    val streamUrl: String,
    val sourcePageUrl: String,
    val title: String = "",
    val mimeType: String? = null,
    val protocol: StreamProtocol = StreamProtocol.UNKNOWN,
    val headers: Map<String, String> = emptyMap(),
    val durationMs: Long? = null,
    val detectedAtEpochMs: Long = 0L,
)

@Serializable
data class PlayerState(
    val activeMedia: DetectedMedia? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val selectedResolution: VideoResolution = VideoResolution.AUTO,
    val availableResolutions: List<VideoResolution> = listOf(VideoResolution.AUTO),
    val isBackgroundAudioEnabled: Boolean = false,
    val isPictureInPictureActive: Boolean = false,
    val isMuted: Boolean = false,
    val errorMessage: String? = null,
)

@Serializable
data class BrowserTab(
    val id: String,
    val url: String = "about:blank",
    val title: String = "",
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopUserAgent: Boolean = false,
    val isShieldEnabledForTab: Boolean = true,
    val tabBlockedCount: Int = 0,
    val detectedStreams: List<DetectedMedia> = emptyList(),
    val isDecoySpace: Boolean = false,
)

@Serializable
data class BrowserPreferences(
    val searchEngineTemplate: String = DEFAULT_SEARCH_ENGINE_TEMPLATE,
    val forceHttps: Boolean = true,
    val blockPopups: Boolean = true,
    val clearCookiesOnLock: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val doNotTrackEnabled: Boolean = true,
    val javaScriptEnabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_SEARCH_ENGINE_TEMPLATE: String = "https://duckduckgo.com/?q={query}"
    }
}

@Serializable
data class Bookmark(
    val id: String,
    val title: String,
    val url: String,
    val faviconUrl: String? = null,
    val createdAtEpochMs: Long = 0L,
    val isDecoySpace: Boolean = false,
)

@Serializable
data class AppState(
    val mode: AppMode = AppMode.CALCULATOR,
    val calculator: CalculatorState = CalculatorState(),
    val security: SecurityConfig = SecurityConfig(),
    val contentBlocker: ContentBlockerState = ContentBlockerState(),
    val player: PlayerState = PlayerState(),
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String? = null,
    val decoyTabs: List<BrowserTab> = emptyList(),
    val activeDecoyTabId: String? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val preferences: BrowserPreferences = BrowserPreferences(),
) {
    val currentActiveTab: BrowserTab?
        get() = when (mode) {
            AppMode.BROWSER_DECOY -> decoyTabs.firstOrNull { it.id == activeDecoyTabId } ?: decoyTabs.firstOrNull()
            else -> tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
        }
}

@Serializable
data class BackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long = 0L,
    val bookmarks: List<Bookmark> = emptyList(),
    val customRules: List<AdBlockRule> = emptyList(),
    val subscriptions: List<FilterListSubscription> = emptyList(),
    val whitelistedDomains: Set<String> = emptySet(),
    val preferences: BrowserPreferences = BrowserPreferences(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 2
    }
}
