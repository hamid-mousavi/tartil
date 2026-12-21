package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import com.example.R
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
object QuranDownloadManagerHolder {
    @Volatile
    private var downloadManager: DownloadManager? = null

    fun getDownloadManager(context: Context): DownloadManager {
        return downloadManager ?: synchronized(this) {
            downloadManager ?: DownloadManager(
                context.applicationContext,
                QuranCacheProvider.getDatabaseProvider(context),
                QuranCacheProvider.getDownloadCache(context),
                QuranCacheProvider.getHttpDataSourceFactory(),
                Executors.newFixedThreadPool(3)
            ).apply {
                maxParallelDownloads = 2
            }.also { downloadManager = it }
        }
    }
}

@OptIn(UnstableApi::class)
class QuranDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    DOWNLOAD_CHANNEL_ID,
    R.string.download_channel_name,
    0
) {
    private var notificationHelper: DownloadNotificationHelper? = null

    override fun onCreate() {
        ensureNotificationChannel()
        notificationHelper = DownloadNotificationHelper(this, DOWNLOAD_CHANNEL_ID)
        super.onCreate()
    }

    override fun getDownloadManager(): DownloadManager =
        QuranDownloadManagerHolder.getDownloadManager(this)

    override fun getScheduler(): Scheduler? = null

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int
    ): Notification {
        val helper = notificationHelper ?: DownloadNotificationHelper(this, DOWNLOAD_CHANNEL_ID)
            .also { notificationHelper = it }
        return helper.buildProgressNotification(
            this,
            android.R.drawable.stat_sys_download,
            null,
            null,
            downloads,
            notMetRequirements
        )
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(DOWNLOAD_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                getString(R.string.download_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val DOWNLOAD_CHANNEL_ID = "quran_audio_downloads"
        private const val FOREGROUND_NOTIFICATION_ID = 1001
    }
}
