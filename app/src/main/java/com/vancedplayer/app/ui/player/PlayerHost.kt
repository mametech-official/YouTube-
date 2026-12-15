package com.vancedplayer.app.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import com.vancedplayer.app.VancedPlayerApp
import com.vancedplayer.app.auth.GoogleAuth
import com.vancedplayer.app.data.model.VideoComment
import com.vancedplayer.app.data.remote.YouTubeApi
import com.vancedplayer.app.util.CrashLogger
import com.vancedplayer.app.util.ErrorText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.vancedplayer.app.data.VideoCatalog
import com.vancedplayer.app.data.prefs.ResumeLogic
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vancedplayer.app.data.model.Video
import com.vancedplayer.app.ui.components.ChannelAvatar
import com.vancedplayer.app.ui.components.SubscribeButton
import com.vancedplayer.app.ui.components.VideoCard
import com.vancedplayer.app.ui.theme.VpColors
import com.vancedplayer.app.util.Formatters

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}


/**
 * Uygulama genelindeki oynatıcı durumu. Oynatıcı bir sayfa değil, tüm ekranların üstünde duran tek bir
 * bileşendir; bu yüzden sen gezinirken küçülüp (mini oynatıcı) çalmaya devam edebilir.
 */
class PlayerHostState {
    var videoId by mutableStateOf<String?>(null)
        private set
    var expanded by mutableStateOf(false)
        private set
    var controller by mutableStateOf<PlayerController?>(null)

    /** Üst üste oynatılamayan video sayısı; bir video gerçekten oynayınca sıfırlanır. */
    var consecutiveErrors by mutableStateOf(0)
        private set

    /** Uyku zamanlayıcısının bitiş zamanı (ms, null = kapalı). */
    var sleepEndAt by mutableStateOf<Long?>(null)

    private val failedIds = HashSet<String>()

    fun failedSet(): Set<String> = failedIds

    fun recordError(id: String) {
        failedIds.add(id)
        consecutiveErrors += 1
    }

    fun recordPlaying() {
        consecutiveErrors = 0
    }

    /** [fromError]: hata sonrası otomatik/elle geçiş; hata sayacı korunur (sonsuz döngüyü önler). */
    fun open(id: String, fromError: Boolean = false) {
        if (!fromError) {
            consecutiveErrors = 0
            failedIds.clear()
        }
        videoId = id
        expanded = true
    }

    fun minimize() {
        if (videoId != null) expanded = false
    }

    fun expand() {
        if (videoId != null) expanded = true
    }

    fun close() {
        videoId = null
        expanded = false
        consecutiveErrors = 0
        failedIds.clear()
        sleepEndAt = null
    }
}


/**
 * Tüm ekranların üstüne yerleştirilir. Tam ekran, mini ve küçük pencere (PiP) düzenleri arasında
 * oynatıcı görünümü yeniden oluşturulmadan geçer (videoyu kesmez).
 */
@Composable
fun PlayerHost(host: PlayerHostState, navBarHeight: Dp, onOpenChannel: (String) -> Unit) {
    val id = host.videoId
    if (id != null) {
        key(id) { PlayerHostContent(host, id, navBarHeight, onOpenChannel) }
    }
}

@Composable
private fun PlayerHostContent(
    host: PlayerHostState,
    videoId: String,
    navBarHeight: Dp,
    onOpenChannel: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val pip = LocalPipMode.current
    val expanded = host.expanded
    val fullscreen = expanded && landscape && !pip
    val controller = remember { PlayerController() }
    var locked by rememberSaveable { mutableStateOf(false) }
    val video = remember(videoId) { VideoCatalog.get(videoId) }
    val related = remember(videoId) { VideoCatalog.related(videoId, 12) }
    val vm: PlayerViewModel = viewModel()
    val isFavorite by remember(videoId) { vm.isFavorite(videoId) }.collectAsState(initial = false)
    val isLater by remember(videoId) { vm.isWatchLater(videoId) }.collectAsState(initial = false)
    val channelId = video?.channelId.orEmpty()
    val isSubscribed by remember(channelId) { vm.isSubscribed(channelId) }.collectAsState(initial = false)
    var recorded by remember(videoId) { mutableStateOf(false) }
    val container = remember(context) { (context.applicationContext as VancedPlayerApp).container }
    val prefs = container.prefs
    var autoplay by remember { mutableStateOf(prefs.autoplay) }
    var skipCountdown by remember(videoId) { mutableStateOf<Int?>(null) }
    val positions = container.positions
    val startSecond = remember(videoId) { ResumeLogic.startPosition(positions.get(videoId), 0f) }
    val scope = rememberCoroutineScope()
    var liked by remember(videoId) { mutableStateOf(false) }
    val apiKey = if (prefs.forceSample) "" else prefs.apiKey

    val onLike: () -> Unit = {
        if (!prefs.googleSignedIn) {
            Toast.makeText(context, "Beğenmek için Hesap sekmesinden Google ile giriş yapın.", Toast.LENGTH_LONG).show()
        } else {
            scope.launch {
                try {
                    val token = GoogleAuth.token(context)
                    if (token == null) {
                        Toast.makeText(context, "Oturum süresi doldu. Hesap sekmesinden tekrar giriş yapın.", Toast.LENGTH_LONG).show()
                    } else {
                        YouTubeApi.rate(token, videoId, if (liked) "none" else "like")
                        liked = !liked
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    CrashLogger.logHandled("Beğeni gönderilemedi", e)
                    Toast.makeText(context, ErrorText.of(e), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val onShare: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "https://youtu.be/$videoId")
        context.startActivity(Intent.createChooser(send, "Paylaş"))
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(controller) {
        host.controller = controller
        onDispose { if (host.controller === controller) host.controller = null }
    }

    val saveProgress: () -> Unit = {
        val s = controller.currentSecond
        if (ResumeLogic.shouldClear(s, controller.duration, controller.ended)) {
            positions.clear(videoId)
        } else if (s >= ResumeLogic.MIN_SECONDS) {
            positions.save(videoId, s)
        }
    }
    LaunchedEffect(videoId) {
        if (startSecond > 0f) {
            Toast.makeText(context, "Kaldığın yerden devam: " + Formatters.duration(startSecond.toInt()), Toast.LENGTH_SHORT).show()
        }
    }
    DisposableEffect(Unit) {
        PlaybackSession.playerVisible = true
        PlaybackSession.title = video?.title ?: "Video"
        // Bildirimden yalnızca duraklatılabilir; oynatma, uygulama görünürken (tam ekran/mini/PiP) çalışır.
        PlaybackSession.onToggle = {
            if (controller.isPlaying) controller.pause() else if (PlaybackSession.appVisible) controller.play()
        }
        PlaybackSession.onClose = { host.close() }
        var lastSave = 0L
        controller.onProgress = {
            val now = System.currentTimeMillis()
            if (now - lastSave > 5_000L) {
                lastSave = now
                saveProgress()
            }
        }
        controller.onPlaybackChanged = { playing ->
            PlaybackSession.playing = playing
            if (playing) host.recordPlaying()
            if (playing && !PlaybackService.running) {
                PlaybackService.start(context)
            } else {
                PlaybackService.update(context)
            }
        }
        onDispose {
            controller.onProgress = null
            controller.onPlaybackChanged = null
            saveProgress()
            positions.trim()
            PlaybackSession.reset()
            PlaybackService.stop(context)
        }
    }

    LaunchedEffect(controller.isPlaying) {
        if (controller.isPlaying && !recorded && video != null) {
            recorded = true
            vm.recordHistory(video)
        }
    }

    val queueIds = remember(related) { related.map { it.id } }
    val nextId = PlayerErrors.nextVideoId(queueIds, videoId, host.failedSet())

    // Hata: sınıflandırılmış mesaj gösterilir; otomatik oynat açıksa 3 sn sonra sonraki videoya geçilir.
    val playerError = controller.error
    LaunchedEffect(playerError) {
        if (playerError == null) return@LaunchedEffect
        host.recordError(videoId)
        val next = PlayerErrors.nextVideoId(queueIds, videoId, host.failedSet())
        if (next != null && PlayerErrors.shouldAutoSkip(autoplay, host.consecutiveErrors, true)) {
            for (s in PlayerErrors.AUTO_SKIP_SECONDS downTo 1) {
                if (!autoplay || !PlaybackSession.appVisible) {
                    skipCountdown = null
                    return@LaunchedEffect
                }
                skipCountdown = s
                delay(1000)
            }
            skipCountdown = null
            if (PlaybackSession.appVisible) host.open(next, fromError = true)
        }
    }

    // Video bitince otomatik oynat açıksa sıradaki önerilen videoya geç.
    LaunchedEffect(controller.ended) {
        if (controller.ended && autoplay && PlaybackSession.appVisible) {
            PlayerErrors.nextVideoId(queueIds, videoId, host.failedSet())?.let { host.open(it) }
        }
    }

    // Uyku zamanlayıcısı: süre dolunca oynatmayı duraklat.
    val sleepEndAt = host.sleepEndAt
    LaunchedEffect(sleepEndAt) {
        val end = sleepEndAt ?: return@LaunchedEffect
        val wait = end - System.currentTimeMillis()
        if (wait > 0) delay(wait)
        controller.pause()
        host.sleepEndAt = null
        Toast.makeText(context, "Uyku zamanlayıcısı doldu, oynatma duraklatıldı.", Toast.LENGTH_LONG).show()
    }

    val onOpenYouTube: () -> Unit = {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PlayerErrors.watchUrl(videoId))))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "YouTube açılamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    // Yatay tam ekranda sistem çubuklarını gizle.
    DisposableEffect(fullscreen) {
        val window = activity?.window
        val insets = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
        if (fullscreen) {
            insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { insets?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    // Küçülünce veya kapanınca döndürme kilidini bırak.
    LaunchedEffect(expanded) {
        if (!expanded) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    DisposableEffect(Unit) {
        onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    val rotate = {
        activity?.requestedOrientation = if (landscape) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    BackHandler(enabled = expanded && !pip) {
        if (landscape) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            host.minimize()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (expanded || pip) Modifier.background(Color.Black) else Modifier)
    ) {
        // Dikey tam ekran: videonun altındaki bilgi, yorum ve önerilen videolar.
        if (expanded && !landscape && !pip) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Spacer(Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                LazyColumn(
                    modifier = Modifier.fillMaxSize().background(VpColors.Black).navigationBarsPadding(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        VideoInfo(
                            liked = liked,
                            onLike = onLike,
                            onShare = onShare,
                            controller = controller,
                            locked = locked,
                            onLock = { locked = true },
                            onRotate = rotate,
                            video = video,
                            isFavorite = isFavorite,
                            isLater = isLater,
                            isSubscribed = isSubscribed,
                            onFavorite = { video?.let { vm.toggleFavorite(it) } },
                            onLater = { video?.let { vm.toggleWatchLater(it) } },
                            onSubscribe = { video?.let { vm.toggleSubscribe(it) } },
                            onChannelClick = { if (channelId.isNotBlank()) onOpenChannel(channelId) },
                            sleepActive = host.sleepEndAt != null,
                            onSleep = { minutes ->
                                host.sleepEndAt = minutes?.let { SleepTimer.endAt(System.currentTimeMillis(), it) }
                            }
                        )
                    }
                    if (apiKey.isNotBlank()) {
                        item { CommentsSection(videoId = videoId, apiKey = apiKey) }
                    }
                    if (related.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Önerilen videolar",
                                    color = VpColors.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("Otomatik oynat", color = VpColors.TextSecondary, fontSize = 13.sp)
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = autoplay,
                                    onCheckedChange = {
                                        autoplay = it
                                        prefs.autoplay = it
                                    }
                                )
                            }
                        }
                        items(related, key = { it.id }) { v ->
                            VideoCard(video = v, edgeToEdge = true, onClick = { host.open(v.id) })
                        }
                    }
                }
            }
        }
        // Yatay tam ekran: sağ kenarda kontrol düğmeleri.
        if (fullscreen) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(72.dp)
                    .background(VpColors.Surface),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ControlButtons(
                    controller = controller,
                    locked = locked,
                    onLock = { locked = true },
                    onRotate = rotate,
                    onBack = {
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        host.minimize()
                    }
                )
            }
        }

        // OYNATICI: ağaçtaki yeri hiç değişmez; yalnızca boyutu/konumu değişir, böylece video kesilmez.
        PlayerBox(
            modifier = when {
                pip -> Modifier.fillMaxSize()
                fullscreen -> Modifier.fillMaxSize().padding(end = 72.dp)
                expanded -> Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                else -> Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = navBarHeight)
                    .size(MiniWidth, MiniHeight)
            },
            videoId = videoId,
            controller = controller,
            locked = locked,
            startSecond = startSecond,
            onUnlock = { locked = false },
            error = playerError,
            compactError = !expanded || pip,
            countdown = skipCountdown,
            autoSkipStopped = host.consecutiveErrors >= PlayerErrors.MAX_CONSECUTIVE,
            onOpenYouTube = onOpenYouTube,
            onNext = nextId?.let { id -> { host.open(id, fromError = true) } }
        )

        // Dikey tam ekranda küçültme oku.
        if (expanded && !landscape && !pip) {
            IconButton(
                onClick = { host.minimize() },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color(0x66000000))
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Küçült", tint = Color.White)
            }
        }
        // Mini modda videoya dokununca tam ekrana dön (video üzerindeki kontroller kapalı).
        if (!expanded && !pip) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = navBarHeight)
                    .size(MiniWidth, MiniHeight)
                    .clickable { host.expand() }
            )
        }
    }
}


@Composable
internal fun PlayerBox(
    modifier: Modifier,
    videoId: String,
    controller: PlayerController,
    locked: Boolean,
    startSecond: Float,
    onUnlock: () -> Unit,
    error: PlayerErrorInfo?,
    compactError: Boolean,
    countdown: Int?,
    autoSkipStopped: Boolean,
    onOpenYouTube: () -> Unit,
    onNext: (() -> Unit)?
) {
    Box(modifier = modifier.background(Color.Black)) {
        if (error == null) {
            YouTubePlayerSurface(
                videoId = videoId,
                controller = controller,
                modifier = Modifier.fillMaxSize(),
                startSecond = startSecond
            )
        } else {
            // Hata sonrası oynatıcı (WebView) bırakılır: yeniden deneme yok, yük/pil harcanmaz.
            PlayerErrorOverlay(
                info = error,
                compact = compactError,
                countdown = countdown,
                autoSkipStopped = autoSkipStopped,
                onOpenYouTube = onOpenYouTube,
                onNext = onNext
            )
        }
        if (locked && error == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
            IconButton(
                onClick = onUnlock,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color(0x99000000))
            ) {
                Icon(Icons.Filled.LockOpen, contentDescription = "Ekran kilidini aç", tint = Color.White)
            }
        }
    }
}
