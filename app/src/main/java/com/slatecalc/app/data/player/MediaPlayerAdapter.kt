package com.slatecalc.app.data.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Rational
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.slatecalc.app.domain.core.normalizePlaybackHeaders
import com.slatecalc.app.domain.model.DetectedMedia
import com.slatecalc.app.domain.model.StreamProtocol
import com.slatecalc.app.domain.model.VideoResolution

data class MediaPlayerCallbacks(
    val onPlaybackStateChanged: (isPlaying: Boolean, isBuffering: Boolean, positionMs: Long, durationMs: Long) -> Unit,
    val onForbiddenFallback: (message: String) -> Unit,
    val onError: (message: String) -> Unit,
)

/**
 * Media3 ExoPlayer adapter supporting captured HTTP headers, manual resolution track selection,
 * playback speed (locked to 1.0x when live), LoudnessEnhancer audio boost (100%–200%),
 * PiP transitions, and strict zero-DRM bypass.
 */
@OptIn(UnstableApi::class)
class MediaPlayerAdapter(
    private val context: Context,
    private val callbacks: MediaPlayerCallbacks,
) {
    private var trackSelector: DefaultTrackSelector? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    var player: ExoPlayer? = null
        private set

    fun ensurePlayer(): ExoPlayer {
        player?.let { return it }

        val selector = DefaultTrackSelector(context)
        trackSelector = selector

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val exo = ExoPlayer.Builder(context)
            .setTrackSelector(selector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                emitState(exo)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                emitState(exo)
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachLoudnessEnhancer(audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                val cause = error.cause
                if (cause is HttpDataSource.InvalidResponseCodeException && cause.responseCode == 403) {
                    callbacks.onForbiddenFallback(
                        "Stream returned 403 Forbidden. Falling back to in-page playback.",
                    )
                } else if (error.errorCode == PlaybackException.ERROR_CODE_DRM_LICENSE_ACQUISITION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DRM_DISALLOWED_OPERATION ||
                    error.errorCode == PlaybackException.ERROR_CODE_DRM_SCHEME_UNSUPPORTED
                ) {
                    callbacks.onError("DRM-encrypted streams are unsupported.")
                } else {
                    callbacks.onError(error.localizedMessage ?: "Playback failed.")
                }
            }
        })

        player = exo
        return exo
    }

    fun playMedia(media: DetectedMedia, capturedHeaders: Map<String, String>) {
        val exo = ensurePlayer()
        val safeHeaders = normalizePlaybackHeaders(
            rawHeaders = capturedHeaders.ifEmpty { media.headers },
            sourcePageUrl = media.sourcePageUrl,
            streamUrl = media.streamUrl,
        )

        val userAgent = safeHeaders["User-Agent"]
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(safeHeaders.filterKeys { it != "User-Agent" })
            .apply {
                if (!userAgent.isNullOrBlank()) {
                    setUserAgent(userAgent)
                }
            }

        val mimeType = when (media.protocol) {
            StreamProtocol.HLS -> MimeTypes.APPLICATION_M3U8
            StreamProtocol.DASH -> MimeTypes.APPLICATION_MPD
            StreamProtocol.MP4 -> MimeTypes.VIDEO_MP4
            StreamProtocol.WEBM -> MimeTypes.VIDEO_WEBM
            StreamProtocol.UNKNOWN -> null
        }

        val itemBuilder = MediaItem.Builder().setUri(media.streamUrl)
        if (mimeType != null) {
            itemBuilder.setMimeType(mimeType)
        }

        val sourceFactory = DefaultMediaSourceFactory(httpFactory)
        val mediaSource = sourceFactory.createMediaSource(itemBuilder.build())

        exo.setMediaSource(mediaSource)
        exo.prepare()
        exo.playWhenReady = true
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) {
            exo.pause()
        } else {
            exo.play()
        }
    }

    fun pause() {
        player?.pause()
    }

    fun stopAndReset() {
        player?.run {
            stop()
            clearMediaItems()
        }
        releaseLoudnessEnhancer()
    }

    fun seekTo(positionMs: Long) {
        val exo = player ?: return
        if (exo.isCurrentMediaItemLive) return
        val maxDuration = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        exo.seekTo(positionMs.coerceIn(0L, maxDuration))
    }

    fun setPlaybackSpeed(speed: Float, isLive: Boolean) {
        val exo = player ?: return
        val effective = if (isLive) 1.0f else speed.coerceIn(0.5f, 3.0f)
        exo.playbackParameters = PlaybackParameters(effective)
    }

    fun setResolution(resolution: VideoResolution) {
        val selector = trackSelector ?: return
        val maxHeight = resolution.maxHeightPx
        selector.setParameters(
            selector.buildUponParameters().apply {
                if (maxHeight == null) {
                    clearVideoSizeConstraints()
                } else {
                    setMaxVideoSize(Int.MAX_VALUE, maxHeight)
                }
            },
        )
    }

    fun setAudioBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        val gainMb = ((clamped - 100) * 15).coerceIn(0, 1500)
        try {
            loudnessEnhancer?.apply {
                enabled = gainMb > 0
                setTargetGain(gainMb)
            }
        } catch (_: Exception) {
            // Device may not expose LoudnessEnhancer effect.
        }
    }

    fun setMuted(muted: Boolean) {
        player?.volume = if (muted) 0f else 1f
    }

    fun enterPictureInPicture(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            activity.enterPictureInPictureMode(params)
        } catch (_: Exception) {
            false
        }
    }

    fun release() {
        releaseLoudnessEnhancer()
        player?.release()
        player = null
        trackSelector = null
    }

    private fun attachLoudnessEnhancer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET) return
        releaseLoudnessEnhancer()
        try {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                enabled = false
                setTargetGain(0)
            }
        } catch (_: Exception) {
            loudnessEnhancer = null
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
            // Ignore audio effect release failures.
        } finally {
            loudnessEnhancer = null
        }
    }

    private fun emitState(exo: ExoPlayer) {
        val duration = exo.duration.takeIf { it > 0L } ?: 0L
        callbacks.onPlaybackStateChanged(
            exo.isPlaying,
            exo.playbackState == Player.STATE_BUFFERING,
            exo.currentPosition.coerceAtLeast(0L),
            duration,
        )
    }
}
