package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.SilkTvRepository
import com.example.data.local.LocalGuestStore
import com.example.data.model.UiState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.configuredFirebaseAuth
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutUser
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.PartnerHubDialog
import com.example.ui.components.TitleDetailSheet
import com.example.ui.player.PlayerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.state.LOCAL_GUEST_UID
import com.example.ui.state.SilkTvViewModel
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkCoralContainer
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkSurface
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary
import com.example.ui.theme.SilkTvTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class SilkTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(Icons.Filled.Home, Icons.Outlined.Home),
    LIVE_TV(Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
    SEARCH(Icons.Filled.Search, Icons.Outlined.Search),
    DOWNLOADS(Icons.Filled.Download, Icons.Outlined.Download),
    PROFILES(Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SilkTvTheme {
                SilkTvAppRoot()
            }
        }
    }
}

@Composable
private fun SilkTvAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guestStore = remember(context) { LocalGuestStore(context.applicationContext) }
    val guestSnap by guestStore.snapshotFlow.collectAsStateWithLifecycle(initialValue = null)
    val firebaseAuth = remember(context) { configuredFirebaseAuth(context.applicationContext) }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth?.currentUser) }
    var preAuthLanguage by remember { mutableStateOf(AppLanguage.EN) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose {}
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    val isGuestActive = guestSnap?.guestModeEnabled == true

    when {
        user != null -> {
            key(user.uid) {
                SilkTvShell(
                    sessionKey = user.uid,
                    isGuestMode = false,
                    userDisplayName = user.displayName ?: "SilkTV",
                    userEmail = user.email,
                    initialLanguage = preAuthLanguage,
                    guestStore = guestStore,
                    onExitGuestToAuth = {}
                )
            }
        }
        isGuestActive -> {
            key(LOCAL_GUEST_UID) {
                SilkTvShell(
                    sessionKey = LOCAL_GUEST_UID,
                    isGuestMode = true,
                    userDisplayName = "Viewer",
                    userEmail = null,
                    initialLanguage = guestSnap?.language ?: preAuthLanguage,
                    guestStore = guestStore,
                    onExitGuestToAuth = {
                        scope.launch { guestStore.setGuestModeEnabled(false) }
                    }
                )
            }
        }
        else -> {
            CompositionLocalProvider(LocalAppStrings provides stringsFor(preAuthLanguage)) {
                AuthScreen(
                    selectedLanguage = preAuthLanguage,
                    onLanguageSelected = { lang ->
                        preAuthLanguage = lang
                        scope.launch { guestStore.setLanguage(lang) }
                    },
                    onAuthSuccess = { currentUser = firebaseAuth?.currentUser },
                    onContinueAsGuest = {
                        scope.launch { guestStore.setGuestModeEnabled(true) }
                    }
                )
            }
        }
    }
}

@Composable
private fun SilkTvShell(
    sessionKey: String,
    isGuestMode: Boolean,
    userDisplayName: String,
    userEmail: String?,
    initialLanguage: AppLanguage,
    guestStore: LocalGuestStore,
    onExitGuestToAuth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SilkTvViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (isGuestMode) {
                    null
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    SilkTvRepository(FirebaseFirestore.getInstance(databaseId))
                }
                SilkTvViewModel(
                    repository = repo,
                    guestStore = guestStore,
                    appContext = app.applicationContext,
                    currentUserId = sessionKey,
                    userDisplayName = userDisplayName,
                    initialLanguage = initialLanguage
                )
            }
        }
    )

    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val derived by viewModel.derivedState.collectAsStateWithLifecycle()
    val accountUi by viewModel.accountState.collectAsStateWithLifecycle()
    val profilesUi by viewModel.profilesState.collectAsStateWithLifecycle()
    val favoritesUi by viewModel.favoritesState.collectAsStateWithLifecycle()
    val historyUi by viewModel.historyState.collectAsStateWithLifecycle()
    val downloadsUi by viewModel.downloadsState.collectAsStateWithLifecycle()
    val activeDownloadProgress by viewModel.activeDownloadProgress.collectAsStateWithLifecycle()
    val storageUsedBytes by viewModel.storageUsedBytes.collectAsStateWithLifecycle()
    val offlineModeOnly by viewModel.offlineModeOnly.collectAsStateWithLifecycle()
    val lowLatencyMode by viewModel.lowLatencyMode.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val selectedHub by viewModel.selectedHub.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activePlaybackItem by viewModel.activePlaybackItem.collectAsStateWithLifecycle()
    val detailSheetItem by viewModel.detailSheetItem.collectAsStateWithLifecycle()
    val pendingPinItem by viewModel.pendingPinItem.collectAsStateWithLifecycle()
    val pendingPartnerHub by viewModel.pendingPartnerHub.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val strings = stringsFor(language)
    var currentTab by remember { mutableStateOf(SilkTab.HOME) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        val playingItem = activePlaybackItem
        if (playingItem != null) {
            PlayerScreen(
                item = playingItem,
                localOfflineUri = viewModel.localOfflineUri(playingItem.id),
                isFavorite = playingItem.id in derived.favoriteIds,
                lowLatencyMode = lowLatencyMode,
                relatedItems = derived.allowedCatalog.filter { it.id != playingItem.id },
                onToggleLowLatency = viewModel::toggleLowLatencyMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onDownload = { viewModel.startDownload(it, strings.downloadLiveUnsupported) },
                onSelectRelated = { viewModel.requestPlay(it) },
                onSaveProgress = viewModel::savePlaybackProgress,
                onClose = viewModel::closePlayer
            )
        } else {
            val tabLabel: (SilkTab) -> String = { tab ->
                when (tab) {
                    SilkTab.HOME -> strings.navHome
                    SilkTab.LIVE_TV -> strings.navLiveTv
                    SilkTab.SEARCH -> strings.navSearch
                    SilkTab.DOWNLOADS -> strings.navDownloads
                    SilkTab.PROFILES -> strings.navProfiles
                }
            }

            val contentBody: @Composable (Modifier) -> Unit = { bodyModifier ->
                Box(modifier = bodyModifier) {
                    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            SilkTab.HOME -> HomeScreen(
                                derived = derived,
                                language = language,
                                selectedHub = selectedHub,
                                offlineModeOnly = offlineModeOnly,
                                isDownloaded = { viewModel.localOfflineUri(it) != null },
                                onLanguageCycle = {
                                    val next = AppLanguage.entries[(language.ordinal + 1) % AppLanguage.entries.size]
                                    viewModel.selectLanguage(next)
                                },
                                onHubClick = viewModel::selectHub,
                                onOpenSearch = { currentTab = SilkTab.SEARCH },
                                onOpenLiveTv = { currentTab = SilkTab.LIVE_TV },
                                onOpenProfiles = { currentTab = SilkTab.PROFILES },
                                onPlay = viewModel::requestPlay,
                                onOpenDetails = viewModel::openDetailSheet,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDownload = { viewModel.startDownload(it, strings.downloadLiveUnsupported) }
                            )

                            SilkTab.LIVE_TV -> LiveTvScreen(
                                channels = derived.allowedLiveChannels,
                                selectedCategory = selectedCategory,
                                favoriteIds = derived.favoriteIds,
                                onSelectCategory = viewModel::selectCategory,
                                onPlay = viewModel::requestPlay,
                                onToggleFavorite = viewModel::toggleFavorite
                            )

                            SilkTab.SEARCH -> SearchScreen(
                                query = searchQuery,
                                catalog = derived.allowedCatalog,
                                favoriteIds = derived.favoriteIds,
                                onQueryChange = viewModel::updateSearchQuery,
                                onPlay = viewModel::requestPlay,
                                onToggleFavorite = viewModel::toggleFavorite
                            )

                            SilkTab.DOWNLOADS -> DownloadsScreen(
                                records = (downloadsUi as? UiState.Success)?.data.orEmpty(),
                                activeProgress = activeDownloadProgress,
                                storageUsedBytes = storageUsedBytes,
                                offlineModeOnly = offlineModeOnly,
                                isLocalAvailable = { viewModel.localOfflineUri(it) != null },
                                onToggleOfflineMode = viewModel::toggleOfflineMode,
                                onPlay = viewModel::requestPlay,
                                onStartDownload = { viewModel.startDownload(it, strings.downloadLiveUnsupported) },
                                onCancelDownload = viewModel::cancelDownload,
                                onDeleteDownload = viewModel::deleteDownload
                            )

                            SilkTab.PROFILES -> ProfilesScreen(
                                profiles = (profilesUi as? UiState.Success)?.data.orEmpty().ifEmpty { listOf(derived.activeProfile) },
                                activeProfile = derived.activeProfile,
                                favorites = (favoritesUi as? UiState.Success)?.data.orEmpty(),
                                history = (historyUi as? UiState.Success)?.data.orEmpty(),
                                selectedLanguage = language,
                                hasParentalPin = !(accountUi as? UiState.Success)?.data?.parentalPinHash.isNullOrBlank(),
                                isGuestMode = isGuestMode,
                                userEmail = userEmail,
                                onConnectGoogle = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            scope.launch { guestStore.setGuestModeEnabled(false) }
                                        },
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onAuthCancelled = {}
                                    )
                                },
                                onSwitchProfile = viewModel::switchProfile,
                                onCreateProfile = viewModel::createProfile,
                                onDeleteProfile = viewModel::deleteProfile,
                                onLanguageSelected = viewModel::selectLanguage,
                                onSetParentalPin = viewModel::setParentalPin,
                                onPlay = viewModel::requestPlay,
                                onClearHistory = viewModel::clearHistory,
                                onSignOut = {
                                    if (isGuestMode) {
                                        onExitGuestToAuth()
                                    } else {
                                        signOutUser(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                if (useRail) {
                    Scaffold(
                        containerColor = SilkObsidian,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavigationRail(containerColor = SilkSurface) {
                                SilkTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel(tab)
                                            )
                                        },
                                        label = { Text(tabLabel(tab)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = SilkCoral,
                                            selectedTextColor = SilkTextPrimary,
                                            indicatorColor = SilkCoralContainer,
                                            unselectedIconColor = SilkTextSecondary,
                                            unselectedTextColor = SilkTextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                            contentBody(Modifier.weight(1f).fillMaxSize())
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = SilkObsidian,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar(
                                containerColor = SilkSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                SilkTab.entries.forEach { tab ->
                                    val selected = tab == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel(tab)
                                            )
                                        },
                                        label = { Text(tabLabel(tab)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = SilkCoral,
                                            selectedTextColor = SilkTextPrimary,
                                            indicatorColor = SilkCoralContainer,
                                            unselectedIconColor = SilkTextSecondary,
                                            unselectedTextColor = SilkTextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        contentBody(
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            }
        }

        val detail = detailSheetItem
        if (detail != null) {
            TitleDetailSheet(
                item = detail,
                isFavorite = detail.id in derived.favoriteIds,
                isDownloaded = viewModel.localOfflineUri(detail.id) != null,
                similarItems = derived.allowedCatalog.filter {
                    it.id != detail.id && (it.category == detail.category || it.countryCode == detail.countryCode)
                },
                onPlay = { viewModel.requestPlay(it) },
                onToggleFavorite = viewModel::toggleFavorite,
                onDownload = { viewModel.startDownload(it, strings.downloadLiveUnsupported) },
                onDismiss = viewModel::dismissDetailSheet
            )
        }

        if (pendingPinItem != null) {
            ParentalPinDialog(
                title = strings.pinLockedContent,
                confirmLabel = strings.watchNow,
                errorText = pinError,
                onDismiss = {
                    pinError = null
                    viewModel.dismissPinDialog()
                },
                onSubmitPin = { entered ->
                    val ok = viewModel.verifyPinAndPlay(entered)
                    pinError = if (ok) null else strings.pinMismatch
                }
            )
        }

        val hub = pendingPartnerHub
        if (hub != null) {
            PartnerHubDialog(
                hub = hub,
                language = language,
                onOpenOfficial = {
                    val launchIntent = hub.packageName?.let { pkg ->
                        context.packageManager.getLaunchIntentForPackage(pkg)
                    }
                    val targetIntent = launchIntent ?: hub.officialUrl?.let { url ->
                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    }
                    if (targetIntent != null) {
                        runCatching { context.startActivity(targetIntent) }
                    }
                    viewModel.dismissPartnerHubDialog()
                },
                onDismiss = viewModel::dismissPartnerHubDialog
            )
        }
    }
}
