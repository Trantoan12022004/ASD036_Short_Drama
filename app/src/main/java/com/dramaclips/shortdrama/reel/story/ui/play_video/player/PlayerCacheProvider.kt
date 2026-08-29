package com.dramaclips.shortdrama.reel.story.ui.play_video.player

import android.content.Context
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

object  PlayerCacheProvider {

    private const val MAX_CACHE_SIZE_BYTES: Long = 300L * 1024L * 1024L
    private var cacheInstance: SimpleCache? = null

    @Synchronized
    fun getCache(context: Context): SimpleCache {
        val existingCache = cacheInstance
        if (existingCache != null) {
            return existingCache
        }
        val cacheDirectory = File(context.applicationContext.cacheDir, "video_cache")
        val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_SIZE_BYTES)
        val databaseProvider = StandaloneDatabaseProvider(context.applicationContext)
        val newCache = SimpleCache(cacheDirectory, evictor, databaseProvider)
        cacheInstance = newCache
        return newCache
    }
    fun buildCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
        val factory = CacheDataSource.Factory()
        factory.setCache(getCache(context))
        factory.setUpstreamDataSourceFactory(httpDataSourceFactory)
        factory.setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return factory
    }
}