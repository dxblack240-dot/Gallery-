package com.example.data.media

import android.content.Context
import java.io.File

/**
 * Ensures ML Kit's native perception/acceleration ProtoDataStore directory and initial
 * store file exist before any ML Kit Vision client or InitProvider opens them, preventing
 * native ENOENT (`proto_data_store.cc:36 Could not open file ...`) errors on cold launch.
 */
object MlKitStorageCompat {
    @Volatile
    private var prepared = false

    fun prepare(context: Context) {
        if (prepared) return
        synchronized(this) {
            if (prepared) return
            val targetFilesDir = runCatching { context.filesDir }.getOrNull()
                ?: runCatching { context.applicationContext?.filesDir }.getOrNull()
                ?: return
            val success = runCatching {
                prepareInFilesDir(targetFilesDir)
            }.isSuccess
            if (success) {
                prepared = true
            }
        }
    }

    internal fun prepareInFilesDir(filesDir: File) {
        val dir = File(filesDir, "com.google.mlkit.acceleration")
        if (dir.isFile) {
            dir.delete()
        }
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val analyticsFile = File(dir, "com.google.perception.acceleration_analytics_storage_v2.")
        if (analyticsFile.isDirectory) {
            analyticsFile.deleteRecursively()
        }
        if (!analyticsFile.exists()) {
            analyticsFile.createNewFile()
        }
    }
}
