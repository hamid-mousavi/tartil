package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
object QuranCacheProvider {

    private const val MAX_CACHE_BYTES = 150L * 1024L * 1024L // 150 MB

    @Volatile
    private var simpleCache: SimpleCache? = null

    fun getCache(context: Context): SimpleCache {
        return simpleCache ?: synchronized(this) {
            simpleCache ?: SimpleCache(
                File(context.applicationContext.cacheDir, "quran_audio_cache"),
                LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                StandaloneDatabaseProvider(context.applicationContext)
            ).also { simpleCache = it }
        }
    }

    fun isUrlCached(context: Context, url: String): Boolean {
        val cache = getCache(context)
        return cache.isCached(url, 0L, 1024L)
    }

    fun buildDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)

        val localAndAssetFactory = DefaultDataSource.Factory(appContext, httpFactory)

        val cacheFactory = CacheDataSource.Factory()
            .setCache(getCache(appContext))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return DataSource.Factory {
            SchemeRoutingDataSource(
                assetAndLocal = localAndAssetFactory.createDataSource(),
                cachedHttp = cacheFactory.createDataSource()
            )
        }
    }

    private class SchemeRoutingDataSource(
        private val assetAndLocal: DataSource,
        private val cachedHttp: DataSource
    ) : DataSource {
        private var active: DataSource = cachedHttp

        override fun addTransferListener(transferListener: TransferListener) {
            assetAndLocal.addTransferListener(transferListener)
            cachedHttp.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val scheme = dataSpec.uri.scheme
            active = if (scheme == "asset" || scheme == "file" || scheme == "content") {
                assetAndLocal
            } else {
                cachedHttp
            }
            return active.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            active.read(buffer, offset, length)

        override fun getUri() = active.uri

        override fun close() {
            active.close()
        }
    }
}
