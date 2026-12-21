package com.eragear.mhome

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Owns the single image loader. RGB_565 halves bitmap RAM and GPU texture bandwidth for opaque
 * thumbnails, posters and backdrops on 2 GB TVs; see ADR 0002.
 */
class MHomeApp : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .allowRgb565(true)
        .allowHardware(true)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(MemoryCachePercent).build() }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("images"))
                .maxSizeBytes(DiskCacheBytes)
                .build()
        }
        // Apps republish rows often but rarely change an image behind the same URL.
        .respectCacheHeaders(false)
        .build()

    private companion object {
        /** 12% of memory class in RGB_565 caches ~1.6x more images in less RAM than 15% ARGB_8888. */
        const val MemoryCachePercent = 0.12
        const val DiskCacheBytes = 48L * 1024 * 1024
    }
}