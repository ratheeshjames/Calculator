package com.slatecalc.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.R
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.FloatingSearchBarShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    blockedOnTabCount: Int,
    isDecoySession: Boolean,
    isFindInPageActive: Boolean,
    onOpenDrawer: () -> Unit,
    onSessionSwitcherClick: () -> Unit,
    onShieldBadgeClick: () -> Unit,
    onRefresh: () -> Unit,
    onToggleFindInPage: () -> Unit,
    isScrolled: Boolean = false,
    suggestions: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val searchPlaceholder = stringResource(id = R.string.search_placeholder)
    val openDrawerDesc = stringResource(id = R.string.cd_open_drawer)
    val closeSearchDesc = stringResource(id = R.string.cd_close_search)
    val clearQueryDesc = stringResource(id = R.string.cd_clear_query)
    val sessionAvatarDesc = stringResource(id = R.string.cd_session_avatar)
    val shieldBadgeDesc = stringResource(id = R.string.cd_shield_badge)
    val findInPageDesc = stringResource(id = R.string.cd_find_in_page)

    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)

    val animatedTonalElevation by animateDpAsState(
        targetValue = when {
            expanded -> 2.dp
            isScrolled -> 6.dp
            else -> 2.dp
        },
        animationSpec = MotionSpecs.calmSpring(reducedMotion),
        label = "search_bar_tonal_elevation",
    )
    val animatedShadowElevation by animateDpAsState(
        targetValue = when {
            expanded -> 0.dp
            isScrolled -> 7.dp
            else -> 3.dp
        },
        animationSpec = MotionSpecs.calmSpring(reducedMotion),
        label = "search_bar_shadow_elevation",
    )
    val animatedContainerColor by animateColorAsState(
        targetValue = if (!expanded && isScrolled) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MotionSpecs.calmSpring(reducedMotion),
        label = "search_bar_container_color",
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        SearchBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (expanded) 0.dp else 16.dp)
                .testTag("workspace_search_bar"),
            shape = FloatingSearchBarShape,
            tonalElevation = animatedTonalElevation,
            shadowElevation = animatedShadowElevation,
            windowInsets = topInsets,
            colors = SearchBarDefaults.colors(
                containerColor = animatedContainerColor,
            ),
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = { submitted ->
                        onSearch(submitted)
                        onExpandedChange(false)
                    },
                    expanded = expanded,
                    onExpandedChange = onExpandedChange,
                    placeholder = {
                        Text(
                            text = searchPlaceholder,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        if (expanded) {
                            IconButton(
                                onClick = { onExpandedChange(false) },
                                modifier = Modifier.testTag("search_collapse_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = closeSearchDesc,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("drawer_menu_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = openDrawerDesc,
                                )
                            }
                        }
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .wrapContentWidth()
                                .padding(end = 4.dp),
                        ) {
                            if (expanded && query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.testTag("search_clear_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = clearQueryDesc,
                                    )
                                }
                            } else if (!expanded) {
                                AnimatedVisibility(
                                    visible = blockedOnTabCount > 0,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    Surface(
                                        shape = PillShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(PillShape)
                                            .clickable(onClick = onShieldBadgeClick)
                                            .testTag("search_shield_badge")
                                            .semantics { contentDescription = shieldBadgeDesc },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .wrapContentWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = blockedOnTabCount.toString(),
                                                style = SlateNumericTextStyles.CounterBadge,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.wrapContentWidth(),
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onSessionSwitcherClick,
                                    modifier = Modifier.testTag("session_avatar_button"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isDecoySession) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        },
                                        contentColor = if (isDecoySession) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        border = if (isDecoySession) {
                                            BorderStroke(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                            )
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = sessionAvatarDesc,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                )
            },
            expanded = expanded,
            onExpandedChange = onExpandedChange,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            onRefresh()
                            onExpandedChange(false)
                        },
                        shape = PillShape,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(id = R.string.action_refresh),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        },
                        modifier = Modifier.testTag("omnibox_refresh_chip"),
                    )

                    FilterChip(
                        selected = isFindInPageActive,
                        onClick = {
                            onToggleFindInPage()
                            onExpandedChange(false)
                        },
                        shape = PillShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FindInPage,
                                contentDescription = findInPageDesc,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(id = R.string.action_find_in_page),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        },
                        modifier = Modifier.testTag("omnibox_find_in_page_chip"),
                    )
                }

                if (query.isBlank() && suggestions.isEmpty()) {
                    Surface(
                        shape = CardContainerShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = stringResource(id = R.string.search_empty_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = CardContainerShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            if (query.isNotBlank()) {
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = stringResource(id = R.string.search_suggestion_query, query.trim()),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingContent = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                        )
                                    },
                                    trailingContent = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                        )
                                    },
                                    colors = ListItemDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier
                                        .clickable {
                                            onSearch(query.trim())
                                            onExpandedChange(false)
                                        }
                                        .testTag("omnibox_submit_suggestion"),
                                )
                            }

                            suggestions.take(5).forEach { suggestion ->
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = suggestion,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingContent = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                        )
                                    },
                                    colors = ListItemDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier.clickable {
                                        onQueryChange(suggestion)
                                        onSearch(suggestion)
                                        onExpandedChange(false)
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
