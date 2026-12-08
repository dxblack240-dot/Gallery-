package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AlbumEntity
import com.example.data.model.MediaItemEntity
import com.example.data.model.SyncLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GalleryDao {
    @Query("SELECT * FROM media_items WHERE isTrashed = 0 AND isLocked = 0 ORDER BY dateTakenMs DESC, dateAddedMs DESC")
    fun observeActiveMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isTrashed = 1 ORDER BY trashedAtMs DESC")
    fun observeTrashedMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isLocked = 1 AND isTrashed = 0 ORDER BY dateTakenMs DESC")
    fun observeLockedMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isTrashed = 0 AND isLocked = 0")
    suspend fun getAllActiveMediaSnapshot(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getMediaById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE sha256Hash = :hash AND isTrashed = 0 LIMIT 1")
    suspend fun findBySha256(hash: String): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSingleMedia(item: MediaItemEntity)

    @Update
    suspend fun updateMedia(item: MediaItemEntity)

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id IN (:ids)")
    suspend fun setFavorite(ids: List<String>, favorite: Boolean)

    @Query("UPDATE media_items SET isTrashed = 1, trashedAtMs = :trashedAtMs WHERE id IN (:ids)")
    suspend fun moveToTrash(ids: List<String>, trashedAtMs: Long)

    @Query("UPDATE media_items SET isTrashed = 0, trashedAtMs = NULL WHERE id IN (:ids)")
    suspend fun restoreFromTrash(ids: List<String>)

    @Query("UPDATE media_items SET isLocked = :locked WHERE id IN (:ids)")
    suspend fun setLocked(ids: List<String>, locked: Boolean)

    @Query("UPDATE media_items SET isLocked = :locked, uriString = :uriString, encryptedFilePath = :encryptedFilePath WHERE id = :id")
    suspend fun updateVaultEncryptionState(id: String, locked: Boolean, uriString: String, encryptedFilePath: String?)

    @Query("UPDATE media_items SET tagsCsv = :tagsCsv WHERE id = :id")
    suspend fun updateTags(id: String, tagsCsv: String)

    @Query("UPDATE media_items SET detectedLabelsCsv = :labelsCsv, detectedText = :text, faceCount = :faceCount, blurScore = :blurScore WHERE id = :id")
    suspend fun updateAnalysisMetadata(id: String, labelsCsv: String, text: String, faceCount: Int, blurScore: Float)

    @Query("UPDATE media_items SET albumId = :albumId WHERE id IN (:ids)")
    suspend fun assignAlbum(ids: List<String>, albumId: String?)

    @Query("UPDATE media_items SET albumId = :targetAlbumId WHERE albumId = :sourceAlbumId")
    suspend fun mergeAlbums(sourceAlbumId: String, targetAlbumId: String)

    @Query("UPDATE media_items SET cloudSyncState = :syncState, lastSyncedAtMs = :syncedAtMs WHERE id IN (:ids)")
    suspend fun updateCloudSyncState(ids: List<String>, syncState: String, syncedAtMs: Long)

    @Query("DELETE FROM media_items WHERE id IN (:ids)")
    suspend fun deletePermanently(ids: List<String>)

    @Query("DELETE FROM media_items WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Query("DELETE FROM media_items WHERE isTrashed = 1 AND trashedAtMs IS NOT NULL AND trashedAtMs < :cutoffMs")
    suspend fun purgeExpiredTrash(cutoffMs: Long)

    // Albums
    @Query("SELECT * FROM albums ORDER BY isPinned DESC, createdAtMs DESC")
    fun observeAlbums(): Flow<List<AlbumEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity)

    @Query("UPDATE albums SET name = :newName WHERE id = :albumId")
    suspend fun renameAlbum(albumId: String, newName: String)

    @Query("UPDATE albums SET isPinned = :pinned WHERE id = :albumId")
    suspend fun setAlbumPinned(albumId: String, pinned: Boolean)

    @Query("UPDATE albums SET isHidden = :hidden WHERE id = :albumId")
    suspend fun setAlbumHidden(albumId: String, hidden: Boolean)

    @Query("UPDATE albums SET groupName = :groupName WHERE id = :albumId")
    suspend fun setAlbumGroup(albumId: String, groupName: String?)

    @Query("UPDATE albums SET isEssential = :essential WHERE id = :albumId")
    suspend fun setAlbumEssential(albumId: String, essential: Boolean)

    @Query("UPDATE media_items SET albumId = NULL WHERE albumId = :albumId")
    suspend fun clearAlbumFromMedia(albumId: String)

    @Query("DELETE FROM albums WHERE id = :albumId")
    suspend fun deleteAlbum(albumId: String)

    // Sync logs
    @Query("SELECT * FROM sync_logs ORDER BY timestampMs DESC LIMIT 30")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLogEntity)
}
