package com.example.data.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import com.example.data.model.AlbumEntity
import com.example.data.model.MediaItemEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class FirestoreSyncResult(
    val uploadedCount: Int,
    val deduplicatedCount: Int,
    val syncedIds: List<String>
)

class FirestoreCloudSyncRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Akun pengguna berubah; membatalkan operasi lintas pengguna." }
        }
        return uid
    }

    fun observeCloudMedia(userId: String): Flow<List<CloudMediaItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/media"
        emitAll(
            db.collection("users").document(uid).collection("media")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudMediaItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.dateTakenMs }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudAlbums(userId: String): Flow<List<CloudAlbum>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/albums"
        emitAll(
            db.collection("users").document(uid).collection("albums")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAlbum::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncMediaAndAlbumsToCloud(
        userId: String,
        localItems: List<MediaItemEntity>,
        localAlbums: List<AlbumEntity>,
        existingCloudMedia: List<CloudMediaItem>,
        onProgress: (Int, Int, String) -> Unit
    ): Result<FirestoreSyncResult> {
        var currentPath = "users/$userId/media"
        return try {
            val uid = requireUserId(userId)

            // Sync custom albums first
            localAlbums.forEach { album ->
                val sanitizedId = sanitizeFirestoreId(album.id)
                val albumRef = db.collection("users").document(uid)
                    .collection("albums").document(sanitizedId)
                currentPath = albumRef.path
                val existingSnap = albumRef.get().await()
                val itemCount = localItems.count { it.albumId == album.id }.toLong()
                val safeName = album.name.trim().take(60).ifEmpty { "Album" }

                if (existingSnap.exists()) {
                    albumRef.update(
                        mapOf(
                            "name" to safeName,
                            "pinned" to album.isPinned,
                            "itemCount" to itemCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    albumRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to safeName,
                            "pinned" to album.isPinned,
                            "itemCount" to itemCount,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val existingCloudById = existingCloudMedia.associateBy { it.id }
            val existingCloudHashes = existingCloudMedia
                .mapNotNull { it.sha256Hash.takeIf { h -> h.isNotBlank() } }
                .toMutableSet()

            var uploadedCount = 0
            var deduplicatedCount = 0
            val syncedIds = mutableListOf<String>()

            localItems.forEachIndexed { index, item ->
                onProgress(index + 1, localItems.size, item.displayName)
                val docId = sanitizeFirestoreId(item.id)
                val docRef = db.collection("users").document(uid)
                    .collection("media").document(docId)
                currentPath = docRef.path

                val alreadyExistsById = existingCloudById[docId] != null
                val alreadyExistsByHash = !alreadyExistsById &&
                    item.sha256Hash.isNotBlank() &&
                    existingCloudHashes.contains(item.sha256Hash)

                if (alreadyExistsByHash) {
                    deduplicatedCount++
                    syncedIds.add(item.id)
                } else if (alreadyExistsById) {
                    docRef.update(
                        mapOf(
                            "displayName" to item.displayName.take(180).ifEmpty { "Media" },
                            "favorite" to item.isFavorite,
                            "trashed" to item.isTrashed,
                            "locked" to item.isLocked,
                            "albumId" to item.albumId?.let(::sanitizeFirestoreId),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null }
                    ).await()
                    syncedIds.add(item.id)
                } else {
                    val previewBase64 = createCompactWebpPreviewBase64(item)
                    val payload = mapOf(
                        "userId" to uid,
                        "displayName" to item.displayName.take(180).ifEmpty { "Media" },
                        "mimeType" to item.mimeType.take(80).ifEmpty { "image/jpeg" },
                        "formatName" to item.formatName.take(24).ifEmpty { "JPEG" },
                        "video" to item.isVideo,
                        "favorite" to item.isFavorite,
                        "trashed" to item.isTrashed,
                        "locked" to item.isLocked,
                        "sizeBytes" to item.sizeBytes.coerceAtLeast(0L),
                        "width" to item.width.toLong().coerceAtLeast(0L),
                        "height" to item.height.toLong().coerceAtLeast(0L),
                        "durationMs" to item.durationMs.coerceAtLeast(0L),
                        "dateTakenMs" to item.dateTakenMs.coerceAtLeast(0L),
                        "sha256Hash" to item.sha256Hash.take(64),
                        "albumId" to item.albumId?.let(::sanitizeFirestoreId),
                        "cameraModel" to item.cameraModel?.take(100),
                        "exposureInfo" to item.exposureInfo?.take(120),
                        "locationLabel" to item.locationLabel?.take(80),
                        "previewBase64" to previewBase64,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>

                    docRef.set(payload).await()
                    if (item.sha256Hash.isNotBlank()) {
                        existingCloudHashes.add(item.sha256Hash)
                    }
                    uploadedCount++
                    syncedIds.add(item.id)
                }
            }

            Result.success(
                FirestoreSyncResult(
                    uploadedCount = uploadedCount,
                    deduplicatedCount = deduplicatedCount,
                    syncedIds = syncedIds
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudMedia(userId: String, mediaId: String): Result<Unit> {
        val docId = sanitizeFirestoreId(mediaId)
        val path = "users/$userId/media/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .collection("media").document(docId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun createCompactWebpPreviewBase64(item: MediaItemEntity): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(item.uriString)
                val bitmap: Bitmap = if (item.isVideo) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(800_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } finally {
                        runCatching { retriever.release() }
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                    var sample = 1
                    while ((bounds.outWidth / sample) > 360 || (bounds.outHeight / sample) > 360) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                } ?: return@runCatching null

                val maxSide = maxOf(bitmap.width, bitmap.height)
                val scaled = if (maxSide > 320) {
                    val scale = 320f / maxSide.toFloat()
                    Bitmap.createScaledBitmap(
                        bitmap,
                        (bitmap.width * scale).toInt().coerceAtLeast(1),
                        (bitmap.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== bitmap) bitmap.recycle() }
                } else bitmap

                val baos = ByteArrayOutputStream()
                val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                scaled.compress(compressFormat, 70, baos)
                scaled.recycle()

                val bytes = baos.toByteArray()
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                if (b64.length <= 155_000) b64 else null
            }.getOrNull()
        }

    private fun sanitizeFirestoreId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "item_${System.currentTimeMillis()}" }
    }
}
