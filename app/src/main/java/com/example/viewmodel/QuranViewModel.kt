package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.QuranTextCatalog
import com.example.data.ReciterCatalog
import com.example.data.ReciterInfo
import com.example.data.ResumeDataStore
import com.example.data.SurahInfo
import com.example.data.UserAccessibilityPrefs
import com.example.player.QuranCacheProvider
import com.example.player.QuranDownloadTracker
import com.example.player.QuranPlayerController
import com.example.repository.TimingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuranUiState(
    val currentSurah: SurahInfo = QuranTextCatalog.surahs.first(),
    val selectedReciter: ReciterInfo = ReciterCatalog.reciters.first(),
    val reciters: List<ReciterInfo> = ReciterCatalog.reciters,
    val surahs: List<SurahInfo> = QuranTextCatalog.surahs,
    val quickAccessSurahs: List<SurahInfo> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val activeVerseNumber: Int = 1,
    val activeWordStartIndex: Int = -1,
    val activeWordEndIndex: Int = -1,
    val hasWordTimingForCurrentSurah: Boolean = false,
    val isOfflineErrorVisible: Boolean = false,
    val timingLoaded: Boolean = false,
    val bundledSurahIds: Set<Int> = emptySet(),
    val downloadedSurahIds: Set<Int> = emptySet(),
    val offlineReadySurahIds: Set<Int> = emptySet(),
    val downloadProgressBySurahId: Map<Int, Float> = emptyMap(),
    val offlineReadyCountByReciterId: Map<String, Int> = emptyMap(),
    val currentSurahDownloadedByReciterId: Set<String> = emptySet(),
    val currentSurahProgressByReciterId: Map<String, Float> = emptyMap(),
    val isCurrentSurahBundled: Boolean = false,
    val isCurrentSurahDownloaded: Boolean = false,
    val isCurrentSurahOfflineReady: Boolean = false,
    val currentSurahDownloadProgress: Float? = null,
    val arabicFontSizeSp: Float = 31f,
    val playbackSpeed: Float = 1.0f,
    val themeMode: String = "SYSTEM",
    val isRepeatVerseEnabled: Boolean = false,
    val repeatedVerseNumber: Int? = null
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val timingRepository = TimingRepository(application.applicationContext)
    private val resumeDataStore = ResumeDataStore(application.applicationContext)
    private val playerController = QuranPlayerController(application.applicationContext)
    private val downloadTracker = QuranDownloadTracker(application.applicationContext)

    private val corpusReadyFlow = MutableStateFlow(false)
    private val loadedTimingRecitersFlow = MutableStateFlow<Set<String>>(emptySet())
    private val surahsFlow = MutableStateFlow(QuranTextCatalog.surahs)
    private val selectedSurahIdFlow = MutableStateFlow(1)
    private val selectedReciterIdFlow = MutableStateFlow(ReciterCatalog.OFFLINE_RECITER_ID)
    private val lastSavedPositionMsFlow = MutableStateFlow(0L)
    private val lastSavedVerseFlow = MutableStateFlow(1)
    private val repeatVerseTargetFlow = MutableStateFlow<Int?>(null)

    private var lastPersistedTimestampMs = 0L
    private var lastLoopSeekTimestampMs = 0L

    private val playbackAndSelectionFlow = combine(
        corpusReadyFlow,
        surahsFlow,
        selectedSurahIdFlow,
        selectedReciterIdFlow,
        playerController.state
    ) { corpusReady, surahs, surahId, reciterId, player ->
        PlaybackSelectionSnapshot(corpusReady, surahs, surahId, reciterId, player)
    }

    private val downloadStateFlow = combine(
        downloadTracker.downloadedKeys,
        downloadTracker.downloadingProgress,
        downloadTracker.failedKey
    ) { downloadedKeys, progressMap, failedKey ->
        DownloadStateSnapshot(downloadedKeys, progressMap, failedKey)
    }

    private val prefsFlow = combine(
        resumeDataStore.accessibilityPrefsFlow,
        repeatVerseTargetFlow,
        lastSavedPositionMsFlow,
        loadedTimingRecitersFlow
    ) { accessPrefs, repeatVerse, fallbackPos, loadedTimings ->
        PrefsSnapshot(accessPrefs, repeatVerse, fallbackPos, loadedTimings)
    }

    val uiState: StateFlow<QuranUiState> = combine(
        playbackAndSelectionFlow,
        downloadStateFlow,
        prefsFlow
    ) { sel, dl, prefs ->
        val surah = QuranTextCatalog.getSurahById(sel.surahId)
        val reciter = ReciterCatalog.getById(sel.reciterId)
        val effectivePos = if (sel.player.surahId == sel.surahId && sel.player.currentPositionMs > 0L) {
            sel.player.currentPositionMs
        } else {
            prefs.fallbackPos
        }

        val supportsHighlight = sel.corpusReady &&
            reciter.id in prefs.loadedTimings &&
            timingRepository.hasTimingForSurah(sel.surahId, reciter.id)

        val activeSeg = if (supportsHighlight) {
            timingRepository.findActiveSegment(sel.surahId, effectivePos, reciter.id)
        } else {
            null
        }

        val activeVerse = if (supportsHighlight) {
            activeSeg?.verseNumber
                ?: timingRepository.findActiveVerseNumber(sel.surahId, effectivePos, reciter.id)
                ?: lastSavedVerseFlow.value
        } else {
            lastSavedVerseFlow.value
        }

        // Handle Ayah Repeat Loop cleanly during 40ms position updates
        val loopTargetVerse = prefs.repeatVerse
        if (supportsHighlight && sel.player.isPlaying && loopTargetVerse != null) {
            val bounds = timingRepository.getVerseTimeBounds(sel.surahId, loopTargetVerse, reciter.id)
            if (bounds != null && effectivePos >= bounds.second &&
                System.currentTimeMillis() - lastLoopSeekTimestampMs > 400L
            ) {
                lastLoopSeekTimestampMs = System.currentTimeMillis()
                playerController.seekTo(bounds.first)
            }
        }

        if (sel.player.isPlaying && kotlin.math.abs(effectivePos - lastPersistedTimestampMs) >= 1500L) {
            lastPersistedTimestampMs = effectivePos
            viewModelScope.launch {
                resumeDataStore.savePlaybackPosition(
                    surahId = sel.surahId,
                    verseNumber = activeVerse,
                    positionMs = effectivePos,
                    reciterId = sel.reciterId
                )
            }
        }

        val bundledIdsForAll = playerController.getBundledOfflineSurahIds()
        val bundledForCurrent = if (reciter.isOfflinePrimary) bundledIdsForAll else emptySet()
        val downloadedForCurrent = mutableSetOf<Int>()
        val progressBySurah = mutableMapOf<Int, Float>()
        for (s in sel.surahs) {
            val key = reciter.downloadKey(s.id)
            if (key in dl.downloadedKeys) {
                downloadedForCurrent.add(s.id)
            }
            dl.progressMap[key]?.let { pct ->
                progressBySurah[s.id] = pct
            }
        }
        val offlineReadyForCurrent = bundledForCurrent + downloadedForCurrent

        val offlineCountByReciter = mutableMapOf<String, Int>()
        val currentSurahReadyReciters = mutableSetOf<String>()
        val currentSurahProgressReciters = mutableMapOf<String, Float>()
        for (r in ReciterCatalog.reciters) {
            val baseBundled = if (r.isOfflinePrimary) bundledIdsForAll else emptySet()
            var count = baseBundled.size
            for (s in sel.surahs) {
                if (s.id !in baseBundled && r.downloadKey(s.id) in dl.downloadedKeys) {
                    count++
                }
            }
            offlineCountByReciter[r.id] = count

            val curKey = r.downloadKey(surah.id)
            if (surah.id in baseBundled || curKey in dl.downloadedKeys) {
                currentSurahReadyReciters.add(r.id)
            }
            dl.progressMap[curKey]?.let { pct ->
                currentSurahProgressReciters[r.id] = pct
            }
        }

        val quickIds = listOf(1, 36, 55, 67, 112, 113, 114)
        val quickSurahs = quickIds.mapNotNull { id -> sel.surahs.firstOrNull { it.id == id } }

        QuranUiState(
            currentSurah = surah,
            selectedReciter = reciter,
            reciters = ReciterCatalog.reciters,
            surahs = sel.surahs,
            quickAccessSurahs = quickSurahs,
            isPlaying = sel.player.isPlaying,
            isBuffering = sel.player.isBuffering,
            currentPositionMs = effectivePos,
            durationMs = sel.player.durationMs,
            activeVerseNumber = activeVerse.coerceIn(1, surah.verses.size),
            activeWordStartIndex = activeSeg?.wordStartIndex ?: -1,
            activeWordEndIndex = activeSeg?.wordEndIndex ?: -1,
            hasWordTimingForCurrentSurah = supportsHighlight,
            isOfflineErrorVisible = sel.player.isOfflineConnectionError || dl.failedKey != null,
            timingLoaded = sel.corpusReady,
            bundledSurahIds = bundledForCurrent,
            downloadedSurahIds = downloadedForCurrent,
            offlineReadySurahIds = offlineReadyForCurrent,
            downloadProgressBySurahId = progressBySurah,
            offlineReadyCountByReciterId = offlineCountByReciter,
            currentSurahDownloadedByReciterId = currentSurahReadyReciters,
            currentSurahProgressByReciterId = currentSurahProgressReciters,
            isCurrentSurahBundled = surah.id in bundledForCurrent,
            isCurrentSurahDownloaded = surah.id in downloadedForCurrent,
            isCurrentSurahOfflineReady = surah.id in offlineReadyForCurrent,
            currentSurahDownloadProgress = progressBySurah[surah.id],
            arabicFontSizeSp = prefs.accessPrefs.arabicFontSizeSp,
            playbackSpeed = prefs.accessPrefs.playbackSpeed,
            themeMode = prefs.accessPrefs.themeMode,
            isRepeatVerseEnabled = loopTargetVerse != null,
            repeatedVerseNumber = loopTargetVerse
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuranUiState())

    init {
        viewModelScope.launch {
            val allSurahs = QuranTextCatalog.ensureLoaded(getApplication())
            surahsFlow.value = allSurahs
            corpusReadyFlow.value = true

            val saved = resumeDataStore.resumeStateFlow.first()
            val resolvedReciter = ReciterCatalog.getById(saved.reciterId)
            val accessPrefs = resumeDataStore.accessibilityPrefsFlow.first()
            selectedSurahIdFlow.value = saved.surahId
            selectedReciterIdFlow.value = resolvedReciter.id
            lastSavedPositionMsFlow.value = saved.positionMs
            lastSavedVerseFlow.value = saved.verseNumber
            playerController.setPlaybackSpeed(accessPrefs.playbackSpeed)

            ensureTimingLoaded(resolvedReciter.id)

            playerController.loadSurah(
                surahId = saved.surahId,
                reciterId = resolvedReciter.id,
                startPositionMs = saved.positionMs,
                autoPlay = false
            )
        }
    }

    private fun ensureTimingLoaded(reciterId: String) {
        if (reciterId in loadedTimingRecitersFlow.value) return
        viewModelScope.launch {
            timingRepository.ensureLoaded(reciterId)
            loadedTimingRecitersFlow.value = loadedTimingRecitersFlow.value + reciterId
        }
    }

    fun onTogglePlayPause() {
        val state = uiState.value
        if (state.isPlaying) {
            saveCurrentPositionNow()
        }
        playerController.togglePlayPause(
            surahId = state.currentSurah.id,
            reciterId = state.selectedReciter.id,
            fallbackPositionMs = state.currentPositionMs
        )
    }

    fun onSelectSurah(surahId: Int, autoPlay: Boolean = true) {
        selectedSurahIdFlow.value = surahId
        lastSavedPositionMsFlow.value = 0L
        lastSavedVerseFlow.value = 1
        lastPersistedTimestampMs = 0L
        repeatVerseTargetFlow.value = null

        val reciterId = selectedReciterIdFlow.value
        viewModelScope.launch {
            resumeDataStore.savePlaybackPosition(surahId, 1, 0L, reciterId)
        }
        playerController.loadSurah(
            surahId = surahId,
            reciterId = reciterId,
            startPositionMs = 0L,
            autoPlay = autoPlay
        )
    }

    fun onPreviousSurah() {
        val prevId = QuranTextCatalog.getPreviousSurahId(uiState.value.currentSurah.id)
        onSelectSurah(prevId, autoPlay = uiState.value.isPlaying)
    }

    fun onNextSurah() {
        val nextId = QuranTextCatalog.getNextSurahId(uiState.value.currentSurah.id)
        onSelectSurah(nextId, autoPlay = uiState.value.isPlaying)
    }

    fun onSeekTo(positionMs: Long) {
        lastSavedPositionMsFlow.value = positionMs
        playerController.seekTo(positionMs)
        saveCurrentPositionNow(explicitPos = positionMs)
    }

    fun onTapWord(verseNumber: Int, wordIndex: Int) {
        val surahId = uiState.value.currentSurah.id
        val reciterId = uiState.value.selectedReciter.id
        val startMs = timingRepository.findStartMsForWord(surahId, verseNumber, wordIndex, reciterId)
            ?: timingRepository.findStartMsForVerse(surahId, verseNumber, reciterId)
            ?: return

        lastSavedPositionMsFlow.value = startMs
        lastSavedVerseFlow.value = verseNumber
        if (repeatVerseTargetFlow.value != null) {
            repeatVerseTargetFlow.value = verseNumber
        }

        val playerState = playerController.state.value
        if (playerState.surahId != surahId || !playerState.isPlaying) {
            playerController.loadSurah(
                surahId = surahId,
                reciterId = uiState.value.selectedReciter.id,
                startPositionMs = startMs,
                autoPlay = true
            )
        } else {
            playerController.seekTo(startMs)
        }
        saveCurrentPositionNow(explicitPos = startMs, explicitVerse = verseNumber)
    }

    fun onIncreaseFontSize() {
        val steps = listOf(26f, 31f, 38f, 44f)
        val current = uiState.value.arabicFontSizeSp
        val next = steps.firstOrNull { it > current + 0.5f } ?: steps.last()
        viewModelScope.launch { resumeDataStore.saveFontSize(next) }
    }

    fun onDecreaseFontSize() {
        val steps = listOf(26f, 31f, 38f, 44f)
        val current = uiState.value.arabicFontSizeSp
        val prev = steps.lastOrNull { it < current - 0.5f } ?: steps.first()
        viewModelScope.launch { resumeDataStore.saveFontSize(prev) }
    }

    fun onCyclePlaybackSpeed() {
        val speeds = listOf(0.8f, 1.0f, 1.2f)
        val current = uiState.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        playerController.setPlaybackSpeed(next)
        viewModelScope.launch { resumeDataStore.savePlaybackSpeed(next) }
    }

    fun onToggleRepeatVerse() {
        val currentTarget = repeatVerseTargetFlow.value
        if (currentTarget != null) {
            repeatVerseTargetFlow.value = null
        } else {
            repeatVerseTargetFlow.value = uiState.value.activeVerseNumber
        }
    }

    fun onCycleThemeMode() {
        val modes = listOf("SYSTEM", "LIGHT", "DARK")
        val idx = modes.indexOf(uiState.value.themeMode)
        val next = modes[(idx + 1) % modes.size]
        viewModelScope.launch { resumeDataStore.saveThemeMode(next) }
    }

    fun onSelectReciter(reciter: ReciterInfo, autoPlay: Boolean = true) {
        val surahId = uiState.value.currentSurah.id
        val currentPos = uiState.value.currentPositionMs
        ensureTimingLoaded(reciter.id)

        val isReadyOffline = surahId in (if (reciter.isOfflinePrimary) playerController.getBundledOfflineSurahIds() else emptySet()) ||
            reciter.downloadKey(surahId) in downloadTracker.downloadedKeys.value

        if (autoPlay && !reciter.isOfflinePrimary && !isReadyOffline) {
            val cdnUrl = reciter.buildCdnUrl(surahId)
            val isCached = QuranCacheProvider.isUrlCached(getApplication(), cdnUrl)
            if (!isCached && !playerController.isNetworkAvailable()) {
                playerController.pause()
                selectedReciterIdFlow.value = reciter.id
                playerController.loadSurah(
                    surahId = surahId,
                    reciterId = reciter.id,
                    startPositionMs = currentPos,
                    autoPlay = true
                )
                return
            }
        }

        selectedReciterIdFlow.value = reciter.id
        viewModelScope.launch {
            resumeDataStore.saveReciter(reciter.id)
        }
        playerController.loadSurah(
            surahId = surahId,
            reciterId = reciter.id,
            startPositionMs = currentPos,
            autoPlay = autoPlay
        )
    }

    fun onDownloadSurah(surahId: Int, reciter: ReciterInfo = uiState.value.selectedReciter) {
        val state = uiState.value
        val isBundled = reciter.isOfflinePrimary && playerController.hasOfflineOpusAsset(surahId)
        val isAlreadyDownloaded = reciter.downloadKey(surahId) in downloadTracker.downloadedKeys.value
        if (isBundled || isAlreadyDownloaded) return

        val surah = QuranTextCatalog.getSurahById(surahId)
        if (!playerController.isNetworkAvailable()) {
            playerController.loadSurah(
                surahId = surahId,
                reciterId = reciter.id,
                startPositionMs = state.currentPositionMs,
                autoPlay = true
            )
            return
        }
        downloadTracker.startDownload(reciter, surah)
    }

    fun onDownloadShortSurahsBatch() {
        val state = uiState.value
        val reciter = state.selectedReciter
        val pendingIds = (93..114).filter { id ->
            id !in state.offlineReadySurahIds && id !in state.downloadProgressBySurahId
        }
        if (pendingIds.isEmpty()) return

        if (!playerController.isNetworkAvailable()) {
            playerController.loadSurah(
                surahId = state.currentSurah.id,
                reciterId = reciter.id,
                startPositionMs = state.currentPositionMs,
                autoPlay = true
            )
            return
        }
        for (id in pendingIds) {
            downloadTracker.startDownload(reciter, QuranTextCatalog.getSurahById(id))
        }
    }

    fun onRemoveSurahDownload(surahId: Int, reciter: ReciterInfo = uiState.value.selectedReciter) {
        val isBundled = reciter.isOfflinePrimary && playerController.hasOfflineOpusAsset(surahId)
        if (isBundled) return
        val surah = QuranTextCatalog.getSurahById(surahId)
        downloadTracker.removeDownload(reciter, surah)
    }

    fun onFallbackToOfflineReciter() {
        playerController.clearOfflineError()
        downloadTracker.clearFailedState()
        val offlineReciter = ReciterCatalog.getById(ReciterCatalog.OFFLINE_RECITER_ID)
        selectedReciterIdFlow.value = offlineReciter.id
        viewModelScope.launch {
            resumeDataStore.saveReciter(offlineReciter.id)
        }
        playerController.loadSurah(
            surahId = uiState.value.currentSurah.id,
            reciterId = offlineReciter.id,
            startPositionMs = uiState.value.currentPositionMs,
            autoPlay = true
        )
    }

    fun onDismissOfflineError() {
        playerController.clearOfflineError()
        downloadTracker.clearFailedState()
    }

    private fun saveCurrentPositionNow(
        explicitPos: Long? = null,
        explicitVerse: Int? = null
    ) {
        val state = uiState.value
        val pos = explicitPos ?: state.currentPositionMs
        val verse = explicitVerse ?: state.activeVerseNumber
        viewModelScope.launch {
            resumeDataStore.savePlaybackPosition(
                surahId = state.currentSurah.id,
                verseNumber = verse,
                positionMs = pos,
                reciterId = state.selectedReciter.id
            )
        }
    }

    override fun onCleared() {
        saveCurrentPositionNow()
        downloadTracker.release()
        playerController.release()
        super.onCleared()
    }

    private data class PlaybackSelectionSnapshot(
        val corpusReady: Boolean,
        val surahs: List<SurahInfo>,
        val surahId: Int,
        val reciterId: String,
        val player: com.example.player.PlayerSnapshot
    )

    private data class DownloadStateSnapshot(
        val downloadedKeys: Set<String>,
        val progressMap: Map<String, Float>,
        val failedKey: String?
    )

    private data class PrefsSnapshot(
        val accessPrefs: UserAccessibilityPrefs,
        val repeatVerse: Int?,
        val fallbackPos: Long,
        val loadedTimings: Set<String>
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QuranViewModel(application) as T
                }
            }
    }
}
