package com.vancedplayer.app.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer

/** Resmi YouTube IFrame oynatıcısını Compose durumuna bağlar. */
class PlayerController(initialSpeed: PlayerConstants.PlaybackRate = PlayerConstants.PlaybackRate.RATE_1) {
    private var player: YouTubePlayer? = null
    private var speedApplied = false

    var ready by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var currentSecond by mutableFloatStateOf(0f)
        private set
    var speed by mutableStateOf(initialSpeed)
        private set
    var error by mutableStateOf<PlayerErrorInfo?>(null)
        private set
    var duration by mutableFloatStateOf(0f)
        private set
    var ended by mutableStateOf(false)
        private set

    fun attach(p: YouTubePlayer) {
        player = p
        ready = true
    }

    /** Oynat/duraklat değişince çağrılır (Compose çerçevesinden bağımsız; ekran kapalıyken de çalışır). */
    var onPlaybackChanged: ((Boolean) -> Unit)? = null

    /** Yaklaşık yarım saniyede bir mevcut saniyeyle çağrılır. */
    var onProgress: ((Float) -> Unit)? = null

    fun onPlayingChanged(playing: Boolean) {
        val changed = playing != isPlaying
        isPlaying = playing
        if (playing && !speedApplied) {
            speedApplied = true
            if (speed != PlayerConstants.PlaybackRate.RATE_1) player?.setPlaybackRate(speed)
        }
        if (changed) onPlaybackChanged?.invoke(playing)
    }

    fun onSecond(second: Float) {
        currentSecond = second
        onProgress?.invoke(second)
    }

    fun onDuration(seconds: Float) {
        duration = seconds
    }

    fun onEnded(value: Boolean) {
        ended = value
    }

    /** Hata sonrası oynatıcı bırakılır: eski başvuru tutulmaz ve yeniden denenmez. */
    fun onError(info: PlayerErrorInfo) {
        error = info
        player = null
        ready = false
        onPlayingChanged(false)
    }

    fun play() {
        player?.play()
    }

    fun togglePlay() {
        val p = player ?: return
        if (isPlaying) p.pause() else p.play()
    }

    fun pause() {
        player?.pause()
    }

    fun seekBy(deltaSeconds: Float) {
        player?.seekTo((currentSecond + deltaSeconds).coerceAtLeast(0f))
    }

    fun changeSpeed(rate: PlayerConstants.PlaybackRate) {
        speed = rate
        player?.setPlaybackRate(rate)
    }
}
