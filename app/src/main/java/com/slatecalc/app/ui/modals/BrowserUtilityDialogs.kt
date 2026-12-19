package com.slatecalc.app.ui.modals

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.slatecalc.app.domain.model.Bookmark
import com.slatecalc.app.domain.model.BrowserPreferences
import com.slatecalc.app.domain.model.VideoResolution
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SheetTopShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private const val MAX_BOOKMARK_TITLE_LEN = 120

@Composable
fun AddEditBookmarkDialog(
    existingBookmark: Bookmark? = null,
    defaultIsDecoy: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (Bookmark) -> Unit,
) {
    var title by remember(existingBookmark) { mutableStateOf(existingBookmark?.title ?: "") }
    var url by remember(existingBookmark) { mutableStateOf(existingBookmark?.url ?: "https://") }
    var isDecoy by remember(existingBookmark, defaultIsDecoy) {
        mutableStateOf(existingBookmark?.isDecoySpace ?: defaultIsDecoy)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("bookmark_edit_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (existingBookmark == null) "Add Bookmark" else "Edit Bookmark",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { next ->
                                if (next.length <= MAX_BOOKMARK_TITLE_LEN) {
                                    title = next
                                    errorMessage = null
                                }
                            },
                            label = { Text("Title (1–120 characters)") },
                            supportingText = {
                                Text(
                                    text = "${title.length} / $MAX_BOOKMARK_TITLE_LEN",
                                    style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookmark_title_input"),
                        )

                        OutlinedTextField(
                            value = url,
                            onValueChange = { next ->
                                url = next
                                errorMessage = null
                            },
                            label = { Text("URL") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookmark_url_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save to Decoy Session",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Scopes visibility to the secondary space",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = isDecoy,
                                onCheckedChange = { isDecoy = it },
                                modifier = Modifier.testTag("bookmark_decoy_switch"),
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = PillShape,
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            val cleanUrl = url.trim()
                            if (cleanTitle.length !in 1..MAX_BOOKMARK_TITLE_LEN) {
                                errorMessage = "Title must be between 1 and 120 characters."
                                return@Button
                            }
                            if (!isValidWebUrl(cleanUrl)) {
                                errorMessage = "Enter a valid http:// or https:// URL."
                                return@Button
                            }
                            onSave(
                                Bookmark(
                                    id = existingBookmark?.id ?: UUID.randomUUID().toString(),
                                    title = cleanTitle,
                                    url = cleanUrl,
                                    faviconUrl = existingBookmark?.faviconUrl,
                                    createdAtEpochMs = existingBookmark?.createdAtEpochMs
                                        ?: System.currentTimeMillis(),
                                    isDecoySpace = isDecoy,
                                ),
                            )
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("bookmark_save_button"),
                    ) {
                        Text(
                            text = "Save",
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

@Composable
fun FindInPagePillBar(
    query: String,
    activeMatchIndex: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPreviousMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 5.dp,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("find_in_page_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(20.dp),
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("find_in_page_input"),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Find in page",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    inner()
                },
            )

            if (query.isNotEmpty()) {
                val countText = if (totalMatches > 0) {
                    "${activeMatchIndex + 1}/$totalMatches"
                } else {
                    "0/0"
                }
                Text(
                    text = countText,
                    style = SlateNumericTextStyles.CounterBadge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth()
                        .padding(horizontal = 4.dp),
                )
            }

            IconButton(
                onClick = onPreviousMatch,
                enabled = totalMatches > 0,
                modifier = Modifier.testTag("find_in_page_prev"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Previous match",
                )
            }

            IconButton(
                onClick = onNextMatch,
                enabled = totalMatches > 0,
                modifier = Modifier.testTag("find_in_page_next"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Next match",
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("find_in_page_close"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close find bar",
                )
            }
        }
    }
}

private data class SearchPreset(val label: String, val template: String)

private val NeutralSearchPresets = listOf(
    SearchPreset("DuckDuckGo", BrowserPreferences.DEFAULT_SEARCH_ENGINE_TEMPLATE),
    SearchPreset("Startpage", "https://www.startpage.com/sp/search?query={query}"),
    SearchPreset("Mojeek", "https://www.mojeek.com/search?q={query}"),
    SearchPreset("Brave Search", "https://search.brave.com/search?q={query}"),
)

@Composable
fun SearchEngineSelectorDialog(
    currentTemplate: String,
    onDismiss: () -> Unit,
    onSaveTemplate: (String) -> Unit,
) {
    var template by remember(currentTemplate) { mutableStateOf(currentTemplate) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("search_engine_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Search Engine",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            NeutralSearchPresets.forEach { preset ->
                                FilterChip(
                                    selected = template == preset.template,
                                    onClick = {
                                        template = preset.template
                                        errorMessage = null
                                    },
                                    shape = PillShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    label = {
                                        Text(
                                            text = preset.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.wrapContentWidth(),
                                        )
                                    },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = template,
                            onValueChange = {
                                template = it
                                errorMessage = null
                            },
                            label = { Text("HTTPS template with {query}") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_engine_template_input"),
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = PillShape,
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Button(
                        onClick = {
                            val clean = template.trim()
                            if (!clean.startsWith("https://")) {
                                errorMessage = "Template must use https://."
                                return@Button
                            }
                            if (!clean.contains("{query}")) {
                                errorMessage = "Template must contain {query}."
                                return@Button
                            }
                            onSaveTemplate(clean)
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("search_engine_save_button"),
                    ) {
                        Text(
                            text = "Save",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerControlPopoverSheet(
    isLiveStream: Boolean,
    playbackSpeed: Float,
    audioBoostPercent: Int,
    selectedResolution: VideoResolution,
    availableResolutions: List<VideoResolution>,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onAudioBoostChange: (Int) -> Unit,
    onSelectResolution: (VideoResolution) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speedPresets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)
    var localBoost by remember(audioBoostPercent) { mutableFloatStateOf(audioBoostPercent.coerceIn(100, 200).toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("player_controls_popover_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Playback Controls",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Speed Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Playback Speed",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isLiveStream) "Locked 1.0x (Live)" else String.format(Locale.US, "%.2gx", playbackSpeed),
                            style = SlateNumericTextStyles.CounterBadge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        speedPresets.forEach { preset ->
                            val enabled = !isLiveStream || preset == 1.0f
                            val selected = if (isLiveStream) preset == 1.0f else playbackSpeed == preset
                            FilterChip(
                                selected = selected,
                                enabled = enabled,
                                onClick = { onSelectSpeed(preset) },
                                shape = PillShape,
                                label = {
                                    Text(
                                        text = String.format(Locale.US, "%.2gx", preset),
                                        style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                },
                                modifier = Modifier.testTag("player_speed_preset_$preset"),
                            )
                        }
                    }
                }
            }

            // Audio Boost Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Audio Boost",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${localBoost.roundToInt()}%",
                            style = SlateNumericTextStyles.CounterBadge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Slider(
                        value = localBoost,
                        onValueChange = { value ->
                            localBoost = value
                            onAudioBoostChange(value.roundToInt())
                        },
                        valueRange = 100f..200f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_audio_boost_slider"),
                    )
                }
            }

            // Resolution Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Resolution",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val resolutions = availableResolutions.ifEmpty { VideoResolution.entries }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        resolutions.forEach { res ->
                            FilterChip(
                                selected = selectedResolution == res,
                                onClick = { onSelectResolution(res) },
                                shape = PillShape,
                                label = {
                                    Text(
                                        text = res.label.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.wrapContentWidth(),
                                    )
                                },
                                modifier = Modifier.testTag("player_res_preset_${res.name}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmWipeDataDialog(
    title: String,
    message: String,
    confirmLabel: String = "Clear Data",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .testTag("confirm_wipe_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = PillShape,
                        modifier = Modifier.testTag("confirm_wipe_cancel"),
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                    Button(
                        onClick = onConfirm,
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier.testTag("confirm_wipe_confirm"),
                    ) {
                        Text(
                            text = confirmLabel,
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

private fun isValidWebUrl(raw: String): Boolean {
    if (raw.isBlank()) return false
    val lower = raw.lowercase(Locale.US)
    return (lower.startsWith("https://") || lower.startsWith("http://")) && raw.length > 8 && !raw.contains(' ')
}
