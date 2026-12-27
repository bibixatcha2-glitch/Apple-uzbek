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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.SilkTvCatalog
import com.example.data.model.FavoriteEntry
import com.example.data.model.MaturityRating
import com.example.data.model.StreamItem
import com.example.data.model.ViewerProfile
import com.example.data.model.WatchHistoryEntry
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ParentalPinDialog
import com.example.ui.theme.SilkAmber
import com.example.ui.theme.SilkCoral
import com.example.ui.theme.SilkCyan
import com.example.ui.theme.SilkEmerald
import com.example.ui.theme.SilkObsidian
import com.example.ui.theme.SilkOutline
import com.example.ui.theme.SilkSurfaceHigh
import com.example.ui.theme.SilkTextPrimary
import com.example.ui.theme.SilkTextSecondary

@Composable
fun ProfilesScreen(
    profiles: List<ViewerProfile>,
    activeProfile: ViewerProfile,
    favorites: List<FavoriteEntry>,
    history: List<WatchHistoryEntry>,
    selectedLanguage: AppLanguage,
    hasParentalPin: Boolean,
    isGuestMode: Boolean,
    userEmail: String?,
    onConnectGoogle: () -> Unit,
    onSwitchProfile: (String) -> Unit,
    onCreateProfile: (name: String, avatarKey: String, kidsMode: Boolean, maturityLimit: MaturityRating) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onSetParentalPin: (String?) -> Unit,
    onPlay: (StreamItem) -> Unit,
    onClearHistory: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showAddProfile by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SilkObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.profilesTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = SilkTextPrimary
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilkTextSecondary
                        )
                    } else if (isGuestMode) {
                        Text(
                            text = strings.guestModeBadge,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilkAmber
                        )
                    }
                }
                if (!isGuestMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SilkEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SilkEmerald.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = SilkEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.cloudSynced,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilkEmerald
                            )
                        }
                    }
                }
            }
        }

        if (isGuestMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SilkCoral.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SilkCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CloudDone, contentDescription = null, tint = SilkCoral)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.guestModeBadge, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                                Text(strings.guestModeDesc, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
                            }
                        }
                        Button(
                            onClick = onConnectGoogle,
                            colors = ButtonDefaults.buttonColors(containerColor = SilkCoral),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upgrade_google_sync_button")
                        ) {
                            Text(strings.syncWithGoogle)
                        }
                    }
                }
            }
        }

        // Profiles Carousel
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(profiles, key = { it.id }) { profile ->
                    val isActive = profile.id == activeProfile.id
                    val avatarColor = avatarColorFor(profile.avatarKey, profile.kidsMode)
                    Surface(
                        onClick = { onSwitchProfile(profile.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isActive) avatarColor.copy(alpha = 0.2f) else SilkSurfaceHigh,
                        border = BorderStroke(
                            width = if (isActive) 2.dp else 1.dp,
                            color = if (isActive) avatarColor else SilkOutline
                        ),
                        modifier = Modifier
                            .width(124.dp)
                            .testTag("profile_card_${profile.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(avatarColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (profile.kidsMode) {
                                    Icon(
                                        Icons.Filled.ChildCare,
                                        contentDescription = strings.kidsMode,
                                        tint = SilkObsidian,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Text(
                                        text = profile.name.take(1).uppercase().ifBlank { "S" },
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = SilkTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isActive) strings.activeProfileBadge else profile.maturityLimit,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) avatarColor else SilkTextSecondary
                            )
                            if (profile.id != "main_profile") {
                                IconButton(
                                    onClick = { onDeleteProfile(profile.id) }
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = strings.delete,
                                        tint = SilkTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        onClick = { showAddProfile = true },
                        shape = RoundedCornerShape(18.dp),
                        color = SilkSurfaceHigh,
                        border = BorderStroke(1.dp, SilkOutline),
                        modifier = Modifier
                            .width(124.dp)
                            .height(142.dp)
                            .testTag("add_profile_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SilkCoral.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = strings.addProfile, tint = SilkCoral)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.addProfile,
                                style = MaterialTheme.typography.labelLarge,
                                color = SilkTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Language Switcher Card (EN / RU / UZ)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SilkSurfaceHigh,
                border = BorderStroke(1.dp, SilkOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = SilkCyan)
                        Text(strings.language, style = MaterialTheme.typography.titleMedium, color = SilkTextPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = lang == selectedLanguage
                            Surface(
                                onClick = { onLanguageSelected(lang) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) SilkCoral else SilkObsidian,
                                border = BorderStroke(1.dp, if (selected) SilkCoral else SilkOutline),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_lang_${lang.code}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) SilkTextPrimary else SilkTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Parental Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SilkSurfaceHigh,
                border = BorderStroke(1.dp, if (hasParentalPin) SilkAmber else SilkOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SilkAmber)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.parentalControls, style = MaterialTheme.typography.titleMedium, color = SilkTextPrimary)
                            Text(
                                text = if (hasParentalPin) strings.pinProtected else strings.setPin,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasParentalPin) SilkAmber else SilkTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showPinDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SilkAmber, contentColor = SilkObsidian),
                            modifier = Modifier.testTag("set_pin_button")
                        ) {
                            Text(if (hasParentalPin) strings.changePin else strings.setPin)
                        }
                        if (hasParentalPin) {
                            OutlinedButton(
                                onClick = { onSetParentalPin(null) },
                                modifier = Modifier.testTag("remove_pin_button")
                            ) {
                                Text(strings.removePin)
                            }
                        }
                    }
                }
            }
        }

        // Favorites List
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = SilkCoral)
                Text(
                    text = "${strings.favorites} (${favorites.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = SilkTextPrimary
                )
            }
        }
        if (favorites.isEmpty()) {
            item {
                Text(strings.noFavorites, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
            }
        } else {
            items(favorites.take(8), key = { it.contentId }) { fav ->
                val item = SilkTvCatalog.findById(fav.contentId)
                Surface(
                    onClick = { if (item != null) onPlay(item) },
                    shape = RoundedCornerShape(12.dp),
                    color = SilkSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fav.title, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                            Text(fav.contentType, style = MaterialTheme.typography.labelSmall, color = SilkTextSecondary)
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = strings.watchNow, tint = SilkCoral)
                    }
                }
            }
        }

        // Watch History List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = SilkCyan)
                    Text(
                        text = "${strings.watchHistory} (${history.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = SilkTextPrimary
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearHistory) {
                        Text(strings.clearHistory, color = SilkCoral)
                    }
                }
            }
        }
        if (history.isEmpty()) {
            item {
                Text(strings.noHistory, style = MaterialTheme.typography.bodyMedium, color = SilkTextSecondary)
            }
        } else {
            items(history.take(8), key = { it.contentId }) { entry ->
                val item = SilkTvCatalog.findById(entry.contentId)
                Surface(
                    onClick = { if (item != null) onPlay(item) },
                    shape = RoundedCornerShape(12.dp),
                    color = SilkSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, color = SilkTextPrimary)
                            Text(
                                text = "${entry.category} • ${entry.countryCode} • ×${entry.watchCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SilkTextSecondary
                            )
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = strings.watchNow, tint = SilkCyan)
                    }
                }
            }
        }

        // Sign Out
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, SilkCoral.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SilkCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut, style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showAddProfile) {
        AddProfileDialog(
            onDismiss = { showAddProfile = false },
            onCreate = { name, avatar, kids, limit ->
                onCreateProfile(name, avatar, kids, limit)
                showAddProfile = false
            }
        )
    }

    if (showPinDialog) {
        ParentalPinDialog(
            title = if (hasParentalPin) strings.changePin else strings.setPin,
            confirmLabel = strings.create,
            onDismiss = { showPinDialog = false },
            onSubmitPin = { pin ->
                onSetParentalPin(pin)
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun AddProfileDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, avatarKey: String, kidsMode: Boolean, maturityLimit: MaturityRating) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var kidsMode by remember { mutableStateOf(false) }
    var selectedAvatar by remember { mutableStateOf("cinema") }
    var limit by remember { mutableStateOf(MaturityRating.PG13) }
    val avatarKeys = listOf("cinema", "star", "ocean", "amber")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SilkSurfaceHigh,
        title = { Text(strings.addProfile, color = SilkTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text(strings.profileName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatarKeys.forEach { key ->
                        val col = avatarColorFor(key, key == "star")
                        Surface(
                            onClick = { selectedAvatar = key },
                            shape = CircleShape,
                            color = col,
                            border = BorderStroke(if (selectedAvatar == key) 3.dp else 0.dp, Color.White),
                            modifier = Modifier.size(48.dp)
                        ) {}
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.kidsMode, color = SilkTextPrimary)
                    Switch(
                        checked = kidsMode,
                        onCheckedChange = { kidsMode = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SilkEmerald)
                    )
                }
                if (!kidsMode) {
                    Text(strings.maturityLimit, style = MaterialTheme.typography.labelLarge, color = SilkTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MaturityRating.entries.forEach { rating ->
                            val selected = rating == limit
                            Surface(
                                onClick = { limit = rating },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) SilkCoral else SilkObsidian,
                                border = BorderStroke(1.dp, if (selected) SilkCoral else SilkOutline)
                            ) {
                                Text(
                                    text = rating.label,
                                    color = SilkTextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), selectedAvatar, kidsMode, if (kidsMode) MaturityRating.ALL else limit) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SilkCoral)
            ) {
                Text(strings.create)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

private fun avatarColorFor(key: String, kidsMode: Boolean): Color = when {
    kidsMode -> SilkEmerald
    key == "ocean" -> SilkCyan
    key == "amber" -> SilkAmber
    key == "star" -> SilkEmerald
    else -> SilkCoral
}
