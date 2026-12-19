package com.slatecalc.app.domain.core

enum class GestureZone {
    LEFT,
    RIGHT,
    CENTER,
}

enum class GestureAxis {
    VERTICAL,
    HORIZONTAL,
}

data class PlayerGestureState(
    val brightnessNormalized: Double = 0.7,
    val volumeNormalized: Double = 0.75,
    val positionSec: Double = 0.0,
    val durationSec: Double = 0.0,
)

private const val MAX_HORIZONTAL_SEEK_WINDOW_SEC = 90.0

/**
 * Pure immutable gesture reducer for brightness, volume, and horizontal seek scrubbing.
 * Live streams (`durationSec <= 0.0`) strictly ignore seek deltas.
 */
fun applyPlayerGesture(
    current: PlayerGestureState,
    zone: GestureZone,
    axis: GestureAxis,
    deltaNormalized: Double,
): PlayerGestureState {
    if (!deltaNormalized.isFinite()) return current

    return when (axis) {
        GestureAxis.VERTICAL -> when (zone) {
            GestureZone.LEFT -> current.copy(
                brightnessNormalized = (current.brightnessNormalized + deltaNormalized).coerceIn(0.0, 1.0),
            )
            GestureZone.RIGHT -> current.copy(
                volumeNormalized = (current.volumeNormalized + deltaNormalized).coerceIn(0.0, 1.0),
            )
            GestureZone.CENTER -> current
        }

        GestureAxis.HORIZONTAL -> {
            if (current.durationSec <= 0.0) {
                current
            } else {
                val deltaSeconds = deltaNormalized * MAX_HORIZONTAL_SEEK_WINDOW_SEC
                current.copy(
                    positionSec = (current.positionSec + deltaSeconds).coerceIn(0.0, current.durationSec),
                )
            }
        }
    }
}
