package com.example.data.recommend

import com.example.data.model.MaturityRating
import com.example.data.model.StreamItem
import com.example.data.model.WatchHistoryEntry

data class RecommendedItem(
    val item: StreamItem,
    val score: Double,
    val basedOnHistory: Boolean
)

object RecommendationEngine {

    fun filterByProfile(
        items: List<StreamItem>,
        kidsMode: Boolean,
        maturityLimit: MaturityRating
    ): List<StreamItem> {
        val effectiveLimit = if (kidsMode) MaturityRating.ALL else maturityLimit
        return items.filter { it.rating.level <= effectiveLimit.level }
    }

    fun recommend(
        catalog: List<StreamItem>,
        history: List<WatchHistoryEntry>,
        favoriteIds: Set<String>,
        kidsMode: Boolean,
        maturityLimit: MaturityRating,
        limit: Int = 10
    ): List<RecommendedItem> {
        val allowed = filterByProfile(catalog, kidsMode, maturityLimit)
        if (history.isEmpty() && favoriteIds.isEmpty()) {
            return allowed
                .sortedWith(
                    compareByDescending<StreamItem> { it.isFeatured }
                        .thenByDescending { it.qualityLabel.contains("4K") }
                        .thenByDescending { it.year }
                )
                .take(limit)
                .map { RecommendedItem(it, score = 1.0, basedOnHistory = false) }
        }

        val categoryWeights = mutableMapOf<String, Double>()
        val countryWeights = mutableMapOf<String, Double>()
        val watchedIds = mutableSetOf<String>()

        history.forEachIndexed { index, entry ->
            watchedIds.add(entry.contentId)
            val recencyBoost = 1.0 / (1.0 + index * 0.15)
            val completionBoost = if (entry.durationSeconds > 0L) {
                (entry.positionSeconds.toDouble() / entry.durationSeconds.toDouble()).coerceIn(0.1, 1.0)
            } else {
                0.6
            }
            val weight = (1.0 + entry.watchCount.coerceAtMost(10)) * recencyBoost * (0.5 + completionBoost)
            categoryWeights[entry.category] = (categoryWeights[entry.category] ?: 0.0) + weight * 2.0
            countryWeights[entry.countryCode] = (countryWeights[entry.countryCode] ?: 0.0) + weight * 1.4
        }

        allowed.filter { it.id in favoriteIds }.forEach { fav ->
            categoryWeights[fav.category] = (categoryWeights[fav.category] ?: 0.0) + 2.5
            countryWeights[fav.countryCode] = (countryWeights[fav.countryCode] ?: 0.0) + 1.8
        }

        return allowed.map { item ->
            var score = 0.5
            if (item.isFeatured) score += 0.8
            if (item.qualityLabel.contains("4K")) score += 0.6
            score += categoryWeights[item.category] ?: 0.0
            score += countryWeights[item.countryCode] ?: 0.0
            if (item.id in favoriteIds) score += 1.2
            // Slight diversity bump so un-watched matching titles float to the top
            if (item.id !in watchedIds) score += 1.1
            RecommendedItem(
                item = item,
                score = score,
                basedOnHistory = (categoryWeights[item.category] ?: 0.0) > 0.0 ||
                    (countryWeights[item.countryCode] ?: 0.0) > 0.0
            )
        }
            .sortedByDescending { it.score }
            .take(limit)
    }
}
