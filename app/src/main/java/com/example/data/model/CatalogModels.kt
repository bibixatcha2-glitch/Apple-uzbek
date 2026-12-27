package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color

enum class MediaContentType {
    CHANNEL,
    MOVIE
}

enum class MaturityRating(val level: Int, val label: String) {
    ALL(0, "ALL"),
    PG13(1, "PG13"),
    ADULT(2, "18+");

    companion object {
        fun fromString(raw: String?): MaturityRating = when (raw?.uppercase()) {
            "18+", "ADULT" -> ADULT
            "PG13", "PG-13" -> PG13
            else -> ALL
        }
    }
}

enum class VideoQualityOption(val label: String, val maxWidth: Int, val maxHeight: Int) {
    AUTO("Auto (Adaptive)", Int.MAX_VALUE, Int.MAX_VALUE),
    UHD_4K("2160p 4K", 3840, 2160),
    FHD_1080("1080p FHD", 1920, 1080),
    HD_720("720p HD", 1280, 720),
    SD_480("480p SD", 854, 480)
}

data class StreamProviderHub(
    val id: String,
    val name: String,
    val shortBadge: String,
    val accentHex: Long,
    val isNativeHub: Boolean,
    val packageName: String? = null,
    val officialUrl: String? = null,
    val taglineEn: String,
    val taglineRu: String,
    val taglineUz: String
) {
    val accentColor: Color get() = Color(accentHex)
}

data class StreamItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: MediaContentType,
    val category: String,
    val countryCode: String,
    val countryFlag: String,
    val countryName: String,
    val languageLabel: String,
    val qualityLabel: String,
    val streamUrl: String,
    val backupStreamUrl: String,
    val downloadUrl: String? = null,
    val estimatedSizeMb: Int = 0,
    val durationSeconds: Long = 0L,
    val epgCurrentShow: String = "",
    val epgProgress: Float = 0.45f,
    val rating: MaturityRating = MaturityRating.ALL,
    val year: Int = 2025,
    val accentHex: Long = 0xFFFF3B5C,
    val hubId: String = "silktv",
    @DrawableRes val backdropRes: Int? = null,
    val isFeatured: Boolean = false
) {
    val accentColor: Color get() = Color(accentHex)
    val isDownloadable: Boolean get() = type == MediaContentType.MOVIE && !downloadUrl.isNullOrBlank()
}
