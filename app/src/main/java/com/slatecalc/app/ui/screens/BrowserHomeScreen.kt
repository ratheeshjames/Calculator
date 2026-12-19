package com.slatecalc.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserTab
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.DetectedMedia
import com.slatecalc.app.ui.components.WorkspaceBadgeTone
import com.slatecalc.app.ui.components.WorkspaceListRow
import com.slatecalc.app.ui.components.WorkspaceStatusPill
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserHomeScreen(
    activeTab: BrowserTab?,
    contentBlocker: ContentBlockerState,
    bookmarks: List<Bookmark>,
    isDecoyMode: Boolean,
    isFindInPageActive: Boolean,
    isRefreshing: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onRefresh: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onNavigateForward: () -> Unit = {},
    onToggleFindInPage: () -> Unit = {},
    onOpenBookmark: (Bookmark) -> Unit = {},
    onOpenShieldScreen: () -> Unit = {},
    onOpenMediaStream: (DetectedMedia) -> Unit = {},
    onOpenMediaPicker: () -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    mediaPillModifier: Modifier = Modifier,
    webContentSlot: (@Composable (BrowserTab) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val filteredBookmarks = remember(bookmarks, isDecoyMode) {
        bookmarks.filter { it.isDecoySpace == isDecoyMode }
    }
    val detectedStreams = activeTab?.detectedStreams.orEmpty()
    val isStartDashboard = activeTab == null || activeTab.url.isBlank() || activeTab.url == "about:blank"
    val dashboardListState = rememberLazyListState()
    val isScrolled by remember(isStartDashboard) {
        derivedStateOf {
            isStartDashboard && (
                dashboardListState.firstVisibleItemIndex > 0 ||
                    dashboardListState.firstVisibleItemScrollOffset > 8
                )
        }
    }
    LaunchedEffect(isScrolled) {
        onScrollStateChanged(isScrolled)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("browser_home_screen"),
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (isStartDashboard) {
                LazyColumn(
                    state = dashboardListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "shield_summary_card") {
                        Surface(
                            onClick = onOpenShieldScreen,
                            shape = CardContainerShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("browser_dashboard_shield_card"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    WorkspaceStatusPill(
                                        text = if (contentBlocker.isGlobalShieldEnabled) {
                                            "Shield Active"
                                        } else {
                                            "Shield Paused"
                                        },
                                        tone = if (contentBlocker.isGlobalShieldEnabled) {
                                            WorkspaceBadgeTone.TERTIARY
                                        } else {
                                            WorkspaceBadgeTone.NEUTRAL
                                        },
                                    )
                                    Text(
                                        text = "${contentBlocker.sessionBlockedCount} blocked this session",
                                        style = SlateNumericTextStyles.ExpressionReadout.copy(
                                            fontSize = MaterialTheme.typography.titleLarge.fontSize,
                                            lineHeight = MaterialTheme.typography.titleLarge.lineHeight,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${contentBlocker.lifetimeBlockedCount} total filtered",
                                        style = SlateNumericTextStyles.Timestamp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Surface(
                                    shape = CardContainerShape,
                                    color = if (contentBlocker.isGlobalShieldEnabled) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    contentColor = if (contentBlocker.isGlobalShieldEnabled) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(52.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = null,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bookmarks_section_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (isDecoyMode) "Pinned Sites" else "Quick Access",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                            Text(
                                text = "${filteredBookmarks.size}",
                                style = SlateNumericTextStyles.CounterBadge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }

                    if (filteredBookmarks.isEmpty()) {
                        item(key = "bookmarks_empty_card") {
                            Surface(
                                shape = CardContainerShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = "Clean workspace ready",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Enter an address above or save bookmarks for quick access.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredBookmarks.take(8), key = { it.id }) { bookmark ->
                            WorkspaceListRow(
                                title = bookmark.title.ifBlank { bookmark.url },
                                subtitle = bookmark.url,
                                leadingIcon = Icons.Rounded.Bookmark,
                                statusPillText = if (bookmark.isDecoySpace) "GUEST" else null,
                                onClick = { onOpenBookmark(bookmark) },
                                testTag = "dashboard_bookmark_${bookmark.id}",
                            )
                        }
                    }
                }
            } else {
                // Live WebView viewport slot (attached in Prompt 5)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 84.dp),
                ) {
                    if (webContentSlot != null && activeTab != null) {
                        webContentSlot(activeTab)
                    } else {
                        Surface(
                            shape = CardContainerShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("browser_webview_slot_placeholder"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = activeTab?.title?.ifBlank { activeTab.url } ?: "",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = activeTab?.url ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Thin top loading progress indicator pill tucked below the floating SearchBar
        AnimatedVisibility(
            visible = activeTab?.isLoading == true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 28.dp, vertical = 4.dp),
        ) {
            val progressFraction = ((activeTab?.progress ?: 0).coerceIn(0, 100)) / 100f
            LinearProgressIndicator(
                progress = { progressFraction },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(PillShape)
                    .testTag("browser_loading_progress_pill"),
            )
        }

        // Compact bottom browser control pill strip (leaves end margin clear for Squircle SpeedDialFab)
        Surface(
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 88.dp, bottom = 14.dp)
                .testTag("browser_control_pill_strip"),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    enabled = activeTab?.canGoBack == true,
                    modifier = Modifier.testTag("browser_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                    )
                }

                IconButton(
                    onClick = onNavigateForward,
                    enabled = activeTab?.canGoForward == true,
                    modifier = Modifier.testTag("browser_forward_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("browser_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reload page",
                    )
                }

                IconButton(
                    onClick = onToggleFindInPage,
                    modifier = Modifier.testTag("browser_find_in_page_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FindInPage,
                        contentDescription = "Find in page",
                        tint = if (isFindInPageActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                AnimatedVisibility(visible = detectedStreams.isNotEmpty()) {
                    Surface(
                        onClick = {
                            if (detectedStreams.size == 1) {
                                onOpenMediaStream(detectedStreams.first())
                            } else {
                                onOpenMediaPicker()
                            }
                        },
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = mediaPillModifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 4.dp)
                            .testTag("browser_detected_media_pill"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play detected media",
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${detectedStreams.size}",
                                style = SlateNumericTextStyles.CounterBadge,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
