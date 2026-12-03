package com.example.data.cloud

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import com.example.data.model.AlbumEntity
import com.example.data.model.CloudSyncState
import com.example.data.model.MediaFormat
import com.example.data.model.MediaItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class CloudManifest(
    val version: Int = 1,
    val createdAtMs: Long,
    val encrypted: Boolean = true,
    val webpOptimized: Boolean = true,
    val albums: List<CloudAlbumMeta> = emptyList(),
    val items: List<CloudMediaMeta> = emptyList()
)

@Serializable
data class CloudAlbumMeta(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val isPinned: Boolean
)

@Serializable
data class CloudMediaMeta(
    val id: String,
    val blobHash: String,
    val displayName: String,
    val mimeType: String,
    val formatName: String,
    val isVideo: Boolean,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val dateTakenMs: Long,
    val albumId: String? = null,
    val isFavorite: Boolean = false,
    val cameraModel: String? = null,
    val exposureInfo: String? = null,
    val locationLabel: String? = null,
    val tagsCsv: String = ""
)

data class CloudBackupSummary(
    val exportedCount: Int,
    val deduplicatedCount: Int,
    val totalArchiveBytes: Long,
    val savedByDedupOrCompressionBytes: Long,
    val syncedItemIds: List<String>
)

data class CloudRestoreSummary(
    val restoredItems: List<MediaItemEntity>,
    val restoredAlbums: List<AlbumEntity>,
    val skippedDuplicates: Int
)

object EncryptedCloudBackupEngine {
    private val MAGIC_HEADER = byteArrayOf('O'.code.toByte(), 'G'.code.toByte(), 'C'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 100_000
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    suspend fun exportEncryptedBackup(
        context: Context,
        targetUri: Uri,
        passphrase: String,
        items: List<MediaItemEntity>,
        albums: List<AlbumEntity>,
        optimizePhotosToWebP: Boolean,
        onProgress: (current: Int, total: Int, label: String) -> Unit
    ): Result<CloudBackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 6) { "Kata sandi enkripsi minimal 6 karakter." }
            require(items.isNotEmpty()) { "Belum ada media aktif untuk dicadangkan." }

            val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
            val secretKey = deriveAesKey(passphrase, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
            }

            val writtenHashes = mutableSetOf<String>()
            var deduplicatedCount = 0
            var savedBytes = 0L
            val exportedMeta = mutableListOf<CloudMediaMeta>()
            val syncedIds = mutableListOf<String>()

            context.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                rawOut.write(MAGIC_HEADER)
                rawOut.write(salt)
                rawOut.write(iv)

                CipherOutputStream(rawOut, cipher).use { cipherOut ->
                    ZipOutputStream(cipherOut).use { zipOut ->
                        zipOut.setLevel(5)

                        items.forEachIndexed { index, item ->
                            onProgress(index + 1, items.size, item.displayName)
                            val uri = Uri.parse(item.uriString)
                            val mediaBytes = readBytesForBackup(
                                context = context,
                                uri = uri,
                                item = item,
                                optimizePhotosToWebP = optimizePhotosToWebP
                            )
                            if (mediaBytes != null) {
                                val (payloadBytes, finalMime, finalFormat, finalName, bytesSaved) = mediaBytes
                                savedBytes += bytesSaved
                                val blobHash = sha256Hex(payloadBytes)

                                if (writtenHashes.add(blobHash)) {
                                    zipOut.putNextEntry(ZipEntry("blobs/$blobHash"))
                                    zipOut.write(payloadBytes)
                                    zipOut.closeEntry()
                                } else {
                                    deduplicatedCount++
                                    savedBytes += payloadBytes.size.toLong()
                                }

                                exportedMeta.add(
                                    CloudMediaMeta(
                                        id = item.id,
                                        blobHash = blobHash,
                                        displayName = finalName,
                                        mimeType = finalMime,
                                        formatName = finalFormat,
                                        isVideo = item.isVideo,
                                        width = item.width,
                                        height = item.height,
                                        durationMs = item.durationMs,
                                        dateTakenMs = item.dateTakenMs,
                                        albumId = item.albumId,
                                        isFavorite = item.isFavorite,
                                        cameraModel = item.cameraModel,
                                        exposureInfo = item.exposureInfo,
                                        locationLabel = item.locationLabel,
                                        tagsCsv = item.tagsCsv
                                    )
                                )
                                syncedIds.add(item.id)
                            }
                        }

                        val manifest = CloudManifest(
                            createdAtMs = System.currentTimeMillis(),
                            encrypted = true,
                            webpOptimized = optimizePhotosToWebP,
                            albums = albums.map {
                                CloudAlbumMeta(
                                    id = it.id,
                                    name = it.name,
                                    createdAtMs = it.createdAtMs,
                                    isPinned = it.isPinned
                                )
                            },
                            items = exportedMeta
                        )
                        val manifestBytes = json.encodeToString(manifest).toByteArray(Charsets.UTF_8)
                        zipOut.putNextEntry(ZipEntry("manifest.json"))
                        zipOut.write(manifestBytes)
                        zipOut.closeEntry()
                    }
                }
            } ?: error("Gagal membuka tujuan penyimpanan cloud.")

            val archiveSize = runCatching {
                context.contentResolver.openAssetFileDescriptor(targetUri, "r")?.use { it.length } ?: 0L
            }.getOrDefault(0L)

            CloudBackupSummary(
                exportedCount = exportedMeta.size,
                deduplicatedCount = deduplicatedCount,
                totalArchiveBytes = archiveSize.coerceAtLeast(0L),
                savedByDedupOrCompressionBytes = savedBytes,
                syncedItemIds = syncedIds
            )
        }
    }

    suspend fun restoreEncryptedBackup(
        context: Context,
        sourceUri: Uri,
        passphrase: String,
        existingSha256Set: Set<String>,
        onProgress: (current: Int, total: Int, label: String) -> Unit
    ): Result<CloudRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.isNotEmpty()) { "Masukkan kata sandi dekripsi cadangan." }

            val tempDir = File(context.cacheDir, "cloud_restore_${UUID.randomUUID()}").apply { mkdirs() }
            try {
                var manifest: CloudManifest? = null
                val extractedBlobs = mutableMapOf<String, File>()

                context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
                    val magic = ByteArray(MAGIC_HEADER.size)
                    val readMagic = rawIn.read(magic)
                    if (readMagic != MAGIC_HEADER.size || !magic.contentEquals(MAGIC_HEADER)) {
                        error("Format berkas bukan arsip One Gallery Cloud (.ogcloud) yang valid.")
                    }
                    val salt = ByteArray(SALT_LEN)
                    val iv = ByteArray(IV_LEN)
                    if (rawIn.read(salt) != SALT_LEN || rawIn.read(iv) != IV_LEN) {
                        error("Header enkripsi arsip cloud tidak lengkap.")
                    }

                    val secretKey = deriveAesKey(passphrase, salt)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                    }

                    try {
                        CipherInputStream(rawIn, cipher).use { cipherIn ->
                            ZipInputStream(cipherIn).use { zipIn ->
                                var entry = zipIn.nextEntry
                                while (entry != null) {
                                    if (!entry.isDirectory) {
                                        if (entry.name == "manifest.json") {
                                            val text = zipIn.readBytes().toString(Charsets.UTF_8)
                                            manifest = json.decodeFromString<CloudManifest>(text)
                                        } else if (entry.name.startsWith("blobs/")) {
                                            val hash = entry.name.removePrefix("blobs/")
                                            val blobFile = File(tempDir, hash)
                                            FileOutputStream(blobFile).use { fos ->
                                                zipIn.copyTo(fos, bufferSize = 64 * 1024)
                                            }
                                            extractedBlobs[hash] = blobFile
                                        }
                                    }
                                    zipIn.closeEntry()
                                    entry = zipIn.nextEntry
                                }
                            }
                        }
                    } catch (e: Exception) {
                        if (e is AEADBadTagException || e.cause is AEADBadTagException) {
                            error("Kata sandi salah atau integritas arsip cloud terganggu.")
                        }
                        throw e
                    }
                } ?: error("Tidak dapat membaca berkas cadangan cloud.")

                val parsedManifest = manifest ?: error("Manifest cadangan tidak ditemukan di arsip.")
                val mediaDir = File(context.filesDir, "gallery_media").apply { mkdirs() }
                val restoredItems = mutableListOf<MediaItemEntity>()
                var skippedDuplicates = 0
                val now = System.currentTimeMillis()

                parsedManifest.items.forEachIndexed { index, meta ->
                    onProgress(index + 1, parsedManifest.items.size, meta.displayName)
                    if (existingSha256Set.contains(meta.blobHash)) {
                        skippedDuplicates++
                    } else {
                        val blobFile = extractedBlobs[meta.blobHash]
                        if (blobFile != null && blobFile.exists()) {
                            val actualHash = sha256Hex(blobFile.readBytes())
                            if (actualHash == meta.blobHash) {
                                val safeName = "${System.currentTimeMillis()}_${meta.displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                                val destFile = File(mediaDir, safeName)
                                blobFile.copyTo(destFile, overwrite = true)

                                restoredItems.add(
                                    MediaItemEntity(
                                        id = UUID.randomUUID().toString(),
                                        uriString = Uri.fromFile(destFile).toString(),
                                        displayName = meta.displayName,
                                        mimeType = meta.mimeType,
                                        formatName = meta.formatName,
                                        isVideo = meta.isVideo,
                                        sizeBytes = destFile.length(),
                                        width = meta.width,
                                        height = meta.height,
                                        durationMs = meta.durationMs,
                                        dateTakenMs = meta.dateTakenMs,
                                        dateAddedMs = now,
                                        albumId = meta.albumId,
                                        isFavorite = meta.isFavorite,
                                        sha256Hash = meta.blobHash,
                                        cloudSyncState = CloudSyncState.SYNCED_ARCHIVE.name,
                                        lastSyncedAtMs = now,
                                        cameraModel = meta.cameraModel,
                                        exposureInfo = meta.exposureInfo,
                                        locationLabel = meta.locationLabel,
                                        tagsCsv = meta.tagsCsv
                                    )
                                )
                            }
                        }
                    }
                }

                val restoredAlbums = parsedManifest.albums.map {
                    AlbumEntity(
                        id = it.id,
                        name = it.name,
                        createdAtMs = it.createdAtMs,
                        isPinned = it.isPinned
                    )
                }

                CloudRestoreSummary(
                    restoredItems = restoredItems,
                    restoredAlbums = restoredAlbums,
                    skippedDuplicates = skippedDuplicates
                )
            } finally {
                tempDir.deleteRecursively()
            }
        }
    }

    private data class PreparedBlob(
        val bytes: ByteArray,
        val mimeType: String,
        val formatName: String,
        val displayName: String,
        val savedBytes: Long
    )

    private fun readBytesForBackup(
        context: Context,
        uri: Uri,
        item: MediaItemEntity,
        optimizePhotosToWebP: Boolean
    ): PreparedBlob? {
        val originalBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return null

        val format = item.mediaFormat
        val canOptimize = optimizePhotosToWebP &&
            !item.isVideo &&
            format in setOf(MediaFormat.JPEG, MediaFormat.PNG, MediaFormat.BMP)

        if (!canOptimize) {
            return PreparedBlob(
                bytes = originalBytes,
                mimeType = item.mimeType,
                formatName = item.formatName,
                displayName = item.displayName,
                savedBytes = 0L
            )
        }

        val bitmap = runCatching {
            BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size)
        }.getOrNull() ?: return PreparedBlob(
            bytes = originalBytes,
            mimeType = item.mimeType,
            formatName = item.formatName,
            displayName = item.displayName,
            savedBytes = 0L
        )

        val baos = ByteArrayOutputStream()
        val compressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(compressFormat, 84, baos)
        bitmap.recycle()
        val webpBytes = baos.toByteArray()

        return if (webpBytes.size < originalBytes.size) {
            val baseName = item.displayName.substringBeforeLast('.')
            PreparedBlob(
                bytes = webpBytes,
                mimeType = "image/webp",
                formatName = MediaFormat.WEBP.name,
                displayName = "$baseName.webp",
                savedBytes = (originalBytes.size - webpBytes.size).toLong()
            )
        } else {
            PreparedBlob(
                bytes = originalBytes,
                mimeType = item.mimeType,
                formatName = item.formatName,
                displayName = item.displayName,
                savedBytes = 0L
            )
        }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
