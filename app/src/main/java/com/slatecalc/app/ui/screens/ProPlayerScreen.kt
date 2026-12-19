package com.slatecalc.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slatecalc.app.domain.model.PlayerState
import com.slatecalc.app.domain.model.StreamProtocol
import com.slatecalc.app.ui.motion.MotionSpecs
import com.slatecalc.app.ui.motion.rememberReducedMotionEnabled
import com.slatecalc.app.ui.theme.CardContainerShape
import com.slatecalc.app.ui.theme.DarkOnSurface
import com.slatecalc.app.ui.theme.DarkOnSurfaceVariant
import com.slatecalc.app.ui.theme.DarkOnTertiaryContainer
import com.slatecalc.app.ui.theme.DarkPrimary
import com.slatecalc.app.ui.theme.DarkSurface
import com.slatecalc.app.ui.theme.DarkSurfaceContainerHigh
import com.slatecalc.app.ui.theme.DarkTertiaryContainer
import com.slatecalc.app.ui.theme.PillShape
import com.slatecalc.app.ui.theme.SlateNumericTextStyles
import com.slatecalc.app.ui.theme.withTabularNumerals
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProPlayerScreen(
    playerState: PlayerState,
    audioBoostPercent: Int = 100,
    onExitFullscreen: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onSeekTo: (Long) -> Unit = {},
    onSeekDeltaSeconds: (Int) -> Unit = {},
    onBrightnessGestureDelta: (Float) -> Unit = {},
    onVolumeGestureDelta: (Float) -> Unit = {},
    onCycleSpeed: () -> Unit = {},
    onCycleAudioBoost: () -> Unit = {},
    onCycleQuality: () -> Unit = {},
    onToggleBackgroundAudio: () -> Unit = {},
    onEnterPip: () -> Unit = {},
    playerSurfaceSlot: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExitFullscreen)

    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotionEnabled()

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }
    var brightnessLevel by remember { mutableFloatStateOf(0.7f) }
    var volumeLevel by remember { mutableFloatStateOf(0.75f) }
    var showBrightnessHud by remember { mutableStateOf(false) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var seekDeltaSecondsPreview by remember { mutableIntStateOf(0) }
    var showSeekHud by remember { mutableStateOf(false) }
    var seekBoundaryHit by remember { mutableStateOf(false) }

    val durationSec = (playerState.durationMs / 1000L).coerceAtLeast(0L)
    val positionSec = (playerState.currentPositionMs / 1000L).coerceAtLeast(0L)
    val isLiveStream = durationSec == 0L

    // Auto-fade chrome and controls after inactivity while actively playing
    LaunchedEffect(
        controlsVisible,
        playerState.isPlaying,
        interactionNonce,
        showBrightnessHud,
        showVolumeHud,
        showSeekHud,
    ) {
        if (controlsVisible && playerState.isPlaying && !showBrightnessHud && !showVolumeHud && !showSeekHud) {
            delay(MotionSpecs.PLAYER_CONTROLS_AUTO_HIDE_MS)
            controlsVisible = false
        }
    }

    val bumpInteraction = { interactionNonce += 1 }
    val detentTick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    Surface(
        color = DarkSurface,
        contentColor = DarkOnSurface,
        modifier = modifier
            .fillMaxSize()
            .testTag("pro_player_screen"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Video surface slot ready for Media3 PlayerView attachment
            if (playerSurfaceSlot != null) {
                playerSurfaceSlot()
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DarkSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = DarkOnSurfaceVariant.copy(alpha = 0.25f),
                        modifier = Modifier.size(64.dp),
                    )
                }
            }

            // Gesture capture overlay: tap to toggle controls, horizontal seek, left brightness, right volume
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                controlsVisible = !controlsVisible
                                if (controlsVisible) bumpInteraction()
                            },
                        )
                    }
                    .pointerInput(durationSec, positionSec) {
                        var accumulatedPx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                accumulatedPx = 0f
                                seekDeltaSecondsPreview = 0
                                seekBoundaryHit = false
                                showSeekHud = true
                                bumpInteraction()
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                accumulatedPx += dragAmount
                                val nextDelta = (accumulatedPx / 18f).roundToInt()
                                val targetSec = positionSec + nextDelta
                                val atBound = !isLiveStream && (targetSec <= 0L || targetSec >= durationSec)
                                if (atBound && !seekBoundaryHit) {
                                    detentTick()
                                    seekBoundaryHit = true
                                } else if (!atBound) {
                                    seekBoundaryHit = false
                                }
                                seekDeltaSecondsPreview = if (isLiveStream) {
                                    nextDelta
                                } else {
                                    (targetSec.coerceIn(0L, durationSec) - positionSec).toInt()
                                }
                            },
                            onDragEnd = {
                                if (seekDeltaSecondsPreview != 0) {
                                    onSeekDeltaSeconds(seekDeltaSecondsPreview)
                                }
                                showSeekHud = false
                                seekDeltaSecondsPreview = 0
                                seekBoundaryHit = false
                                bumpInteraction()
                            },
                            onDragCancel = {
                                showSeekHud = false
                                seekDeltaSecondsPreview = 0
                                seekBoundaryHit = false
                            },
                        )
                    },
            ) {
                // Left half: vertical brightness gesture zone
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    showBrightnessHud = true
                                    bumpInteraction()
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    val delta = -dragAmount / 480f
                                    val prev = brightnessLevel
                                    val next = (prev + delta).coerceIn(0f, 1f)
                                    val crossedBound = (next == 0f && prev > 0f) || (next == 1f && prev < 1f)
                                    if (crossedBound) detentTick()
                                    brightnessLevel = next
                                    onBrightnessGestureDelta(brightnessLevel)
                                },
                                onDragEnd = {
                                    showBrightnessHud = false
                                    bumpInteraction()
                                },
                                onDragCancel = { showBrightnessHud = false },
                            )
                        }
                        .testTag("player_brightness_gesture_zone"),
                )

                // Right half: vertical volume gesture zone
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    showVolumeHud = true
                                    bumpInteraction()
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    val delta = -dragAmount / 480f
                                    val prev = volumeLevel
                                    val next = (prev + delta).coerceIn(0f, 1f)
                                    val crossedBound = (next == 0f && prev > 0f) || (next == 1f && prev < 1f)
                                    if (crossedBound) detentTick()
                                    volumeLevel = next
                                    onVolumeGestureDelta(volumeLevel)
                                },
                                onDragEnd = {
                                    showVolumeHud = false
                                    bumpInteraction()
                                },
                                onDragCancel = { showVolumeHud = false },
                            )
                        }
                        .testTag("player_volume_gesture_zone"),
                )
            }

            // Left vertical brightness indicator pill
            AnimatedVisibility(
                visible = showBrightnessHud,
                enter = fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                exit = fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 24.dp),
            ) {
                VerticalGestureIndicatorPill(
                    icon = Icons.Rounded.BrightnessHigh,
                    progress = brightnessLevel,
                    percentLabel = "${(brightnessLevel * 100).roundToInt()}%",
                    testTag = "player_brightness_pill",
                )
            }

            // Right vertical volume indicator pill
            AnimatedVisibility(
                visible = showVolumeHud,
                enter = fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                exit = fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 24.dp),
            ) {
                VerticalGestureIndicatorPill(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    progress = volumeLevel,
                    percentLabel = "${(volumeLevel * 100).roundToInt()}%",
                    testTag = "player_volume_pill",
                )
            }

            // Centered horizontal seek delta preview pill
            AnimatedVisibility(
                visible = showSeekHud,
                enter = fadeIn(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                exit = fadeOut(animationSpec = MotionSpecs.fastFade(reducedMotion)),
                modifier = Modifier.align(Alignment.Center),
            ) {
                val prefix = if (seekDeltaSecondsPreview >= 0) "+" else ""
                Surface(
                    shape = PillShape,
                    color = DarkSurfaceContainerHigh.copy(alpha = 0.92f),
                    contentColor = DarkOnSurface,
                    modifier = Modifier.testTag("player_seek_delta_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .wrapContentWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (seekDeltaSecondsPreview >= 0) {
                                Icons.Rounded.FastForward
                            } else {
                                Icons.Rounded.FastRewind
                            },
                            contentDescription = null,
                            tint = DarkPrimary,
                        )
                        Text(
                            text = "${prefix}${seekDeltaSecondsPreview}s",
                            style = MaterialTheme.typography.titleMedium.withTabularNumerals(),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }
                }
            }

            // Top minimalist floating close / title bar (no TopAppBar)
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = MotionSpecs.mediumFade(reducedMotion)),
                exit = fadeOut(animationSpec = MotionSpecs.mediumFade(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Surface(
                    shape = PillShape,
                    color = DarkSurfaceContainerHigh.copy(alpha = 0.78f),
                    contentColor = DarkOnSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = onExitFullscreen,
                            modifier = Modifier.testTag("player_exit_fullscreen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Exit fullscreen player",
                                tint = DarkOnSurface,
                            )
                        }

                        Text(
                            text = playerState.activeMedia?.title?.ifBlank { "Stream" } ?: "Stream",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )

                        val protocol = playerState.activeMedia?.protocol ?: StreamProtocol.UNKNOWN
                        if (protocol != StreamProtocol.UNKNOWN) {
                            Surface(
                                shape = PillShape,
                                color = DarkTertiaryContainer,
                                contentColor = DarkOnTertiaryContainer,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .padding(end = 8.dp),
                            ) {
                                Text(
                                    text = protocol.name,
                                    style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .wrapContentWidth()
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Discreet bottom pill control bar
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = MotionSpecs.mediumFade(reducedMotion)),
                exit = fadeOut(animationSpec = MotionSpecs.mediumFade(reducedMotion)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Surface(
                    shape = CardContainerShape,
                    color = DarkSurfaceContainerHigh.copy(alpha = 0.86f),
                    contentColor = DarkOnSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_bottom_control_bar"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    detentTick()
                                    bumpInteraction()
                                    onTogglePlayPause()
                                },
                                modifier = Modifier.testTag("player_play_pause_button"),
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                    tint = DarkOnSurface,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            if (isLiveStream) {
                                Surface(
                                    shape = PillShape,
                                    color = DarkTertiaryContainer,
                                    contentColor = DarkOnTertiaryContainer,
                                    modifier = Modifier.testTag("player_live_badge"),
                                ) {
                                    Text(
                                        text = "LIVE",
                                        style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .wrapContentWidth()
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = formatTimecode(positionSec),
                                    style = SlateNumericTextStyles.Timestamp,
                                    color = DarkOnSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            } else {
                                val fraction = (positionSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f)
                                Slider(
                                    value = fraction,
                                    onValueChange = { next ->
                                        if ((next <= 0f && fraction > 0f) || (next >= 1f && fraction < 1f)) {
                                            detentTick()
                                        }
                                        bumpInteraction()
                                        onSeekTo((next * playerState.durationMs).toLong())
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = DarkPrimary,
                                        activeTrackColor = DarkPrimary,
                                        inactiveTrackColor = DarkOnSurfaceVariant.copy(alpha = 0.35f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("player_seek_slider"),
                                )
                                Text(
                                    text = "${formatTimecode(positionSec)} / ${formatTimecode(durationSec)}",
                                    style = SlateNumericTextStyles.Timestamp,
                                    color = DarkOnSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(),
                                )
                            }
                        }

                        // Compact single-line pill triggers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlayerActionPill(
                                icon = Icons.Rounded.Speed,
                                label = String.format(Locale.US, "%.1fx", playerState.playbackSpeed),
                                isSelected = playerState.playbackSpeed != 1.0f,
                                onClick = onCycleSpeed,
                                testTag = "player_speed_pill",
                            )
                            PlayerActionPill(
                                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                label = "$audioBoostPercent%",
                                isSelected = audioBoostPercent > 100,
                                onClick = onCycleAudioBoost,
                                testTag = "player_boost_pill",
                            )
                            PlayerActionPill(
                                icon = Icons.Rounded.HighQuality,
                                label = playerState.selectedResolution.label.uppercase(Locale.US),
                                isSelected = false,
                                onClick = onCycleQuality,
                                testTag = "player_quality_pill",
                            )
                            PlayerActionPill(
                                icon = Icons.Rounded.Headphones,
                                label = "Audio Bg",
                                isSelected = playerState.isBackgroundAudioEnabled,
                                onClick = onToggleBackgroundAudio,
                                testTag = "player_bg_audio_pill",
                            )
                            PlayerActionPill(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                label = "PiP",
                                isSelected = playerState.isPictureInPictureActive,
                                onClick = onEnterPip,
                                testTag = "player_pip_pill",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalGestureIndicatorPill(
    icon: ImageVector,
    progress: Float,
    percentLabel: String,
    testTag: String,
) {
    Surface(
        shape = PillShape,
        color = DarkSurfaceContainerHigh.copy(alpha = 0.9f),
        contentColor = DarkOnSurface,
        modifier = Modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DarkPrimary,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(84.dp)
                    .clip(PillShape)
                    .background(DarkOnSurfaceVariant.copy(alpha = 0.3f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(progress.coerceIn(0f, 1f))
                        .clip(PillShape)
                        .background(DarkPrimary),
                )
            }
            Text(
                text = percentLabel,
                style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (isSelected) {
            DarkPrimary.copy(alpha = 0.24f)
        } else {
            DarkSurface.copy(alpha = 0.65f)
        },
        contentColor = if (isSelected) DarkPrimary else DarkOnSurface,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .wrapContentWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.withTabularNumerals(),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentWidth(),
            )
        }
    }
}

private fun formatTimecode(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
