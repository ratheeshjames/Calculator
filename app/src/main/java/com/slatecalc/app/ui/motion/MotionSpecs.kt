package com.slatecalc.app.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/**
 * Shared motion tokens and transition keys for Slate.
 * Uses calm, damped spring physics and Material 3 emphasized deceleration curves,
 * automatically collapsing to instant [snap] specs when system animator scale is 0.
 */
object MotionSpecs {
    // Shared element transition keys
    const val KEY_MEDIA_PLAYER_CONTAINER = "media_player_container"
    const val KEY_MEDIA_STREAM_PREFIX = "media_stream_"
    const val KEY_BOOKMARK_PREFIX = "bookmark_row_"
    const val KEY_TAB_PREFIX = "tab_row_"

    // Material 3 emphasized easing curves
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // Standard durations
    const val DURATION_FAST_MS = 140
    const val DURATION_MEDIUM_MS = 240
    const val DURATION_EMPHASIZED_MS = 320
    const val SPEED_DIAL_STAGGER_MS = 35
    const val PLAYER_CONTROLS_AUTO_HIDE_MS = 3500L

    /** Damped snappy spring for tactile keypad presses, FAB rotation, and pill toggles. */
    fun <T> tactileSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMedium
            )
        }

    /** Crisp no-bounce spring for subtle elevation, opacity, and position shifts. */
    fun <T> calmSpring(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        }

    /** Smooth emphasized deceleration for workspace reveals and sheet transitions. */
    fun <T> emphasizedEnter(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = DURATION_EMPHASIZED_MS, easing = EmphasizedDecelerate)
        }

    /** Offset variant for sliding workspace containers. */
    fun emphasizedSlideOffset(reducedMotion: Boolean = false): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = DURATION_MEDIUM_MS, easing = EmphasizedDecelerate)
        }

    /** Fast fade for floating bars, overlays, and player chrome. */
    fun fastFade(reducedMotion: Boolean = false): FiniteAnimationSpec<Float> =
        if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = DURATION_FAST_MS, easing = StandardEasing)
        }

    /** Medium fade for player controls auto-hide and mode swaps. */
    fun mediumFade(reducedMotion: Boolean = false): FiniteAnimationSpec<Float> =
        if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = DURATION_MEDIUM_MS, easing = EmphasizedDecelerate)
        }

    /** Instant zero-delay snap reserved for privacy locks and panic transitions. */
    fun <T> instantSnap(): FiniteAnimationSpec<T> = snap(delayMillis = 0)
}

/**
 * Observes the system animator duration scale. Returns `true` when the user has disabled
 * animations in accessibility/developer settings so transitions can degrade to instant snaps.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale <= 0f
    }
}
