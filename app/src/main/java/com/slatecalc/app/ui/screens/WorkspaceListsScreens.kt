package com.slatecalc.app.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.R
import com.slatecalc.app.ui.theme.SquircleFabShape
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserTab
import com.slatecalc.app.domain.model.ContentBlockerState
import com.slatecalc.app.domain.model.FilterListSubscription
import com.slatecalc.app.ui.components.WorkspaceBadgeTone
import com.slatecalc.app.ui.components.WorkspaceListRow
import com.slatecalc.app.ui.components.WorkspaceRowMenuAction
import com.slatecalc.app.ui.components.WorkspaceStatusPill
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SandboxDownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

data class SandboxDownloadItem(
    val id: String,
    val fileName: String,
    val sourceHost: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val status: SandboxDownloadStatus,
    val mimeType: String? = null,
)

data class ShieldPreferencesState(
    val isGlobalEnabled: Boolean = true,
    val isCosmeticFilteringEnabled: Boolean = true,
    val isAntiRedirectEnabled: Boolean = true,
    val isBlockThirdPartyCookies: Boolean = true,
    val redirectsBlockedCount: Long = 0L,
)

@Composable
fun TabsScreen(
    tabs: List<BrowserTab>,
    activeTabId: String?,
    isDecoyMode: Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onNewTab: () -> Unit = {},
    onSelectTab: (String) -> Unit = {},
    onCloseTab: (String) -> Unit = {},
    onToggleDesktopForTab: (String) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrollStateChanged(isScrolled) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("tabs_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "tabs_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    Text(
                        text = "Open Tabs",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                    WorkspaceStatusPill(
                        text = "${tabs.size}",
                        tone = if (isDecoyMode) WorkspaceBadgeTone.NEUTRAL else WorkspaceBadgeTone.PRIMARY,
                    )
                }

                FilledTonalButton(
                    onClick = onNewTab,
                    shape = PillShape,
                    modifier = Modifier.testTag("tabs_new_tab_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Tab",
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                }
            }
        }

        if (tabs.isEmpty()) {
            item(key = "tabs_empty") {
                CalmEmptyCard(
                    icon = Icons.Rounded.Tab,
                    illustrationRes = R.drawable.ic_empty_tabs,
                    title = "No open tabs",
                    subtitle = "Start a fresh tab to browse with multi-layer filtering active.",
                )
            }
        } else {
            items(tabs, key = { it.id }) { tab ->
                val isActive = tab.id == activeTabId
                val pillText = when {
                    tab.isDecoySpace -> "DECOY"
                    isActive -> "ACTIVE"
                    tab.isDesktopUserAgent -> "DESKTOP"
                    else -> null
                }
                val pillTone = when {
                    tab.isDecoySpace -> WorkspaceBadgeTone.NEUTRAL
                    isActive -> WorkspaceBadgeTone.PRIMARY
                    else -> WorkspaceBadgeTone.TERTIARY
                }
                val subtitle = buildString {
                    append(tab.url.ifBlank { "about:blank" })
                    if (tab.tabBlockedCount > 0) {
                        append("  •  ${tab.tabBlockedCount} blocked")
                    }
                }

                WorkspaceListRow(
                    title = tab.title.ifBlank { "New Tab" },
                    subtitle = subtitle,
                    leadingIcon = if (tab.isDesktopUserAgent) {
                        Icons.Rounded.DesktopWindows
                    } else {
                        Icons.Rounded.Public
                    },
                    isHighlighted = isActive,
                    statusPillText = pillText,
                    statusPillTone = pillTone,
                    onClick = { onSelectTab(tab.id) },
                    trailingContent = {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCloseTab(tab.id)
                            },
                            modifier = Modifier.testTag("close_tab_${tab.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    menuActions = listOf(
                        WorkspaceRowMenuAction(
                            label = if (tab.isDesktopUserAgent) "Mobile View" else "Desktop Site",
                            icon = Icons.Rounded.DesktopWindows,
                            onClick = { onToggleDesktopForTab(tab.id) },
                        ),
                        WorkspaceRowMenuAction(
                            label = "Close Tab",
                            icon = Icons.Rounded.Close,
                            isDestructive = true,
                            onClick = { onCloseTab(tab.id) },
                        ),
                    ),
                    testTag = "tab_row_${tab.id}",
                )
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarks: List<Bookmark>,
    isDecoyMode: Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onOpenBookmark: (Bookmark) -> Unit = {},
    onEditBookmark: (Bookmark) -> Unit = {},
    onDeleteBookmark: (Bookmark) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val visibleBookmarks = remember(bookmarks, isDecoyMode) {
        bookmarks.filter { it.isDecoySpace == isDecoyMode }
    }
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrollStateChanged(isScrolled) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("bookmarks_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "bookmarks_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Bookmarks",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                WorkspaceStatusPill(
                    text = if (isDecoyMode) "GUEST (${visibleBookmarks.size})" else "${visibleBookmarks.size}",
                    tone = WorkspaceBadgeTone.NEUTRAL,
                )
            }
        }

        if (visibleBookmarks.isEmpty()) {
            item(key = "bookmarks_empty") {
                CalmEmptyCard(
                    icon = Icons.Rounded.Bookmark,
                    illustrationRes = R.drawable.ic_empty_bookmarks,
                    title = "No bookmarks saved",
                    subtitle = "Saved links stay isolated inside your current workspace.",
                )
            }
        } else {
            items(visibleBookmarks, key = { it.id }) { bookmark ->
                WorkspaceListRow(
                    title = bookmark.title.ifBlank { bookmark.url },
                    subtitle = bookmark.url,
                    leadingIcon = Icons.Rounded.Bookmark,
                    statusPillText = if (bookmark.isDecoySpace) "DECOY" else null,
                    onClick = { onOpenBookmark(bookmark) },
                    menuActions = listOf(
                        WorkspaceRowMenuAction(
                            label = "Open",
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = { onOpenBookmark(bookmark) },
                        ),
                        WorkspaceRowMenuAction(
                            label = "Edit",
                            icon = Icons.Rounded.Edit,
                            onClick = { onEditBookmark(bookmark) },
                        ),
                        WorkspaceRowMenuAction(
                            label = "Delete",
                            icon = Icons.Rounded.DeleteOutline,
                            isDestructive = true,
                            onClick = { onDeleteBookmark(bookmark) },
                        ),
                    ),
                    testTag = "bookmark_row_${bookmark.id}",
                )
            }
        }
    }
}

@Composable
fun ShieldListsScreen(
    contentBlocker: ContentBlockerState,
    shieldPrefs: ShieldPreferencesState = ShieldPreferencesState(
        isGlobalEnabled = contentBlocker.isGlobalShieldEnabled,
    ),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onToggleGlobalBlocker: (Boolean) -> Unit = {},
    onToggleCosmeticFiltering: (Boolean) -> Unit = {},
    onToggleAntiRedirect: (Boolean) -> Unit = {},
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit = {},
    onToggleSubscription: (String, Boolean) -> Unit = { _, _ -> },
    onRefreshSubscriptions: () -> Unit = {},
    onRemoveWhitelistDomain: (String) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrollStateChanged(isScrolled) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("shield_lists_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "shield_summary") {
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_shield_hero),
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            WorkspaceStatusPill(
                                text = if (shieldPrefs.isGlobalEnabled) "SHIELD ACTIVE" else "SHIELD PAUSED",
                                tone = if (shieldPrefs.isGlobalEnabled) {
                                    WorkspaceBadgeTone.TERTIARY
                                } else {
                                    WorkspaceBadgeTone.NEUTRAL
                                },
                            )
                            FilledTonalButton(
                                onClick = onRefreshSubscriptions,
                                shape = PillShape,
                                modifier = Modifier.testTag("shield_update_lists_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Update Lists",
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        MetricStatBlock(
                            value = contentBlocker.lifetimeBlockedCount.toString(),
                            label = "Blocked Requests",
                            modifier = Modifier.weight(1f),
                        )
                        MetricStatBlock(
                            value = shieldPrefs.redirectsBlockedCount.toString(),
                            label = "Blocked Redirects",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item(key = "shield_toggles") {
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShieldToggleRow(
                        title = "Global Request Blocker",
                        subtitle = "Block trackers, ad scripts, and known telemetry",
                        checked = shieldPrefs.isGlobalEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleGlobalBlocker(checked)
                        },
                        testTag = "shield_toggle_global",
                    )
                    ShieldToggleRow(
                        title = "Cosmetic Element Filtering",
                        subtitle = "Hide blank placeholder frames via injected CSS",
                        checked = shieldPrefs.isCosmeticFilteringEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleCosmeticFiltering(checked)
                        },
                        testTag = "shield_toggle_cosmetic",
                    )
                    ShieldToggleRow(
                        title = "Anti-Redirect Guard",
                        subtitle = "Prevent script-triggered cross-site bounce tabs",
                        checked = shieldPrefs.isAntiRedirectEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleAntiRedirect(checked)
                        },
                        testTag = "shield_toggle_redirect",
                    )
                    ShieldToggleRow(
                        title = "Block Third-Party Cookies",
                        subtitle = "Restrict cross-origin tracking cookies in WebView",
                        checked = shieldPrefs.isBlockThirdPartyCookies,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleBlockThirdPartyCookies(checked)
                        },
                        testTag = "shield_toggle_cookies",
                    )
                }
            }
        }

        item(key = "subscriptions_header") {
            Text(
                text = "Filter Subscriptions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        if (contentBlocker.subscriptions.isEmpty()) {
            item(key = "subscriptions_empty") {
                CalmEmptyCard(
                    icon = Icons.Rounded.FilterList,
                    title = "No active subscriptions",
                    subtitle = "Built-in privacy lists will appear here once synchronized.",
                )
            }
        } else {
            items(contentBlocker.subscriptions, key = { it.id }) { sub ->
                SubscriptionRow(
                    subscription = sub,
                    onToggle = { enabled -> onToggleSubscription(sub.id, enabled) },
                )
            }
        }

        item(key = "allowlist_header") {
            Text(
                text = "Allowlisted Domains",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        if (contentBlocker.whitelistedDomains.isEmpty()) {
            item(key = "allowlist_empty") {
                CalmEmptyCard(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "No allowlisted domains",
                    subtitle = "Sites you trust from the Speed Dial will appear here.",
                )
            }
        } else {
            items(contentBlocker.whitelistedDomains.toList(), key = { it }) { domain ->
                WorkspaceListRow(
                    title = domain,
                    subtitle = "Filtering bypassed for this host",
                    leadingIcon = Icons.Rounded.VerifiedUser,
                    statusPillText = "ALLOWED",
                    statusPillTone = WorkspaceBadgeTone.PRIMARY,
                    trailingContent = {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRemoveWhitelistDomain(domain)
                            },
                            modifier = Modifier.testTag("remove_allowlist_$domain"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove allowlist domain",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    testTag = "allowlist_row_$domain",
                )
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<SandboxDownloadItem>,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onPauseResume: (SandboxDownloadItem) -> Unit = {},
    onCancelDownload: (SandboxDownloadItem) -> Unit = {},
    onDeleteDownload: (SandboxDownloadItem) -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8 }
    }
    LaunchedEffect(isScrolled) { onScrollStateChanged(isScrolled) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .testTag("downloads_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "downloads_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Sandbox Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                WorkspaceStatusPill(
                    text = "${downloads.size}",
                    tone = WorkspaceBadgeTone.NEUTRAL,
                )
            }
        }

        if (downloads.isEmpty()) {
            item(key = "downloads_empty") {
                CalmEmptyCard(
                    icon = Icons.Rounded.Download,
                    illustrationRes = R.drawable.ic_empty_downloads,
                    title = "No sandboxed downloads",
                    subtitle = "Saved files remain isolated inside private app storage.",
                )
            }
        } else {
            items(downloads, key = { it.id }) { item ->
                DownloadQueueCard(
                    item = item,
                    onPauseResume = { onPauseResume(item) },
                    onCancel = { onCancelDownload(item) },
                    onDelete = { onDeleteDownload(item) },
                )
            }
        }
    }
}

@Composable
private fun SubscriptionRow(
    subscription: FilterListSubscription,
    onToggle: (Boolean) -> Unit,
) {
    val updatedLabel = remember(subscription.lastUpdatedEpochMs) {
        val ts = subscription.lastUpdatedEpochMs
        if (ts == null) {
            "Not synced"
        } else {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ts))
        }
    }

    WorkspaceListRow(
        title = subscription.name,
        subtitle = "${subscription.ruleCount} rules  •  $updatedLabel",
        leadingIcon = Icons.Rounded.Shield,
        statusPillText = if (subscription.enabled) "ACTIVE" else "PAUSED",
        statusPillTone = if (subscription.enabled) {
            WorkspaceBadgeTone.TERTIARY
        } else {
            WorkspaceBadgeTone.NEUTRAL
        },
        trailingContent = {
            Switch(
                checked = subscription.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("sub_switch_${subscription.id}"),
            )
        },
        testTag = "subscription_row_${subscription.id}",
    )
}

@Composable
private fun DownloadQueueCard(
    item: SandboxDownloadItem,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val (pillLabel, pillTone) = when (item.status) {
        SandboxDownloadStatus.QUEUED -> "QUEUED" to WorkspaceBadgeTone.NEUTRAL
        SandboxDownloadStatus.DOWNLOADING -> "ACTIVE" to WorkspaceBadgeTone.PRIMARY
        SandboxDownloadStatus.PAUSED -> "PAUSED" to WorkspaceBadgeTone.NEUTRAL
        SandboxDownloadStatus.COMPLETED -> "SAVED" to WorkspaceBadgeTone.TERTIARY
        SandboxDownloadStatus.FAILED -> "FAILED" to WorkspaceBadgeTone.ERROR
    }

    val progressFraction = if (item.totalBytes > 0L) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val sizeSubtitle = "${formatByteSize(item.downloadedBytes)} / ${formatByteSize(item.totalBytes)}  •  ${item.sourceHost}"

    // Single flattened Surface card (removed redundant nested WorkspaceListRow card wrapper)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_row_${item.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = SquircleFabShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = item.fileName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        WorkspaceStatusPill(
                            text = pillLabel,
                            tone = pillTone,
                        )
                    }
                    Text(
                        text = sizeSubtitle,
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    if (item.status == SandboxDownloadStatus.DOWNLOADING ||
                        item.status == SandboxDownloadStatus.PAUSED
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPauseResume()
                            },
                            modifier = Modifier.testTag("download_toggle_${item.id}"),
                        ) {
                            Icon(
                                imageVector = if (item.status == SandboxDownloadStatus.DOWNLOADING) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (item.status == SandboxDownloadStatus.DOWNLOADING) {
                                    "Pause download"
                                } else {
                                    "Resume download"
                                },
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("download_row_${item.id}_overflow_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = RoundedCornerShape(20.dp),
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Cancel",
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Cancel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCancel()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete File",
                                        color = MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }

            if (item.status == SandboxDownloadStatus.DOWNLOADING ||
                item.status == SandboxDownloadStatus.PAUSED
            ) {
                LinearProgressIndicator(
                    progress = { progressFraction },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                        .height(5.dp)
                        .clip(PillShape),
                )
            }
        }
    }
}

@Composable
private fun MetricStatBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CardContainerShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.withTabularNumerals(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShieldToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun CalmEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    @DrawableRes illustrationRes: Int? = null,
) {
    Surface(
        shape = CardContainerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (illustrationRes != null) {
                Image(
                    painter = painterResource(id = illustrationRes),
                    contentDescription = null,
                    modifier = Modifier.size(84.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
