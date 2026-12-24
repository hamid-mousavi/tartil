package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.example.data.DuaInfo
import com.example.data.ReciterInfo
import com.example.data.SurahInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class QuranDownloadTracker(context: Context) {

    private val appContext = context.applicationContext
    private val downloadManager = QuranDownloadManagerHolder.getDownloadManager(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressPollJob: Job? = null

    private val _downloadedKeys = MutableStateFlow<Set<String>>(emptySet())
    val downloadedKeys: StateFlow<Set<String>> = _downloadedKeys.asStateFlow()

    private val _downloadingProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<String, Float>> = _downloadingProgress.asStateFlow()

    private val _failedKey = MutableStateFlow<String?>(null)
    val failedKey: StateFlow<String?> = _failedKey.asStateFlow()

    private val listener = object : DownloadManager.Listener {
        override fun onDownloadChanged(
            downloadManager: DownloadManager,
            download: Download,
            finalException: Exception?
        ) {
            refreshIndex()
            if (download.state == Download.STATE_FAILED) {
                _failedKey.value = download.request.id
            }
        }

        override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
            refreshIndex()
        }
    }

    init {
        downloadManager.addListener(listener)
        refreshIndex()
    }

    fun startDownload(reciter: ReciterInfo, surah: SurahInfo) {
        _failedKey.value = null
        val key = reciter.downloadKey(surah.id)
        val url = reciter.buildCdnUrl(surah.id)
        enqueueDownload(key = key, url = url)
    }

    fun removeDownload(reciter: ReciterInfo, surah: SurahInfo) {
        removeDownloadByKey(reciter.downloadKey(surah.id))
    }

    fun cancelDownload(reciter: ReciterInfo, surah: SurahInfo) {
        cancelDownloadsByKeys(listOf(reciter.downloadKey(surah.id)))
    }

    fun startDuaDownload(dua: DuaInfo) {
        if (dua.audioUrl.isBlank()) return
        _failedKey.value = null
        enqueueDownload(key = dua.downloadKey(), url = dua.audioUrl)
    }

    fun removeDuaDownload(dua: DuaInfo) {
        removeDownloadByKey(dua.downloadKey())
    }

    fun cancelDuaDownload(dua: DuaInfo) {
        cancelDownloadsByKeys(listOf(dua.downloadKey()))
    }

    fun cancelDownloadsByKeys(keys: Collection<String>) {
        if (keys.isEmpty()) return
        _downloadingProgress.value = _downloadingProgress.value - keys.toSet()
        for (key in keys) {
            removeDownloadByKey(key)
        }
    }

    private fun enqueueDownload(key: String, url: String) {
        _downloadingProgress.value = _downloadingProgress.value + (key to 0f)
        val request = DownloadRequest.Builder(key, Uri.parse(url)).build()
        DownloadService.sendAddDownload(
            appContext,
            QuranDownloadService::class.java,
            request,
            false
        )
        startProgressPolling()
    }

    private fun removeDownloadByKey(key: String) {
        DownloadService.sendRemoveDownload(
            appContext,
            QuranDownloadService::class.java,
            key,
            false
        )
    }

    fun clearFailedState() {
        _failedKey.value = null
    }

    private fun refreshIndex() {
        val completed = mutableSetOf<String>()
        val activeProgress = mutableMapOf<String, Float>()

        val cursor = downloadManager.downloadIndex.getDownloads()
        cursor.use {
            while (it.moveToNext()) {
                val download = it.download
                when (download.state) {
                    Download.STATE_COMPLETED -> completed.add(download.request.id)
                    Download.STATE_DOWNLOADING,
                    Download.STATE_QUEUED -> {
                        val pct = (download.percentDownloaded / 100f).coerceIn(0f, 1f)
                        activeProgress[download.request.id] = pct
                    }
                    else -> Unit
                }
            }
        }

        _downloadedKeys.value = completed
        _downloadingProgress.value = activeProgress

        if (activeProgress.isNotEmpty()) {
            startProgressPolling()
        } else {
            progressPollJob?.cancel()
            progressPollJob = null
        }
    }

    private fun startProgressPolling() {
        if (progressPollJob?.isActive == true) return
        progressPollJob = scope.launch {
            var emptyTicks = 0
            while (true) {
                val current = downloadManager.currentDownloads
                if (current.isEmpty()) {
                    emptyTicks++
                    if (emptyTicks >= 5) {
                        refreshIndex()
                        break
                    }
                    delay(300L)
                    continue
                }
                emptyTicks = 0
                val progressMap = mutableMapOf<String, Float>()
                for (dl in current) {
                    if (dl.state == Download.STATE_DOWNLOADING || dl.state == Download.STATE_QUEUED) {
                        progressMap[dl.request.id] = (dl.percentDownloaded / 100f).coerceIn(0f, 1f)
                    }
                }
                _downloadingProgress.value = progressMap
                delay(300L)
            }
        }
    }

    fun release() {
        progressPollJob?.cancel()
        downloadManager.removeListener(listener)
        scope.cancel()
    }
}
