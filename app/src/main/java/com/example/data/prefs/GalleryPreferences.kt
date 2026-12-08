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
import com.example.data.model.GallerySortOrder
import com.example.data.model.TimelineGroupingMode
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CornerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.galleryDataStore: DataStore<Preferences> by preferencesDataStore(name = "one_gallery_prefs")

data class GallerySettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.CHAMPAGNE_GOLD,
    val cornerStyle: CornerStyle = CornerStyle.ROUNDED_24,
    val gridColumns: Int = 3,
    val groupingMode: TimelineGroupingMode = TimelineGroupingMode.DAY,
    val sortOrder: GallerySortOrder = GallerySortOrder.DATE_DESC,
    val hasVaultPin: Boolean = false,
    val biometricVaultEnabled: Boolean = false,
    val stripLocationOnShare: Boolean = false,
    val showHiddenAlbums: Boolean = false,
    val cloudCompressWebP: Boolean = true,
    val autoPurgeTrash: Boolean = true,
    val lastCloudBackupMs: Long? = null,
    val autoPlayMotionPhotos: Boolean = true,
    val essentialAlbumsOnly: Boolean = false
)

class GalleryPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GROUPING_MODE = stringPreferencesKey("grouping_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val BIOMETRIC_VAULT = booleanPreferencesKey("biometric_vault")
        val STRIP_LOCATION_SHARE = booleanPreferencesKey("strip_location_share")
        val SHOW_HIDDEN_ALBUMS = booleanPreferencesKey("show_hidden_albums")
        val CLOUD_COMPRESS_WEBP = booleanPreferencesKey("cloud_compress_webp")
        val AUTO_PURGE_TRASH = booleanPreferencesKey("auto_purge_trash")
        val LAST_CLOUD_BACKUP_MS = longPreferencesKey("last_cloud_backup_ms")
        val AUTO_PLAY_MOTION = booleanPreferencesKey("auto_play_motion")
        val ESSENTIAL_ALBUMS_ONLY = booleanPreferencesKey("essential_albums_only")
    }

    val settingsFlow: Flow<GallerySettings> = context.galleryDataStore.data.map { prefs ->
        val themeMode = AppThemeMode.entries.firstOrNull {
            it.name == prefs[Keys.THEME_MODE]
        } ?: AppThemeMode.DARK

        val accentPreset = AccentPreset.entries.firstOrNull {
            it.name == prefs[Keys.ACCENT_PRESET]
        } ?: AccentPreset.CHAMPAGNE_GOLD

        val cornerStyle = CornerStyle.entries.firstOrNull {
            it.name == prefs[Keys.CORNER_STYLE]
        } ?: CornerStyle.ROUNDED_24

        val groupingMode = TimelineGroupingMode.entries.firstOrNull {
            it.name == prefs[Keys.GROUPING_MODE]
        } ?: TimelineGroupingMode.DAY

        val sortOrder = GallerySortOrder.entries.firstOrNull {
            it.name == prefs[Keys.SORT_ORDER]
        } ?: GallerySortOrder.DATE_DESC

        GallerySettings(
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            accentPreset = accentPreset,
            cornerStyle = cornerStyle,
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 3).coerceIn(2, 6),
            groupingMode = groupingMode,
            sortOrder = sortOrder,
            hasVaultPin = !prefs[Keys.VAULT_PIN_HASH].isNullOrBlank(),
            biometricVaultEnabled = prefs[Keys.BIOMETRIC_VAULT] ?: false,
            stripLocationOnShare = prefs[Keys.STRIP_LOCATION_SHARE] ?: false,
            showHiddenAlbums = prefs[Keys.SHOW_HIDDEN_ALBUMS] ?: false,
            cloudCompressWebP = prefs[Keys.CLOUD_COMPRESS_WEBP] ?: true,
            autoPurgeTrash = prefs[Keys.AUTO_PURGE_TRASH] ?: true,
            lastCloudBackupMs = prefs[Keys.LAST_CLOUD_BACKUP_MS],
            autoPlayMotionPhotos = prefs[Keys.AUTO_PLAY_MOTION] ?: true,
            essentialAlbumsOnly = prefs[Keys.ESSENTIAL_ALBUMS_ONLY] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.galleryDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.galleryDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.galleryDataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun setGridColumns(columns: Int) {
        context.galleryDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(2, 6) }
    }

    suspend fun setGroupingMode(mode: TimelineGroupingMode) {
        context.galleryDataStore.edit { it[Keys.GROUPING_MODE] = mode.name }
    }

    suspend fun setSortOrder(order: GallerySortOrder) {
        context.galleryDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setBiometricVaultEnabled(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.BIOMETRIC_VAULT] = enabled }
    }

    suspend fun setStripLocationOnShare(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.STRIP_LOCATION_SHARE] = enabled }
    }

    suspend fun setShowHiddenAlbums(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.SHOW_HIDDEN_ALBUMS] = enabled }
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

    suspend fun setAutoPlayMotionPhotos(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.AUTO_PLAY_MOTION] = enabled }
    }

    suspend fun setEssentialAlbumsOnly(enabled: Boolean) {
        context.galleryDataStore.edit { it[Keys.ESSENTIAL_ALBUMS_ONLY] = enabled }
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
