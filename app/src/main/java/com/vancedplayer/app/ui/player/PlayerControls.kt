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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Timer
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

internal val speedOptions = listOf(
    PlayerConstants.PlaybackRate.RATE_0_25 to "0,25x",
    PlayerConstants.PlaybackRate.RATE_0_5 to "0,5x",
    PlayerConstants.PlaybackRate.RATE_1 to "Normal",
    PlayerConstants.PlaybackRate.RATE_1_5 to "1,5x",
    PlayerConstants.PlaybackRate.RATE_2 to "2x"
)


@Composable
internal fun ControlButtons(
    controller: PlayerController,
    locked: Boolean,
    onLock: () -> Unit,
    onRotate: () -> Unit,
    onBack: () -> Unit
) {
    var speedMenu by remember { mutableStateOf(false) }
    val enabled = !locked
    IconButton(onClick = onBack) {
        Icon(Icons.Filled.ArrowBack, contentDescription = "Geri", tint = VpColors.TextPrimary)
    }
    IconButton(onClick = { controller.seekBy(-10f) }, enabled = enabled) {
        Icon(Icons.Filled.Replay10, contentDescription = "10 sn geri", tint = VpColors.TextPrimary)
    }
    IconButton(onClick = { controller.togglePlay() }, enabled = enabled) {
        Icon(
            if (controller.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (controller.isPlaying) "Duraklat" else "Oynat",
            tint = VpColors.TextPrimary
        )
    }
    IconButton(onClick = { controller.seekBy(10f) }, enabled = enabled) {
        Icon(Icons.Filled.Forward10, contentDescription = "10 sn ileri", tint = VpColors.TextPrimary)
    }
    Box {
        IconButton(onClick = { speedMenu = true }, enabled = enabled) {
            Icon(
                Icons.Filled.Speed,
                contentDescription = "Oynatma hızı",
                tint = if (controller.speed == PlayerConstants.PlaybackRate.RATE_1) VpColors.TextPrimary else VpColors.Blue
            )
        }
        DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
            speedOptions.forEach { (rate, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        controller.changeSpeed(rate)
                        speedMenu = false
                    }
                )
            }
        }
    }
    IconButton(onClick = onLock, enabled = enabled) {
        Icon(Icons.Filled.Lock, contentDescription = "Ekranı kilitle", tint = VpColors.TextPrimary)
    }
    IconButton(onClick = onRotate, enabled = enabled) {
        Icon(Icons.Filled.ScreenRotation, contentDescription = "Ekranı döndür", tint = VpColors.TextPrimary)
    }
}


@Composable
internal fun ActionPill(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) Color.White else VpColors.Card)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (active) Color.Black else VpColors.TextPrimary)
        Spacer(Modifier.width(8.dp))
        Text(label, color = if (active) Color.Black else VpColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun SpeedPill(controller: PlayerController, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    val label = speedOptions.firstOrNull { it.first == controller.speed }?.second ?: "Normal"
    Box {
        ActionPill(
            icon = Icons.Filled.Speed,
            label = "Hız: $label",
            active = controller.speed != PlayerConstants.PlaybackRate.RATE_1,
            onClick = { if (enabled) open = true }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            speedOptions.forEach { (rate, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        controller.changeSpeed(rate)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
internal fun SleepPill(active: Boolean, onSelect: (Int?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        ActionPill(
            icon = Icons.Filled.Timer,
            label = if (active) "Uyku: açık" else "Uyku zamanlayıcısı",
            active = active,
            onClick = { open = true }
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SleepTimer.options.forEach { minutes ->
                DropdownMenuItem(
                    text = { Text("$minutes dakika") },
                    onClick = {
                        onSelect(minutes)
                        open = false
                    }
                )
            }
            if (active) {
                DropdownMenuItem(
                    text = { Text("Kapat") },
                    onClick = {
                        onSelect(null)
                        open = false
                    }
                )
            }
        }
    }
}
