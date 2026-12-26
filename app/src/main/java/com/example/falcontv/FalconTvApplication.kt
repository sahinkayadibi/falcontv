package com.example.falcontv

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

/**
 * Cihazın RAM kapasitesini (özellikle 1 GB - 2 GB RAM'li Android TV Box ve Amazon Fire TV Stick
 * modellerini) tespit ederek ExoPlayer tampon boyutlarını ve görsel önbelleğini güvenli sınırda tutar.
 */
object DeviceMemoryProfile {
    private const val LOW_RAM_TOTAL_BYTES_THRESHOLD = 2_250_000_000L // ~2.1 GB
    private const val LOW_RAM_HEAP_CLASS_MB = 192

    @Volatile
    private var cachedIsLowRam: Boolean? = null

    fun isLowMemoryDevice(context: Context): Boolean {
        cachedIsLowRam?.let { return it }
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val result = if (am == null) {
            false
        } else {
            val memInfo = ActivityManager.MemoryInfo()
            runCatching { am.getMemoryInfo(memInfo) }
            am.isLowRamDevice ||
                am.memoryClass <= LOW_RAM_HEAP_CLASS_MB ||
                (memInfo.totalMem in 1L..LOW_RAM_TOTAL_BYTES_THRESHOLD)
        }
        cachedIsLowRam = result
        return result
    }
}

class FalconTvApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        FalconBackgroundWorker.schedule(this)
    }

    override fun newImageLoader(): ImageLoader {
        val lowRam = DeviceMemoryProfile.isLowMemoryDevice(this)
        val memoryPercent = if (lowRam) 0.12 else 0.20

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("falcon_image_cache"))
                    .maxSizeBytes(if (lowRam) 40L * 1024L * 1024L else 80L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .bitmapConfig(
                if (lowRam || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                    Bitmap.Config.RGB_565
                } else {
                    Bitmap.Config.HARDWARE
                }
            )
            .crossfade(!lowRam)
            .respectCacheHeaders(false)
            .build()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            runCatching {
                Coil.imageLoader(this).memoryCache?.clear()
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching {
            Coil.imageLoader(this).memoryCache?.clear()
        }
    }
}
