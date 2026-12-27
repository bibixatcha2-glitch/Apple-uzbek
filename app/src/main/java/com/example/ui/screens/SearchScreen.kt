package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaContentType
import com.example.data.model.StreamItem
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateView
import com.example.ui.components.QualityBadge
import com.example.ui.components.SilkDrawableImage
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    catalog: List<StreamItem>,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onPlay: (StreamItem) -> Unit,
    onToggleFavorite: (StreamItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val trendingTags = remember {
        listOf("Uzbekistan", "Japan", "Russia", "4K", "News", "Sports", "Kids", "Turkey", "NASA")
    }

    val results = remember(query, catalog) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) catalog
        else catalog.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.subtitle.contains(trimmed, ignoreCase = true) ||
                it.category.contains(trimmed, ignoreCase = true) ||
                it.countryName.contains(trimmed, ignoreCase = true) ||
                it.qualityLabel.contains(trimmed, ignoreCase = true) ||
                it.languageLabel.contains(trimmed, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = strings.navSearch,
            style = MaterialTheme.typography.headlineLarge,
            color = SilkTextPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(strings.searchPlaceholder, color = SilkTextSecondary) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = SilkCoral) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancel, tint = SilkTextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SilkSurfaceHigh,
                unfocusedContainerColor = SilkSurfaceHigh,
                focusedBorderColor = SilkCoral,
                unfocusedBorderColor = SilkOutline,
                focusedTextColor = SilkTextPrimary,
                unfocusedTextColor = SilkTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = strings.trendingSearches,
            style = MaterialTheme.typography.labelLarge,
            color = SilkTextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            trendingTags.forEach { tag ->
                Surface(
                    onClick = { onQueryChange(if (query == tag) "" else tag) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (query.equals(tag, ignoreCase = true)) SilkCoral else SilkSurfaceHigh,
                    border = BorderStroke(1.dp, SilkOutline)
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = SilkTextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (results.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Search,
                title = strings.noResultsTitle,
                body = strings.noResultsBody
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(results, key = { it.id }) { item ->
                    val isFav = item.id in favoriteIds
                    Surface(
                        onClick = { onPlay(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = SilkSurfaceHigh,
                        border = BorderStroke(1.dp, SilkOutline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_result_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.backdropRes != null) {
                                SilkDrawableImage(
                                    resId = item.backdropRes,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(width = 84.dp, height = 54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = item.accentColor.copy(alpha = 0.25f),
                                    modifier = Modifier.size(width = 84.dp, height = 54.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(item.countryFlag, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SilkTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    QualityBadge(
                                        label = if (item.type == MediaContentType.CHANNEL) strings.liveBadge else item.qualityLabel,
                                        isLive = item.type == MediaContentType.CHANNEL
                                    )
                                }
                                Text(
                                    text = "${item.countryName} • ${item.category} • ${item.languageLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilkTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(item) }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = strings.favorite,
                                    tint = if (isFav) SilkCoral else SilkTextSecondary
                                )
                            }
                            IconButton(onClick = { onPlay(item) }) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = strings.watchNow,
                                    tint = SilkCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
