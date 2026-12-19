package com.slatecalc.app

import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.PlayerView
import com.slatecalc.app.data.browser.WebEngineAdapter
import com.slatecalc.app.data.browser.WebEngineCallbacks
import com.slatecalc.app.data.player.MediaPlayerAdapter
import com.slatecalc.app.data.player.MediaPlayerCallbacks
import com.slatecalc.app.data.sensors.PanicSensorBridge
import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.domain.model.SecurityLockReason
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.slatecalc.app.ui.motion.AppSwitcherPrivacyOverlay
import com.slatecalc.app.ui.screens.OnboardingScreen
import com.slatecalc.app.ui.shell.AppShell
import com.slatecalc.app.ui.shell.AppShellState
import com.slatecalc.app.ui.theme.SlateTheme
import com.slatecalc.app.ui.viewmodel.AppUiEvent
import com.slatecalc.app.ui.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    private lateinit var webEngineAdapter: WebEngineAdapter
    private lateinit var mediaPlayerAdapter: MediaPlayerAdapter
    private lateinit var panicSensorBridge: PanicSensorBridge
    private var isAppObscured by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splashScreen.setKeepOnScreenCondition { !viewModel.auxState.value.isHydrated }

        webEngineAdapter = WebEngineAdapter(
            context = this,
            callbacks = WebEngineCallbacks(
                getBlockerState = { viewModel.appState.value.contentBlocker },
                getActiveRules = { viewModel.getCombinedActiveRules() },
                getPreferences = { viewModel.appState.value.preferences },
                isCosmeticEnabled = { viewModel.auxState.value.shieldPrefs.isCosmeticFilteringEnabled },
                isAntiRedirectEnabled = { viewModel.auxState.value.shieldPrefs.isAntiRedirectEnabled },
                isRefererStrippingEnabled = { viewModel.auxState.value.isRefererStrippingEnabled },
                onPageStarted = { url -> viewModel.onPageStarted(url) },
                onPageFinished = { url, title, canBack, canFwd ->
                    viewModel.onPageFinished(url, title, canBack, canFwd)
                },
                onProgressChanged = { progress -> viewModel.onPageProgress(progress) },
                onRequestBlocked = { reason -> viewModel.onRequestBlocked(reason) },
                onMediaDetected = { media -> viewModel.onMediaCaptured(media) },
                onFindResult = { active, total -> viewModel.onFindInPageResult(active, total) },
                onDownloadStarted = { name, url, total -> viewModel.onDownloadStarted(name, url, total) },
                onDownloadProgress = { name, done, total, completed ->
                    viewModel.onDownloadProgress(name, done, total, completed)
                },
            ),
        )

        mediaPlayerAdapter = MediaPlayerAdapter(
            context = this,
            callbacks = MediaPlayerCallbacks(
                onPlaybackStateChanged = { playing, buffering, pos, dur ->
                    viewModel.onPlayerPlaybackUpdate(playing, buffering, pos, dur)
                },
                onForbiddenFallback = { msg -> viewModel.onPlayerForbiddenFallback(msg) },
                onError = { msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() },
            ),
        )

        panicSensorBridge = PanicSensorBridge(
            context = this,
            onPanicTriggered = {
                if (viewModel.appState.value.mode != AppMode.CALCULATOR) {
                    viewModel.lockOrPanic(SecurityLockReason.PANIC_GESTURE)
                }
            },
            onAutoLockTimeout = {
                if (viewModel.appState.value.mode != AppMode.CALCULATOR) {
                    viewModel.lockOrPanic(SecurityLockReason.BACKGROUND_TIMEOUT)
                }
            },
        )

        setContent {
            SlateTheme {
                SlateAppRoot(
                    viewModel = viewModel,
                    webEngineAdapter = webEngineAdapter,
                    mediaPlayerAdapter = mediaPlayerAdapter,
                    isAppObscured = isAppObscured,
                    onApplyMask = ::applyRecentAppsMaskIfNeeded,
                    onRequestPip = { mediaPlayerAdapter.enterPictureInPicture(this) },
                    onShowToast = { msg -> Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isAppObscured = false
        panicSensorBridge.onAppForegrounded()
        val isProtectedMode = viewModel.appState.value.mode != AppMode.CALCULATOR
        if (!isProtectedMode) {
            applyRecentAppsMaskIfNeeded(mask = false)
        }
        if (viewModel.appState.value.security.panicFlipEnabled) {
            panicSensorBridge.startShakeDetection()
        }
    }

    override fun onPause() {
        super.onPause()
        panicSensorBridge.stopShakeDetection()
        val security = viewModel.appState.value.security
        val isProtectedMode = viewModel.appState.value.mode != AppMode.CALCULATOR
        if (isProtectedMode && security.maskRecentAppsSnapshot) {
            isAppObscured = true
            applyRecentAppsMaskIfNeeded(mask = true)
        } else {
            applyRecentAppsMaskIfNeeded(mask = false)
        }
        if (isProtectedMode) {
            panicSensorBridge.onAppBackgrounded(
                panicOnBackground = security.lockOnBackground,
                autoLockTimeoutSeconds = security.autoLockTimeoutSeconds,
            )
        }
    }

    override fun onStop() {
        super.onStop()
        val state = viewModel.appState.value
        if (state.mode != AppMode.CALCULATOR && !state.player.isBackgroundAudioEnabled) {
            mediaPlayerAdapter.pause()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        val security = viewModel.appState.value.security
        val isProtectedMode = viewModel.appState.value.mode != AppMode.CALCULATOR
        if (!hasFocus && isProtectedMode && security.maskRecentAppsSnapshot) {
            isAppObscured = true
            applyRecentAppsMaskIfNeeded(mask = true)
        } else if (hasFocus) {
            isAppObscured = false
            if (!isProtectedMode) {
                applyRecentAppsMaskIfNeeded(mask = false)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        panicSensorBridge.release()
        mediaPlayerAdapter.release()
        webEngineAdapter.release()
    }

    private fun applyRecentAppsMaskIfNeeded(mask: Boolean) {
        if (mask) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

@Composable
private fun SlateAppRoot(
    viewModel: AppViewModel,
    webEngineAdapter: WebEngineAdapter,
    mediaPlayerAdapter: MediaPlayerAdapter,
    isAppObscured: Boolean,
    onApplyMask: (Boolean) -> Unit,
    onRequestPip: () -> Unit,
    onShowToast: (String) -> Unit,
) {
    val appState by viewModel.appState.collectAsStateWithLifecycle()
    val auxState by viewModel.auxState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AppUiEvent.ShowMessage -> onShowToast(event.message)
                is AppUiEvent.LoadUrlInWebView -> webEngineAdapter.loadUrl(event.url)
                AppUiEvent.ReloadWebView -> webEngineAdapter.reload()
                AppUiEvent.GoBackWebView -> webEngineAdapter.goBack()
                AppUiEvent.GoForwardWebView -> webEngineAdapter.goForward()
                is AppUiEvent.ApplyDesktopUserAgent -> {
                    webEngineAdapter.webView?.let { webEngineAdapter.applyUserAgent(it, event.isDesktop) }
                }
                is AppUiEvent.FindInPage -> webEngineAdapter.findInPage(event.query)
                is AppUiEvent.FindNext -> webEngineAdapter.findNextMatch(event.forward)
                AppUiEvent.ClearFindInPage -> webEngineAdapter.clearFindMatches()
                is AppUiEvent.StartMediaPlayback -> mediaPlayerAdapter.playMedia(event.media, event.headers)
                AppUiEvent.ToggleMediaPlayPause -> mediaPlayerAdapter.togglePlayPause()
                AppUiEvent.PauseMedia -> mediaPlayerAdapter.pause()
                AppUiEvent.StopMedia -> mediaPlayerAdapter.stopAndReset()
                is AppUiEvent.SeekMedia -> mediaPlayerAdapter.seekTo(event.positionMs)
                is AppUiEvent.SetMediaSpeed -> mediaPlayerAdapter.setPlaybackSpeed(event.speed, event.isLive)
                is AppUiEvent.SetMediaBoost -> mediaPlayerAdapter.setAudioBoostPercent(event.percent)
                is AppUiEvent.SetMediaResolution -> mediaPlayerAdapter.setResolution(event.resolution)
                is AppUiEvent.SetAppSwitcherMask -> onApplyMask(event.masked)
                AppUiEvent.RequestPipMode -> onRequestPip()
                AppUiEvent.WipeWebArtifacts -> webEngineAdapter.wipeWebSessionData()
            }
        }
    }

    val isDecoy = appState.mode == AppMode.BROWSER_DECOY
    val activeTabs = if (isDecoy) appState.decoyTabs else appState.tabs
    val activeTabId = if (isDecoy) appState.activeDecoyTabId else appState.activeTabId
    val currentTab = appState.currentActiveTab

    val shellState = AppShellState(
        appMode = appState.mode,
        calculatorDisplay = appState.calculator.displayResult,
        isScientificExpanded = appState.calculator.isScientificExpanded,
        calculatorState = appState.calculator,
        securityConfig = appState.security,
        preferences = appState.preferences,
        searchQuery = auxState.searchQuery,
        isSearchExpanded = auxState.isSearchExpanded,
        isFindInPageActive = auxState.isFindInPageActive,
        findInPageQuery = auxState.findInPageQuery,
        findInPageActiveMatch = auxState.findInPageActiveMatch,
        findInPageTotalMatches = auxState.findInPageTotalMatches,
        isRefreshingPage = auxState.isRefreshingPage,
        tabs = activeTabs,
        activeTabId = activeTabId,
        bookmarks = appState.bookmarks,
        contentBlocker = appState.contentBlocker,
        shieldPrefs = auxState.shieldPrefs,
        downloads = auxState.downloads,
        playerState = appState.player,
        audioBoostPercent = auxState.audioBoostPercent,
        backupSelectedFileName = auxState.backupSelectedFileName,
        backupValidationError = auxState.backupValidationError,
        mediaFallbackNotice = auxState.mediaFallbackNotice,
        openTabCount = activeTabs.size,
        blockedOnTabCount = currentTab?.tabBlockedCount ?: 0,
        sessionBlockedCount = appState.contentBlocker.sessionBlockedCount,
        hasDetectedMedia = currentTab?.detectedStreams?.isNotEmpty() == true,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AppShell(
            state = shellState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSearchSubmit = viewModel::submitOmnibox,
        onSearchExpandedChange = viewModel::onSearchExpandedChange,
        onRefreshPage = viewModel::onRefreshPage,
        onToggleFindInPage = viewModel::onToggleFindInPage,
        onSessionSwitcherClick = {},
        onSpeedDialFabClick = {},
        onSelectCalculatorStandard = { viewModel.onCalcToggleScientific(false) },
        onSelectCalculatorScientific = { viewModel.onCalcToggleScientific(true) },
        onQuickLock = { viewModel.lockOrPanic(SecurityLockReason.MANUAL) },
        onExitPlayerFullscreen = viewModel::closeProPlayer,
        onCalcDigitOrSymbol = viewModel::onCalcDigitOrSymbol,
        onCalcScientificToken = viewModel::onCalcScientificToken,
        onCalcToggleDegreeMode = viewModel::onCalcToggleDegreeMode,
        onCalcClearClick = viewModel::onCalcClear,
        onCalcClearLongPress = {},
        onCalcBackspaceClick = viewModel::onCalcBackspace,
        onCalcParenthesisClick = viewModel::onCalcParenthesis,
        onCalcPercentClick = viewModel::onCalcPercent,
        onCalcEqualsClick = viewModel::onCalcEquals,
        onCalcMemoryAction = viewModel::onCalcMemoryAction,
        onCalcToggleScientific = { viewModel.onCalcToggleScientific() },
        onCalcSelectHistoryEntry = viewModel::onCalcSelectHistoryEntry,
        onCalcClearHistory = viewModel::onCalcClearHistory,
        onCalcFiveTapResult = {},
        onCalcPanicReset = { viewModel.lockOrPanic(SecurityLockReason.PANIC_GESTURE) },
        onNavigateBack = viewModel::onNavigateBack,
        onNavigateForward = viewModel::onNavigateForward,
        onNewTab = { viewModel.openNewTab() },
        onSelectTab = viewModel::selectTab,
        onCloseTab = viewModel::closeTab,
        onToggleDesktopSite = viewModel::toggleDesktopSite,
        onToggleAllowlistSite = viewModel::toggleAllowlistForCurrentSite,
        onOpenMediaStreams = {},
        onOpenMediaStream = viewModel::openProPlayer,
        onOpenBookmark = { bookmark -> viewModel.submitOmnibox(bookmark.url) },
        onSaveBookmark = viewModel::saveBookmark,
        onEditBookmark = {},
        onDeleteBookmark = viewModel::deleteBookmark,
        onToggleGlobalBlocker = viewModel::toggleGlobalBlocker,
        onToggleCosmeticFiltering = viewModel::toggleCosmeticFiltering,
        onToggleAntiRedirect = viewModel::toggleAntiRedirect,
        onToggleBlockThirdPartyCookies = viewModel::toggleBlockThirdPartyCookies,
        onToggleRefererStripping = viewModel::toggleRefererStripping,
        onToggleDntGpcHeaders = viewModel::toggleDntGpcHeaders,
        onAddCustomRule = viewModel::addCustomRule,
        onToggleSubscription = viewModel::toggleSubscription,
        onRefreshSubscriptions = viewModel::refreshFilterSubscriptions,
        onRemoveWhitelistDomain = viewModel::removeAllowlistDomain,
        onDownloadPauseResume = viewModel::onDownloadPauseResume,
        onDownloadCancel = viewModel::onDownloadCancelOrDelete,
        onDownloadDelete = viewModel::onDownloadCancelOrDelete,
        onPlayerTogglePlayPause = viewModel::onPlayerTogglePlayPause,
        onPlayerSeekTo = viewModel::onPlayerSeekTo,
        onPlayerSeekDeltaSeconds = viewModel::onPlayerSeekDeltaSeconds,
        onPlayerCycleSpeed = {},
        onPlayerSelectSpeed = viewModel::onPlayerSelectSpeed,
        onPlayerCycleAudioBoost = {},
        onPlayerAudioBoostChange = viewModel::onPlayerAudioBoostChange,
        onPlayerCycleQuality = {},
        onPlayerSelectQuality = viewModel::onPlayerSelectQuality,
        onPlayerToggleBackgroundAudio = viewModel::onPlayerToggleBackgroundAudio,
        onPlayerEnterPip = viewModel::onPlayerEnterPip,
        onTogglePanicOnBackground = viewModel::onTogglePanicOnBackground,
        onAutoLockTimeoutChange = viewModel::onAutoLockTimeoutChange,
        onToggleWipeSessionOnLock = viewModel::onToggleWipeSessionOnLock,
        onToggleBackupUnlockGesture = viewModel::onToggleBackupUnlockGesture,
        onToggleForceHttps = viewModel::onToggleForceHttps,
        onSavePins = viewModel::savePins,
        onVerifyBackupGesturePin = viewModel::verifyBackupGesturePin,
        onFindInPageQueryChange = viewModel::onFindInPageQueryChange,
        onFindInPagePrev = { viewModel.onFindInPageStep(false) },
        onFindInPageNext = { viewModel.onFindInPageStep(true) },
        onSaveSearchEngineTemplate = viewModel::saveSearchEngineTemplate,
        webContentSlot = { tab ->
            AndroidView(
                factory = { webEngineAdapter.createOrReuseWebView(tab.isDesktopUserAgent) },
                update = { view ->
                    webEngineAdapter.applyUserAgent(view, tab.isDesktopUserAgent)
                    if (tab.url.startsWith("http") && view.url != tab.url) {
                        webEngineAdapter.loadUrl(tab.url)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        },
        playerSurfaceSlot = {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = mediaPlayerAdapter.ensurePlayer()
                    }
                },
                update = { pv ->
                    pv.player = mediaPlayerAdapter.ensurePlayer()
                },
                modifier = Modifier.fillMaxSize(),
            )
        },
    )

        AnimatedVisibility(
            visible = auxState.isHydrated && auxState.showOnboarding,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            OnboardingScreen(
                onSavePins = viewModel::savePins,
                onFinish = viewModel::completeOnboarding,
            )
        }

        AppSwitcherPrivacyOverlay(
            visible = isAppObscured &&
                appState.mode != AppMode.CALCULATOR &&
                appState.security.maskRecentAppsSnapshot,
        )
    }
}
