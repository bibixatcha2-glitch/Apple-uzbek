package com.example.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.MediaContentType
import com.example.data.model.StreamItem
import com.example.data.model.VideoQualityOption
import com.example.i18n.LocalAppStrings
import com.example.ui.auth.findActivity
import com.example.ui.components.LivePulseDot
import com.example.ui.components.QualityBadge
import com.example.ui.theme.SilkAmber
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkEmerald
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    item: StreamItem,
    localOfflineUri: Uri?,
    isFavorite: Boolean,
    lowLatencyMode: Boolean,
    relatedItems: List<StreamItem>,
    onToggleLowLatency: (Boolean) -> Unit,
    onToggleFavorite: (StreamItem) -> Unit,
    onDownload: (StreamItem) -> Unit,
    onSelectRelated: (StreamItem) -> Unit,
    onSaveProgress: (StreamItem, Long, Long) -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    var isFullscreen by remember { mutableStateOf(false) }
    var useBackupStream by remember(item.id) { mutableStateOf(false) }
    var selectedQuality by remember { mutableStateOf(VideoQualityOption.AUTO) }
    var isBuffering by remember(item.id) { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var errorMessage by remember(item.id, useBackupStream) { mutableStateOf<String?>(null) }
    var currentPosMs by remember(item.id) { mutableLongStateOf(0L) }
    var durationMs by remember(item.id) { mutableLongStateOf(item.durationSeconds * 1000L) }

    val isPlayingOffline = localOfflineUri != null
    val activeUri = remember(item.id, localOfflineUri, useBackupStream) {
        localOfflineUri ?: Uri.parse(if (useBackupStream) item.backupStreamUrl else item.streamUrl)
    }

    val trackSelector = remember { DefaultTrackSelector(context) }

    val exoPlayer = remember(lowLatencyMode) {
        val loadControl = if (lowLatencyMode) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(1500, 8000, 600, 1200)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(8000, 30000, 1500, 3000)
                .build()
        }
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
            .apply {
                playWhenReady = true
            }
    }

    // Apply adaptive quality track constraints
    LaunchedEffect(selectedQuality, exoPlayer) {
        val params = trackSelector.buildUponParameters()
            .setMaxVideoSize(selectedQuality.maxWidth, selectedQuality.maxHeight)
            .build()
        trackSelector.parameters = params
    }

    // Load active stream / local offline file
    LaunchedEffect(activeUri, exoPlayer) {
        errorMessage = null
        isBuffering = true
        val mediaItem = MediaItem.Builder()
            .setUri(activeUri)
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(if (lowLatencyMode) 2000L else 6000L)
                    .build()
            )
            .build()
        exoPlayer.setMediaItem(mediaItem)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Track listener
    DisposableEffect(exoPlayer, item.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                    errorMessage = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                errorMessage = error.errorCodeName
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val posSec = (exoPlayer.currentPosition / 1000L).coerceAtLeast(0L)
            val durSec = (durationMs / 1000L).coerceAtLeast(item.durationSeconds)
            onSaveProgress(item, posSec, durSec)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Periodic UI position poll
    LaunchedEffect(exoPlayer, item.id) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            delay(500L)
        }
    }

    // Restore orientation on exit
    DisposableEffect(activity) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun exitPlayer() {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onClose()
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            exitPlayer()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Video viewport
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.player = exoPlayer
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top overlay bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { exitPlayer() },
                    modifier = Modifier.testTag("player_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.close,
                        tint = Color.White
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (item.type == MediaContentType.CHANNEL) {
                        LivePulseDot()
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isPlayingOffline) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SilkEmerald.copy(alpha = 0.9f),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = SilkObsidian, modifier = Modifier.size(12.dp))
                            Text("OFFLINE", style = MaterialTheme.typography.labelSmall, color = SilkObsidian)
                        }
                    }
                }
                IconButton(
                    onClick = {
                        isFullscreen = !isFullscreen
                        activity?.requestedOrientation = if (isFullscreen) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    },
                    modifier = Modifier.testTag("player_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                        contentDescription = if (isFullscreen) strings.exitFullscreen else strings.fullscreen,
                        tint = Color.White
                    )
                }
            }

            // Center buffering / error / playback controls
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SilkObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, SilkCoral.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(strings.streamErrorTitle, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                        Text(strings.streamErrorBody, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    errorMessage = null
                                    exoPlayer.prepare()
                                    exoPlayer.playWhenReady = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SilkCoral)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.retry)
                            }
                            if (!isPlayingOffline) {
                                OutlinedButton(onClick = { useBackupStream = !useBackupStream }) {
                                    Text(strings.tryBackupStream)
                                }
                            }
                        }
                    }
                }
            } else if (isBuffering) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = SilkCoral)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isPlayingOffline) strings.playingOffline else strings.buffering,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            } else {
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    if (item.type == MediaContentType.MOVIE) {
                        IconButton(
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                    Surface(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        shape = CircleShape,
                        color = SilkCoral.copy(alpha = 0.88f),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    if (item.type == MediaContentType.MOVIE) {
                        IconButton(
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs)) }
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }

            // Bottom scrubber / live edge bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.type == MediaContentType.CHANNEL) {
                    QualityBadge(label = strings.liveBadge, isLive = true)
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { exoPlayer.seekToDefaultPosition() }
                    ) {
                        Text(strings.goLive, color = SilkCoral, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(formatTime(currentPosMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Slider(
                        value = if (durationMs > 0L) (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toLong()
                            currentPosMs = target
                            exoPlayer.seekTo(target)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = SilkCoral,
                            activeTrackColor = SilkCoral,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    Text(formatTime(durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
            }
        }

        // Scrollable controls & related drawer when not in fullscreen
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QualityBadge(
                                label = item.qualityLabel,
                                isLive = item.type == MediaContentType.CHANNEL
                            )
                            Text(
                                text = "${item.countryFlag} ${item.countryName} • ${item.category} • ${item.languageLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SilkAmber
                            )
                        }
                        Text(item.title, style = MaterialTheme.typography.headlineMedium, color = SilkTextPrimary)
                        Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
                    }
                }

                // Action row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onToggleFavorite(item) },
                            border = BorderStroke(1.dp, if (isFavorite) SilkCoral else SilkOutline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                tint = if (isFavorite) SilkCoral else SilkTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFavorite) strings.saved else strings.favorite,
                                color = SilkTextPrimary
                            )
                        }
                        if (item.isDownloadable) {
                            Button(
                                onClick = { onDownload(item) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPlayingOffline) SilkEmerald else SilkAmber,
                                    contentColor = SilkObsidian
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingOffline) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isPlayingOffline) strings.downloaded else strings.download)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { useBackupStream = !useBackupStream },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.tryBackupStream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Adaptive Quality Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SilkSurfaceHigh,
                        border = BorderStroke(1.dp, SilkOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.HighQuality, contentDescription = null, tint = SilkAmber)
                                Text(strings.quality, style = MaterialTheme.typography.titleMedium, color = SilkTextPrimary)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(VideoQualityOption.entries, key = { it.name }) { opt ->
                                    val selected = opt == selectedQuality
                                    Surface(
                                        onClick = { selectedQuality = opt },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) SilkCoral else SilkObsidian,
                                        border = BorderStroke(1.dp, if (selected) SilkCoral else SilkOutline)
                                    ) {
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SilkTextPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Speed, contentDescription = null, tint = SilkEmerald)
                                    Column {
                                        Text(strings.lowLatency, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                                        Text(
                                            text = if (lowLatencyMode) "1.5s live buffer" else "8s stable buffer",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilkTextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = lowLatencyMode,
                                    onCheckedChange = onToggleLowLatency,
                                    colors = SwitchDefaults.colors(checkedTrackColor = SilkEmerald)
                                )
                            }
                        }
                    }
                }

                // Related Channels & Movies
                if (relatedItems.isNotEmpty()) {
                    item {
                        Text(strings.upNext, style = MaterialTheme.typography.titleLarge, color = SilkTextPrimary)
                    }
                    items(relatedItems.take(8), key = { it.id }) { rel ->
                        Surface(
                            onClick = { onSelectRelated(rel) },
                            shape = RoundedCornerShape(14.dp),
                            color = SilkSurfaceHigh,
                            border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(rel.accentColor.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(rel.countryFlag, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Column {
                                        Text(rel.title, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                                        Text(
                                            text = "${rel.category} • ${rel.qualityLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilkTextSecondary
                                        )
                                    }
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = strings.watchNow, tint = SilkCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
