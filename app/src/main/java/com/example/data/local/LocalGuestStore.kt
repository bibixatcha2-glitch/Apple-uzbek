package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.FavoriteEntry
import com.example.data.model.MaturityRating
import com.example.data.model.StreamItem
import com.example.data.model.ViewerProfile
import com.example.data.model.WatchHistoryEntry
import com.example.i18n.AppLanguage
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.guestDataStore: DataStore<Preferences> by preferencesDataStore(name = "silktv_guest_prefs")

data class GuestSnapshot(
    val guestModeEnabled: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val activeProfileId: String = "main_profile",
    val parentalPinHash: String? = null,
    val profiles: List<ViewerProfile> = emptyList(),
    val favorites: List<FavoriteEntry> = emptyList(),
    val history: List<WatchHistoryEntry> = emptyList(),
    val downloads: List<DownloadRecord> = emptyList()
)

class LocalGuestStore(private val context: Context) {

    private object Keys {
        val GUEST_MODE = booleanPreferencesKey("guest_mode_enabled")
        val LANGUAGE = stringPreferencesKey("guest_language")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("guest_active_profile_id")
        val PARENTAL_PIN_HASH = stringPreferencesKey("guest_parental_pin_hash")
        val PROFILES_JSON = stringPreferencesKey("guest_profiles_json")
        val FAVORITE_IDS = stringSetPreferencesKey("guest_favorite_ids")
        val FAVORITES_JSON = stringPreferencesKey("guest_favorites_json")
        val HISTORY_JSON = stringPreferencesKey("guest_history_json")
        val DOWNLOADS_JSON = stringPreferencesKey("guest_downloads_json")
    }

    val snapshotFlow: Flow<GuestSnapshot> = context.guestDataStore.data.map { prefs ->
        val profiles = parseProfiles(prefs[Keys.PROFILES_JSON]).ifEmpty { defaultProfiles() }
        val favorites = parseFavorites(prefs[Keys.FAVORITES_JSON])
        val history = parseHistory(prefs[Keys.HISTORY_JSON])
        val downloads = parseDownloads(prefs[Keys.DOWNLOADS_JSON])
        GuestSnapshot(
            guestModeEnabled = prefs[Keys.GUEST_MODE] ?: false,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "main_profile",
            parentalPinHash = prefs[Keys.PARENTAL_PIN_HASH]?.takeIf { it.isNotBlank() },
            profiles = profiles,
            favorites = favorites,
            history = history,
            downloads = downloads
        )
    }

    suspend fun setGuestModeEnabled(enabled: Boolean) {
        context.guestDataStore.edit { prefs ->
            prefs[Keys.GUEST_MODE] = enabled
            if (enabled && prefs[Keys.PROFILES_JSON].isNullOrBlank()) {
                prefs[Keys.PROFILES_JSON] = encodeProfiles(defaultProfiles())
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.guestDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setActiveProfile(profileId: String) {
        context.guestDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setParentalPinHash(hash: String?) {
        context.guestDataStore.edit { prefs ->
            if (hash.isNullOrBlank()) prefs.remove(Keys.PARENTAL_PIN_HASH)
            else prefs[Keys.PARENTAL_PIN_HASH] = hash
        }
    }

    suspend fun createProfile(
        name: String,
        avatarKey: String,
        kidsMode: Boolean,
        maturityLimit: MaturityRating
    ): String {
        val id = "prof_${System.currentTimeMillis()}"
        context.guestDataStore.edit { prefs ->
            val current = parseProfiles(prefs[Keys.PROFILES_JSON]).ifEmpty { defaultProfiles() }.toMutableList()
            current.add(
                ViewerProfile(
                    id = id,
                    ownerUid = "local_guest",
                    name = name.trim().take(24),
                    avatarKey = avatarKey,
                    kidsMode = kidsMode,
                    maturityLimit = if (kidsMode) "ALL" else maturityLimit.label
                )
            )
            prefs[Keys.PROFILES_JSON] = encodeProfiles(current)
            prefs[Keys.ACTIVE_PROFILE_ID] = id
        }
        return id
    }

    suspend fun deleteProfile(profileId: String) {
        if (profileId == "main_profile") return
        context.guestDataStore.edit { prefs ->
            val current = parseProfiles(prefs[Keys.PROFILES_JSON]).ifEmpty { defaultProfiles() }
                .filterNot { it.id == profileId }
            prefs[Keys.PROFILES_JSON] = encodeProfiles(current.ifEmpty { defaultProfiles() })
            if (prefs[Keys.ACTIVE_PROFILE_ID] == profileId) {
                prefs[Keys.ACTIVE_PROFILE_ID] = "main_profile"
            }
        }
    }

    suspend fun toggleFavorite(item: StreamItem, profileId: String) {
        context.guestDataStore.edit { prefs ->
            val list = parseFavorites(prefs[Keys.FAVORITES_JSON]).toMutableList()
            val idx = list.indexOfFirst { it.contentId == item.id }
            if (idx >= 0) {
                list.removeAt(idx)
            } else {
                list.add(
                    0,
                    FavoriteEntry(
                        id = item.id,
                        ownerUid = "local_guest",
                        profileId = profileId,
                        contentId = item.id,
                        contentType = item.type.name,
                        title = item.title
                    )
                )
            }
            prefs[Keys.FAVORITES_JSON] = encodeFavorites(list)
            prefs[Keys.FAVORITE_IDS] = list.map { it.contentId }.toSet()
        }
    }

    suspend fun recordWatchProgress(
        item: StreamItem,
        profileId: String,
        positionSeconds: Long,
        durationSeconds: Long
    ) {
        context.guestDataStore.edit { prefs ->
            val list = parseHistory(prefs[Keys.HISTORY_JSON]).toMutableList()
            val existingIdx = list.indexOfFirst { it.contentId == item.id }
            val nextCount = if (existingIdx >= 0) list[existingIdx].watchCount + 1L else 1L
            val nowTs = Timestamp(System.currentTimeMillis() / 1000L, 0)
            val updated = WatchHistoryEntry(
                id = item.id,
                ownerUid = "local_guest",
                profileId = profileId,
                contentId = item.id,
                contentType = item.type.name,
                title = item.title,
                category = item.category,
                countryCode = item.countryCode,
                positionSeconds = positionSeconds.coerceIn(0L, 86400L),
                durationSeconds = durationSeconds.coerceIn(0L, 86400L),
                watchCount = nextCount,
                createdAt = if (existingIdx >= 0) list[existingIdx].createdAt ?: nowTs else nowTs,
                updatedAt = nowTs
            )
            if (existingIdx >= 0) list.removeAt(existingIdx)
            list.add(0, updated)
            prefs[Keys.HISTORY_JSON] = encodeHistory(list.take(50))
        }
    }

    suspend fun clearHistory() {
        context.guestDataStore.edit { it.remove(Keys.HISTORY_JSON) }
    }

    suspend fun upsertDownload(
        item: StreamItem,
        localFileName: String,
        sizeBytes: Long,
        status: DownloadStatus
    ) {
        context.guestDataStore.edit { prefs ->
            val list = parseDownloads(prefs[Keys.DOWNLOADS_JSON]).toMutableList()
            list.removeAll { it.contentId == item.id }
            list.add(
                0,
                DownloadRecord(
                    id = item.id,
                    ownerUid = "local_guest",
                    contentId = item.id,
                    title = item.title,
                    qualityLabel = item.qualityLabel,
                    localFileName = localFileName,
                    sizeBytes = sizeBytes,
                    status = status.name
                )
            )
            prefs[Keys.DOWNLOADS_JSON] = encodeDownloads(list)
        }
    }

    suspend fun deleteDownload(contentId: String) {
        context.guestDataStore.edit { prefs ->
            val list = parseDownloads(prefs[Keys.DOWNLOADS_JSON]).filterNot { it.contentId == contentId }
            prefs[Keys.DOWNLOADS_JSON] = encodeDownloads(list)
        }
    }

    suspend fun isGuestModeEnabledNow(): Boolean =
        context.guestDataStore.data.first()[Keys.GUEST_MODE] ?: false

    private fun defaultProfiles(): List<ViewerProfile> = listOf(
        ViewerProfile(
            id = "main_profile",
            ownerUid = "local_guest",
            name = "Viewer",
            avatarKey = "cinema",
            kidsMode = false,
            maturityLimit = "18+"
        ),
        ViewerProfile(
            id = "kids_profile",
            ownerUid = "local_guest",
            name = "Kids",
            avatarKey = "star",
            kidsMode = true,
            maturityLimit = "ALL"
        )
    )

    private fun encodeProfiles(list: List<ViewerProfile>): String = JSONArray().apply {
        list.forEach { p ->
            put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("avatarKey", p.avatarKey)
                put("kidsMode", p.kidsMode)
                put("maturityLimit", p.maturityLimit)
            })
        }
    }.toString()

    private fun parseProfiles(raw: String?): List<ViewerProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                ViewerProfile(
                    id = obj.optString("id", "main_profile"),
                    ownerUid = "local_guest",
                    name = obj.optString("name", "Viewer"),
                    avatarKey = obj.optString("avatarKey", "cinema"),
                    kidsMode = obj.optBoolean("kidsMode", false),
                    maturityLimit = obj.optString("maturityLimit", "18+")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeFavorites(list: List<FavoriteEntry>): String = JSONArray().apply {
        list.forEach { f ->
            put(JSONObject().apply {
                put("contentId", f.contentId)
                put("profileId", f.profileId)
                put("contentType", f.contentType)
                put("title", f.title)
            })
        }
    }.toString()

    private fun parseFavorites(raw: String?): List<FavoriteEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FavoriteEntry(
                    id = obj.optString("contentId"),
                    ownerUid = "local_guest",
                    profileId = obj.optString("profileId", "main_profile"),
                    contentId = obj.optString("contentId"),
                    contentType = obj.optString("contentType", "CHANNEL"),
                    title = obj.optString("title")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHistory(list: List<WatchHistoryEntry>): String = JSONArray().apply {
        list.forEach { h ->
            put(JSONObject().apply {
                put("contentId", h.contentId)
                put("profileId", h.profileId)
                put("contentType", h.contentType)
                put("title", h.title)
                put("category", h.category)
                put("countryCode", h.countryCode)
                put("positionSeconds", h.positionSeconds)
                put("durationSeconds", h.durationSeconds)
                put("watchCount", h.watchCount)
                put("updatedSec", h.updatedAt?.seconds ?: (System.currentTimeMillis() / 1000L))
            })
        }
    }.toString()

    private fun parseHistory(raw: String?): List<WatchHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val sec = obj.optLong("updatedSec", 0L)
                WatchHistoryEntry(
                    id = obj.optString("contentId"),
                    ownerUid = "local_guest",
                    profileId = obj.optString("profileId", "main_profile"),
                    contentId = obj.optString("contentId"),
                    contentType = obj.optString("contentType", "CHANNEL"),
                    title = obj.optString("title"),
                    category = obj.optString("category", "Cinema"),
                    countryCode = obj.optString("countryCode", "INT"),
                    positionSeconds = obj.optLong("positionSeconds", 0L),
                    durationSeconds = obj.optLong("durationSeconds", 0L),
                    watchCount = obj.optLong("watchCount", 1L),
                    updatedAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDownloads(list: List<DownloadRecord>): String = JSONArray().apply {
        list.forEach { d ->
            put(JSONObject().apply {
                put("contentId", d.contentId)
                put("title", d.title)
                put("qualityLabel", d.qualityLabel)
                put("localFileName", d.localFileName)
                put("sizeBytes", d.sizeBytes)
                put("status", d.status)
            })
        }
    }.toString()

    private fun parseDownloads(raw: String?): List<DownloadRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                DownloadRecord(
                    id = obj.optString("contentId"),
                    ownerUid = "local_guest",
                    contentId = obj.optString("contentId"),
                    title = obj.optString("title"),
                    qualityLabel = obj.optString("qualityLabel", "1080p FHD"),
                    localFileName = obj.optString("localFileName"),
                    sizeBytes = obj.optLong("sizeBytes", 0L),
                    status = obj.optString("status", DownloadStatus.COMPLETED.name)
                )
            }
        }.getOrDefault(emptyList())
    }
}
