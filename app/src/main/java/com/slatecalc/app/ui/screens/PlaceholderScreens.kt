package com.slatecalc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.R
import com.slatecalc.app.domain.model.CalcHistoryEntry
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.DarkOnSurface
import com.slatecalc.app.ui.theme.DarkOnSurfaceVariant
import com.slatecalc.app.ui.theme.DarkSurface
import com.slatecalc.app.ui.theme.DarkSurfaceContainerHigh
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CalculatorPlaceholderScreen(
    displayValue: String = stringResource(id = R.string.calc_initial_display),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val displayDescription = stringResource(id = R.string.calc_display_description)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = displayValue,
            style = SlateNumericTextStyles.DisplayReadout,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("calculator_display_readout")
                .semantics {
                    contentDescription = displayDescription
                },
        )
    }
}

@Composable
fun BrowsePlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_browse),
        subtitle = stringResource(id = R.string.subtitle_browse),
        icon = Icons.Rounded.Public,
        testTag = "screen_browse_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun TabsPlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_tabs),
        subtitle = stringResource(id = R.string.subtitle_tabs),
        icon = Icons.Rounded.Tab,
        testTag = "screen_tabs_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun BookmarksPlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_bookmarks),
        subtitle = stringResource(id = R.string.subtitle_bookmarks),
        icon = Icons.Rounded.Bookmarks,
        testTag = "screen_bookmarks_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun ShieldPlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_shield),
        subtitle = stringResource(id = R.string.subtitle_shield),
        icon = Icons.Rounded.Shield,
        testTag = "screen_shield_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun DownloadsPlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_downloads),
        subtitle = stringResource(id = R.string.subtitle_downloads),
        icon = Icons.Rounded.Download,
        testTag = "screen_downloads_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun HistoryPlaceholderScreen(
    contentPadding: PaddingValues,
    history: List<CalcHistoryEntry> = emptyList(),
    onSelectEntry: (CalcHistoryEntry) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onScrollStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (history.isEmpty()) {
        MinimalPlaceholderCanvas(
            title = stringResource(id = R.string.title_history),
            subtitle = stringResource(id = R.string.subtitle_history),
            icon = Icons.Rounded.History,
            illustrationRes = R.drawable.ic_empty_history,
            testTag = "screen_history_placeholder",
            contentPadding = contentPadding,
            modifier = modifier,
        )
        return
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
            .testTag("screen_history_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "history_header") {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.title_history),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
                IconButton(
                    onClick = onClearHistory,
                    modifier = Modifier.testTag("history_screen_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear calculation history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(history, key = { it.id }) { entry ->
            val timeFormatted = remember(entry.timestampEpochMs) {
                SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(entry.timestampEpochMs))
            }
            Surface(
                onClick = { onSelectEntry(entry) },
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = timeFormatted,
                        style = SlateNumericTextStyles.Timestamp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.wrapContentWidth(),
                    )
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        Text(
                            text = entry.expression,
                            style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.StartEllipsis,
                        )
                        Text(
                            text = "= ${entry.result}",
                            style = MaterialTheme.typography.titleMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsPlaceholderScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    MinimalPlaceholderCanvas(
        title = stringResource(id = R.string.title_settings),
        subtitle = stringResource(id = R.string.subtitle_settings),
        icon = Icons.Rounded.Settings,
        testTag = "screen_settings_placeholder",
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun PlayerFullscreenPlaceholderScreen(
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExitFullscreen)

    Surface(
        color = DarkSurface,
        contentColor = DarkOnSurface,
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_player_fullscreen_placeholder"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
        ) {
            FilledTonalButton(
                onClick = onExitFullscreen,
                shape = PillShape,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .testTag("player_exit_fullscreen_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = stringResource(id = R.string.action_exit_fullscreen),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = DarkSurfaceContainerHigh,
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = DarkOnSurface,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(id = R.string.title_player),
                    style = MaterialTheme.typography.headlineSmall,
                    color = DarkOnSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(id = R.string.subtitle_player),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkOnSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MinimalPlaceholderCanvas(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    @DrawableRes illustrationRes: Int? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 24.dp, vertical = 24.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CardContainerShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (illustrationRes != null) {
                    Image(
                        painter = painterResource(id = illustrationRes),
                        contentDescription = null,
                        modifier = Modifier.size(88.dp),
                    )
                } else {
                    Surface(
                        shape = CardContainerShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}
