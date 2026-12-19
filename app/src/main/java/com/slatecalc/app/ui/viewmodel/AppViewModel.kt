package com.slatecalc.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.slatecalc.app.data.mock.StarterSeedData
import com.slatecalc.app.data.storage.EncryptedPersistedState
import com.slatecalc.app.data.storage.Pbkdf2PinHasher
import com.slatecalc.app.data.storage.TieredStorageRepository
import com.slatecalc.app.domain.core.ArithmeticError
import com.slatecalc.app.domain.core.BackupCodec
import com.slatecalc.app.domain.core.BackupDecodeResult
import com.slatecalc.app.domain.core.BlockReason
import com.slatecalc.app.domain.core.GestureAxis
import com.slatecalc.app.domain.core.GestureZone
import com.slatecalc.app.domain.core.PlayerGestureState
import com.slatecalc.app.domain.core.UnlockAction
import com.slatecalc.app.domain.core.appendExpressionBuffer
import com.slatecalc.app.domain.core.appendHistoryFifo
import com.slatecalc.app.domain.core.applyPlayerGesture
import com.slatecalc.app.domain.core.evaluateArithmetic
import com.slatecalc.app.domain.core.evaluateInputOrUnlock
import com.slatecalc.app.domain.core.extractNormalizedHost
import com.slatecalc.app.domain.core.resolveOmniboxInput
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.domain.model.AppState
import com.slatecalc.app.domain.model.BackupPayload
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserTab
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.CalculatorState
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.DetectedMedia
import com.slatecalc.app.domain.model.PlayerState
import com.slatecalc.app.domain.model.SecurityLockReason
import com.slatecalc.app.domain.model.VideoResolution
import com.slatecalc.app.ui.components.CalcMemoryAction
import com.slatecalc.app.ui.screens.SandboxDownloadItem
import com.slatecalc.app.ui.screens.SandboxDownloadStatus
import com.slatecalc.app.ui.screens.ShieldPreferencesState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AppUiEvent {
    data class ShowMessage(val message: String) : AppUiEvent
    data class LoadUrlInWebView(val url: String) : AppUiEvent
    data object ReloadWebView : AppUiEvent
    data object GoBackWebView : AppUiEvent
    data object GoForwardWebView : AppUiEvent
    data class ApplyDesktopUserAgent(val isDesktop: Boolean) : AppUiEvent
    data class FindInPage(val query: String) : AppUiEvent
    data class FindNext(val forward: Boolean) : AppUiEvent
    data object ClearFindInPage : AppUiEvent
    data class StartMediaPlayback(val media: DetectedMedia, val headers: Map<String, String>) : AppUiEvent
    data object ToggleMediaPlayPause : AppUiEvent
    data object PauseMedia : AppUiEvent
    data object StopMedia : AppUiEvent
    data class SeekMedia(val positionMs: Long) : AppUiEvent
    data class SetMediaSpeed(val speed: Float, val isLive: Boolean) : AppUiEvent
    data class SetMediaBoost(val percent: Int) : AppUiEvent
    data class SetMediaResolution(val resolution: VideoResolution) : AppUiEvent
    data class SetAppSwitcherMask(val masked: Boolean) : AppUiEvent
    data object RequestPipMode : AppUiEvent
    data object WipeWebArtifacts : AppUiEvent
}

data class AppAuxiliaryState(
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val isFindInPageActive: Boolean = false,
    val findInPageQuery: String = "",
    val findInPageActiveMatch: Int = 0,
    val findInPageTotalMatches: Int = 0,
    val isRefreshingPage: Boolean = false,
    val audioBoostPercent: Int = 100,
    val shieldPrefs: ShieldPreferencesState = ShieldPreferencesState(),
    val isRefererStrippingEnabled: Boolean = true,
    val downloads: List<SandboxDownloadItem> = emptyList(),
    val backupSelectedFileName: String? = null,
    val backupValidationError: String? = null,
    val mediaFallbackNotice: String? = null,
    val backupUnlockGestureEnabled: Boolean = true,
    val gestureState: PlayerGestureState = PlayerGestureState(),
    val isHydrated: Boolean = false,
    val showOnboarding: Boolean = false,
)

/**
 * Single-source-of-truth ViewModel driving Calculator, Browser, Content Blocker, Pro Player,
 * Tiered Storage, and Security/Panic state transitions via [StateFlow].
 */
class AppViewModel(
    application: Application,
    private val storage: TieredStorageRepository,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        storage = TieredStorageRepository(application),
    )

    private val _appState = MutableStateFlow(AppState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    private val _auxState = MutableStateFlow(AppAuxiliaryState())
    val auxState: StateFlow<AppAuxiliaryState> = _auxState.asStateFlow()

    private val _events = MutableSharedFlow<AppUiEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<AppUiEvent> = _events.asSharedFlow()

    // Cached combined rules (starter subscriptions + user custom rules)
    private var starterRulesCache = StarterSeedData.starterRules

    init {
        hydrateInitialState()
    }

    private fun hydrateInitialState() {
        val plainCalc = storage.loadPlainCalculatorState()
        _appState.update { state ->
            state.copy(
                calculator = state.calculator.copy(
                    history = plainCalc.history,
                    memoryValue = plainCalc.memoryValue,
                ),
            )
        }

        viewModelScope.launch {
            val encrypted = storage.loadEncryptedState()
            val seededSubs = encrypted.subscriptions.ifEmpty { StarterSeedData.defaultSubscriptions() }
            val seededBookmarks = encrypted.bookmarks.ifEmpty { StarterSeedData.defaultBookmarks() }

            _appState.update { state ->
                state.copy(
                    security = encrypted.security,
                    bookmarks = seededBookmarks,
                    preferences = encrypted.browserPrefs,
                    contentBlocker = state.contentBlocker.copy(
                        whitelistedDomains = encrypted.allowlistedDomains,
                        subscriptions = seededSubs,
                        customRules = encrypted.customRules,
                        lifetimeBlockedCount = encrypted.lifetimeBlockedCount,
                    ),
                )
            }
            _auxState.update { aux ->
                aux.copy(
                    shieldPrefs = aux.shieldPrefs.copy(
                        isGlobalEnabled = true,
                        isBlockThirdPartyCookies = encrypted.browserPrefs.blockThirdPartyCookies,
                        redirectsBlockedCount = encrypted.redirectsBlockedCount,
                    ),
                    isHydrated = true,
                    showOnboarding = !encrypted.security.isPasscodeConfigured,
                )
            }
        }
    }

    fun completeOnboarding() {
        _auxState.update { it.copy(showOnboarding = false) }
    }

    fun getCombinedActiveRules(): List<AdBlockRule> =
        starterRulesCache + _appState.value.contentBlocker.customRules

    // --- Calculator Intents ---

    fun onCalcDigitOrSymbol(symbol: String) {
        _appState.update { state ->
            val calc = state.calculator
            val baseBuffer = if (calc.isResultEvaluated && symbol.all { it.isDigit() || it == '.' }) {
                ""
            } else if (calc.isResultEvaluated) {
                calc.displayResult.takeIf { it != "Error" } ?: ""
            } else {
                calc.expression
            }
            val next = appendExpressionBuffer(baseBuffer, symbol)
            state.copy(
                calculator = calc.copy(
                    expression = next,
                    displayResult = if (next.isEmpty()) "0" else next,
                    isResultEvaluated = false,
                    errorMessage = null,
                ),
            )
        }
    }

    fun onCalcScientificToken(fn: String) {
        val token = if (fn == "^") "^" else "$fn("
        onCalcDigitOrSymbol(token)
    }

    fun onCalcToggleDegreeMode() {
        _appState.update { state ->
            state.copy(calculator = state.calculator.copy(isDegreeMode = !state.calculator.isDegreeMode))
        }
    }

    fun onCalcToggleScientific(expanded: Boolean? = null) {
        _appState.update { state ->
            val next = expanded ?: !state.calculator.isScientificExpanded
            state.copy(calculator = state.calculator.copy(isScientificExpanded = next))
        }
    }

    fun onCalcClear() {
        _appState.update { state ->
            state.copy(
                calculator = state.calculator.copy(
                    expression = "",
                    displayResult = "0",
                    isResultEvaluated = false,
                    errorMessage = null,
                ),
            )
        }
    }

    fun onCalcBackspace() {
        _appState.update { state ->
            val calc = state.calculator
            val next = if (calc.isResultEvaluated) "" else calc.expression.dropLast(1)
            state.copy(
                calculator = calc.copy(
                    expression = next,
                    displayResult = if (next.isEmpty()) "0" else next,
                    isResultEvaluated = false,
                    errorMessage = null,
                ),
            )
        }
    }

    fun onCalcParenthesis() {
        val expr = _appState.value.calculator.expression
        val openCount = expr.count { it == '(' }
        val closeCount = expr.count { it == ')' }
        val nextParen = if (openCount > closeCount && expr.lastOrNull()?.let { it.isDigit() || it == ')' } == true) {
            ")"
        } else {
            "("
        }
        onCalcDigitOrSymbol(nextParen)
    }

    fun onCalcPercent() {
        onCalcDigitOrSymbol("%")
    }

    fun onCalcMemoryAction(action: CalcMemoryAction) {
        _appState.update { state ->
            val calc = state.calculator
            val currentVal = calc.displayResult.toDoubleOrNull() ?: 0.0
            val memVal = calc.memoryValue?.toDoubleOrNull() ?: 0.0
            val updated = when (action) {
                CalcMemoryAction.CLEAR -> calc.copy(memoryValue = null)
                CalcMemoryAction.RECALL -> {
                    val recalled = calc.memoryValue ?: return@update state
                    val nextExpr = appendExpressionBuffer(calc.expression, recalled)
                    calc.copy(
                        expression = nextExpr,
                        displayResult = nextExpr.ifEmpty { "0" },
                        isResultEvaluated = false,
                    )
                }
                CalcMemoryAction.ADD -> calc.copy(memoryValue = formatPlainDouble(memVal + currentVal))
                CalcMemoryAction.SUBTRACT -> calc.copy(memoryValue = formatPlainDouble(memVal - currentVal))
            }
            storage.savePlainCalculatorState(updated.history, updated.memoryValue)
            state.copy(calculator = updated)
        }
    }

    fun onCalcSelectHistoryEntry(entry: CalcHistoryEntry) {
        _appState.update { state ->
            state.copy(
                calculator = state.calculator.copy(
                    expression = entry.expression,
                    displayResult = entry.result,
                    isResultEvaluated = true,
                    errorMessage = null,
                ),
            )
        }
    }

    fun onCalcClearHistory() {
        _appState.update { state ->
            val updated = state.calculator.copy(history = emptyList())
            storage.savePlainCalculatorState(emptyList(), updated.memoryValue)
            state.copy(calculator = updated)
        }
    }

    /**
     * Evaluates either PIN unlock (primary/decoy) or pure Shunting-Yard arithmetic.
     */
    fun onCalcEquals() {
        val snapshot = _appState.value
        val buffer = snapshot.calculator.expression.ifBlank { snapshot.calculator.displayResult }
        val unlockAction = evaluateInputOrUnlock(
            buffer = buffer,
            security = snapshot.security,
            hasher = Pbkdf2PinHasher::hashPin,
        )

        when (unlockAction) {
            UnlockAction.UNLOCK_PRIMARY -> unlockWorkspace(isDecoy = false)
            UnlockAction.UNLOCK_DECOY -> unlockWorkspace(isDecoy = true)
            UnlockAction.CALCULATE -> {
                val result = evaluateArithmetic(buffer, isDegreeMode = snapshot.calculator.isDegreeMode)
                if (result.ok && result.value != null) {
                    val entry = CalcHistoryEntry(
                        id = UUID.randomUUID().toString(),
                        expression = buffer,
                        result = result.value,
                        timestampEpochMs = System.currentTimeMillis(),
                    )
                    _appState.update { state ->
                        val nextHistory = appendHistoryFifo(state.calculator.history, entry)
                        storage.savePlainCalculatorState(nextHistory, state.calculator.memoryValue)
                        state.copy(
                            calculator = state.calculator.copy(
                                expression = result.value,
                                displayResult = result.value,
                                isResultEvaluated = true,
                                errorMessage = null,
                                history = nextHistory,
                            ),
                        )
                    }
                } else {
                    val errText = when (result.error) {
                        ArithmeticError.DIV_BY_ZERO -> "Cannot divide by zero"
                        ArithmeticError.DOMAIN_ERROR -> "Domain error"
                        ArithmeticError.OVERFLOW -> "Overflow"
                        ArithmeticError.SYNTAX_ERROR, null -> "Invalid expression"
                    }
                    _appState.update { state ->
                        state.copy(
                            calculator = state.calculator.copy(
                                displayResult = "Error",
                                errorMessage = errText,
                                isResultEvaluated = true,
                            ),
                        )
                    }
                }
            }
        }
    }

    // --- Security & Session Transitions ---

    fun verifyBackupGesturePin(code: String): Boolean {
        val action = evaluateInputOrUnlock(
            buffer = code,
            security = _appState.value.security,
            hasher = Pbkdf2PinHasher::hashPin,
        )
        return when (action) {
            UnlockAction.UNLOCK_PRIMARY -> {
                unlockWorkspace(isDecoy = false)
                true
            }
            UnlockAction.UNLOCK_DECOY -> {
                unlockWorkspace(isDecoy = true)
                true
            }
            UnlockAction.CALCULATE -> false
        }
    }

    fun savePins(primaryPin: String, decoyPin: String?) {
        val salt = Pbkdf2PinHasher.generateSaltBase64()
        val primaryHash = Pbkdf2PinHasher.hashPin(primaryPin, salt)
        val decoyHash = decoyPin?.takeIf { it.isNotEmpty() }?.let {
            Pbkdf2PinHasher.hashPin(it, salt)
        }
        _appState.update { state ->
            state.copy(
                security = state.security.copy(
                    isPasscodeConfigured = true,
                    primaryPinHash = primaryHash,
                    decoyPinHash = decoyHash,
                    pinSalt = salt,
                    failedAttemptCount = 0,
                ),
            )
        }
        persistEncryptedState()
        emitMessage("PIN configuration updated.")
    }

    private fun unlockWorkspace(isDecoy: Boolean) {
        val targetMode = if (isDecoy) AppMode.BROWSER_DECOY else AppMode.BROWSER_PRIMARY
        _appState.update { state ->
            val tabList = if (isDecoy) state.decoyTabs else state.tabs
            val ensuredTab = tabList.ifEmpty {
                listOf(
                    BrowserTab(
                        id = UUID.randomUUID().toString(),
                        url = "about:blank",
                        title = "New Tab",
                        isDecoySpace = isDecoy,
                    ),
                )
            }
            val activeId = if (isDecoy) {
                state.activeDecoyTabId ?: ensuredTab.first().id
            } else {
                state.activeTabId ?: ensuredTab.first().id
            }
            state.copy(
                mode = targetMode,
                calculator = state.calculator.copy(
                    expression = "",
                    displayResult = "0",
                    isResultEvaluated = false,
                    errorMessage = null,
                ),
                tabs = if (isDecoy) state.tabs else ensuredTab,
                activeTabId = if (isDecoy) state.activeTabId else activeId,
                decoyTabs = if (isDecoy) ensuredTab else state.decoyTabs,
                activeDecoyTabId = if (isDecoy) activeId else state.activeDecoyTabId,
                security = state.security.copy(failedAttemptCount = 0),
            )
        }
        _auxState.update { aux ->
            aux.copy(
                searchQuery = "",
                isSearchExpanded = false,
                isFindInPageActive = false,
                mediaFallbackNotice = null,
            )
        }
        if (_appState.value.security.maskRecentAppsSnapshot) {
            _events.tryEmit(AppUiEvent.SetAppSwitcherMask(true))
        }
    }

    fun lockOrPanic(reason: SecurityLockReason = SecurityLockReason.MANUAL) {
        _events.tryEmit(AppUiEvent.StopMedia)
        _events.tryEmit(AppUiEvent.SetAppSwitcherMask(true))

        val wipeOnLock = _appState.value.preferences.clearCookiesOnLock
        if (wipeOnLock) {
            _events.tryEmit(AppUiEvent.WipeWebArtifacts)
            viewModelScope.launch {
                storage.wipeEphemeralStore()
            }
        }

        _appState.update { state ->
            state.copy(
                mode = AppMode.CALCULATOR,
                calculator = state.calculator.copy(
                    expression = "",
                    displayResult = "0",
                    isResultEvaluated = false,
                    errorMessage = null,
                ),
                security = state.security.copy(lastLockReason = reason),
                tabs = if (wipeOnLock) emptyList() else state.tabs,
                activeTabId = if (wipeOnLock) null else state.activeTabId,
                decoyTabs = if (wipeOnLock) emptyList() else state.decoyTabs,
                activeDecoyTabId = if (wipeOnLock) null else state.activeDecoyTabId,
                contentBlocker = if (wipeOnLock) {
                    state.contentBlocker.copy(sessionBlockedCount = 0)
                } else {
                    state.contentBlocker
                },
                player = PlayerState(),
            )
        }
        _auxState.update { aux ->
            aux.copy(
                searchQuery = "",
                isSearchExpanded = false,
                isFindInPageActive = false,
                findInPageQuery = "",
                findInPageActiveMatch = 0,
                findInPageTotalMatches = 0,
                mediaFallbackNotice = null,
            )
        }
    }

    fun onTogglePanicOnBackground(enabled: Boolean) {
        _appState.update { it.copy(security = it.security.copy(lockOnBackground = enabled)) }
        persistEncryptedState()
    }

    fun onAutoLockTimeoutChange(seconds: Int) {
        val clamped = seconds.coerceIn(0, 3600)
        _appState.update { it.copy(security = it.security.copy(autoLockTimeoutSeconds = clamped)) }
        persistEncryptedState()
    }

    fun onToggleWipeSessionOnLock(enabled: Boolean) {
        _appState.update { it.copy(preferences = it.preferences.copy(clearCookiesOnLock = enabled)) }
        persistEncryptedState()
    }

    fun onToggleBackupUnlockGesture(enabled: Boolean) {
        _auxState.update { it.copy(backupUnlockGestureEnabled = enabled) }
    }

    fun onToggleForceHttps(enabled: Boolean) {
        _appState.update { it.copy(preferences = it.preferences.copy(forceHttps = enabled)) }
        persistEncryptedState()
    }

    // --- Browser & Omnibox Intents ---

    fun onSearchQueryChange(query: String) {
        _auxState.update { it.copy(searchQuery = query) }
    }

    fun onSearchExpandedChange(expanded: Boolean) {
        _auxState.update { it.copy(isSearchExpanded = expanded) }
    }

    fun submitOmnibox(rawInput: String) {
        val resolvedUrl = resolveOmniboxInput(rawInput, _appState.value.preferences)
        _auxState.update { it.copy(searchQuery = resolvedUrl, isSearchExpanded = false, mediaFallbackNotice = null) }
        updateCurrentTab { tab ->
            tab.copy(
                url = resolvedUrl,
                title = resolvedUrl,
                isLoading = resolvedUrl != "about:blank",
                progress = 5,
                tabBlockedCount = 0,
                detectedStreams = emptyList(),
            )
        }
        if (resolvedUrl != "about:blank") {
            _events.tryEmit(AppUiEvent.LoadUrlInWebView(resolvedUrl))
        }
    }

    fun openNewTab(initialUrl: String = "about:blank") {
        val isDecoy = _appState.value.mode == AppMode.BROWSER_DECOY
        val tab = BrowserTab(
            id = UUID.randomUUID().toString(),
            url = initialUrl,
            title = if (initialUrl == "about:blank") "New Tab" else initialUrl,
            isDecoySpace = isDecoy,
        )
        _appState.update { state ->
            if (isDecoy) {
                state.copy(decoyTabs = state.decoyTabs + tab, activeDecoyTabId = tab.id)
            } else {
                state.copy(tabs = state.tabs + tab, activeTabId = tab.id)
            }
        }
        _auxState.update { it.copy(searchQuery = if (initialUrl == "about:blank") "" else initialUrl) }
        if (initialUrl != "about:blank") {
            _events.tryEmit(AppUiEvent.LoadUrlInWebView(initialUrl))
        }
    }

    fun selectTab(tabId: String) {
        val isDecoy = _appState.value.mode == AppMode.BROWSER_DECOY
        _appState.update { state ->
            if (isDecoy) state.copy(activeDecoyTabId = tabId) else state.copy(activeTabId = tabId)
        }
        val activeUrl = _appState.value.currentActiveTab?.url.orEmpty()
        _auxState.update { it.copy(searchQuery = if (activeUrl == "about:blank") "" else activeUrl) }
        if (activeUrl.startsWith("http")) {
            _events.tryEmit(AppUiEvent.LoadUrlInWebView(activeUrl))
        }
    }

    fun closeTab(tabId: String) {
        val isDecoy = _appState.value.mode == AppMode.BROWSER_DECOY
        _appState.update { state ->
            val current = if (isDecoy) state.decoyTabs else state.tabs
            val remaining = current.filterNot { it.id == tabId }.ifEmpty {
                listOf(
                    BrowserTab(
                        id = UUID.randomUUID().toString(),
                        url = "about:blank",
                        title = "New Tab",
                        isDecoySpace = isDecoy,
                    ),
                )
            }
            val nextActiveId = remaining.firstOrNull {
                it.id == (if (isDecoy) state.activeDecoyTabId else state.activeTabId)
            }?.id ?: remaining.first().id

            if (isDecoy) {
                state.copy(decoyTabs = remaining, activeDecoyTabId = nextActiveId)
            } else {
                state.copy(tabs = remaining, activeTabId = nextActiveId)
            }
        }
    }

    fun toggleDesktopSite() {
        var nextDesktop = false
        updateCurrentTab { tab ->
            nextDesktop = !tab.isDesktopUserAgent
            tab.copy(isDesktopUserAgent = nextDesktop)
        }
        _events.tryEmit(AppUiEvent.ApplyDesktopUserAgent(nextDesktop))
        _events.tryEmit(AppUiEvent.ReloadWebView)
    }

    fun onPageStarted(url: String) {
        updateCurrentTab { tab ->
            tab.copy(url = url, isLoading = true, progress = 15)
        }
        _auxState.update { it.copy(searchQuery = if (url == "about:blank") "" else url) }
    }

    fun onPageFinished(url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        updateCurrentTab { tab ->
            tab.copy(
                url = url,
                title = title.ifBlank { url },
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        _auxState.update { it.copy(isRefreshingPage = false) }
    }

    fun onPageProgress(progress: Int) {
        updateCurrentTab { tab ->
            tab.copy(progress = progress.coerceIn(0, 100), isLoading = progress < 100)
        }
    }

    fun onRequestBlocked(reason: BlockReason) {
        storage.incrementVolatileBlockedCount()
        updateCurrentTab { tab -> tab.copy(tabBlockedCount = tab.tabBlockedCount + 1) }
        _appState.update { state ->
            state.copy(
                contentBlocker = state.contentBlocker.copy(
                    sessionBlockedCount = state.contentBlocker.sessionBlockedCount + 1,
                    lifetimeBlockedCount = state.contentBlocker.lifetimeBlockedCount + 1,
                ),
            )
        }
        if (reason == BlockReason.REDIRECT_TRAP) {
            _auxState.update { aux ->
                aux.copy(
                    shieldPrefs = aux.shieldPrefs.copy(
                        redirectsBlockedCount = aux.shieldPrefs.redirectsBlockedCount + 1,
                    ),
                )
            }
        }
    }

    fun onMediaCaptured(media: DetectedMedia) {
        storage.putVolatileRequestHeaders(media.streamUrl, media.headers)
        updateCurrentTab { tab ->
            if (tab.detectedStreams.any { it.streamUrl == media.streamUrl }) {
                tab
            } else {
                tab.copy(detectedStreams = tab.detectedStreams + media)
            }
        }
    }

    fun onRefreshPage() {
        _auxState.update { it.copy(isRefreshingPage = true) }
        _events.tryEmit(AppUiEvent.ReloadWebView)
        viewModelScope.launch {
            delay(650L)
            _auxState.update { it.copy(isRefreshingPage = false) }
        }
    }

    fun onNavigateBack() {
        _events.tryEmit(AppUiEvent.GoBackWebView)
    }

    fun onNavigateForward() {
        _events.tryEmit(AppUiEvent.GoForwardWebView)
    }

    fun onToggleFindInPage() {
        val next = !_auxState.value.isFindInPageActive
        _auxState.update {
            it.copy(
                isFindInPageActive = next,
                findInPageQuery = if (next) it.findInPageQuery else "",
                findInPageActiveMatch = 0,
                findInPageTotalMatches = 0,
            )
        }
        if (!next) _events.tryEmit(AppUiEvent.ClearFindInPage)
    }

    fun onFindInPageQueryChange(query: String) {
        _auxState.update { it.copy(findInPageQuery = query) }
        _events.tryEmit(AppUiEvent.FindInPage(query))
    }

    fun onFindInPageResult(activeIndex: Int, totalCount: Int) {
        _auxState.update {
            it.copy(findInPageActiveMatch = activeIndex, findInPageTotalMatches = totalCount)
        }
    }

    fun onFindInPageStep(forward: Boolean) {
        _events.tryEmit(AppUiEvent.FindNext(forward))
    }

    // --- Bookmarks ---

    fun saveBookmark(bookmark: Bookmark) {
        _appState.update { state ->
            val exists = state.bookmarks.any { it.id == bookmark.id }
            val next = if (exists) {
                state.bookmarks.map { if (it.id == bookmark.id) bookmark else it }
            } else {
                listOf(bookmark) + state.bookmarks
            }
            state.copy(bookmarks = next)
        }
        persistEncryptedState()
    }

    fun deleteBookmark(bookmark: Bookmark) {
        _appState.update { state ->
            state.copy(bookmarks = state.bookmarks.filterNot { it.id == bookmark.id })
        }
        persistEncryptedState()
    }

    // --- Shield & Filter Controls ---

    fun toggleAllowlistForCurrentSite() {
        val host = extractNormalizedHost(_appState.value.currentActiveTab?.url) ?: return
        _appState.update { state ->
            val domains = state.contentBlocker.whitelistedDomains
            val next = if (host in domains) domains - host else domains + host
            state.copy(contentBlocker = state.contentBlocker.copy(whitelistedDomains = next))
        }
        persistEncryptedState()
        _events.tryEmit(AppUiEvent.ReloadWebView)
    }

    fun removeAllowlistDomain(domain: String) {
        _appState.update { state ->
            state.copy(
                contentBlocker = state.contentBlocker.copy(
                    whitelistedDomains = state.contentBlocker.whitelistedDomains - domain,
                ),
            )
        }
        persistEncryptedState()
    }

    fun toggleGlobalBlocker(enabled: Boolean) {
        _appState.update { it.copy(contentBlocker = it.contentBlocker.copy(isGlobalShieldEnabled = enabled)) }
        _auxState.update { it.copy(shieldPrefs = it.shieldPrefs.copy(isGlobalEnabled = enabled)) }
        _events.tryEmit(AppUiEvent.ReloadWebView)
    }

    fun toggleCosmeticFiltering(enabled: Boolean) {
        _auxState.update { it.copy(shieldPrefs = it.shieldPrefs.copy(isCosmeticFilteringEnabled = enabled)) }
        _events.tryEmit(AppUiEvent.ReloadWebView)
    }

    fun toggleAntiRedirect(enabled: Boolean) {
        _auxState.update { it.copy(shieldPrefs = it.shieldPrefs.copy(isAntiRedirectEnabled = enabled)) }
    }

    fun toggleBlockThirdPartyCookies(enabled: Boolean) {
        _appState.update { it.copy(preferences = it.preferences.copy(blockThirdPartyCookies = enabled)) }
        _auxState.update { it.copy(shieldPrefs = it.shieldPrefs.copy(isBlockThirdPartyCookies = enabled)) }
        persistEncryptedState()
    }

    fun toggleRefererStripping(enabled: Boolean) {
        _auxState.update { it.copy(isRefererStrippingEnabled = enabled) }
    }

    fun toggleDntGpcHeaders(enabled: Boolean) {
        _appState.update { it.copy(preferences = it.preferences.copy(doNotTrackEnabled = enabled)) }
        persistEncryptedState()
    }

    fun addCustomRule(rule: AdBlockRule) {
        _appState.update { state ->
            state.copy(
                contentBlocker = state.contentBlocker.copy(
                    customRules = listOf(rule) + state.contentBlocker.customRules,
                ),
            )
        }
        persistEncryptedState()
        _events.tryEmit(AppUiEvent.ReloadWebView)
    }

    fun toggleSubscription(subscriptionId: String, enabled: Boolean) {
        _appState.update { state ->
            val updated = state.contentBlocker.subscriptions.map { sub ->
                if (sub.id == subscriptionId) sub.copy(enabled = enabled) else sub
            }
            state.copy(contentBlocker = state.contentBlocker.copy(subscriptions = updated))
        }
        persistEncryptedState()
    }

    fun refreshFilterSubscriptions() {
        viewModelScope.launch {
            _appState.update { it.copy(contentBlocker = it.contentBlocker.copy(isUpdatingLists = true)) }
            delay(500L)
            val now = System.currentTimeMillis()
            _appState.update { state ->
                val refreshed = state.contentBlocker.subscriptions.map { sub ->
                    sub.copy(
                        lastUpdatedEpochMs = now,
                        ruleCount = starterRulesCache.count { it.subscriptionId == sub.id },
                    )
                }
                state.copy(
                    contentBlocker = state.contentBlocker.copy(
                        subscriptions = refreshed,
                        isUpdatingLists = false,
                    ),
                )
            }
            persistEncryptedState()
            emitMessage("Filter lists refreshed.")
        }
    }

    // --- Pro Media Player Intents ---

    fun openProPlayer(media: DetectedMedia) {
        val headers = storage.getVolatileRequestHeaders(media.streamUrl).ifEmpty { media.headers }
        _appState.update { state ->
            state.copy(
                mode = AppMode.PLAYER_FULLSCREEN,
                player = state.player.copy(
                    activeMedia = media,
                    isBuffering = true,
                    errorMessage = null,
                    availableResolutions = VideoResolution.entries,
                ),
            )
        }
        _auxState.update { it.copy(mediaFallbackNotice = null) }
        _events.tryEmit(AppUiEvent.StartMediaPlayback(media, headers))
    }

    fun closeProPlayer() {
        val keepPlayingAudio = _appState.value.player.isBackgroundAudioEnabled
        if (!keepPlayingAudio) {
            _events.tryEmit(AppUiEvent.PauseMedia)
        }
        _appState.update { state ->
            val returnMode = if (state.decoyTabs.any { it.id == state.activeDecoyTabId } &&
                state.tabs.isEmpty()
            ) {
                AppMode.BROWSER_DECOY
            } else {
                AppMode.BROWSER_PRIMARY
            }
            state.copy(mode = returnMode)
        }
    }

    fun onPlayerPlaybackUpdate(isPlaying: Boolean, isBuffering: Boolean, positionMs: Long, durationMs: Long) {
        _appState.update { state ->
            state.copy(
                player = state.player.copy(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    currentPositionMs = positionMs,
                    durationMs = durationMs,
                ),
            )
        }
        _auxState.update { aux ->
            aux.copy(
                gestureState = aux.gestureState.copy(
                    positionSec = positionMs / 1000.0,
                    durationSec = durationMs / 1000.0,
                ),
            )
        }
    }

    fun onPlayerTogglePlayPause() {
        _events.tryEmit(AppUiEvent.ToggleMediaPlayPause)
    }

    fun onPlayerSeekTo(positionMs: Long) {
        _events.tryEmit(AppUiEvent.SeekMedia(positionMs))
    }

    fun onPlayerSeekDeltaSeconds(deltaSeconds: Int) {
        val current = _appState.value.player
        val durationSec = current.durationMs / 1000.0
        val updated = applyPlayerGesture(
            current = _auxState.value.gestureState.copy(
                positionSec = current.currentPositionMs / 1000.0,
                durationSec = durationSec,
            ),
            zone = GestureZone.CENTER,
            axis = GestureAxis.HORIZONTAL,
            deltaNormalized = deltaSeconds / 90.0,
        )
        _auxState.update { it.copy(gestureState = updated) }
        if (durationSec > 0.0) {
            _events.tryEmit(AppUiEvent.SeekMedia((updated.positionSec * 1000.0).toLong()))
        }
    }

    fun onPlayerSelectSpeed(speed: Float) {
        val isLive = _appState.value.player.durationMs <= 0L
        val effective = if (isLive) 1.0f else speed.coerceIn(0.5f, 3.0f)
        _appState.update { it.copy(player = it.player.copy(playbackSpeed = effective)) }
        _events.tryEmit(AppUiEvent.SetMediaSpeed(effective, isLive))
    }

    fun onPlayerAudioBoostChange(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        _auxState.update { it.copy(audioBoostPercent = clamped) }
        _events.tryEmit(AppUiEvent.SetMediaBoost(clamped))
    }

    fun onPlayerSelectQuality(resolution: VideoResolution) {
        _appState.update { it.copy(player = it.player.copy(selectedResolution = resolution)) }
        _events.tryEmit(AppUiEvent.SetMediaResolution(resolution))
    }

    fun onPlayerToggleBackgroundAudio() {
        _appState.update { state ->
            state.copy(
                player = state.player.copy(
                    isBackgroundAudioEnabled = !state.player.isBackgroundAudioEnabled,
                ),
            )
        }
    }

    fun onPlayerEnterPip() {
        _events.tryEmit(AppUiEvent.RequestPipMode)
    }

    fun onPlayerForbiddenFallback(message: String) {
        _auxState.update { it.copy(mediaFallbackNotice = message) }
        emitMessage(message)
        closeProPlayer()
    }

    // --- Downloads ---

    fun onDownloadStarted(fileName: String, url: String, totalBytes: Long) {
        val host = extractNormalizedHost(url) ?: "download"
        val item = SandboxDownloadItem(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            sourceHost = host,
            downloadedBytes = 0L,
            totalBytes = totalBytes,
            status = SandboxDownloadStatus.DOWNLOADING,
        )
        _auxState.update { it.copy(downloads = listOf(item) + it.downloads) }
    }

    fun onDownloadProgress(fileName: String, downloadedBytes: Long, totalBytes: Long, completed: Boolean) {
        _auxState.update { aux ->
            aux.copy(
                downloads = aux.downloads.map { item ->
                    if (item.fileName == fileName) {
                        item.copy(
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes,
                            status = if (completed) {
                                SandboxDownloadStatus.COMPLETED
                            } else {
                                SandboxDownloadStatus.DOWNLOADING
                            },
                        )
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun onDownloadPauseResume(target: SandboxDownloadItem) {
        _auxState.update { aux ->
            aux.copy(
                downloads = aux.downloads.map { item ->
                    if (item.id == target.id) {
                        item.copy(
                            status = if (item.status == SandboxDownloadStatus.DOWNLOADING) {
                                SandboxDownloadStatus.PAUSED
                            } else {
                                SandboxDownloadStatus.DOWNLOADING
                            },
                        )
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun onDownloadCancelOrDelete(target: SandboxDownloadItem) {
        _auxState.update { aux ->
            aux.copy(downloads = aux.downloads.filterNot { it.id == target.id })
        }
    }

    // --- Search Engine & Backup Codec ---

    fun saveSearchEngineTemplate(template: String) {
        _appState.update { state ->
            state.copy(preferences = state.preferences.copy(searchEngineTemplate = template))
        }
        persistEncryptedState()
    }

    fun exportBackupJson(passphrase: String?): String {
        val state = _appState.value
        val payload = BackupPayload(
            schemaVersion = BackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = System.currentTimeMillis(),
            bookmarks = state.bookmarks,
            customRules = state.contentBlocker.customRules,
            subscriptions = state.contentBlocker.subscriptions,
            whitelistedDomains = state.contentBlocker.whitelistedDomains,
            preferences = state.preferences,
        )
        return BackupCodec.encode(payload, passphrase)
    }

    fun importBackupJsonAtomic(rawJson: String, passphrase: String?): Boolean {
        return when (val decoded = BackupCodec.decodeAndValidate(rawJson, passphrase)) {
            is BackupDecodeResult.Error -> {
                _auxState.update { it.copy(backupValidationError = decoded.message) }
                false
            }
            is BackupDecodeResult.Success -> {
                val payload = decoded.payload
                _appState.update { state ->
                    state.copy(
                        bookmarks = payload.bookmarks,
                        preferences = payload.preferences,
                        contentBlocker = state.contentBlocker.copy(
                            customRules = payload.customRules,
                            subscriptions = payload.subscriptions,
                            whitelistedDomains = payload.whitelistedDomains,
                        ),
                    )
                }
                _auxState.update { it.copy(backupValidationError = null) }
                persistEncryptedState()
                emitMessage("Backup restored successfully.")
                true
            }
        }
    }

    // --- Helpers ---

    private fun updateCurrentTab(transform: (BrowserTab) -> BrowserTab) {
        _appState.update { state ->
            val isDecoy = state.mode == AppMode.BROWSER_DECOY
            val currentList = if (isDecoy) state.decoyTabs else state.tabs
            val activeId = (if (isDecoy) state.activeDecoyTabId else state.activeTabId)
                ?: currentList.firstOrNull()?.id
                ?: return@update state
            val updatedList = currentList.map { if (it.id == activeId) transform(it) else it }
            if (isDecoy) {
                state.copy(decoyTabs = updatedList)
            } else {
                state.copy(tabs = updatedList)
            }
        }
    }

    private fun persistEncryptedState() {
        val state = _appState.value
        val redirects = _auxState.value.shieldPrefs.redirectsBlockedCount
        viewModelScope.launch {
            storage.saveEncryptedState(
                EncryptedPersistedState(
                    security = state.security,
                    bookmarks = state.bookmarks,
                    browserPrefs = state.preferences,
                    allowlistedDomains = state.contentBlocker.whitelistedDomains,
                    subscriptions = state.contentBlocker.subscriptions,
                    customRules = state.contentBlocker.customRules,
                    lifetimeBlockedCount = state.contentBlocker.lifetimeBlockedCount,
                    redirectsBlockedCount = redirects,
                ),
            )
        }
    }

    private fun emitMessage(message: String) {
        _events.tryEmit(AppUiEvent.ShowMessage(message))
    }

    private fun formatPlainDouble(value: Double): String {
        val res = evaluateArithmetic(value.toString())
        return res.value ?: "0"
    }
}
