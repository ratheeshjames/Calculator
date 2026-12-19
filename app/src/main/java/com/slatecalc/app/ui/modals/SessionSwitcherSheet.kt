package com.slatecalc.app.ui.modals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.components.WorkspaceBadgeTone
import com.slatecalc.app.ui.components.WorkspaceStatusPill
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SheetTopShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSwitcherSheet(
    isDecoySession: Boolean,
    panicOnBackground: Boolean,
    autoLockTimeoutSeconds: Int,
    wipeSessionOnLock: Boolean,
    backupUnlockGestureEnabled: Boolean,
    forceHttps: Boolean,
    onDismiss: () -> Unit,
    onTogglePanicOnBackground: (Boolean) -> Unit,
    onAutoLockTimeoutChange: (Int) -> Unit,
    onToggleWipeSessionOnLock: (Boolean) -> Unit,
    onToggleBackupUnlockGesture: (Boolean) -> Unit,
    onToggleForceHttps: (Boolean) -> Unit,
    onManagePins: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onOpenSearchEngine: () -> Unit,
    onLockNow: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val clampedTimeout = autoLockTimeoutSeconds.coerceIn(0, 3600)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("session_switcher_sheet"),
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
            // Active Session Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_active_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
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
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isDecoySession) "Decoy Session" else "Primary Session",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.wrapContentWidth(),
                        ) {
                            WorkspaceStatusPill(
                                text = "Private Sandbox",
                                tone = WorkspaceBadgeTone.NEUTRAL,
                            )
                            WorkspaceStatusPill(
                                text = if (wipeSessionOnLock) "Wipe on Lock" else "Keep Session",
                                tone = if (wipeSessionOnLock) {
                                    WorkspaceBadgeTone.TERTIARY
                                } else {
                                    WorkspaceBadgeTone.NEUTRAL
                                },
                            )
                        }
                    }
                }
            }

            // Quick Privacy Controls Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_privacy_controls_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Quick Privacy Controls",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    SessionToggleRow(
                        title = "Panic on Background",
                        subtitle = "Return to calculator when leaving the app",
                        checked = panicOnBackground,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePanicOnBackground(checked)
                        },
                        testTag = "session_toggle_panic_bg",
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Auto-Lock Timeout",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = PillShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = formatTimeoutLabel(clampedTimeout),
                                    style = SlateNumericTextStyles.CounterBadge,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .wrapContentWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Slider(
                            value = clampedTimeout.toFloat(),
                            onValueChange = { raw -> onAutoLockTimeoutChange(snapTimeout(raw.roundToInt())) },
                            valueRange = 0f..3600f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("session_autolock_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "0s",
                                style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                            Text(
                                text = "3600s",
                                style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(),
                            )
                        }
                    }

                    SessionToggleRow(
                        title = "Wipe Session on Lock",
                        subtitle = "Clear cookies and temporary state on lock",
                        checked = wipeSessionOnLock,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleWipeSessionOnLock(checked)
                        },
                        testTag = "session_toggle_wipe",
                    )

                    SessionToggleRow(
                        title = "Backup Unlock Gesture",
                        subtitle = "Allow long-press Clear and 5-tap entry",
                        checked = backupUnlockGestureEnabled,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleBackupUnlockGesture(checked)
                        },
                        testTag = "session_toggle_backup_gesture",
                    )

                    SessionToggleRow(
                        title = "Force HTTPS",
                        subtitle = "Upgrade plain HTTP navigation when supported",
                        checked = forceHttps,
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleForceHttps(checked)
                        },
                        testTag = "session_toggle_force_https",
                    )
                }
            }

            // Data & Security Card
            Surface(
                shape = CardContainerShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_data_security_card"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Data & Security",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )

                    SessionActionRow(
                        icon = Icons.Rounded.Pin,
                        title = "Manage PINs",
                        subtitle = "Primary and decoy numeric codes",
                        onClick = {
                            onDismiss()
                            onManagePins()
                        },
                        testTag = "session_action_manage_pins",
                    )

                    SessionActionRow(
                        icon = Icons.Rounded.Backup,
                        title = "Backup & Restore (v2 JSON)",
                        subtitle = "Encrypted export and validated import",
                        onClick = {
                            onDismiss()
                            onOpenBackupRestore()
                        },
                        testTag = "session_action_backup",
                    )

                    SessionActionRow(
                        icon = Icons.Rounded.Search,
                        title = "Search Engine Preference",
                        subtitle = "Customize default query template",
                        onClick = {
                            onDismiss()
                            onOpenSearchEngine()
                        },
                        testTag = "session_action_search_engine",
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Immediate Action Pill
            FilledTonalButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDismiss()
                    onLockNow()
                },
                shape = PillShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("session_lock_now_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Lock Now",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentWidth(),
                )
            }
        }
    }
}

@Composable
private fun SessionToggleRow(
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

@Composable
private fun SessionActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = CardContainerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun snapTimeout(seconds: Int): Int = when {
    seconds <= 5 -> 0
    seconds < 60 -> (seconds / 15) * 15
    seconds < 600 -> (seconds / 30) * 30
    else -> (seconds / 60) * 60
}

private fun formatTimeoutLabel(seconds: Int): String = when {
    seconds == 0 -> "Immediate"
    seconds < 60 -> "${seconds}s"
    seconds % 60 == 0 -> "${seconds / 60}m (${seconds}s)"
    else -> "${seconds}s"
}
