package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudAlbum(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val pinned: Boolean = false,
    val itemCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMediaItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val mimeType: String = "image/jpeg",
    val formatName: String = "JPEG",
    val video: Boolean = false,
    val favorite: Boolean = false,
    val trashed: Boolean = false,
    val locked: Boolean = false,
    val sizeBytes: Long = 0L,
    val width: Long = 0L,
    val height: Long = 0L,
    val durationMs: Long = 0L,
    val dateTakenMs: Long = 0L,
    val sha256Hash: String = "",
    val albumId: String? = null,
    val cameraModel: String? = null,
    val exposureInfo: String? = null,
    val locationLabel: String? = null,
    val previewBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
