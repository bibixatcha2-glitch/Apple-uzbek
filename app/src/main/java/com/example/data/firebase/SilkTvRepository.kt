package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.DownloadRecord
import com.example.data.model.DownloadStatus
import com.example.data.model.FavoriteEntry
import com.example.data.model.MaturityRating
import com.example.data.model.StreamItem
import com.example.data.model.UserAccount
import com.example.data.model.ViewerProfile
import com.example.data.model.WatchHistoryEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class SilkTvRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.GET, path)
        )
    }

    fun observeProfiles(userId: String): Flow<List<ViewerProfile>> = flow {
        val path = "users/$userId/profiles"
        emitAll(
            db.collection("users").document(userId).collection("profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ViewerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteEntry>> = flow {
        val path = "users/$userId/favorites"
        emitAll(
            db.collection("users").document(userId).collection("favorites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FavoriteEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeHistory(userId: String): Flow<List<WatchHistoryEntry>> = flow {
        val path = "users/$userId/history"
        emitAll(
            db.collection("users").document(userId).collection("history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    fun observeDownloads(userId: String): Flow<List<DownloadRecord>> = flow {
        val path = "users/$userId/downloads"
        emitAll(
            db.collection("users").document(userId).collection("downloads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DownloadRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(userId, OperationType.LIST, path)
        )
    }

    suspend fun ensureUserBootstrapped(displayName: String, defaultLanguage: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifBlank { "SilkTV Viewer" }.take(60)
            val safeLang = if (defaultLanguage in listOf("en", "ru", "uz")) defaultLanguage else "en"
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val payload = mapOf(
                    "ownerUid" to uid,
                    "displayName" to safeName,
                    "preferredLanguage" to safeLang,
                    "activeProfileId" to "main_profile",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            val mainProfileRef = userRef.collection("profiles").document("main_profile")
            path = mainProfileRef.path
            if (!mainProfileRef.get().await().exists()) {
                mainProfileRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "name" to safeName.take(24),
                        "avatarKey" to "cinema",
                        "kidsMode" to false,
                        "maturityLimit" to "18+",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val kidsProfileRef = userRef.collection("profiles").document("kids_profile")
            path = kidsProfileRef.path
            if (!kidsProfileRef.get().await().exists()) {
                kidsProfileRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "name" to "Kids",
                        "avatarKey" to "star",
                        "kidsMode" to true,
                        "maturityLimit" to "ALL",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(languageCode: String): Result<Unit> =
        updateAccountFields(mapOf("preferredLanguage" to if (languageCode in listOf("en", "ru", "uz")) languageCode else "en"))

    suspend fun updateActiveProfile(profileId: String): Result<Unit> =
        updateAccountFields(mapOf("activeProfileId" to sanitizeId(profileId)))

    suspend fun updateParentalPin(pinRaw: String?): Result<Unit> {
        val hash = if (pinRaw.isNullOrBlank()) "" else hashPin(pinRaw)
        return updateAccountFields(mapOf("parentalPinHash" to hash))
    }

    private suspend fun updateAccountFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createProfile(
        name: String,
        avatarKey: String,
        kidsMode: Boolean,
        maturityLimit: MaturityRating
    ): Result<String> {
        var path = "users/unauthenticated/profiles"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(30)
            require(cleanName.isNotEmpty()) { "Profile name cannot be blank" }
            val safeAvatar = avatarKey.trim().ifBlank { "cinema" }.take(30)
            val safeLimit = if (kidsMode) "ALL" else maturityLimit.label
            val profileId = "prof_${System.currentTimeMillis()}"
            val ref = db.collection("users").document(uid).collection("profiles").document(profileId)
            path = ref.path
            ref.set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to cleanName,
                    "avatarKey" to safeAvatar,
                    "kidsMode" to kidsMode,
                    "maturityLimit" to safeLimit,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(profileId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfile(profileId: String): Result<Unit> {
        var path = "users/unauthenticated/profiles/$profileId"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeId(profileId)
            require(cleanId != "main_profile") { "Primary profile cannot be deleted" }
            val ref = db.collection("users").document(uid).collection("profiles").document(cleanId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(item: StreamItem, profileId: String, currentlyFavorite: Boolean): Result<Unit> {
        val cleanId = sanitizeId(item.id)
        var path = "users/unauthenticated/favorites/$cleanId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("favorites").document(cleanId)
            path = ref.path
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "ownerUid" to uid,
                        "profileId" to sanitizeId(profileId),
                        "contentId" to cleanId,
                        "contentType" to item.type.name,
                        "title" to item.title.take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordWatchProgress(
        item: StreamItem,
        profileId: String,
        positionSeconds: Long,
        durationSeconds: Long,
        existingCount: Long,
        existsAlready: Boolean
    ): Result<Unit> {
        val cleanId = sanitizeId(item.id)
        var path = "users/unauthenticated/history/$cleanId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("history").document(cleanId)
            path = ref.path
            val safePos = positionSeconds.coerceIn(0L, 86400L)
            val safeDur = durationSeconds.coerceIn(0L, 86400L)
            if (existsAlready) {
                ref.update(
                    mapOf(
                        "profileId" to sanitizeId(profileId),
                        "contentType" to item.type.name,
                        "title" to item.title.take(120),
                        "category" to item.category.take(40),
                        "countryCode" to item.countryCode.take(12),
                        "positionSeconds" to safePos,
                        "durationSeconds" to safeDur,
                        "watchCount" to (existingCount + 1L).coerceIn(1L, 100000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "ownerUid" to uid,
                        "profileId" to sanitizeId(profileId),
                        "contentId" to cleanId,
                        "contentType" to item.type.name,
                        "title" to item.title.take(120),
                        "category" to item.category.take(40),
                        "countryCode" to item.countryCode.take(12),
                        "positionSeconds" to safePos,
                        "durationSeconds" to safeDur,
                        "watchCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearWatchHistory(entries: List<WatchHistoryEntry>): Result<Unit> {
        var path = "users/unauthenticated/history"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("history")
            path = col.path
            entries.forEach { entry ->
                if (entry.contentId.isNotBlank()) {
                    col.document(sanitizeId(entry.contentId)).delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertDownloadRecord(
        item: StreamItem,
        localFileName: String,
        sizeBytes: Long,
        status: DownloadStatus,
        existsAlready: Boolean
    ): Result<Unit> {
        val cleanId = sanitizeId(item.id)
        var path = "users/unauthenticated/downloads/$cleanId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("downloads").document(cleanId)
            path = ref.path
            val safeSize = sizeBytes.coerceIn(0L, 20_000_000_000L)
            if (existsAlready) {
                ref.update(
                    mapOf(
                        "title" to item.title.take(120),
                        "qualityLabel" to item.qualityLabel.take(30),
                        "localFileName" to localFileName.take(160),
                        "sizeBytes" to safeSize,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "ownerUid" to uid,
                        "contentId" to cleanId,
                        "title" to item.title.take(120),
                        "qualityLabel" to item.qualityLabel.take(30),
                        "localFileName" to localFileName.take(160),
                        "sizeBytes" to safeSize,
                        "status" to status.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDownloadRecord(contentId: String): Result<Unit> {
        val cleanId = sanitizeId(contentId)
        var path = "users/unauthenticated/downloads/$cleanId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("downloads").document(cleanId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun sanitizeId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "default_id" }

        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(pin.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }
    }
}
