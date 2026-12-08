package com.example.data.media

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache

object GalleryImageLoader {
    @Volatile
    private var cachedLoader: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return cachedLoader ?: synchronized(this) {
            cachedLoader ?: buildLoader(context.applicationContext).also { cachedLoader = it }
        }
    }

    fun trimMemory(context: Context, level: Int) {
        cachedLoader?.memoryCache?.trimMemory(level)
    }

    fun clearMemoryCache(context: Context) {
        cachedLoader?.memoryCache?.clear()
    }

    private fun buildLoader(context: Context): ImageLoader {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val memPercent = if (isLowRam) 0.10 else 0.16
        val diskBytes = if (isLowRam) 50L * 1024L * 1024L else 80L * 1024L * 1024L

        return ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
                add(SvgDecoder.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .allowRgb565(true)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(memPercent)
                    .weakReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("coil_media_cache"))
                    .maxSizeBytes(diskBytes)
                    .build()
            }
            .crossfade(150)
            .build()
    }
}
