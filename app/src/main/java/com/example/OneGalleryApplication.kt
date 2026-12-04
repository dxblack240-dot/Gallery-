package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import com.example.data.media.GalleryImageLoader
import com.example.data.media.MlKitStorageCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class OneGalleryApplication : Application(), ComponentCallbacks2 {

    private val appIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        MlKitStorageCompat.prepare(base)
    }

    override fun onCreate() {
        super.onCreate()
        appIoScope.launch {
            MlKitStorageCompat.prepare(this@OneGalleryApplication)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            GalleryImageLoader.clearMemoryCache(this)
            cleanupTransientCacheDirs()
        } else if (level >= TRIM_MEMORY_RUNNING_LOW) {
            GalleryImageLoader.trimMemory(this, level)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        GalleryImageLoader.clearMemoryCache(this)
        cleanupTransientCacheDirs()
    }

    private fun cleanupTransientCacheDirs() {
        runCatching {
            val now = System.currentTimeMillis()
            val maxAgeMs = 15L * 60L * 1000L
            listOf("share_clean", "motion_cache", "vault_unlocked_tmp").forEach { dirName ->
                val dir = File(cacheDir, dirName)
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.forEach { file ->
                        if (now - file.lastModified() > maxAgeMs) {
                            file.delete()
                        }
                    }
                }
            }
        }
    }
}
