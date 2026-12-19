package com.slatecalc.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SquircleFabShape
import com.slatecalc.app.ui.theme.withTabularNumerals

data class WorkspaceRowMenuAction(
    val label: String,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false,
    val onClick: () -> Unit,
)

enum class WorkspaceBadgeTone {
    NEUTRAL,
    PRIMARY,
    TERTIARY,
    ERROR,
}

@Composable
fun WorkspaceListRow(
    title: String,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingThumbnail: (@Composable () -> Unit)? = null,
    leadingContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    leadingContentColor: Color = MaterialTheme.colorScheme.primary,
    statusPillText: String? = null,
    statusPillTone: WorkspaceBadgeTone = WorkspaceBadgeTone.NEUTRAL,
    menuActions: List<WorkspaceRowMenuAction> = emptyList(),
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val cardColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (leadingThumbnail != null) {
                Surface(
                    shape = SquircleFabShape,
                    color = leadingContainerColor,
                    contentColor = leadingContentColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        leadingThumbnail()
                    }
                }
            } else if (leadingIcon != null) {
                Surface(
                    shape = SquircleFabShape,
                    color = leadingContainerColor,
                    contentColor = leadingContentColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                    }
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
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!statusPillText.isNullOrBlank()) {
                        WorkspaceStatusPill(
                            text = statusPillText,
                            tone = statusPillTone,
                        )
                    }
                }

                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingContent != null || menuActions.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.wrapContentWidth(),
                ) {
                    if (trailingContent != null) {
                        trailingContent()
                    }
                    if (menuActions.isNotEmpty()) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("${testTag ?: "row"}_overflow_button"),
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
                                menuActions.forEach { action ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = action.label,
                                                color = if (action.isDestructive) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.wrapContentWidth(),
                                            )
                                        },
                                        leadingIcon = action.icon?.let { icon ->
                                            {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (action.isDestructive) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            }
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            haptics.performHapticFeedback(
                                                if (action.isDestructive) {
                                                    HapticFeedbackType.LongPress
                                                } else {
                                                    HapticFeedbackType.TextHandleMove
                                                },
                                            )
                                            action.onClick()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val surfaceModifier = modifier
        .fillMaxWidth()
        .let { if (testTag != null) it.testTag(testTag) else it }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = cardColor,
            modifier = surfaceModifier,
        ) {
            rowContent()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cardColor,
            modifier = surfaceModifier,
        ) {
            rowContent()
        }
    }
}

@Composable
fun WorkspaceStatusPill(
    text: String,
    tone: WorkspaceBadgeTone = WorkspaceBadgeTone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (tone) {
        WorkspaceBadgeTone.NEUTRAL ->
            MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        WorkspaceBadgeTone.PRIMARY ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        WorkspaceBadgeTone.TERTIARY ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        WorkspaceBadgeTone.ERROR ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        shape = PillShape,
        color = bg,
        contentColor = fg,
        modifier = modifier.wrapContentWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
