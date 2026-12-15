package com.vancedplayer.app.ui.player

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/**
 * Resmi YouTube IFrame oynatıcısı. Kalite, altyazı ve ayar menüsü YouTube'un kendi kontrolleriyle gelir.
 *
 * Oynatıcı yalnızca uygulama görünürken (tam ekran, mini oynatıcı veya PiP) oynar. Uygulama görünmez olunca
 * (ekran kapanır, başka uygulamaya geçilir) duraklatılır; arka planda oynatmayı sürdürmeye çalışan bir
 * yöntem kullanılmaz.
 */
@Composable
fun YouTubePlayerSurface(
    videoId: String,
    controller: PlayerController,
    modifier: Modifier = Modifier,
    startSecond: Float = 0f
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) controller.pause()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            YouTubePlayerView(context).apply {
                enableAutomaticInitialization = false
                val listener = object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        controller.attach(youTubePlayer)
                        youTubePlayer.loadVideo(videoId, startSecond)
                    }

                    override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState
                    ) {
                        controller.onPlayingChanged(state == PlayerConstants.PlayerState.PLAYING)
                        controller.onEnded(state == PlayerConstants.PlayerState.ENDED)
                    }

                    override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) {
                        controller.onDuration(duration)
                    }

                    override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                        controller.onSecond(second)
                    }

                    override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError
                    ) {
                        // 152 gibi kodları kütüphane UNKNOWN bildirir; PlayerErrors bunu sınıflandırır.
                        controller.onError(PlayerErrors.info(error.name, isOnline(context)))
                    }
                }
                val options = IFramePlayerOptions.Builder()
                    .controls(1)
                    .rel(0)
                    .origin("https://${context.packageName}")
                    .build()
                initialize(listener, options)
            }
        },
        onRelease = { it.release() }
    )
}

private fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
