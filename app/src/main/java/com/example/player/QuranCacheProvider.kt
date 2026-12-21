package com.example.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.DatabaseProvider
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
object QuranCacheProvider {

    private const val MAX_STREAM_CACHE_BYTES = 150L * 1024L * 1024L // 150 MB

    @Volatile
    private var databaseProvider: DatabaseProvider? = null

    @Volatile
    private var streamCache: SimpleCache? = null

    @Volatile
    private var downloadCache: SimpleCache? = null

    fun getDatabaseProvider(context: Context): DatabaseProvider {
        return databaseProvider ?: synchronized(this) {
            databaseProvider ?: StandaloneDatabaseProvider(context.applicationContext)
                .also { databaseProvider = it }
        }
    }

    fun getStreamCache(context: Context): SimpleCache {
        return streamCache ?: synchronized(this) {
            streamCache ?: SimpleCache(
                File(context.applicationContext.cacheDir, "quran_audio_cache"),
                LeastRecentlyUsedCacheEvictor(MAX_STREAM_CACHE_BYTES),
                getDatabaseProvider(context)
            ).also { streamCache = it }
        }
    }

    fun getDownloadCache(context: Context): SimpleCache {
        return downloadCache ?: synchronized(this) {
            downloadCache ?: SimpleCache(
                File(context.applicationContext.filesDir, "quran_downloads"),
                NoOpCacheEvictor(),
                getDatabaseProvider(context)
            ).also { downloadCache = it }
        }
    }

    fun getHttpDataSourceFactory(): DefaultHttpDataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
    }

    fun isUrlCached(context: Context, url: String): Boolean {
        return getDownloadCache(context).isCached(url, 0L, 1024L) ||
            getStreamCache(context).isCached(url, 0L, 1024L)
    }

    fun buildDataSourceFactory(context: Context): DataSource.Factory {
        val appContext = context.applicationContext
        val httpFactory = getHttpDataSourceFactory()
        val localAndAssetFactory = DefaultDataSource.Factory(appContext, httpFactory)

        val streamCacheFactory = CacheDataSource.Factory()
            .setCache(getStreamCache(appContext))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        // Read permanent downloads first; fall back to LRU stream cache
        val downloadReadFactory = CacheDataSource.Factory()
            .setCache(getDownloadCache(appContext))
            .setUpstreamDataSourceFactory(streamCacheFactory)
            .setCacheWriteDataSinkFactory(null)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        return DataSource.Factory {
            SchemeRoutingDataSource(
                assetAndLocal = localAndAssetFactory.createDataSource(),
                cachedHttp = downloadReadFactory.createDataSource()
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
