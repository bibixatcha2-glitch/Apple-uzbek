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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.catalog.SilkTvCatalog
import com.example.data.model.StreamItem
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ChannelCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary

@Composable
fun LiveTvScreen(
    channels: List<StreamItem>,
    selectedCategory: String,
    favoriteIds: Set<String>,
    onSelectCategory: (String) -> Unit,
    onPlay: (StreamItem) -> Unit,
    onToggleFavorite: (StreamItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val filtered = remember(channels, selectedCategory) {
        if (selectedCategory == "All") {
            channels
        } else {
            channels.filter {
                it.category.equals(selectedCategory, ignoreCase = true) ||
                    it.countryName.contains(selectedCategory, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LivePulseDot()
                Text(
                    text = strings.liveWorldChannels,
                    style = MaterialTheme.typography.headlineLarge,
                    color = SilkTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${filtered.size} ${strings.channelsCountSuffix} • ${strings.freePublicStreamNote}",
                style = MaterialTheme.typography.bodyMedium,
                color = SilkTextSecondary
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SilkTvCatalog.allCategories, key = { it }) { cat ->
                val selected = cat == selectedCategory
                Surface(
                    onClick = { onSelectCategory(cat) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) SilkCoral else SilkSurfaceHigh,
                    border = BorderStroke(1.dp, if (selected) SilkCoral else SilkOutline),
                    modifier = Modifier.testTag("category_chip_${cat.lowercase()}")
                ) {
                    Text(
                        text = if (cat == "All") strings.allCategories else cat,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) SilkTextPrimary else SilkTextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Tv,
                title = strings.noResultsTitle,
                body = strings.noResultsBody,
                actionLabel = strings.allCategories,
                onAction = { onSelectCategory("All") }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 168.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { channel ->
                    ChannelCard(
                        item = channel,
                        isFavorite = channel.id in favoriteIds,
                        onPlay = { onPlay(channel) },
                        onToggleFavorite = { onToggleFavorite(channel) }
                    )
                }
            }
        }
    }
}
