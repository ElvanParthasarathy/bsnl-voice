package com.iraparthasarathy.telecomplugin

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.iraparthasarathy.sip.IraRecordingInfo
import kotlinx.coroutines.delay

/**
 * Reliable AndroidX Media3 ExoPlayer controller for local M4A (AAC-LC) and WAV call recordings.
 * Uses explicit USAGE_MEDIA / CONTENT_TYPE_SPEECH audio attributes with automatic audio focus
 * and surfaces real playback errors instead of failing silently.
 */
class RecordingPlayerController(context: Context) {
    private val appContext = context.applicationContext

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    var currentItem: IraRecordingInfo? by mutableStateOf(null)
        private set
    var isPlaying: Boolean by mutableStateOf(false)
        private set
    var isBuffering: Boolean by mutableStateOf(false)
        private set
    var positionMs: Long by mutableLongStateOf(0L)
        private set
    var durationMs: Long by mutableLongStateOf(1L)
        private set
    var playbackSpeed: Float by mutableFloatStateOf(1f)
        private set
    var errorMessage: String? by mutableStateOf(null)
        private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(state: Int) {
            isBuffering = state == Player.STATE_BUFFERING
            if (state == Player.STATE_READY) {
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
                errorMessage = null
            }
            if (state == Player.STATE_ENDED) {
                isPlaying = false
                positionMs = 0L
                exoPlayer.seekTo(0L)
                exoPlayer.pause()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            isPlaying = false
            isBuffering = false
            errorMessage = error.errorCodeName + (error.cause?.message?.let { " ($it)" } ?: "")
        }
    }

    init {
        exoPlayer.addListener(listener)
    }

    fun playOrToggle(item: IraRecordingInfo) {
        if (currentItem?.id == item.id && errorMessage == null) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(0L)
                }
                exoPlayer.play()
            }
            return
        }
        errorMessage = null
        currentItem = item
        positionMs = 0L
        durationMs = 1L
        exoPlayer.setMediaItem(MediaItem.fromUri(item.uri))
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.play()
    }

    fun toggleCurrent() {
        val item = currentItem ?: return
        playOrToggle(item)
    }

    fun seekTo(ms: Long) {
        val target = ms.coerceIn(0L, durationMs.coerceAtLeast(1L))
        positionMs = target
        exoPlayer.seekTo(target)
    }

    fun skipBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun cycleSpeed() {
        val next = when (playbackSpeed) {
            1f -> 1.5f
            1.5f -> 2f
            else -> 1f
        }
        playbackSpeed = next
        exoPlayer.playbackParameters = PlaybackParameters(next)
    }

    fun pollProgress() {
        if (currentItem != null) {
            val pos = exoPlayer.currentPosition
            if (pos >= 0L) positionMs = pos
            val dur = exoPlayer.duration
            if (dur > 0L) durationMs = dur
        }
    }

    fun stopAndClear() {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        currentItem = null
        isPlaying = false
        isBuffering = false
        positionMs = 0L
        durationMs = 1L
        errorMessage = null
    }

    fun release() {
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }
}

@Composable
fun rememberRecordingPlayerController(context: Context): RecordingPlayerController {
    val controller = remember(context.applicationContext) {
        RecordingPlayerController(context.applicationContext)
    }
    DisposableEffect(controller) {
        onDispose { controller.release() }
    }
    LaunchedEffect(controller.isPlaying, controller.currentItem) {
        while (controller.isPlaying && controller.currentItem != null) {
            controller.pollProgress()
            delay(150L)
        }
    }
    return controller
}
