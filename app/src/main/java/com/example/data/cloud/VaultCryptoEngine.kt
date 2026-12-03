package com.example.data.cloud

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object VaultCryptoEngine {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "one_gallery_vault_aes_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    suspend fun encryptMediaToVault(
        context: Context,
        sourceUri: Uri,
        mediaId: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val plainBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Tidak dapat membaca berkas untuk dienkripsi")

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainBytes)

            val vaultDir = File(context.filesDir, "vault_encrypted").apply { mkdirs() }
            val outFile = File(vaultDir, "$mediaId.ogv")
            FileOutputStream(outFile).use { fos ->
                fos.write(iv.size)
                fos.write(iv)
                fos.write(encrypted)
            }
            outFile.absolutePath
        }
    }

    suspend fun decryptVaultFileToTempUri(
        context: Context,
        encryptedPath: String,
        displayName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(encryptedPath)
            require(file.exists()) { "Berkas terenkripsi tidak ditemukan" }

            val allBytes = FileInputStream(file).use { it.readBytes() }
            val ivLen = allBytes[0].toInt() and 0xFF
            val iv = allBytes.copyOfRange(1, 1 + ivLen)
            val cipherText = allBytes.copyOfRange(1 + ivLen, allBytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(cipherText)

            val tempDir = File(context.cacheDir, "vault_temp").apply { mkdirs() }
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val outFile = File(tempDir, "${file.nameWithoutExtension}_$safeName")
            FileOutputStream(outFile).use { it.write(plainBytes) }
            Uri.fromFile(outFile)
        }
    }

    suspend fun restoreDecryptedToGalleryStorage(
        context: Context,
        encryptedPath: String,
        displayName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val tempUri = decryptVaultFileToTempUri(context, encryptedPath, displayName).getOrThrow()
            val galleryDir = File(context.filesDir, "gallery_media").apply { mkdirs() }
            val safeName = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
            val permanentFile = File(galleryDir, safeName)
            File(tempUri.path!!).copyTo(permanentFile, overwrite = true)
            runCatching { File(encryptedPath).delete() }
            Uri.fromFile(permanentFile)
        }
    }

    fun clearUnlockedTempFiles(context: Context) {
        runCatching {
            File(context.cacheDir, "vault_temp").deleteRecursively()
        }
    }
}
