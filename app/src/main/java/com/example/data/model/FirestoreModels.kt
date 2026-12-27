package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "en",
    val activeProfileId: String = "main_profile",
    val parentalPinHash: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ViewerProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val avatarKey: String = "cinema",
    val kidsMode: Boolean = false,
    val maturityLimit: String = "18+",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val profileId: String = "",
    val contentId: String = "",
    val contentType: String = "CHANNEL",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val profileId: String = "",
    val contentId: String = "",
    val contentType: String = "CHANNEL",
    val title: String = "",
    val category: String = "",
    val countryCode: String = "",
    val positionSeconds: Long = 0L,
    val durationSeconds: Long = 0L,
    val watchCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DownloadRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val contentId: String = "",
    val title: String = "",
    val qualityLabel: String = "",
    val localFileName: String = "",
    val sizeBytes: Long = 0L,
    val status: String = "QUEUED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED;

    companion object {
        fun fromString(raw: String?): DownloadStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: QUEUED
    }
}
