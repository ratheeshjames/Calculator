package com.slatecalc.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.AppMode
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.BrowserTab
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.domain.model.CalculatorState
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.DetectedMedia
import com.slatecalc.app.domain.model.PlayerState
import com.slatecalc.app.domain.model.SecurityConfig
import com.slatecalc.app.domain.model.VideoResolution
import com.slatecalc.app.ui.components.CalcMemoryAction
import com.slatecalc.app.ui.components.SpeedDialFab
import com.slatecalc.app.ui.components.SpeedDialScrim
import com.slatecalc.app.ui.components.WorkspaceBottomBar
import com.slatecalc.app.ui.components.WorkspaceDrawerContent
import com.slatecalc.app.ui.components.WorkspaceSearchBar
import com.slatecalc.app.ui.modals.AddEditBookmarkDialog
import com.slatecalc.app.ui.modals.BackupDialogMode
import com.slatecalc.app.ui.modals.BackupGesturePinOverlay
import com.slatecalc.app.ui.modals.BackupPassphraseDialog
import com.slatecalc.app.ui.modals.ConfirmWipeDataDialog
import com.slatecalc.app.ui.modals.FindInPagePillBar
import com.slatecalc.app.ui.modals.MediaPickerSheet
import com.slatecalc.app.ui.modals.PinSetupDialog
import com.slatecalc.app.ui.modals.PlayerControlPopoverSheet
import com.slatecalc.app.ui.modals.SearchEngineSelectorDialog
import com.slatecalc.app.ui.modals.SessionSwitcherSheet
import com.slatecalc.app.ui.modals.ShieldControlSheet
import com.slatecalc.app.ui.modals.SiteShieldState
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.navigation.AppDestination
import com.slatecalc.app.ui.screens.BookmarksScreen
import com.slatecalc.app.ui.screens.BrowserHomeScreen
import com.slatecalc.app.ui.screens.CalculatorScreen
import com.slatecalc.app.ui.screens.DownloadsScreen
import com.slatecalc.app.ui.screens.HistoryPlaceholderScreen
import com.slatecalc.app.ui.screens.ProPlayerScreen
import com.slatecalc.app.ui.screens.SandboxDownloadItem
import com.slatecalc.app.ui.screens.SettingsPlaceholderScreen
import com.slatecalc.app.ui.screens.ShieldListsScreen
import com.slatecalc.app.ui.screens.ShieldPreferencesState
import com.slatecalc.app.ui.screens.TabsScreen
import kotlinx.coroutines.launch

data class AppShellState(
    val appMode: AppMode = AppMode.CALCULATOR,
    val calculatorDisplay: String = "0",
    val isScientificExpanded: Boolean = false,
    val calculatorState: CalculatorState = CalculatorState(
        displayResult = calculatorDisplay,
        isScientificExpanded = isScientificExpanded,
    ),
    val securityConfig: SecurityConfig = SecurityConfig(),
    val preferences: BrowserPreferences = BrowserPreferences(),
    val searchQuery: String = "",
    val isSearchExpanded: Boolean = false,
    val isFindInPageActive: Boolean = false,
    val findInPageQuery: String = "",
    val findInPageActiveMatch: Int = 0,
    val findInPageTotalMatches: Int = 0,
    val isRefreshingPage: Boolean = false,
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val contentBlocker: ContentBlockerState = ContentBlockerState(),
    val shieldPrefs: ShieldPreferencesState = ShieldPreferencesState(),
    val downloads: List<SandboxDownloadItem> = emptyList(),
    val playerState: PlayerState = PlayerState(),
    val audioBoostPercent: Int = 100,
    val backupSelectedFileName: String? = null,
    val backupValidationError: String? = null,
    val mediaFallbackNotice: String? = null,
    val openTabCount: Int = tabs.size,
    val blockedOnTabCount: Int = 0,
    val sessionBlockedCount: Int = contentBlocker.sessionBlockedCount,
    val hasDetectedMedia: Boolean = false,
    val searchSuggestions: List<String> = emptyList(),
)

private enum class ActiveConfirmWipeTarget {
    NONE,
    CALC_HISTORY,
    DOWNLOAD_ITEM,
}

private enum class ShellMode {
    CALCULATOR,
    BROWSER_WORKSPACE,
    PLAYER_FULLSCREEN,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppShell(
    state: AppShellState,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    onRefreshPage: () -> Unit,
    onToggleFindInPage: () -> Unit,
    onSessionSwitcherClick: () -> Unit,
    onSpeedDialFabClick: () -> Unit,
    onSelectCalculatorStandard: () -> Unit,
    onSelectCalculatorScientific: () -> Unit,
    onQuickLock: () -> Unit,
    onExitPlayerFullscreen: () -> Unit,
    onCalcDigitOrSymbol: (String) -> Unit = {},
    onCalcScientificToken: (String) -> Unit = {},
    onCalcToggleDegreeMode: () -> Unit = {},
    onCalcClearClick: () -> Unit = {},
    onCalcClearLongPress: () -> Unit = {},
    onCalcBackspaceClick: () -> Unit = {},
    onCalcParenthesisClick: () -> Unit = {},
    onCalcPercentClick: () -> Unit = {},
    onCalcEqualsClick: () -> Unit = {},
    onCalcMemoryAction: (CalcMemoryAction) -> Unit = {},
    onCalcToggleScientific: () -> Unit = onSelectCalculatorScientific,
    onCalcSelectHistoryEntry: (CalcHistoryEntry) -> Unit = {},
    onCalcClearHistory: () -> Unit = {},
    onCalcFiveTapResult: () -> Unit = {},
    onCalcPanicReset: () -> Unit = onQuickLock,
    onNavigateBack: () -> Unit = {},
    onNavigateForward: () -> Unit = {},
    onNewTab: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onToggleDesktopSite: () -> Unit = {},
    onToggleAllowlistSite: () -> Unit = {},
    onOpenMediaStreams: () -> Unit = {},
    onOpenMediaStream: (DetectedMedia) -> Unit = {},
    onOpenBookmark: (Bookmark) -> Unit = {},
    onSaveBookmark: (Bookmark) -> Unit = {},
    onEditBookmark: (Bookmark) -> Unit = {},
    onDeleteBookmark: (Bookmark) -> Unit = {},
    onToggleGlobalBlocker: (Boolean) -> Unit = {},
    onToggleCosmeticFiltering: (Boolean) -> Unit = {},
    onToggleAntiRedirect: (Boolean) -> Unit = {},
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit = {},
    onToggleRefererStripping: (Boolean) -> Unit = {},
    onToggleDntGpcHeaders: (Boolean) -> Unit = {},
    onAddCustomRule: (AdBlockRule) -> Unit = {},
    onToggleSubscription: (String, Boolean) -> Unit = { _, _ -> },
    onRefreshSubscriptions: () -> Unit = {},
    onRemoveWhitelistDomain: (String) -> Unit = {},
    onDownloadPauseResume: (SandboxDownloadItem) -> Unit = {},
    onDownloadCancel: (SandboxDownloadItem) -> Unit = {},
    onDownloadDelete: (SandboxDownloadItem) -> Unit = {},
    onPlayerTogglePlayPause: () -> Unit = {},
    onPlayerSeekTo: (Long) -> Unit = {},
    onPlayerSeekDeltaSeconds: (Int) -> Unit = {},
    onPlayerCycleSpeed: () -> Unit = {},
    onPlayerSelectSpeed: (Float) -> Unit = {},
    onPlayerCycleAudioBoost: () -> Unit = {},
    onPlayerAudioBoostChange: (Int) -> Unit = {},
    onPlayerCycleQuality: () -> Unit = {},
    onPlayerSelectQuality: (VideoResolution) -> Unit = {},
    onPlayerToggleBackgroundAudio: () -> Unit = {},
    onPlayerEnterPip: () -> Unit = {},
    onTogglePanicOnBackground: (Boolean) -> Unit = {},
    onAutoLockTimeoutChange: (Int) -> Unit = {},
    onToggleWipeSessionOnLock: (Boolean) -> Unit = {},
    onToggleBackupUnlockGesture: (Boolean) -> Unit = {},
    onToggleForceHttps: (Boolean) -> Unit = {},
    onSavePins: (primaryPin: String, decoyPin: String?) -> Unit = { _, _ -> },
    onVerifyBackupGesturePin: (String) -> Boolean = { false },
    onLaunchBackupFilePicker: (BackupDialogMode) -> Unit = {},
    onExportBackupConfirmed: (passphrase: String?) -> Unit = {},
    onImportBackupConfirmed: (passphrase: String?) -> Unit = {},
    onFindInPageQueryChange: (String) -> Unit = {},
    onFindInPagePrev: () -> Unit = {},
    onFindInPageNext: () -> Unit = {},
    onSaveSearchEngineTemplate: (String) -> Unit = {},
    webContentSlot: (@Composable (BrowserTab) -> Unit)? = null,
    playerSurfaceSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotionEnabled()

    var isSpeedDialExpanded by remember { mutableStateOf(false) }
    var isCurrentListScrolled by remember { mutableStateOf(false) }
    var calculatorSubRoute by rememberSaveable { mutableStateOf("calculator") }

    // Modal visibility state (safe across configuration changes where primitive)
    var showSessionSwitcherSheet by rememberSaveable { mutableStateOf(false) }
    var showShieldControlSheet by rememberSaveable { mutableStateOf(false) }
    var showMediaPickerSheet by rememberSaveable { mutableStateOf(false) }
    var showPinSetupDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupPinOverlay by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showSearchEngineDialog by rememberSaveable { mutableStateOf(false) }
    var showPlayerControlsSheet by rememberSaveable { mutableStateOf(false) }
    var showBookmarkDialog by rememberSaveable { mutableStateOf(false) }
    var editingBookmark by remember { mutableStateOf<Bookmark?>(null) }

    var pendingWipeTarget by remember { mutableStateOf(ActiveConfirmWipeTarget.NONE) }
    var pendingDeleteDownload by remember { mutableStateOf<SandboxDownloadItem?>(null) }

    // Local fallback privacy toggles so UI feels responsive even before repository wiring
    var localPanicOnBg by rememberSaveable { mutableStateOf(state.securityConfig.lockOnBackground) }
    var localAutoLockTimeout by rememberSaveable { mutableIntStateOf(state.securityConfig.autoLockTimeoutSeconds) }
    var localWipeOnLock by rememberSaveable { mutableStateOf(state.preferences.clearCookiesOnLock) }
    var localBackupGestureEnabled by rememberSaveable { mutableStateOf(true) }
    var localForceHttps by rememberSaveable { mutableStateOf(state.preferences.forceHttps) }
    var localRefererStripping by rememberSaveable { mutableStateOf(true) }
    var localDntGpcHeaders by rememberSaveable { mutableStateOf(state.preferences.doNotTrackEnabled) }
    var localFindQuery by rememberSaveable { mutableStateOf(state.findInPageQuery) }

    val shellMode = when (state.appMode) {
        AppMode.CALCULATOR -> ShellMode.CALCULATOR
        AppMode.BROWSER_PRIMARY,
        AppMode.BROWSER_DECOY -> ShellMode.BROWSER_WORKSPACE
        AppMode.PLAYER_FULLSCREEN -> ShellMode.PLAYER_FULLSCREEN
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = when (shellMode) {
        ShellMode.CALCULATOR -> when (calculatorSubRoute) {
            "history" -> AppDestination.History
            "settings" -> AppDestination.Settings
            else -> AppDestination.Calculator
        }
        ShellMode.PLAYER_FULLSCREEN -> AppDestination.PlayerFullscreen
        ShellMode.BROWSER_WORKSPACE -> backStackEntry.toAppDestination(fallbackMode = state.appMode)
    }

    val isUnlockedBrowserMode = shellMode == ShellMode.BROWSER_WORKSPACE
    val isDecoyMode = state.appMode == AppMode.BROWSER_DECOY
    val isFullscreenPlayer = shellMode == ShellMode.PLAYER_FULLSCREEN

    val activeTab = remember(state.tabs, state.activeTabId) {
        state.tabs.firstOrNull { it.id == state.activeTabId } ?: state.tabs.firstOrNull()
    }
    val activeHost = remember(activeTab?.url) {
        extractHostOrNull(activeTab?.url)
    }
    val isActiveSiteAllowlisted = activeHost != null &&
        state.contentBlocker.whitelistedDomains.contains(activeHost)
    val effectiveCalcState = remember(state.calculatorState, state.calculatorDisplay, state.isScientificExpanded) {
        state.calculatorState.copy(
            displayResult = if (state.calculatorState.displayResult == "0" && state.calculatorDisplay != "0") {
                state.calculatorDisplay
            } else {
                state.calculatorState.displayResult
            },
            isScientificExpanded = state.isScientificExpanded || state.calculatorState.isScientificExpanded,
        )
    }

    fun dismissAllModals() {
        isSpeedDialExpanded = false
        showSessionSwitcherSheet = false
        showShieldControlSheet = false
        showMediaPickerSheet = false
        showPinSetupDialog = false
        showBackupPinOverlay = false
        showBackupDialog = false
        showSearchEngineDialog = false
        showPlayerControlsSheet = false
        showBookmarkDialog = false
        editingBookmark = null
        pendingWipeTarget = ActiveConfirmWipeTarget.NONE
        pendingDeleteDownload = null
    }

    LaunchedEffect(state.appMode, state.isSearchExpanded) {
        if (!isUnlockedBrowserMode || state.isSearchExpanded) {
            isSpeedDialExpanded = false
        }
    }

    LaunchedEffect(currentDestination, shellMode) {
        isCurrentListScrolled = false
    }

    LaunchedEffect(state.appMode) {
        if (drawerState.isOpen) {
            drawerState.close()
        }
        when (state.appMode) {
            AppMode.CALCULATOR -> {
                showSessionSwitcherSheet = false
                showShieldControlSheet = false
                showMediaPickerSheet = false
                showPlayerControlsSheet = false
                showBackupPinOverlay = false
                showPinSetupDialog = false
                showBackupDialog = false
                showSearchEngineDialog = false
                showBookmarkDialog = false
                isSpeedDialExpanded = false
                isCurrentListScrolled = false
                calculatorSubRoute = "calculator"
            }
            AppMode.BROWSER_PRIMARY,
            AppMode.BROWSER_DECOY -> {
                showPlayerControlsSheet = false
                calculatorSubRoute = "calculator"
            }
            AppMode.PLAYER_FULLSCREEN -> {
                dismissAllModals()
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = shellMode == ShellMode.CALCULATOR && calculatorSubRoute != "calculator") {
        calculatorSubRoute = "calculator"
    }

    BackHandler(enabled = isSpeedDialExpanded && isUnlockedBrowserMode) {
        isSpeedDialExpanded = false
    }

    BackHandler(enabled = state.isSearchExpanded && isUnlockedBrowserMode) {
        onSearchExpandedChange(false)
    }

    val navigateToDestination: (AppDestination) -> Unit = { destination ->
        isSpeedDialExpanded = false
        isCurrentListScrolled = false
        scope.launch { drawerState.close() }
        if (shellMode == ShellMode.CALCULATOR) {
            calculatorSubRoute = when (destination) {
                AppDestination.History -> "history"
                AppDestination.Settings -> "settings"
                else -> "calculator"
            }
        } else if (currentDestination != destination) {
            navController.navigate(destination) {
                if (isUnlockedBrowserMode) {
                    popUpTo(AppDestination.Browse) {
                        saveState = true
                    }
                    restoreState = true
                }
                launchSingleTop = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isFullscreenPlayer && !state.isSearchExpanded,
        drawerContent = {
            if (!isFullscreenPlayer) {
                WorkspaceDrawerContent(
                    appMode = state.appMode,
                    currentDestination = currentDestination,
                    isScientificExpanded = effectiveCalcState.isScientificExpanded,
                    openTabCount = state.openTabCount,
                    sessionBlockedCount = state.sessionBlockedCount,
                    onSelectCalculatorStandard = {
                        onSelectCalculatorStandard()
                        navigateToDestination(AppDestination.Calculator)
                    },
                    onSelectCalculatorScientific = {
                        onSelectCalculatorScientific()
                        navigateToDestination(AppDestination.Calculator)
                    },
                    onOpenCalculatorHistory = {
                        navigateToDestination(AppDestination.History)
                    },
                    onOpenDisplayPreferences = {
                        navigateToDestination(AppDestination.Settings)
                    },
                    onNavigate = navigateToDestination,
                    onOpenBackupRestore = {
                        scope.launch { drawerState.close() }
                        showBackupDialog = true
                    },
                    onOpenSecurityPin = {
                        scope.launch { drawerState.close() }
                        showPinSetupDialog = true
                    },
                    onQuickLock = {
                        dismissAllModals()
                        scope.launch { drawerState.close() }
                        onQuickLock()
                    },
                )
            }
        },
        modifier = modifier,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = if (state.appMode == AppMode.CALCULATOR) {
                WindowInsets.safeDrawing
            } else {
                WindowInsets(0, 0, 0, 0)
            },
            bottomBar = {
                if (isUnlockedBrowserMode && !state.isSearchExpanded) {
                    WorkspaceBottomBar(
                        currentDestination = currentDestination,
                        openTabCount = state.openTabCount,
                        hasDetectedMedia = state.hasDetectedMedia ||
                            (activeTab?.detectedStreams?.isNotEmpty() == true),
                        onSelectDestination = navigateToDestination,
                    )
                }
            },
        ) { innerPadding ->
            val topOverlayInset = WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .asPaddingValues()
                .calculateTopPadding()

            val findBarExtraTop = if (isUnlockedBrowserMode && state.isFindInPageActive && !state.isSearchExpanded) {
                64.dp
            } else {
                0.dp
            }

            val screenContentPadding = if (isUnlockedBrowserMode) {
                PaddingValues(
                    top = topOverlayInset + 84.dp + findBarExtraTop,
                    bottom = innerPadding.calculateBottomPadding(),
                )
            } else {
                innerPadding
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .let { base ->
                        if (isFullscreenPlayer) base else base.imePadding()
                    },
            ) {
                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = shellMode,
                        transitionSpec = {
                            // Asymmetric lock choreography:
                            // Instant zero-delay snap to Calculator ("0") on lock/panic/background.
                            if (targetState == ShellMode.CALCULATOR || reducedMotion) {
                                (EnterTransition.None togetherWith ExitTransition.None)
                                    .using(SizeTransform(clip = false) { _, _ -> MotionSpecs.instantSnap() })
                            } else {
                                (fadeIn(animationSpec = MotionSpecs.emphasizedEnter(false)) +
                                    scaleIn(
                                        initialScale = if (targetState == ShellMode.PLAYER_FULLSCREEN) 0.96f else 0.985f,
                                        animationSpec = MotionSpecs.emphasizedEnter(false),
                                    )) togetherWith
                                    fadeOut(animationSpec = MotionSpecs.fastFade(false))
                            }
                        },
                        label = "workspace_mode_transition",
                        modifier = Modifier.fillMaxSize(),
                    ) { mode ->
                        val animatedVisibilityScope = this
                        when (mode) {
                            ShellMode.CALCULATOR -> {
                                when (calculatorSubRoute) {
                                    "history" -> HistoryPlaceholderScreen(
                                        contentPadding = screenContentPadding,
                                        history = effectiveCalcState.history,
                                        onSelectEntry = { entry ->
                                            onCalcSelectHistoryEntry(entry)
                                            calculatorSubRoute = "calculator"
                                        },
                                        onClearHistory = {
                                            pendingWipeTarget = ActiveConfirmWipeTarget.CALC_HISTORY
                                        },
                                    )
                                    "settings" -> SettingsPlaceholderScreen(
                                        contentPadding = screenContentPadding,
                                    )
                                    else -> CalculatorScreen(
                                        state = effectiveCalcState,
                                        contentPadding = screenContentPadding,
                                        onDigitOrSymbol = onCalcDigitOrSymbol,
                                        onScientificToken = onCalcScientificToken,
                                        onToggleDegreeMode = onCalcToggleDegreeMode,
                                        onClearClick = onCalcClearClick,
                                        onClearLongPress = {
                                            onCalcClearLongPress()
                                            if (!state.securityConfig.isPasscodeConfigured) {
                                                showPinSetupDialog = true
                                            } else if (localBackupGestureEnabled) {
                                                showBackupPinOverlay = true
                                            }
                                        },
                                        onBackspaceClick = onCalcBackspaceClick,
                                        onParenthesisClick = onCalcParenthesisClick,
                                        onPercentClick = onCalcPercentClick,
                                        onEqualsClick = onCalcEqualsClick,
                                        onMemoryAction = onCalcMemoryAction,
                                        onToggleScientific = onCalcToggleScientific,
                                        onSelectHistoryEntry = onCalcSelectHistoryEntry,
                                        onClearHistory = {
                                            pendingWipeTarget = ActiveConfirmWipeTarget.CALC_HISTORY
                                        },
                                        onFiveTapResult = {
                                            onCalcFiveTapResult()
                                            if (!state.securityConfig.isPasscodeConfigured) {
                                                showPinSetupDialog = true
                                            } else if (localBackupGestureEnabled) {
                                                showBackupPinOverlay = true
                                            }
                                        },
                                        onPanicReset = onCalcPanicReset,
                                    )
                                }
                            }

                            ShellMode.BROWSER_WORKSPACE -> {
                                NavHost(
                                    navController = navController,
                                    startDestination = AppDestination.Browse,
                                    enterTransition = { fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)) },
                                    exitTransition = { fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)) },
                                    popEnterTransition = { fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)) },
                                    popExitTransition = { fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)) },
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    composable<AppDestination.Browse> {
                                        BrowserHomeScreen(
                                            activeTab = activeTab,
                                            contentBlocker = state.contentBlocker,
                                            bookmarks = state.bookmarks,
                                            isDecoyMode = isDecoyMode,
                                            isFindInPageActive = state.isFindInPageActive,
                                            isRefreshing = state.isRefreshingPage,
                                            contentPadding = screenContentPadding,
                                            onRefresh = onRefreshPage,
                                            onNavigateBack = onNavigateBack,
                                            onNavigateForward = onNavigateForward,
                                            onToggleFindInPage = onToggleFindInPage,
                                            onOpenBookmark = onOpenBookmark,
                                            onOpenShieldScreen = { showShieldControlSheet = true },
                                            onOpenMediaStream = { stream ->
                                                onOpenMediaStream(stream)
                                            },
                                            onOpenMediaPicker = {
                                                onOpenMediaStreams()
                                                showMediaPickerSheet = true
                                            },
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                            mediaPillModifier = if (!reducedMotion) {
                                                Modifier.sharedBounds(
                                                    sharedContentState = rememberSharedContentState(
                                                        key = MotionSpecs.KEY_MEDIA_PLAYER_CONTAINER,
                                                    ),
                                                    animatedVisibilityScope = animatedVisibilityScope,
                                                )
                                            } else {
                                                Modifier
                                            },
                                            webContentSlot = webContentSlot,
                                        )
                                    }
                                    composable<AppDestination.Tabs> {
                                        TabsScreen(
                                            tabs = state.tabs,
                                            activeTabId = state.activeTabId,
                                            isDecoyMode = isDecoyMode,
                                            contentPadding = screenContentPadding,
                                            onNewTab = {
                                                onNewTab()
                                                navigateToDestination(AppDestination.Browse)
                                            },
                                            onSelectTab = { tabId ->
                                                onSelectTab(tabId)
                                                navigateToDestination(AppDestination.Browse)
                                            },
                                            onCloseTab = onCloseTab,
                                            onToggleDesktopForTab = { onToggleDesktopSite() },
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                        )
                                    }
                                    composable<AppDestination.Bookmarks> {
                                        BookmarksScreen(
                                            bookmarks = state.bookmarks,
                                            isDecoyMode = isDecoyMode,
                                            contentPadding = screenContentPadding,
                                            onOpenBookmark = { bookmark ->
                                                onOpenBookmark(bookmark)
                                                navigateToDestination(AppDestination.Browse)
                                            },
                                            onEditBookmark = { bookmark ->
                                                editingBookmark = bookmark
                                                showBookmarkDialog = true
                                                onEditBookmark(bookmark)
                                            },
                                            onDeleteBookmark = onDeleteBookmark,
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                        )
                                    }
                                    composable<AppDestination.Shield> {
                                        ShieldListsScreen(
                                            contentBlocker = state.contentBlocker,
                                            shieldPrefs = state.shieldPrefs,
                                            contentPadding = screenContentPadding,
                                            onToggleGlobalBlocker = onToggleGlobalBlocker,
                                            onToggleCosmeticFiltering = onToggleCosmeticFiltering,
                                            onToggleAntiRedirect = onToggleAntiRedirect,
                                            onToggleBlockThirdPartyCookies = onToggleBlockThirdPartyCookies,
                                            onToggleSubscription = onToggleSubscription,
                                            onRefreshSubscriptions = onRefreshSubscriptions,
                                            onRemoveWhitelistDomain = onRemoveWhitelistDomain,
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                        )
                                    }
                                    composable<AppDestination.Downloads> {
                                        DownloadsScreen(
                                            downloads = state.downloads,
                                            contentPadding = screenContentPadding,
                                            onPauseResume = onDownloadPauseResume,
                                            onCancelDownload = onDownloadCancel,
                                            onDeleteDownload = { item ->
                                                pendingDeleteDownload = item
                                                pendingWipeTarget = ActiveConfirmWipeTarget.DOWNLOAD_ITEM
                                            },
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                        )
                                    }
                                    composable<AppDestination.History> {
                                        HistoryPlaceholderScreen(
                                            contentPadding = screenContentPadding,
                                            history = effectiveCalcState.history,
                                            onSelectEntry = onCalcSelectHistoryEntry,
                                            onClearHistory = {
                                                pendingWipeTarget = ActiveConfirmWipeTarget.CALC_HISTORY
                                            },
                                            onScrollStateChanged = { isCurrentListScrolled = it },
                                        )
                                    }
                                    composable<AppDestination.Settings> {
                                        SettingsPlaceholderScreen(contentPadding = screenContentPadding)
                                    }
                                }
                            }

                            ShellMode.PLAYER_FULLSCREEN -> {
                                ProPlayerScreen(
                                    playerState = state.playerState,
                                    audioBoostPercent = state.audioBoostPercent,
                                    onExitFullscreen = onExitPlayerFullscreen,
                                    onTogglePlayPause = onPlayerTogglePlayPause,
                                    onSeekTo = onPlayerSeekTo,
                                    onSeekDeltaSeconds = onPlayerSeekDeltaSeconds,
                                    onCycleSpeed = {
                                        onPlayerCycleSpeed()
                                        showPlayerControlsSheet = true
                                    },
                                    onCycleAudioBoost = {
                                        onPlayerCycleAudioBoost()
                                        showPlayerControlsSheet = true
                                    },
                                    onCycleQuality = {
                                        onPlayerCycleQuality()
                                        showPlayerControlsSheet = true
                                    },
                                    onToggleBackgroundAudio = onPlayerToggleBackgroundAudio,
                                    onEnterPip = onPlayerEnterPip,
                                    playerSurfaceSlot = playerSurfaceSlot,
                                    modifier = if (!reducedMotion) {
                                        Modifier.sharedBounds(
                                            sharedContentState = rememberSharedContentState(
                                                key = MotionSpecs.KEY_MEDIA_PLAYER_CONTAINER,
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }
                    }
                }

                if (isUnlockedBrowserMode) {
                    WorkspaceSearchBar(
                        query = state.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSearch = { submitted ->
                            onSearchSubmit(submitted)
                            if (currentDestination != AppDestination.Browse) {
                                navigateToDestination(AppDestination.Browse)
                            }
                        },
                        expanded = state.isSearchExpanded,
                        onExpandedChange = onSearchExpandedChange,
                        blockedOnTabCount = activeTab?.tabBlockedCount ?: state.blockedOnTabCount,
                        isDecoySession = isDecoyMode,
                        isFindInPageActive = state.isFindInPageActive,
                        onOpenDrawer = {
                            isSpeedDialExpanded = false
                            scope.launch { drawerState.open() }
                        },
                        onSessionSwitcherClick = {
                            isSpeedDialExpanded = false
                            showSessionSwitcherSheet = true
                        },
                        onShieldBadgeClick = {
                            isSpeedDialExpanded = false
                            showShieldControlSheet = true
                        },
                        onRefresh = onRefreshPage,
                        onToggleFindInPage = onToggleFindInPage,
                        isScrolled = isCurrentListScrolled,
                        suggestions = state.searchSuggestions,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    AnimatedVisibility(
                        visible = state.isFindInPageActive && !state.isSearchExpanded,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = topOverlayInset + 76.dp,
                            ),
                    ) {
                        FindInPagePillBar(
                            query = localFindQuery,
                            activeMatchIndex = state.findInPageActiveMatch,
                            totalMatches = state.findInPageTotalMatches,
                            onQueryChange = { next ->
                                localFindQuery = next
                                onFindInPageQueryChange(next)
                            },
                            onPreviousMatch = onFindInPagePrev,
                            onNextMatch = onFindInPageNext,
                            onClose = {
                                localFindQuery = ""
                                onFindInPageQueryChange("")
                                onToggleFindInPage()
                            },
                        )
                    }

                    SpeedDialScrim(
                        visible = isSpeedDialExpanded && !state.isSearchExpanded,
                        onDismiss = { isSpeedDialExpanded = false },
                    )

                    AnimatedVisibility(
                        visible = !state.isSearchExpanded,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(
                                end = 16.dp,
                                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                            ),
                    ) {
                        SpeedDialFab(
                            expanded = isSpeedDialExpanded,
                            onToggleExpanded = {
                                isSpeedDialExpanded = !isSpeedDialExpanded
                                onSpeedDialFabClick()
                            },
                            isDesktopUserAgent = activeTab?.isDesktopUserAgent == true,
                            isSiteAllowlisted = isActiveSiteAllowlisted,
                            detectedMediaCount = activeTab?.detectedStreams?.size ?: 0,
                            onNewTab = {
                                isSpeedDialExpanded = false
                                onNewTab()
                                navigateToDestination(AppDestination.Browse)
                            },
                            onToggleDesktopSite = {
                                isSpeedDialExpanded = false
                                onToggleDesktopSite()
                            },
                            onToggleAllowlistSite = {
                                isSpeedDialExpanded = false
                                onToggleAllowlistSite()
                            },
                            onOpenMediaStreams = {
                                isSpeedDialExpanded = false
                                onOpenMediaStreams()
                                showMediaPickerSheet = true
                            },
                            onQuickLock = {
                                dismissAllModals()
                                onQuickLock()
                            },
                        )
                    }
                }
            }
        }
    }

    // --- Modal Bottom Sheets & Dialogs ---

    if (showSessionSwitcherSheet) {
        SessionSwitcherSheet(
            isDecoySession = isDecoyMode,
            panicOnBackground = localPanicOnBg,
            autoLockTimeoutSeconds = localAutoLockTimeout,
            wipeSessionOnLock = localWipeOnLock,
            backupUnlockGestureEnabled = localBackupGestureEnabled,
            forceHttps = localForceHttps,
            onDismiss = { showSessionSwitcherSheet = false },
            onTogglePanicOnBackground = { enabled ->
                localPanicOnBg = enabled
                onTogglePanicOnBackground(enabled)
            },
            onAutoLockTimeoutChange = { seconds ->
                localAutoLockTimeout = seconds
                onAutoLockTimeoutChange(seconds)
            },
            onToggleWipeSessionOnLock = { enabled ->
                localWipeOnLock = enabled
                onToggleWipeSessionOnLock(enabled)
            },
            onToggleBackupUnlockGesture = { enabled ->
                localBackupGestureEnabled = enabled
                onToggleBackupUnlockGesture(enabled)
            },
            onToggleForceHttps = { enabled ->
                localForceHttps = enabled
                onToggleForceHttps(enabled)
            },
            onManagePins = { showPinSetupDialog = true },
            onOpenBackupRestore = { showBackupDialog = true },
            onOpenSearchEngine = { showSearchEngineDialog = true },
            onLockNow = {
                dismissAllModals()
                onQuickLock()
            },
        )
    }

    if (showShieldControlSheet) {
        ShieldControlSheet(
            state = SiteShieldState(
                host = activeHost ?: "about:blank",
                isAllowlisted = isActiveSiteAllowlisted,
                requestsBlocked = activeTab?.tabBlockedCount ?: state.blockedOnTabCount,
                redirectsBlocked = state.shieldPrefs.redirectsBlockedCount.toInt(),
                networkBlockingEnabled = state.contentBlocker.isGlobalShieldEnabled,
                cosmeticHidingEnabled = state.shieldPrefs.isCosmeticFilteringEnabled,
                antiRedirectPopupEnabled = state.shieldPrefs.isAntiRedirectEnabled,
                blockThirdPartyCookies = state.shieldPrefs.isBlockThirdPartyCookies,
                refererStrippingEnabled = localRefererStripping,
                dntGpcHeadersEnabled = localDntGpcHeaders,
            ),
            onDismiss = { showShieldControlSheet = false },
            onToggleAllowlistSite = { onToggleAllowlistSite() },
            onToggleNetworkBlocking = onToggleGlobalBlocker,
            onToggleCosmeticHiding = onToggleCosmeticFiltering,
            onToggleAntiRedirectPopup = onToggleAntiRedirect,
            onToggleBlockThirdPartyCookies = onToggleBlockThirdPartyCookies,
            onToggleRefererStripping = { enabled ->
                localRefererStripping = enabled
                onToggleRefererStripping(enabled)
            },
            onToggleDntGpcHeaders = { enabled ->
                localDntGpcHeaders = enabled
                onToggleDntGpcHeaders(enabled)
            },
            onAddCustomRule = onAddCustomRule,
        )
    }

    if (showMediaPickerSheet) {
        MediaPickerSheet(
            streams = activeTab?.detectedStreams.orEmpty(),
            fallbackNotice = state.mediaFallbackNotice,
            onDismiss = { showMediaPickerSheet = false },
            onPlayInProPlayer = onOpenMediaStream,
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = { showPinSetupDialog = false },
            onSavePins = { primaryPin, decoyPin ->
                showPinSetupDialog = false
                onSavePins(primaryPin, decoyPin)
            },
        )
    }

    if (showBackupPinOverlay) {
        BackupGesturePinOverlay(
            onDismiss = { showBackupPinOverlay = false },
            onSubmitCode = { code ->
                val accepted = onVerifyBackupGesturePin(code)
                if (accepted) {
                    showBackupPinOverlay = false
                }
                accepted
            },
        )
    }

    if (showBackupDialog) {
        BackupPassphraseDialog(
            selectedFileName = state.backupSelectedFileName,
            validationError = state.backupValidationError,
            onDismiss = { showBackupDialog = false },
            onLaunchFilePicker = onLaunchBackupFilePicker,
            onExportConfirmed = { passphrase ->
                onExportBackupConfirmed(passphrase)
                if (state.backupValidationError == null) {
                    showBackupDialog = false
                }
            },
            onImportConfirmed = { passphrase ->
                onImportBackupConfirmed(passphrase)
            },
        )
    }

    if (showSearchEngineDialog) {
        SearchEngineSelectorDialog(
            currentTemplate = state.preferences.searchEngineTemplate,
            onDismiss = { showSearchEngineDialog = false },
            onSaveTemplate = { template ->
                showSearchEngineDialog = false
                onSaveSearchEngineTemplate(template)
            },
        )
    }

    if (showBookmarkDialog) {
        AddEditBookmarkDialog(
            existingBookmark = editingBookmark,
            defaultIsDecoy = isDecoyMode,
            onDismiss = {
                showBookmarkDialog = false
                editingBookmark = null
            },
            onSave = { bookmark ->
                showBookmarkDialog = false
                editingBookmark = null
                onSaveBookmark(bookmark)
            },
        )
    }

    if (showPlayerControlsSheet) {
        val isLive = (state.playerState.durationMs / 1000L) <= 0L
        PlayerControlPopoverSheet(
            isLiveStream = isLive,
            playbackSpeed = state.playerState.playbackSpeed,
            audioBoostPercent = state.audioBoostPercent,
            selectedResolution = state.playerState.selectedResolution,
            availableResolutions = state.playerState.availableResolutions,
            onDismiss = { showPlayerControlsSheet = false },
            onSelectSpeed = onPlayerSelectSpeed,
            onAudioBoostChange = onPlayerAudioBoostChange,
            onSelectResolution = onPlayerSelectQuality,
        )
    }

    when (pendingWipeTarget) {
        ActiveConfirmWipeTarget.CALC_HISTORY -> {
            ConfirmWipeDataDialog(
                title = "Clear Calculation History",
                message = "Remove all saved entries from the calculation history list? This cannot be undone.",
                confirmLabel = "Clear",
                onDismiss = { pendingWipeTarget = ActiveConfirmWipeTarget.NONE },
                onConfirm = {
                    pendingWipeTarget = ActiveConfirmWipeTarget.NONE
                    onCalcClearHistory()
                },
            )
        }
        ActiveConfirmWipeTarget.DOWNLOAD_ITEM -> {
            val target = pendingDeleteDownload
            if (target != null) {
                ConfirmWipeDataDialog(
                    title = "Delete Downloaded File",
                    message = "Permanently remove \"${target.fileName}\" from isolated app storage?",
                    confirmLabel = "Delete",
                    onDismiss = {
                        pendingWipeTarget = ActiveConfirmWipeTarget.NONE
                        pendingDeleteDownload = null
                    },
                    onConfirm = {
                        pendingWipeTarget = ActiveConfirmWipeTarget.NONE
                        pendingDeleteDownload = null
                        onDownloadDelete(target)
                    },
                )
            }
        }
        ActiveConfirmWipeTarget.NONE -> Unit
    }
}

private fun extractHostOrNull(url: String?): String? {
    if (url.isNullOrBlank() || url == "about:blank") return null
    val withoutScheme = url.substringAfter("://", url)
    return withoutScheme.substringBefore('/').substringBefore(':').lowercase().takeIf { it.isNotBlank() }
}

private fun NavBackStackEntry?.toAppDestination(fallbackMode: AppMode): AppDestination {
    val dest = this?.destination
    return when {
        dest == null -> when (fallbackMode) {
            AppMode.CALCULATOR -> AppDestination.Calculator
            AppMode.BROWSER_PRIMARY,
            AppMode.BROWSER_DECOY -> AppDestination.Browse
            AppMode.PLAYER_FULLSCREEN -> AppDestination.PlayerFullscreen
        }
        dest.hasRoute<AppDestination.Calculator>() -> AppDestination.Calculator
        dest.hasRoute<AppDestination.Browse>() -> AppDestination.Browse
        dest.hasRoute<AppDestination.Tabs>() -> AppDestination.Tabs
        dest.hasRoute<AppDestination.Bookmarks>() -> AppDestination.Bookmarks
        dest.hasRoute<AppDestination.Shield>() -> AppDestination.Shield
        dest.hasRoute<AppDestination.Downloads>() -> AppDestination.Downloads
        dest.hasRoute<AppDestination.History>() -> AppDestination.History
        dest.hasRoute<AppDestination.Settings>() -> AppDestination.Settings
        dest.hasRoute<AppDestination.PlayerFullscreen>() -> AppDestination.PlayerFullscreen
        else -> AppDestination.Calculator
    }
}
