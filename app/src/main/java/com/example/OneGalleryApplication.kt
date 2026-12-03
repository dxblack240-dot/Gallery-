package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import com.example.data.media.GalleryImageLoader
import java.io.File

class OneGalleryApplication : Application(), ComponentCallbacks2 {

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
