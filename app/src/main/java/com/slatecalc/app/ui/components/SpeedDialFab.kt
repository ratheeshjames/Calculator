package com.slatecalc.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SquircleFabShape
import com.slatecalc.app.ui.theme.withTabularNumerals
import kotlinx.coroutines.delay

@Composable
fun SpeedDialScrim(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotionEnabled()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
        exit = fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .testTag("speed_dial_scrim"),
        )
    }
}

@Composable
fun SpeedDialFab(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    isDesktopUserAgent: Boolean,
    isSiteAllowlisted: Boolean,
    detectedMediaCount: Int,
    onNewTab: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onToggleAllowlistSite: () -> Unit,
    onOpenMediaStreams: () -> Unit,
    onQuickLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()

    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = MotionSpecs.tactileSpring(reducedMotion),
        label = "speed_dial_icon_rotation",
    )

    // Visibility flags ordered top (index 0) to bottom (index 4), revealed bottom-up
    val itemVisible = remember { mutableStateListOf(false, false, false, false, false) }

    LaunchedEffect(expanded, reducedMotion) {
        if (expanded) {
            if (reducedMotion) {
                for (i in itemVisible.indices) itemVisible[i] = true
            } else {
                for (i in itemVisible.lastIndex downTo 0) {
                    itemVisible[i] = true
                    delay(MotionSpecs.SPEED_DIAL_STAGGER_MS.toLong())
                }
            }
        } else {
            for (i in itemVisible.indices) {
                itemVisible[i] = false
            }
        }
    }

    val lightTick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val strongTick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }

    Column(
        modifier = modifier.wrapContentWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (expanded || itemVisible.any { it }) {
            Column(
                modifier = Modifier.wrapContentWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StaggeredSpeedDialItem(visible = itemVisible[0], reducedMotion = reducedMotion) {
                    SpeedDialSubAction(
                        label = "New Tab",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            lightTick()
                            onNewTab()
                        },
                        testTag = "speed_dial_new_tab",
                    )
                }

                StaggeredSpeedDialItem(visible = itemVisible[1], reducedMotion = reducedMotion) {
                    SpeedDialSubAction(
                        label = if (isDesktopUserAgent) "Desktop Site · On" else "Desktop Site",
                        icon = Icons.Rounded.DesktopWindows,
                        isHighlighted = isDesktopUserAgent,
                        onClick = {
                            lightTick()
                            onToggleDesktopSite()
                        },
                        testTag = "speed_dial_desktop_site",
                    )
                }

                StaggeredSpeedDialItem(visible = itemVisible[2], reducedMotion = reducedMotion) {
                    SpeedDialSubAction(
                        label = if (isSiteAllowlisted) "Site Allowlisted" else "Allowlist Site",
                        icon = Icons.Rounded.VerifiedUser,
                        isHighlighted = isSiteAllowlisted,
                        onClick = {
                            lightTick()
                            onToggleAllowlistSite()
                        },
                        testTag = "speed_dial_allowlist_site",
                    )
                }

                StaggeredSpeedDialItem(visible = itemVisible[3], reducedMotion = reducedMotion) {
                    SpeedDialSubAction(
                        label = if (detectedMediaCount > 0) {
                            "Media Streams ($detectedMediaCount)"
                        } else {
                            "Media Streams"
                        },
                        icon = Icons.Rounded.PlayCircle,
                        isHighlighted = detectedMediaCount > 0,
                        highlightContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        highlightContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = {
                            lightTick()
                            onOpenMediaStreams()
                        },
                        testTag = "speed_dial_media_streams",
                    )
                }

                StaggeredSpeedDialItem(visible = itemVisible[4], reducedMotion = reducedMotion) {
                    SpeedDialSubAction(
                        label = "Quick Lock",
                        icon = Icons.Rounded.Lock,
                        highlightContainerColor = MaterialTheme.colorScheme.errorContainer,
                        highlightContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        isHighlighted = true,
                        onClick = {
                            strongTick()
                            onQuickLock()
                        },
                        testTag = "speed_dial_quick_lock",
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                lightTick()
                onToggleExpanded()
            },
            shape = SquircleFabShape,
            containerColor = if (expanded) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = if (expanded) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = if (expanded) 6.dp else 4.dp,
            ),
            modifier = Modifier
                .size(58.dp)
                .testTag("speed_dial_fab_anchor"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = if (expanded) "Close quick actions" else "Open quick actions",
                modifier = Modifier
                    .size(26.dp)
                    .rotate(iconRotation),
            )
        }
    }
}

@Composable
private fun StaggeredSpeedDialItem(
    visible: Boolean,
    reducedMotion: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)) +
            scaleIn(
                initialScale = 0.84f,
                transformOrigin = TransformOrigin(1f, 0.5f),
                animationSpec = MotionSpecs.tactileSpring(reducedMotion),
            ),
        exit = fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)) +
            scaleOut(
                targetScale = 0.88f,
                transformOrigin = TransformOrigin(1f, 0.5f),
                animationSpec = MotionSpecs.fastFade(reducedMotion),
            ),
    ) {
        content()
    }
}

@Composable
private fun SpeedDialSubAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    isHighlighted: Boolean = false,
    highlightContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    highlightContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    val labelBg = if (isHighlighted) {
        highlightContainerColor
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val labelFg = if (isHighlighted) {
        highlightContentColor
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier.wrapContentWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onClick,
            shape = PillShape,
            color = labelBg,
            contentColor = labelFg,
            tonalElevation = 3.dp,
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .wrapContentWidth()
                .testTag("${testTag}_label"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.withTabularNumerals(),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }

        Surface(
            onClick = onClick,
            shape = SquircleFabShape,
            color = labelBg,
            contentColor = labelFg,
            tonalElevation = 4.dp,
            shadowElevation = 3.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(46.dp)
                .testTag(testTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
