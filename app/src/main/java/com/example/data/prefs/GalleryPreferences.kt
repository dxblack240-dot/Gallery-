package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.galleryDataStore: DataStore<Preferences> by preferencesDataStore(name = "one_gallery_prefs")

data class GallerySettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val gridColumns: Int = 4,
    val hasVaultPin: Boolean = false,
    val cloudCompressWebP: Boolean = true,
    val autoPurgeTrash: Boolean = true,
    val lastCloudBackupMs: Long? = null
)

class GalleryPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val CLOUD_COMPRESS_WEBP = booleanPreferencesKey("cloud_compress_webp")
        val AUTO_PURGE_TRASH = booleanPreferencesKey("auto_purge_trash")
        val LAST_CLOUD_BACKUP_MS = longPreferencesKey("last_cloud_backup_ms")
    }

    val settingsFlow: Flow<GallerySettings> = context.galleryDataStore.data.map { prefs ->
        val themeMode = AppThemeMode.entries.firstOrNull {
            it.name == prefs[Keys.THEME_MODE]
        } ?: AppThemeMode.SYSTEM

        GallerySettings(
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 5),
            hasVaultPin = !prefs[Keys.VAULT_PIN_HASH].isNullOrBlank(),
            cloudCompressWebP = prefs[Keys.CLOUD_COMPRESS_WEBP] ?: true,
            autoPurgeTrash = prefs[Keys.AUTO_PURGE_TRASH] ?: true,
            lastCloudBackupMs = prefs[Keys.LAST_CLOUD_BACKUP_MS]
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.galleryDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setGridColumns(columns: Int) {
        context.galleryDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(3, 5) }
    }

    suspend fun setCloudCompressWebP(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.CLOUD_COMPRESS_WEBP] = enabled }
    }

    suspend fun setAutoPurgeTrash(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.AUTO_PURGE_TRASH] = enabled }
    }

    suspend fun updateLastCloudBackup(timestampMs: Long) {
        context.galleryDataStore.edit { it[Keys.LAST_CLOUD_BACKUP_MS] = timestampMs }
    }

    suspend fun setVaultPin(pin: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
        val hash = hashPin(pin, saltHex)
        context.galleryDataStore.edit { prefs ->
            prefs[Keys.VAULT_PIN_SALT] = saltHex
            prefs[Keys.VAULT_PIN_HASH] = hash
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val prefs = context.galleryDataStore.data.first()
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return false
        val expectedHash = prefs[Keys.VAULT_PIN_HASH] ?: return false
        return hashPin(pin, salt) == expectedHash
    }

    suspend fun clearVaultPin() {
        context.galleryDataStore.edit { prefs ->
            prefs.remove(Keys.VAULT_PIN_SALT)
            prefs.remove(Keys.VAULT_PIN_HASH)
        }
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
