package com.example.falcontv.data.download

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.DownloadManager
import java.io.File
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
object FalconDownloadManager {
    private var downloadManager: DownloadManager? = null
    private var downloadCache: SimpleCache? = null
    private var databaseProvider: StandaloneDatabaseProvider? = null
    private var isInitialized = false

    @Synchronized
    fun getInstance(context: Context): DownloadManager {
        if (!isInitialized) {
            init(context)
        }
        return downloadManager!!
    }

    @Synchronized
    fun getCache(context: Context): SimpleCache {
        if (!isInitialized) {
            init(context)
        }
        return downloadCache!!
    }

    @Synchronized
    private fun init(context: Context) {
        if (isInitialized) return

        databaseProvider = StandaloneDatabaseProvider(context.applicationContext)
        val downloadDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "downloads")

        downloadCache = SimpleCache(
            downloadDir,
            NoOpCacheEvictor(),
            databaseProvider!!
        )

        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")

        downloadManager = DownloadManager(
            context.applicationContext,
            databaseProvider!!,
            downloadCache!!,
            dataSourceFactory,
            Executors.newFixedThreadPool(6)
        ).apply {
            maxParallelDownloads = 2
        }

        isInitialized = true
    }
}