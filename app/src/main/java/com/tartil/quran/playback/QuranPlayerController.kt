package com.tartil.quran.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@UnstableApi
class QuranPlayerController(context: Context) {
    private val appContext = context.applicationContext
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected
    private var controller: MediaController? = null
    private val token = SessionToken(appContext, ComponentName(appContext, QuranPlaybackService::class.java))
    init {
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener({ runCatching { controller = future.get(); _connected.value = true } }, MoreExecutors.directExecutor())
    }
    fun playSurah(surah: Int, startMs: Long = 0L) {
        val c = controller ?: return
        val name = "%03d".format(surah)
        val local = "asset:///audio/$name.opus"
        val fallback = "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/$name.mp3"
        // Asset URI will be resolved locally by ExoPlayer; select CDN if the asset is not packaged.
        val assetExists = runCatching { appContext.assets.open("audio/$name.opus").close(); true }.getOrDefault(false)
        c.setMediaItem(MediaItem.fromUri(Uri.parse(if (assetExists) local else fallback)), startMs)
        c.prepare(); c.play()
    }
    fun playPause() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun seekBy(delta: Int) { controller?.seekTo((controller?.currentMediaItemIndex ?: 0).toLong() + delta) }
    fun position(): Long = controller?.currentPosition ?: 0L
    fun duration(): Long = (controller?.duration ?: 0L).coerceAtLeast(0L)
    fun isPlaying(): Boolean = controller?.isPlaying == true
    fun release() { controller?.release(); controller = null }
}
