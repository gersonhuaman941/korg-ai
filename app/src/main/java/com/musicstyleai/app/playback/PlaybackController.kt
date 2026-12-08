package com.musicstyleai.app.playback

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

 data class PlaybackUiState(
    val title: String? = null,
    val isPlaying: Boolean = false,
    val isReady: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class PlaybackController(context: Context) {
    private val player = ExoPlayer.Builder(context.applicationContext).build()
    private val _state = MutableStateFlow(PlaybackUiState())
    private val handler = Handler(Looper.getMainLooper())
    private val progressUpdate = object : Runnable {
        override fun run() {
            val duration = player.duration.takeIf { it > 0 } ?: 0L
            _state.value = _state.value.copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration
            )
            if (player.isPlaying) handler.postDelayed(this, 250L)
        }
    }
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                handler.removeCallbacks(progressUpdate)
                if (isPlaying) handler.post(progressUpdate)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    isReady = playbackState == Player.STATE_READY,
                    durationMs = player.duration.takeIf { it > 0 } ?: 0L
                )
                if (playbackState == Player.STATE_ENDED) {
                    _state.value = _state.value.copy(isPlaying = false)
                }
            }
        })
    }

    fun play(file: File, title: String) {
        if (!file.exists()) return
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        player.prepare()
        player.play()
        _state.value = PlaybackUiState(title = title, isPlaying = true, isReady = false)
    }

    fun seekTo(positionMs: Long) {
        val duration = player.duration.takeIf { it > 0 } ?: return
        player.seekTo(positionMs.coerceIn(0L, duration))
        _state.value = _state.value.copy(positionMs = player.currentPosition)
    }

    fun toggle() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun stop() {
        handler.removeCallbacks(progressUpdate)
        player.stop()
        player.clearMediaItems()
        _state.value = PlaybackUiState()
    }

    fun release() {
        handler.removeCallbacks(progressUpdate)
        player.release()
    }
}
