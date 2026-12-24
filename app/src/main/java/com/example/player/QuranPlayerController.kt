package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.DuaInfo
import com.example.data.QuranTextCatalog
import com.example.data.ReciterCatalog
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AudioContentMode {
    QURAN,
    DUA
}

data class PlayerSnapshot(
    val contentMode: AudioContentMode = AudioContentMode.QURAN,
    val surahId: Int = 1,
    val duaId: Int = 1,
    val reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isOfflineConnectionError: Boolean = false,
    val isUsingLocalAsset: Boolean = false
)

class QuranPlayerController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionPollJob: Job? = null

    private sealed interface PendingPlaybackRequest {
        data class Surah(
            val surahId: Int,
            val reciterId: String,
            val startPositionMs: Long,
            val autoPlay: Boolean,
            val onlyIfIdle: Boolean = false
        ) : PendingPlaybackRequest

        data class Dua(
            val dua: DuaInfo,
            val startPositionMs: Long,
            val autoPlay: Boolean
        ) : PendingPlaybackRequest
    }

    private var pendingRequest: PendingPlaybackRequest? = null

    private val cachedBundledSurahIds: Set<Int> by lazy {
        val audioFiles = runCatching { appContext.assets.list("audio")?.toSet() }.getOrNull().orEmpty()
        audioFiles.mapNotNull { fileName ->
            if (fileName.endsWith(".opus", ignoreCase = true)) {
                fileName.removeSuffix(".opus").toIntOrNull()
            } else {
                null
            }
        }.toSet()
    }

    private val _state = MutableStateFlow(PlayerSnapshot())
    val state: StateFlow<PlayerSnapshot> = _state.asStateFlow()

    private val _activeSessionRestored = MutableSharedFlow<PlayerSnapshot>(extraBufferCapacity = 1)
    val activeSessionRestored: SharedFlow<PlayerSnapshot> = _activeSessionRestored.asSharedFlow()

    private val _playbackEndedEvents = MutableSharedFlow<PlayerSnapshot>(extraBufferCapacity = 1)
    val playbackEndedEvents: SharedFlow<PlayerSnapshot> = _playbackEndedEvents.asSharedFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                start40msPolling()
            } else {
                stopPolling()
                syncCurrentPositionOnce()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val duration = mediaController?.duration?.takeIf { it > 0L } ?: _state.value.durationMs
            if (playbackState == Player.STATE_ENDED) {
                val endedSnapshot = _state.value
                stopPolling()
                mediaController?.pause()
                mediaController?.seekTo(0L)
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        currentPositionMs = 0L,
                        durationMs = duration
                    )
                }
                _playbackEndedEvents.tryEmit(endedSnapshot)
                return
            }

            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = duration,
                    isOfflineConnectionError = if (playbackState == Player.STATE_READY) false else it.isOfflineConnectionError
                )
            }
            if (playbackState == Player.STATE_READY) {
                mediaController?.setPlaybackSpeed(_state.value.playbackSpeed)
                syncCurrentPositionOnce()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopPolling()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    isOfflineConnectionError = true
                )
            }
        }
    }

    init {
        connectToService()
    }

    private fun connectToService() {
        val token = SessionToken(
            appContext,
            ComponentName(appContext, QuranPlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val controller = runCatching { future.get() }.getOrNull() ?: return@addListener
                mediaController = controller
                controller.addListener(playerListener)
                val hadActiveSession = hasActiveControllerSession(controller) &&
                    syncFromExistingController(controller)
                if (!hadActiveSession) {
                    controller.setPlaybackSpeed(_state.value.playbackSpeed)
                }
                pendingRequest?.let { req ->
                    pendingRequest = null
                    when (req) {
                        is PendingPlaybackRequest.Surah -> {
                            if (req.onlyIfIdle && hadActiveSession) {
                                return@let
                            }
                            loadSurah(
                                surahId = req.surahId,
                                reciterId = req.reciterId,
                                startPositionMs = req.startPositionMs,
                                autoPlay = req.autoPlay
                            )
                        }
                        is PendingPlaybackRequest.Dua -> loadDua(
                            dua = req.dua,
                            startPositionMs = req.startPositionMs,
                            autoPlay = req.autoPlay
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun hasActiveControllerSession(controller: MediaController): Boolean {
        return controller.mediaItemCount > 0 &&
            controller.playbackState != Player.STATE_IDLE &&
            (controller.isPlaying || controller.playWhenReady || controller.playbackState == Player.STATE_BUFFERING)
    }

    private fun syncFromExistingController(controller: MediaController): Boolean {
        if (controller.mediaItemCount == 0 || controller.playbackState == Player.STATE_IDLE) {
            return false
        }
        val mediaItem = controller.currentMediaItem ?: return false
        val mediaId = mediaItem.mediaId
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.takeIf { it > 0L } ?: 0L
        val isBuffering = controller.playbackState == Player.STATE_BUFFERING
        val isPlaying = controller.isPlaying
        val isLocalAsset = mediaItem.localConfiguration?.uri?.scheme == "asset"
        val speed = controller.playbackParameters.speed.coerceIn(0.75f, 1.25f)

        val snapshot = if (mediaId.startsWith("dua_")) {
            val duaId = mediaId.removePrefix("dua_").toIntOrNull() ?: _state.value.duaId
            _state.value.copy(
                contentMode = AudioContentMode.DUA,
                duaId = duaId,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                currentPositionMs = pos,
                durationMs = dur,
                playbackSpeed = speed,
                isOfflineConnectionError = false,
                isUsingLocalAsset = false
            )
        } else {
            val parsedReciterId = mediaId.substringBeforeLast('_', _state.value.reciterId)
            val parsedSurahId = mediaId.substringAfterLast('_', "").toIntOrNull() ?: _state.value.surahId
            _state.value.copy(
                contentMode = AudioContentMode.QURAN,
                surahId = parsedSurahId,
                reciterId = parsedReciterId,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                currentPositionMs = pos,
                durationMs = dur,
                playbackSpeed = speed,
                isOfflineConnectionError = false,
                isUsingLocalAsset = isLocalAsset
            )
        }
        _state.value = snapshot
        if (isPlaying) {
            start40msPolling()
        }
        _activeSessionRestored.tryEmit(snapshot)
        return true
    }

    fun loadSurahIfIdle(
        surahId: Int,
        reciterId: String,
        startPositionMs: Long = 0L
    ) {
        val controller = mediaController
        if (controller != null) {
            if (hasActiveControllerSession(controller)) {
                syncFromExistingController(controller)
                return
            }
            loadSurah(
                surahId = surahId,
                reciterId = reciterId,
                startPositionMs = startPositionMs,
                autoPlay = false
            )
            return
        }
        if (pendingRequest == null) {
            pendingRequest = PendingPlaybackRequest.Surah(
                surahId = surahId,
                reciterId = reciterId,
                startPositionMs = startPositionMs,
                autoPlay = false,
                onlyIfIdle = true
            )
            val reciter = ReciterCatalog.getById(reciterId)
            val surah = QuranTextCatalog.getSurahById(surahId)
            _state.update {
                it.copy(
                    contentMode = AudioContentMode.QURAN,
                    surahId = surah.id,
                    reciterId = reciter.id,
                    currentPositionMs = startPositionMs,
                    isOfflineConnectionError = false,
                    isUsingLocalAsset = reciter.isOfflinePrimary && hasOfflineOpusAsset(surah.id)
                )
            }
        }
    }

    fun getBundledOfflineSurahIds(): Set<Int> = cachedBundledSurahIds

    fun hasOfflineOpusAsset(surahId: Int): Boolean = surahId in cachedBundledSurahIds

    fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.25f)
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaController?.setPlaybackSpeed(clamped)
    }

    fun loadSurah(
        surahId: Int,
        reciterId: String,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = false
    ) {
        val reciter = ReciterCatalog.getById(reciterId)
        val surah = QuranTextCatalog.getSurahById(surahId)
        val padded = surah.id.toString().padStart(3, '0')

        val useOfflineAsset = reciter.isOfflinePrimary && hasOfflineOpusAsset(surah.id)
        val targetUri: Uri
        if (useOfflineAsset) {
            targetUri = Uri.parse("asset:///audio/$padded.opus")
        } else {
            val cdnUrl = reciter.buildCdnUrl(surah.id)
            val cached = QuranCacheProvider.isUrlCached(appContext, cdnUrl)
            if (!cached && !isNetworkAvailable() && autoPlay) {
            _state.update {
                it.copy(
                    contentMode = AudioContentMode.QURAN,
                    surahId = surah.id,
                    reciterId = reciter.id,
                    isPlaying = false,
                    isBuffering = false,
                    isOfflineConnectionError = true,
                    isUsingLocalAsset = false
                )
            }
            return
        }
        targetUri = Uri.parse(cdnUrl)
    }

    val controller = mediaController
    if (controller == null) {
        pendingRequest = PendingPlaybackRequest.Surah(surah.id, reciter.id, startPositionMs, autoPlay)
        _state.update {
            it.copy(
                contentMode = AudioContentMode.QURAN,
                surahId = surah.id,
                reciterId = reciter.id,
                currentPositionMs = startPositionMs,
                isOfflineConnectionError = false,
                isUsingLocalAsset = useOfflineAsset
            )
        }
        return
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(surah.persianName)
        .setArtist(reciter.displayName)
        .build()

    val mediaItem = MediaItem.Builder()
        .setMediaId("${reciter.id}_$padded")
        .setUri(targetUri)
        .setMediaMetadata(metadata)
        .build()

    _state.update {
        it.copy(
            contentMode = AudioContentMode.QURAN,
            surahId = surah.id,
            reciterId = reciter.id,
            currentPositionMs = startPositionMs,
            durationMs = 0L,
            isOfflineConnectionError = false,
            isUsingLocalAsset = useOfflineAsset
        )
    }

    controller.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
    controller.setPlaybackSpeed(_state.value.playbackSpeed)
    controller.prepare()
    controller.playWhenReady = autoPlay
}

fun togglePlayPause(
    surahId: Int,
    reciterId: String,
    fallbackPositionMs: Long
) {
    val controller = mediaController
    if (controller == null) {
        loadSurah(surahId, reciterId, fallbackPositionMs, autoPlay = true)
        return
    }

    val current = _state.value
    val needsReload = controller.mediaItemCount == 0 ||
        current.contentMode != AudioContentMode.QURAN ||
        current.surahId != surahId ||
        current.reciterId != reciterId ||
        current.isOfflineConnectionError

    if (needsReload) {
        loadSurah(surahId, reciterId, fallbackPositionMs, autoPlay = true)
    } else if (controller.isPlaying) {
        controller.pause()
    } else {
        controller.play()
    }
}

fun loadDua(
    dua: DuaInfo,
    startPositionMs: Long = 0L,
    autoPlay: Boolean = false
) {
    if (dua.audioUrl.isBlank()) return
    val cached = QuranCacheProvider.isUrlCached(appContext, dua.audioUrl)
    if (!cached && !isNetworkAvailable() && autoPlay) {
        _state.update {
            it.copy(
                contentMode = AudioContentMode.DUA,
                duaId = dua.id,
                isPlaying = false,
                isBuffering = false,
                isOfflineConnectionError = true,
                isUsingLocalAsset = false
            )
        }
        return
    }

    val controller = mediaController
    if (controller == null) {
        pendingRequest = PendingPlaybackRequest.Dua(dua, startPositionMs, autoPlay)
        _state.update {
            it.copy(
                contentMode = AudioContentMode.DUA,
                duaId = dua.id,
                currentPositionMs = startPositionMs,
                isOfflineConnectionError = false,
                isUsingLocalAsset = false
            )
        }
        return
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(dua.persianTitle)
        .setArtist(dua.reciterName.ifBlank { "ترتیل" })
        .build()

    val mediaItem = MediaItem.Builder()
        .setMediaId(dua.downloadKey())
        .setUri(Uri.parse(dua.audioUrl))
        .setMediaMetadata(metadata)
        .build()

    _state.update {
        it.copy(
            contentMode = AudioContentMode.DUA,
            duaId = dua.id,
            currentPositionMs = startPositionMs,
            durationMs = 0L,
            isOfflineConnectionError = false,
            isUsingLocalAsset = false
        )
    }

    controller.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
    controller.setPlaybackSpeed(_state.value.playbackSpeed)
    controller.prepare()
    controller.playWhenReady = autoPlay
}

fun toggleDuaPlayPause(
    dua: DuaInfo,
    fallbackPositionMs: Long
) {
    val controller = mediaController
    if (controller == null) {
        loadDua(dua, fallbackPositionMs, autoPlay = true)
        return
    }

    val current = _state.value
    val needsReload = controller.mediaItemCount == 0 ||
        current.contentMode != AudioContentMode.DUA ||
        current.duaId != dua.id ||
        current.isOfflineConnectionError

    if (needsReload) {
        loadDua(dua, fallbackPositionMs, autoPlay = true)
    } else if (controller.isPlaying) {
        controller.pause()
    } else {
        controller.play()
    }
}

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped) }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun clearOfflineError() {
        _state.update { it.copy(isOfflineConnectionError = false) }
    }

    private fun start40msPolling() {
        if (positionPollJob?.isActive == true) return
        positionPollJob = scope.launch {
            while (true) {
                syncCurrentPositionOnce()
                delay(40L)
            }
        }
    }

    private fun stopPolling() {
        positionPollJob?.cancel()
        positionPollJob = null
    }

    private fun syncCurrentPositionOnce() {
        val controller = mediaController ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
        _state.update {
            it.copy(
                currentPositionMs = pos,
                durationMs = dur
            )
        }
    }

    fun release() {
        stopPolling()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        scope.cancel()
    }
}
