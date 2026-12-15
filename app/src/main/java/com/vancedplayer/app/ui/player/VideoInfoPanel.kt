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
import androidx.compose.material3.Text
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

@Composable
internal fun VideoInfo(
    liked: Boolean,
    onLike: () -> Unit,
    onShare: () -> Unit,
    controller: PlayerController,
    locked: Boolean,
    onLock: () -> Unit,
    onRotate: () -> Unit,
    video: Video?,
    isFavorite: Boolean,
    isLater: Boolean,
    isSubscribed: Boolean,
    onFavorite: () -> Unit,
    onLater: () -> Unit,
    onSubscribe: () -> Unit,
    onChannelClick: () -> Unit,
    sleepActive: Boolean,
    onSleep: (Int?) -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    Column {
        Text(
            text = video?.title ?: "Video",
            color = VpColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        if (video != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = Formatters.views(video.views) + " · " + Formatters.relative(video.publishedAt, now),
                color = VpColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelAvatar(video.channelName, modifier = Modifier.clickable(onClick = onChannelClick))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = video.channelName,
                    color = VpColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).clickable(onClick = onChannelClick)
                )
                SubscribeButton(subscribed = isSubscribed, onClick = onSubscribe)
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionPill(
                    icon = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                    label = if (liked) "Beğendin" else "Beğen",
                    active = liked,
                    onClick = onLike
                )
                ActionPill(
                    icon = Icons.Filled.Share,
                    label = "Paylaş",
                    active = false,
                    onClick = onShare
                )
                ActionPill(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = if (isFavorite) "Favoride" else "Favori",
                    active = isFavorite,
                    onClick = onFavorite
                )
                ActionPill(
                    icon = if (isLater) Icons.Filled.WatchLater else Icons.Outlined.WatchLater,
                    label = if (isLater) "Listede" else "Sonra izle",
                    active = isLater,
                    onClick = onLater
                )
                SpeedPill(controller, enabled = !locked)
                SleepPill(active = sleepActive, onSelect = onSleep)
                ActionPill(
                    icon = Icons.Filled.Lock,
                    label = "Kilitle",
                    active = false,
                    onClick = { if (!locked) onLock() }
                )
                ActionPill(
                    icon = Icons.Filled.ScreenRotation,
                    label = "Döndür",
                    active = false,
                    onClick = { if (!locked) onRotate() }
                )
            }
        }
    }
}
