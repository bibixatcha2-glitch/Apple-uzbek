package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.MediaContentType
import com.example.data.model.StreamItem
import com.example.data.model.StreamProviderHub
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.SilkAmber
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkEmerald
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkSurfaceHighest
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary

@Composable
fun SilkDrawableImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else null

    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun LivePulseDot(modifier: Modifier = Modifier, color: Color = SilkCoral) {
    val infinite = rememberInfiniteTransition(label = "live_pulse")
    val alpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_alpha"
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun QualityBadge(
    label: String,
    isLive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isLive -> SilkCoral.copy(alpha = 0.92f)
        label.contains("4K") -> SilkAmber.copy(alpha = 0.92f)
        else -> SilkSurfaceHighest.copy(alpha = 0.9f)
    }
    val fg = if (!isLive && label.contains("4K")) SilkObsidian else SilkTextPrimary
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLive) {
                LivePulseDot(color = Color.White, modifier = Modifier.size(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun ProviderHubStrip(
    hubs: List<StreamProviderHub>,
    selectedHubId: String,
    language: AppLanguage,
    onHubClick: (StreamProviderHub) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.streamingHubs,
                style = MaterialTheme.typography.titleLarge,
                color = SilkTextPrimary
            )
            Text(
                text = strings.hubSwitchHint,
                style = MaterialTheme.typography.labelSmall,
                color = SilkTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(hubs, key = { it.id }) { hub ->
                val isSelected = hub.id == selectedHubId
                Surface(
                    onClick = { onHubClick(hub) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) hub.accentColor.copy(alpha = 0.2f) else SilkSurfaceHigh,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) hub.accentColor else SilkOutline
                    ),
                    modifier = Modifier.testTag("hub_chip_${hub.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(hub.accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = hub.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Column {
                            Text(
                                text = hub.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilkTextPrimary
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.RU -> hub.taglineRu
                                    AppLanguage.UZ -> hub.taglineUz
                                    AppLanguage.EN -> hub.taglineEn
                                }.take(20),
                                style = MaterialTheme.typography.labelSmall,
                                color = SilkTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!hub.isNativeHub) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = strings.openOfficialApp,
                                tint = SilkTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelCard(
    item: StreamItem,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(16.dp),
        color = SilkSurfaceHigh,
        border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.7f)),
        modifier = modifier.testTag("channel_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                item.accentColor.copy(alpha = 0.36f),
                                SilkSurfaceHighest
                            )
                        )
                    )
            ) {
                if (item.backdropRes != null) {
                    SilkDrawableImage(
                        resId = item.backdropRes,
                        contentDescription = item.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.38f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    QualityBadge(label = strings.liveBadge, isLive = true)
                    Text(
                        text = item.countryFlag,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(item.accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tv,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = item.qualityLabel.replace(" LIVE", ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = SilkTextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = SilkTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("fav_btn_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) strings.saved else strings.favorite,
                            tint = if (isFavorite) SilkCoral else SilkTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = item.epgCurrentShow.ifBlank { item.countryName },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilkTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { item.epgProgress.coerceIn(0.05f, 1f) },
                    color = item.accentColor,
                    trackColor = SilkOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
fun MoviePosterCard(
    item: StreamItem,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    reasonBadge: String? = null,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(16.dp),
        color = SilkSurfaceHigh,
        border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.65f)),
        modifier = modifier
            .width(196.dp)
            .testTag("movie_card_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                if (item.backdropRes != null) {
                    SilkDrawableImage(
                        resId = item.backdropRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(item.accentColor.copy(alpha = 0.6f), SilkSurfaceHighest)
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                1.0f to Color.Black.copy(alpha = 0.72f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QualityBadge(label = item.qualityLabel, isLive = item.type == MediaContentType.CHANNEL)
                    if (isDownloaded) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(SilkEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DownloadDone,
                                contentDescription = strings.downloaded,
                                tint = SilkObsidian,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SilkCoral),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = strings.watchNow,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!reasonBadge.isNullOrBlank()) {
                        Text(
                            text = reasonBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilkTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = SilkTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.countryFlag} ${item.category} • ${item.rating.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilkTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = strings.favorite,
                            tint = if (isFavorite) SilkCoral else SilkTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (item.isDownloadable) {
                        IconButton(onClick = onDownload) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = if (isDownloaded) strings.downloaded else strings.download,
                                tint = if (isDownloaded) SilkEmerald else SilkTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SilkTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilkTextSecondary
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = SilkCoral
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SilkSurfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SilkCoral,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SilkTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = SilkTextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = SilkCoral)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ParentalPinDialog(
    title: String,
    confirmLabel: String,
    errorText: String? = null,
    onDismiss: () -> Unit,
    onSubmitPin: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SilkSurfaceHigh,
        icon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = SilkAmber) },
        title = { Text(title, color = SilkTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text(strings.enterPin) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parental_pin_input")
                )
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitPin(pin) },
                enabled = pin.length == 4,
                colors = ButtonDefaults.buttonColors(containerColor = SilkCoral)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun PartnerHubDialog(
    hub: StreamProviderHub,
    language: AppLanguage,
    onOpenOfficial: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SilkSurfaceHigh,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(hub.accentColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hub.shortBadge,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        },
        title = { Text(hub.name, color = SilkTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = when (language) {
                        AppLanguage.RU -> hub.taglineRu
                        AppLanguage.UZ -> hub.taglineUz
                        AppLanguage.EN -> hub.taglineEn
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = SilkTextPrimary
                )
                Text(
                    text = strings.partnerAppNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilkTextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenOfficial,
                colors = ButtonDefaults.buttonColors(containerColor = hub.accentColor),
                modifier = Modifier.testTag("open_partner_app_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.openOfficialApp)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

@Composable
fun TopTenRankCard(
    rank: Int,
    item: StreamItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .width(170.dp)
            .height(148.dp)
            .clickable(onClick = onClick)
            .testTag("top10_card_$rank")
    ) {
        // Poster card shifted right so giant rank numeral overlaps cleanly
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SilkSurfaceHigh,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(126.dp)
                .height(140.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (item.backdropRes != null) {
                    SilkDrawableImage(
                        resId = item.backdropRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(item.accentColor.copy(alpha = 0.85f), SilkObsidian)
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.55f to Color.Black.copy(alpha = 0.25f),
                                1.0f to Color.Black.copy(alpha = 0.90f)
                            )
                        )
                )
                QualityBadge(
                    label = if (item.type == MediaContentType.CHANNEL) strings.liveBadge else item.qualityLabel.replace(" UHD", "").replace(" FHD", ""),
                    isLive = item.type == MediaContentType.CHANNEL,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.countryFlag} ${item.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilkTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Giant crisp rank numeral (Netflix / Prime Video Top 10 signature look)
        Text(
            text = rank.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = androidx.compose.ui.unit.TextUnit(82f, androidx.compose.ui.unit.TextUnitType.Sp),
                lineHeight = androidx.compose.ui.unit.TextUnit(82f, androidx.compose.ui.unit.TextUnitType.Sp),
                fontWeight = FontWeight.Black,
                brush = Brush.verticalGradient(
                    listOf(Color.White, Color.White.copy(alpha = 0.35f), SilkCoral.copy(alpha = 0.85f))
                )
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 0.dp)
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TitleDetailSheet(
    item: StreamItem,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    similarItems: List<StreamItem>,
    onPlay: (StreamItem) -> Unit,
    onToggleFavorite: (StreamItem) -> Unit,
    onDownload: (StreamItem) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SilkSurfaceHigh,
        dragHandle = { androidx.compose.material3.BottomSheetDefaults.DragHandle(color = SilkOutline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                if (item.backdropRes != null) {
                    SilkDrawableImage(
                        resId = item.backdropRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(item.accentColor, SilkObsidian)))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                1.0f to SilkSurfaceHigh
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QualityBadge(label = item.qualityLabel, isLive = item.type == MediaContentType.CHANNEL)
                    Surface(shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.6f)) {
                        Text(
                            text = "${item.countryFlag} ${item.year} • ${item.rating.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = SilkTextPrimary
                )
                Text(
                    text = "${item.countryName} • ${item.category} • ${item.languageLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SilkAmber
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SilkTextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onPlay(item) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SilkObsidian),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("detail_play_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDownloaded) strings.playOffline else strings.watchNow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        onClick = { onToggleFavorite(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = SilkObsidian,
                        border = BorderStroke(1.dp, if (isFavorite) SilkCoral else SilkOutline),
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = strings.myList,
                                tint = if (isFavorite) SilkCoral else Color.White
                            )
                        }
                    }
                    if (item.isDownloadable) {
                        Surface(
                            onClick = { onDownload(item) },
                            shape = RoundedCornerShape(14.dp),
                            color = SilkObsidian,
                            border = BorderStroke(1.dp, if (isDownloaded) SilkEmerald else SilkOutline),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                    contentDescription = strings.download,
                                    tint = if (isDownloaded) SilkEmerald else Color.White
                                )
                            }
                        }
                    }
                }

                if (similarItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.similarTitles,
                        style = MaterialTheme.typography.titleMedium,
                        color = SilkTextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(similarItems.take(6), key = { it.id }) { sim ->
                            Surface(
                                onClick = { onPlay(sim) },
                                shape = RoundedCornerShape(12.dp),
                                color = SilkObsidian,
                                border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.7f)),
                                modifier = Modifier.width(136.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .background(sim.accentColor.copy(alpha = 0.3f))
                                    ) {
                                        if (sim.backdropRes != null) {
                                            SilkDrawableImage(
                                                resId = sim.backdropRes,
                                                contentDescription = sim.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Text(
                                        text = sim.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SilkTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
