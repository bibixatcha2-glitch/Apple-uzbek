package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.SilkTvCatalog
import com.example.data.model.MediaContentType
import com.example.data.model.StreamItem
import com.example.data.model.StreamProviderHub
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ChannelCard
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.ProviderHubStrip
import com.example.ui.components.QualityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SilkDrawableImage
import com.example.ui.components.TopTenRankCard
import com.example.ui.state.SilkTvHomeDerived
import com.example.ui.theme.SilkAmber
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkEmerald
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    derived: SilkTvHomeDerived,
    language: AppLanguage,
    selectedHub: StreamProviderHub,
    offlineModeOnly: Boolean,
    isDownloaded: (String) -> Boolean,
    onLanguageCycle: () -> Unit,
    onHubClick: (StreamProviderHub) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLiveTv: () -> Unit,
    onOpenProfiles: () -> Unit,
    onPlay: (StreamItem) -> Unit,
    onOpenDetails: (StreamItem) -> Unit,
    onToggleFavorite: (StreamItem) -> Unit,
    onDownload: (StreamItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var quickFilter by remember { mutableStateOf("ALL") }

    val heroPool = remember(derived.allowedCatalog, quickFilter) {
        val base = when (quickFilter) {
            "MOVIES" -> derived.allowedMovies
            "4K" -> derived.allowedCatalog.filter { it.qualityLabel.contains("4K") }
            else -> derived.allowedCatalog.filter { it.isFeatured }
        }
        base.ifEmpty { derived.allowedCatalog.take(4) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Immersive Edge-to-Edge Apple TV+ / Netflix Hero Showcase with floating glass header
        item {
            val pagerState = rememberPagerState(pageCount = { heroPool.size.coerceAtLeast(1) })
            LaunchedEffect(heroPool.size) {
                if (heroPool.size > 1) {
                    while (true) {
                        delay(6500L)
                        val next = (pagerState.currentPage + 1) % heroPool.size
                        pagerState.animateScrollToPage(next)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(412.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = heroPool.getOrNull(page) ?: return@HorizontalPager
                    val isFav = item.id in derived.favoriteIds
                    val downloaded = isDownloaded(item.id)
                    ImmersiveHeroSlide(
                        item = item,
                        isFavorite = isFav,
                        isDownloaded = downloaded,
                        onPlay = { onPlay(item) },
                        onDetails = { onOpenDetails(item) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }

                // Floating Glass Top Bar overlaid directly on hero art
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.72f),
                                1.0f to Color.Transparent
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            SilkDrawableImage(
                                resId = R.drawable.ic_silktv_logo_1798364005039,
                                contentDescription = strings.appName,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column {
                                Text(
                                    text = strings.appName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (derived.activeProfile.kidsMode) {
                                    Text(
                                        text = strings.kidsMode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilkEmerald
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                onClick = onLanguageCycle,
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.48f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                modifier = Modifier.testTag("home_lang_pill")
                            ) {
                                Text(
                                    text = language.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SilkAmber,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("home_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = strings.navSearch,
                                    tint = Color.White
                                )
                            }
                            Surface(
                                onClick = onOpenProfiles,
                                shape = CircleShape,
                                color = SilkCoral,
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("home_profile_avatar")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = derived.activeProfile.name.take(1).uppercase().ifBlank { "S" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Netflix / Apple TV+ quick content filter pills
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to strings.tabAll,
                            "MOVIES" to strings.tabMovies,
                            "4K" to strings.tab4k
                        ).forEach { (key, label) ->
                            val selected = quickFilter == key
                            Surface(
                                onClick = { quickFilter = key },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.34f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.20f)
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Hairline showcase page indicator
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(heroPool.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(if (active) 28.dp else 10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) Color.White else Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }

        if (offlineModeOnly) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SilkEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SilkEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = SilkEmerald)
                        Text(
                            text = strings.offlineOnlyBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilkEmerald
                        )
                    }
                }
            }
        }

        // Dedicated Streaming Provider Hubs Line (SilkTV, iTV, Max, Netflix, Prime, Disney+, Apple TV+, Crunchyroll, YouTube)
        item {
            ProviderHubStrip(
                hubs = SilkTvCatalog.providerHubs,
                selectedHubId = selectedHub.id,
                language = language,
                onHubClick = onHubClick
            )
        }

        // Continue Watching (synced via Firestore or DataStore Guest)
        if (derived.continueWatching.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.continueWatching)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(derived.continueWatching, key = { it.first.id }) { (item, entry) ->
                            val progress = if (entry.durationSeconds > 0L) {
                                (entry.positionSeconds.toFloat() / entry.durationSeconds.toFloat()).coerceIn(0.05f, 1f)
                            } else 0.5f
                            Surface(
                                onClick = { onPlay(item) },
                                shape = RoundedCornerShape(14.dp),
                                color = SilkSurfaceHigh,
                                border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.7f)),
                                modifier = Modifier.width(184.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(98.dp)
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
                                                    .background(item.accentColor.copy(alpha = 0.35f))
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = strings.watchNow,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SilkTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = SilkCoral,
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
                    }
                }
            }
        }

        // Top 10 Trending Now (Netflix / Prime Video signature numbered rail)
        if (derived.topTenItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.top10Title)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(derived.topTenItems, key = { _, item -> "top_${item.id}" }) { index, item ->
                            TopTenRankCard(
                                rank = index + 1,
                                item = item,
                                onClick = { onOpenDetails(item) }
                            )
                        }
                    }
                }
            }
        }

        // On Air Now Live World TV Strip (iTV style)
        if (derived.allowedLiveChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LivePulseDot()
                            Text(
                                text = strings.onAirNow,
                                style = MaterialTheme.typography.titleLarge,
                                color = SilkTextPrimary
                            )
                        }
                        Surface(
                            onClick = onOpenLiveTv,
                            shape = RoundedCornerShape(10.dp),
                            color = SilkSurfaceHigh,
                            border = BorderStroke(1.dp, SilkOutline)
                        ) {
                            Text(
                                text = "${derived.allowedLiveChannels.size} ${strings.channelsCountSuffix}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SilkCoral,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(derived.allowedLiveChannels.take(14), key = { it.id }) { channel ->
                            ChannelCard(
                                item = channel,
                                isFavorite = channel.id in derived.favoriteIds,
                                onPlay = { onPlay(channel) },
                                onToggleFavorite = { onToggleFavorite(channel) },
                                modifier = Modifier.width(196.dp)
                            )
                        }
                    }
                }
            }
        }

        // Personalized Recommendations Row
        if (derived.recommendations.isNotEmpty()) {
            item {
                val hasHistory = derived.recommendations.any { it.basedOnHistory }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = strings.pickedForYou,
                        subtitle = if (hasHistory) strings.recommendedReasonHistory else strings.recommendedReasonPopular
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(derived.recommendations, key = { it.item.id }) { rec ->
                            MoviePosterCard(
                                item = rec.item,
                                isFavorite = rec.item.id in derived.favoriteIds,
                                isDownloaded = isDownloaded(rec.item.id),
                                reasonBadge = if (rec.basedOnHistory) "For you" else null,
                                onPlay = { onOpenDetails(rec.item) },
                                onToggleFavorite = { onToggleFavorite(rec.item) },
                                onDownload = { onDownload(rec.item) }
                            )
                        }
                    }
                }
            }
        }

        // 4K Cinema & Documentaries Row
        if (derived.allowedMovies.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.cinema4kDocs)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(derived.allowedMovies, key = { it.id }) { movie ->
                            MoviePosterCard(
                                item = movie,
                                isFavorite = movie.id in derived.favoriteIds,
                                isDownloaded = isDownloaded(movie.id),
                                onPlay = { onOpenDetails(movie) },
                                onToggleFavorite = { onToggleFavorite(movie) },
                                onDownload = { onDownload(movie) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersiveHeroSlide(
    item: StreamItem,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalAppStrings.current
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
                    .background(Brush.linearGradient(listOf(item.accentColor, SilkObsidian)))
            )
        }

        // Multi-stop cinema scrim blending seamlessly into obsidian background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.25f),
                        0.38f to Color.Transparent,
                        0.68f to SilkObsidian.copy(alpha = 0.72f),
                        1.0f to SilkObsidian
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QualityBadge(
                    label = if (item.type == MediaContentType.CHANNEL) strings.liveBadge else item.qualityLabel,
                    isLive = item.type == MediaContentType.CHANNEL
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${item.countryFlag} ${item.category} • ${item.year} • ${item.rating.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.hdrAudioBadge,
                style = MaterialTheme.typography.labelSmall,
                color = SilkAmber
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Flagship Apple TV+ / Netflix action triad: + List | ▶ Watch | ⓘ Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = strings.myList,
                            tint = if (isFavorite) SilkEmerald else Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = SilkObsidian
                    ),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("hero_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDownloaded) strings.playOffline else strings.watchNow,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    onClick = onDetails,
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("hero_info_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = strings.moreInfo,
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
