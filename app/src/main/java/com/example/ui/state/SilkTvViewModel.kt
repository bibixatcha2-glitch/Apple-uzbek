package com.example.ui.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.SilkTvCatalog
import com.example.data.downloads.ActiveDownloadProgress
import com.example.data.downloads.OfflineDownloadManager
import com.example.data.firebase.SilkTvRepository
import com.example.data.local.LocalGuestStore
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.FavoriteEntry
import com.example.data.model.MaturityRating
import com.example.data.model.MediaContentType
import com.example.data.model.StreamItem
import com.example.data.model.StreamProviderHub
import com.example.data.model.UiState
import com.example.data.model.UserAccount
import com.example.data.model.ViewerProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.recommend.RecommendationEngine
import com.example.data.recommend.RecommendedItem
import com.example.i18n.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

const val LOCAL_GUEST_UID = "local_guest"

data class SilkTvHomeDerived(
    val activeProfile: ViewerProfile,
    val recommendations: List<RecommendedItem>,
    val continueWatching: List<Pair<StreamItem, WatchHistoryEntry>>,
    val allowedCatalog: List<StreamItem>,
    val allowedLiveChannels: List<StreamItem>,
    val allowedMovies: List<StreamItem>,
    val topTenItems: List<StreamItem>,
    val favoriteIds: Set<String>
)

class SilkTvViewModel(
    private val repository: SilkTvRepository?,
    private val guestStore: LocalGuestStore,
    appContext: Context,
    val currentUserId: String,
    userDisplayName: String,
    initialLanguage: AppLanguage
) : ViewModel() {

    val isGuestMode: Boolean = repository == null || currentUserId == LOCAL_GUEST_UID

    private val downloadManager = OfflineDownloadManager(appContext, viewModelScope)

    private val _selectedLanguage = MutableStateFlow(initialLanguage)
    val selectedLanguage: StateFlow<AppLanguage> = _selectedLanguage.asStateFlow()

    private val _offlineModeOnly = MutableStateFlow(false)
    val offlineModeOnly: StateFlow<Boolean> = _offlineModeOnly.asStateFlow()

    private val _lowLatencyMode = MutableStateFlow(true)
    val lowLatencyMode: StateFlow<Boolean> = _lowLatencyMode.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedHub = MutableStateFlow<StreamProviderHub>(SilkTvCatalog.providerHubs.first())
    val selectedHub: StateFlow<StreamProviderHub> = _selectedHub.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activePlaybackItem = MutableStateFlow<StreamItem?>(null)
    val activePlaybackItem: StateFlow<StreamItem?> = _activePlaybackItem.asStateFlow()

    private val _detailSheetItem = MutableStateFlow<StreamItem?>(null)
    val detailSheetItem: StateFlow<StreamItem?> = _detailSheetItem.asStateFlow()

    private val _pendingPinItem = MutableStateFlow<StreamItem?>(null)
    val pendingPinItem: StateFlow<StreamItem?> = _pendingPinItem.asStateFlow()

    private val _pendingPartnerHub = MutableStateFlow<StreamProviderHub?>(null)
    val pendingPartnerHub: StateFlow<StreamProviderHub?> = _pendingPartnerHub.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _storageUsedBytes = MutableStateFlow(downloadManager.totalUsedBytes())
    val storageUsedBytes: StateFlow<Long> = _storageUsedBytes.asStateFlow()

    val activeDownloadProgress: StateFlow<Map<String, ActiveDownloadProgress>> = downloadManager.progressMap

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("SilkTvVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val accountState: StateFlow<UiState<UserAccount?>> = if (isGuestMode) {
        guestStore.snapshotFlow.map { snap ->
            UserAccount(
                id = LOCAL_GUEST_UID,
                ownerUid = LOCAL_GUEST_UID,
                displayName = "Guest Viewer",
                preferredLanguage = snap.language.code,
                activeProfileId = snap.activeProfileId,
                parentalPinHash = snap.parentalPinHash
            )
        }.toUiState("guest_account")
    } else {
        repository!!.observeUserAccount(currentUserId).toUiState("account")
    }

    val profilesState: StateFlow<UiState<List<ViewerProfile>>> = if (isGuestMode) {
        guestStore.snapshotFlow.map { it.profiles }.toUiState("guest_profiles")
    } else {
        repository!!.observeProfiles(currentUserId).toUiState("profiles")
    }

    val favoritesState: StateFlow<UiState<List<FavoriteEntry>>> = if (isGuestMode) {
        guestStore.snapshotFlow.map { it.favorites }.toUiState("guest_favorites")
    } else {
        repository!!.observeFavorites(currentUserId).toUiState("favorites")
    }

    val historyState: StateFlow<UiState<List<WatchHistoryEntry>>> = if (isGuestMode) {
        guestStore.snapshotFlow.map { it.history }.toUiState("guest_history")
    } else {
        repository!!.observeHistory(currentUserId).toUiState("history")
    }

    val downloadsState: StateFlow<UiState<List<DownloadRecord>>> = if (isGuestMode) {
        guestStore.snapshotFlow.map { it.downloads }.toUiState("guest_downloads")
    } else {
        repository!!.observeDownloads(currentUserId).toUiState("downloads")
    }

    val derivedState: StateFlow<SilkTvHomeDerived> = combine(
        accountState,
        profilesState,
        favoritesState,
        historyState,
        offlineModeOnly
    ) { accountUi, profilesUi, favoritesUi, historyUi, offlineOnly ->
        val account = (accountUi as? UiState.Success)?.data
        val profiles = (profilesUi as? UiState.Success)?.data.orEmpty()
        val favorites = (favoritesUi as? UiState.Success)?.data.orEmpty()
        val history = (historyUi as? UiState.Success)?.data.orEmpty()
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }

        val activeProfile = profiles.firstOrNull { it.id == account?.activeProfileId }
            ?: profiles.firstOrNull()
            ?: ViewerProfile(
                id = "main_profile",
                ownerUid = currentUserId,
                name = if (isGuestMode) "Viewer" else userDisplayName.ifBlank { "SilkTV" },
                avatarKey = "cinema",
                kidsMode = false,
                maturityLimit = "18+"
            )

        val maturityLimit = MaturityRating.fromString(activeProfile.maturityLimit)
        val filteredByProfile = RecommendationEngine.filterByProfile(
            SilkTvCatalog.allItems,
            activeProfile.kidsMode,
            maturityLimit
        )
        val allowed = if (offlineOnly) {
            filteredByProfile.filter { downloadManager.localUriIfCompleted(it.id) != null }
        } else {
            filteredByProfile
        }
        val favIds = favorites.map { it.contentId }.toSet()
        val recommendations = RecommendationEngine.recommend(
            catalog = allowed,
            history = history,
            favoriteIds = favIds,
            kidsMode = activeProfile.kidsMode,
            maturityLimit = maturityLimit,
            limit = 10
        )
        val continueList = history.mapNotNull { entry ->
            val item = allowed.firstOrNull { it.id == entry.contentId }
            if (item != null) item to entry else null
        }.take(10)

        val topTen = allowed
            .sortedWith(
                compareByDescending<StreamItem> { it.isFeatured }
                    .thenByDescending { it.qualityLabel.contains("4K") }
                    .thenByDescending { it.type == MediaContentType.MOVIE }
                    .thenByDescending { it.year }
            )
            .take(10)

        SilkTvHomeDerived(
            activeProfile = activeProfile,
            recommendations = recommendations,
            continueWatching = continueList,
            allowedCatalog = allowed,
            allowedLiveChannels = allowed.filter { it.type == MediaContentType.CHANNEL },
            allowedMovies = allowed.filter { it.type == MediaContentType.MOVIE },
            topTenItems = topTen,
            favoriteIds = favIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SilkTvHomeDerived(
            activeProfile = ViewerProfile(
                id = "main_profile",
                ownerUid = currentUserId,
                name = if (isGuestMode) "Viewer" else userDisplayName.ifBlank { "SilkTV" }
            ),
            recommendations = RecommendationEngine.recommend(
                SilkTvCatalog.allItems, emptyList(), emptySet(), false, MaturityRating.ADULT
            ),
            continueWatching = emptyList(),
            allowedCatalog = SilkTvCatalog.allItems,
            allowedLiveChannels = SilkTvCatalog.liveChannels,
            allowedMovies = SilkTvCatalog.movies,
            topTenItems = SilkTvCatalog.allItems.take(10),
            favoriteIds = emptySet()
        )
    )

    init {
        if (!isGuestMode) {
            viewModelScope.launch {
                repository!!.ensureUserBootstrapped(userDisplayName, initialLanguage.code)
            }
        }
        viewModelScope.launch {
            accountState.collect { ui ->
                val remoteLang = (ui as? UiState.Success)?.data?.preferredLanguage
                if (!remoteLang.isNullOrBlank()) {
                    _selectedLanguage.value = AppLanguage.fromCode(remoteLang)
                }
            }
        }
    }

    fun selectLanguage(language: AppLanguage) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            if (isGuestMode) guestStore.setLanguage(language)
            else repository!!.updateLanguage(language.code)
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun selectHub(hub: StreamProviderHub) {
        if (hub.isNativeHub) {
            _selectedHub.value = hub
        } else {
            _pendingPartnerHub.value = hub
        }
    }

    fun dismissPartnerHubDialog() {
        _pendingPartnerHub.value = null
    }

    fun openDetailSheet(item: StreamItem) {
        _detailSheetItem.value = item
    }

    fun dismissDetailSheet() {
        _detailSheetItem.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleOfflineMode(enabled: Boolean) {
        _offlineModeOnly.value = enabled
        _storageUsedBytes.value = downloadManager.totalUsedBytes()
    }

    fun toggleLowLatencyMode(enabled: Boolean) {
        _lowLatencyMode.value = enabled
    }

    fun localOfflineUri(contentId: String): Uri? = downloadManager.localUriIfCompleted(contentId)

    fun requestPlay(item: StreamItem) {
        _detailSheetItem.value = null
        val account = (accountState.value as? UiState.Success)?.data
        val hasPin = !account?.parentalPinHash.isNullOrBlank()
        if (hasPin && item.rating == MaturityRating.ADULT) {
            _pendingPinItem.value = item
            return
        }
        launchPlayback(item)
    }

    fun verifyPinAndPlay(pin: String): Boolean {
        val account = (accountState.value as? UiState.Success)?.data
        val storedHash = account?.parentalPinHash.orEmpty()
        if (storedHash.isBlank() || SilkTvRepository.hashPin(pin) == storedHash) {
            val item = _pendingPinItem.value
            _pendingPinItem.value = null
            if (item != null) launchPlayback(item)
            return true
        }
        return false
    }

    fun dismissPinDialog() {
        _pendingPinItem.value = null
    }

    private fun launchPlayback(item: StreamItem) {
        _activePlaybackItem.value = item
        val historyList = (historyState.value as? UiState.Success)?.data.orEmpty()
        val existing = historyList.firstOrNull { it.contentId == item.id }
        val profileId = derivedState.value.activeProfile.id
        viewModelScope.launch {
            if (isGuestMode) {
                guestStore.recordWatchProgress(item, profileId, existing?.positionSeconds ?: 0L, item.durationSeconds)
            } else {
                repository!!.recordWatchProgress(
                    item = item,
                    profileId = profileId,
                    positionSeconds = existing?.positionSeconds ?: 0L,
                    durationSeconds = item.durationSeconds,
                    existingCount = existing?.watchCount ?: 0L,
                    existsAlready = existing != null
                )
            }
        }
    }

    fun closePlayer() {
        _activePlaybackItem.value = null
    }

    fun savePlaybackProgress(item: StreamItem, positionSeconds: Long, durationSeconds: Long) {
        val historyList = (historyState.value as? UiState.Success)?.data.orEmpty()
        val existing = historyList.firstOrNull { it.contentId == item.id }
        val profileId = derivedState.value.activeProfile.id
        viewModelScope.launch {
            if (isGuestMode) {
                guestStore.recordWatchProgress(item, profileId, positionSeconds, durationSeconds)
            } else {
                repository!!.recordWatchProgress(
                    item = item,
                    profileId = profileId,
                    positionSeconds = positionSeconds,
                    durationSeconds = durationSeconds,
                    existingCount = existing?.watchCount ?: 0L,
                    existsAlready = existing != null
                )
            }
        }
    }

    fun toggleFavorite(item: StreamItem) {
        val profileId = derivedState.value.activeProfile.id
        val isFav = item.id in derivedState.value.favoriteIds
        viewModelScope.launch {
            if (isGuestMode) guestStore.toggleFavorite(item, profileId)
            else repository!!.toggleFavorite(item, profileId, isFav)
        }
    }

    fun startDownload(item: StreamItem, liveUnsupportedMessage: String) {
        if (!item.isDownloadable) {
            _toastMessage.value = liveUnsupportedMessage
            return
        }
        val existingRecords = (downloadsState.value as? UiState.Success)?.data.orEmpty()
        var exists = existingRecords.any { it.contentId == item.id }
        downloadManager.startDownload(item) { fileName, sizeBytes, status ->
            if (isGuestMode) {
                guestStore.upsertDownload(item, fileName, sizeBytes, status)
            } else {
                repository!!.upsertDownloadRecord(item, fileName, sizeBytes, status, existsAlready = exists)
                exists = true
            }
            _storageUsedBytes.value = downloadManager.totalUsedBytes()
        }
    }

    fun cancelDownload(contentId: String) {
        downloadManager.cancelDownload(contentId)
        viewModelScope.launch {
            if (isGuestMode) guestStore.deleteDownload(contentId)
            else repository!!.deleteDownloadRecord(contentId)
            _storageUsedBytes.value = downloadManager.totalUsedBytes()
        }
    }

    fun deleteDownload(contentId: String) {
        downloadManager.deleteLocalFile(contentId)
        viewModelScope.launch {
            if (isGuestMode) guestStore.deleteDownload(contentId)
            else repository!!.deleteDownloadRecord(contentId)
            _storageUsedBytes.value = downloadManager.totalUsedBytes()
        }
    }

    fun switchProfile(profileId: String) {
        viewModelScope.launch {
            if (isGuestMode) guestStore.setActiveProfile(profileId)
            else repository!!.updateActiveProfile(profileId)
        }
    }

    fun createProfile(name: String, avatarKey: String, kidsMode: Boolean, maturityLimit: MaturityRating) {
        viewModelScope.launch {
            if (isGuestMode) {
                guestStore.createProfile(name, avatarKey, kidsMode, maturityLimit)
            } else {
                val result = repository!!.createProfile(name, avatarKey, kidsMode, maturityLimit)
                result.onSuccess { newId -> repository.updateActiveProfile(newId) }
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            if (isGuestMode) {
                guestStore.deleteProfile(profileId)
            } else {
                repository!!.deleteProfile(profileId)
                if (derivedState.value.activeProfile.id == profileId) {
                    repository.updateActiveProfile("main_profile")
                }
            }
        }
    }

    fun setParentalPin(pin: String?) {
        viewModelScope.launch {
            if (isGuestMode) {
                val hash = if (pin.isNullOrBlank()) null else SilkTvRepository.hashPin(pin)
                guestStore.setParentalPinHash(hash)
            } else {
                repository!!.updateParentalPin(pin)
            }
        }
    }

    fun clearHistory() {
        val entries = (historyState.value as? UiState.Success)?.data.orEmpty()
        if (entries.isEmpty()) return
        viewModelScope.launch {
            if (isGuestMode) guestStore.clearHistory()
            else repository!!.clearWatchHistory(entries)
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        downloadManager.clearActiveJobs()
    }
}
