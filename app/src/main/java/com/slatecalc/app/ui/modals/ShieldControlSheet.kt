package com.slatecalc.app.ui.modals

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.slatecalc.app.domain.model.AdBlockRule
import com.slatecalc.app.domain.model.FilterRuleAction
import com.slatecalc.app.domain.model.ResourceType
import com.slatecalc.app.ui.components.WorkspaceBadgeTone
import com.slatecalc.app.ui.components.WorkspaceStatusPill
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SheetTopShape
import com.slatecalc.app.ui.theme.withTabularNumerals
import java.util.UUID

data class SiteShieldState(
    val host: String = "about:blank",
    val isAllowlisted: Boolean = false,
    val requestsBlocked: Int = 0,
    val redirectsBlocked: Int = 0,
    val networkBlockingEnabled: Boolean = true,
    val cosmeticHidingEnabled: Boolean = true,
    val antiRedirectPopupEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val refererStrippingEnabled: Boolean = true,
    val dntGpcHeadersEnabled: Boolean = true,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldControlSheet(
    state: SiteShieldState,
    onDismiss: () -> Unit,
    onToggleAllowlistSite: (Boolean) -> Unit,
    onToggleNetworkBlocking: (Boolean) -> Unit,
    onToggleCosmeticHiding: (Boolean) -> Unit,
    onToggleAntiRedirectPopup: (Boolean) -> Unit,
    onToggleBlockThirdPartyCookies: (Boolean) -> Unit,
    onToggleRefererStripping: (Boolean) -> Unit,
    onToggleDntGpcHeaders: (Boolean) -> Unit,
    onAddCustomRule: (AdBlockRule) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    var showAddRuleDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("shield_control_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Host & Allowlist Card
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
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = state.host.ifBlank { "about:blank" },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        WorkspaceStatusPill(
                            text = if (state.isAllowlisted) "ALLOWLISTED" else "PROTECTED",
                            tone = if (state.isAllowlisted) {
                                WorkspaceBadgeTone.PRIMARY
                            } else {
                                WorkspaceBadgeTone.TERTIARY
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                text = "Allowlist This Site",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Reloads page to apply filter change",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Switch(
                            checked = state.isAllowlisted,
                            onCheckedChange = { checked ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAllowlistSite(checked)
                            },
                            modifier = Modifier.testTag("shield_sheet_allowlist_switch"),
                        )
                    }
                }
            }

            // Tabular Metrics Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.requestsBlocked.toString(),
                            style = MaterialTheme.typography.headlineMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = "Requests Blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }

                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.redirectsBlocked.toString(),
                            style = MaterialTheme.typography.headlineMedium.withTabularNumerals(),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = "Redirects Blocked",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }

            // Protection Layers Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ShieldLayerSwitch(
                        title = "Network Blocking",
                        subtitle = "Drop matching tracker and ad requests",
                        checked = state.networkBlockingEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleNetworkBlocking(checked)
                        },
                        testTag = "shield_layer_network",
                    )
                    ShieldLayerSwitch(
                        title = "Cosmetic Element Hiding",
                        subtitle = "Collapse residual layout containers via CSS",
                        checked = state.cosmeticHidingEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleCosmeticHiding(checked)
                        },
                        testTag = "shield_layer_cosmetic",
                    )
                    ShieldLayerSwitch(
                        title = "Anti-Redirect & Popup Shield",
                        subtitle = "Stop script-driven bounce tabs and popups",
                        checked = state.antiRedirectPopupEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleAntiRedirectPopup(checked)
                        },
                        testTag = "shield_layer_antiredirect",
                    )
                    ShieldLayerSwitch(
                        title = "Block 3rd-Party Cookies",
                        subtitle = "Isolate cross-site storage tokens",
                        checked = state.blockThirdPartyCookies,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleBlockThirdPartyCookies(checked)
                        },
                        testTag = "shield_layer_cookies",
                    )
                    ShieldLayerSwitch(
                        title = "Referer Stripping",
                        subtitle = "Trim path data on cross-origin navigation",
                        checked = state.refererStrippingEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleRefererStripping(checked)
                        },
                        testTag = "shield_layer_referer",
                    )
                    ShieldLayerSwitch(
                        title = "DNT / GPC Headers",
                        subtitle = "Send standard privacy preference headers",
                        checked = state.dntGpcHeadersEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleDntGpcHeaders(checked)
                        },
                        testTag = "shield_layer_dnt_gpc",
                    )
                }
            }

            Button(
                onClick = { showAddRuleDialog = true },
                shape = PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("shield_add_custom_rule_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add Custom Rule",
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        }
    }

    if (showAddRuleDialog) {
        AddCustomRuleDialog(
            defaultDomain = state.host.takeIf { it.isNotBlank() && it != "about:blank" } ?: "",
            onDismiss = { showAddRuleDialog = false },
            onSave = { rule ->
                onAddCustomRule(rule)
                showAddRuleDialog = false
            },
        )
    }
}

@Composable
fun AddCustomRuleDialog(
    defaultDomain: String = "",
    onDismiss: () -> Unit,
    onSave: (AdBlockRule) -> Unit,
) {
    var action by remember { mutableStateOf(FilterRuleAction.BLOCK) }
    var pattern by remember { mutableStateOf("") }
    var includedDomain by remember { mutableStateOf(defaultDomain) }
    var excludedDomain by remember { mutableStateOf("") }
    var cssSelector by remember { mutableStateOf("") }
    var selectedResourceTypes by remember { mutableStateOf(setOf<ResourceType>()) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                .widthIn(max = 460.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .testTag("add_custom_rule_dialog"),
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
                        imageVector = if (action == FilterRuleAction.ALLOW_EXCEPTION) {
                            Icons.Rounded.VerifiedUser
                        } else {
                            Icons.Rounded.Shield
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Add Custom Rule",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Rule Action Chips (direct on dialog surface to avoid redundant nested box)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val actionChips = listOf(
                        FilterRuleAction.BLOCK to "BLOCK",
                        FilterRuleAction.ALLOW_EXCEPTION to "ALLOW",
                        FilterRuleAction.COSMETIC_HIDE to "COSMETIC",
                    )
                    actionChips.forEach { (itemAction, label) ->
                        FilterChip(
                            selected = action == itemAction,
                            onClick = {
                                action = itemAction
                                validationError = null
                            },
                            shape = PillShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            },
                            modifier = Modifier.testTag("custom_rule_action_${itemAction.name}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = pattern,
                    onValueChange = {
                        pattern = it
                        validationError = null
                    },
                    label = {
                        Text(
                            text = when (action) {
                                FilterRuleAction.BLOCK -> "Pattern (e.g. ||example.com/ads^)"
                                FilterRuleAction.ALLOW_EXCEPTION -> "Exception (e.g. @@||example.com^)"
                                FilterRuleAction.COSMETIC_HIDE -> "Domain pattern (optional)"
                            },
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_rule_pattern_input"),
                )

                if (action == FilterRuleAction.COSMETIC_HIDE) {
                    OutlinedTextField(
                        value = cssSelector,
                        onValueChange = {
                            cssSelector = it
                            validationError = null
                        },
                        label = { Text("CSS selector (e.g. .banner-slot)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_rule_css_input"),
                    )
                }

                // Resource Type Pills
                Surface(
                    shape = CardContainerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Resource Types (optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ResourceType.entries.forEach { resType ->
                                val selected = resType in selectedResourceTypes
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedResourceTypes = if (selected) {
                                            selectedResourceTypes - resType
                                        } else {
                                            selectedResourceTypes + resType
                                        }
                                    },
                                    shape = PillShape,
                                    label = {
                                        Text(
                                            text = resType.name,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.wrapContentWidth(),
                                        )
                                    },
                                    modifier = Modifier.testTag("custom_rule_type_${resType.name}"),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = includedDomain,
                    onValueChange = { includedDomain = it },
                    label = { Text("Included domains (comma-separated)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = excludedDomain,
                    onValueChange = { excludedDomain = it },
                    label = { Text("Excluded domains (comma-separated)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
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
                            val trimmedPattern = pattern.trim()
                            val trimmedCss = cssSelector.trim()
                            if (action == FilterRuleAction.COSMETIC_HIDE && trimmedCss.isEmpty()) {
                                validationError = "Enter a CSS selector for cosmetic hiding."
                                return@Button
                            }
                            if (action != FilterRuleAction.COSMETIC_HIDE && trimmedPattern.isEmpty()) {
                                validationError = "Enter a URL or domain pattern."
                                return@Button
                            }
                            val normalizedPattern = if (action == FilterRuleAction.ALLOW_EXCEPTION &&
                                !trimmedPattern.startsWith("@@")
                            ) {
                                "@@$trimmedPattern"
                            } else {
                                trimmedPattern
                            }
                            onSave(
                                AdBlockRule(
                                    id = UUID.randomUUID().toString(),
                                    pattern = normalizedPattern.ifBlank { "*" },
                                    action = action,
                                    resourceTypes = selectedResourceTypes,
                                    includedDomains = parseDomainSet(includedDomain),
                                    excludedDomains = parseDomainSet(excludedDomain),
                                    cssSelector = trimmedCss.takeIf {
                                        action == FilterRuleAction.COSMETIC_HIDE && it.isNotEmpty()
                                    },
                                ),
                            )
                        },
                        shape = PillShape,
                        modifier = Modifier.testTag("custom_rule_save_button"),
                    ) {
                        Text(
                            text = "Save Rule",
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
private fun ShieldLayerSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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

private fun parseDomainSet(raw: String): Set<String> =
    raw.split(',')
        .map { it.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .toSet()
