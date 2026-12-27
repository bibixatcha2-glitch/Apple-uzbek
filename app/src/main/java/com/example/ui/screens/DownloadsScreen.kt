package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.SilkTvCatalog
import com.example.data.downloads.ActiveDownloadProgress
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.StreamItem
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SilkDrawableImage
import com.example.ui.theme.SilkAmber
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkEmerald
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary

@Composable
fun DownloadsScreen(
    records: List<DownloadRecord>,
    activeProgress: Map<String, ActiveDownloadProgress>,
    storageUsedBytes: Long,
    offlineModeOnly: Boolean,
    isLocalAvailable: (String) -> Boolean,
    onToggleOfflineMode: (Boolean) -> Unit,
    onPlay: (StreamItem) -> Unit,
    onStartDownload: (StreamItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val usedMb = storageUsedBytes / (1024f * 1024f)
    val inProgressItems = activeProgress.values.filter { it.status == DownloadStatus.DOWNLOADING }
    val completedItems = records.filter {
        DownloadStatus.fromString(it.status) == DownloadStatus.COMPLETED || isLocalAvailable(it.contentId)
    }
    val suggestedOffline = SilkTvCatalog.movies.filter { movie ->
        completedItems.none { it.contentId == movie.id } &&
            inProgressItems.none { it.contentId == movie.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.navDownloads,
                style = MaterialTheme.typography.headlineLarge,
                color = SilkTextPrimary
            )
        }

        // Offline Mode toggle card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SilkSurfaceHigh,
                border = BorderStroke(1.dp, if (offlineModeOnly) SilkEmerald else SilkOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = if (offlineModeOnly) SilkEmerald else SilkTextSecondary
                        )
                        Column {
                            Text(strings.offlineMode, style = MaterialTheme.typography.titleMedium, color = SilkTextPrimary)
                            Text(strings.offlineModeDesc, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
                        }
                    }
                    Switch(
                        checked = offlineModeOnly,
                        onCheckedChange = onToggleOfflineMode,
                        colors = SwitchDefaults.colors(checkedTrackColor = SilkEmerald),
                        modifier = Modifier.testTag("offline_mode_switch")
                    )
                }
            }
        }

        // Storage usage meter
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SilkSurfaceHigh,
                border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.storageUsed, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                        Text(
                            text = "${"%.1f".format(usedMb)} MB",
                            style = MaterialTheme.typography.labelLarge,
                            color = SilkAmber
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (usedMb / 2048f).coerceIn(0.02f, 1f) },
                        color = SilkCoral,
                        trackColor = SilkOutline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        // Active downloads
        if (inProgressItems.isNotEmpty()) {
            item {
                Text(strings.activeDownloads, style = MaterialTheme.typography.titleLarge, color = SilkTextPrimary)
            }
            items(inProgressItems, key = { it.contentId }) { prog ->
                val item = SilkTvCatalog.findById(prog.contentId)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SilkSurfaceHigh,
                    border = BorderStroke(1.dp, SilkAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item?.title ?: prog.contentId,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilkTextPrimary
                            )
                            Text(
                                text = "${(prog.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = SilkAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { prog.progress.coerceIn(0f, 1f) },
                            color = SilkAmber,
                            trackColor = SilkOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { onCancelDownload(prog.contentId) }) {
                                Icon(Icons.Filled.Delete, contentDescription = strings.cancel, tint = SilkTextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Completed downloads
        item {
            Text(strings.savedOffline, style = MaterialTheme.typography.titleLarge, color = SilkTextPrimary)
        }
        if (completedItems.isEmpty() && inProgressItems.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.Download,
                    title = strings.noDownloadsTitle,
                    body = strings.noDownloadsBody
                )
            }
        } else {
            items(completedItems, key = { it.contentId }) { rec ->
                val catalogItem = SilkTvCatalog.findById(rec.contentId)
                Surface(
                    onClick = { if (catalogItem != null) onPlay(catalogItem) },
                    shape = RoundedCornerShape(14.dp),
                    color = SilkSurfaceHigh,
                    border = BorderStroke(1.dp, SilkEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (catalogItem?.backdropRes != null) {
                            SilkDrawableImage(
                                resId = catalogItem.backdropRes,
                                contentDescription = rec.title,
                                modifier = Modifier
                                    .size(width = 80.dp, height = 52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilkTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DownloadDone,
                                    contentDescription = null,
                                    tint = SilkEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${rec.qualityLabel} • ${"%.1f".format(rec.sizeBytes / (1024f * 1024f))} MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilkEmerald
                                )
                            }
                        }
                        if (catalogItem != null) {
                            IconButton(onClick = { onPlay(catalogItem) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = strings.playOffline, tint = SilkCoral)
                            }
                        }
                        IconButton(onClick = { onDeleteDownload(rec.contentId) }) {
                            Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = SilkTextSecondary)
                        }
                    }
                }
            }
        }

        // Quick-downloadable open cinema catalog
        if (suggestedOffline.isNotEmpty() && !offlineModeOnly) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(strings.cinema4kDocs, style = MaterialTheme.typography.titleLarge, color = SilkTextPrimary)
            }
            items(suggestedOffline, key = { it.id }) { movie ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SilkSurfaceHigh,
                    border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (movie.backdropRes != null) {
                            SilkDrawableImage(
                                resId = movie.backdropRes,
                                contentDescription = movie.title,
                                modifier = Modifier
                                    .size(width = 76.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(movie.title, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                            Text(
                                text = "${movie.qualityLabel} • ~${movie.estimatedSizeMb} MB",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilkTextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onStartDownload(movie) },
                            modifier = Modifier.testTag("download_quick_${movie.id}")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = strings.download, tint = SilkAmber)
                        }
                    }
                }
            }
        }
    }
}
