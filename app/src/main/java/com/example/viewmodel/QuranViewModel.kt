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
import com.example.player.QuranCacheProvider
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
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val activeVerseNumber: Int = 1,
    val activeWordStartIndex: Int = -1,
    val activeWordEndIndex: Int = -1,
    val hasWordTimingForCurrentSurah: Boolean = false,
    val isOfflineErrorVisible: Boolean = false,
    val timingLoaded: Boolean = false
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val timingRepository = TimingRepository(application.applicationContext)
    private val resumeDataStore = ResumeDataStore(application.applicationContext)
    private val playerController = QuranPlayerController(application.applicationContext)

    private val timingLoadedFlow = MutableStateFlow(false)
    private val selectedSurahIdFlow = MutableStateFlow(1)
    private val selectedReciterIdFlow = MutableStateFlow(ReciterCatalog.OFFLINE_RECITER_ID)
    private val lastSavedPositionMsFlow = MutableStateFlow(0L)
    private val lastSavedVerseFlow = MutableStateFlow(1)

    private var lastPersistedTimestampMs = 0L

    val uiState: StateFlow<QuranUiState> = combine(
        timingLoadedFlow,
        selectedSurahIdFlow,
        selectedReciterIdFlow,
        playerController.state,
        lastSavedPositionMsFlow
    ) { timingLoaded, surahId, reciterId, player, fallbackPos ->
        val surah = QuranTextCatalog.getSurahById(surahId)
        val reciter = ReciterCatalog.getById(reciterId)
        val effectivePos = if (player.surahId == surahId && player.currentPositionMs > 0L) {
            player.currentPositionMs
        } else {
            fallbackPos
        }

        val supportsHighlight = reciter.isOfflinePrimary &&
            timingLoaded &&
            timingRepository.hasTimingForSurah(surahId)

        val activeSeg = if (supportsHighlight) {
            timingRepository.findActiveSegment(surahId, effectivePos)
        } else {
            null
        }

        val activeVerse = if (supportsHighlight) {
            activeSeg?.verseNumber
                ?: timingRepository.findActiveVerseNumber(surahId, effectivePos)
                ?: lastSavedVerseFlow.value
        } else {
            1
        }

        // Periodically persist playback position for Auto-Resume
        if (player.isPlaying && kotlin.math.abs(effectivePos - lastPersistedTimestampMs) >= 1500L) {
            lastPersistedTimestampMs = effectivePos
            viewModelScope.launch {
                resumeDataStore.savePlaybackPosition(
                    surahId = surahId,
                    verseNumber = activeVerse,
                    positionMs = effectivePos,
                    reciterId = reciterId
                )
            }
        }

        QuranUiState(
            currentSurah = surah,
            selectedReciter = reciter,
            reciters = ReciterCatalog.reciters,
            surahs = QuranTextCatalog.surahs,
            isPlaying = player.isPlaying,
            isBuffering = player.isBuffering,
            currentPositionMs = effectivePos,
            durationMs = player.durationMs,
            activeVerseNumber = activeVerse.coerceIn(1, surah.verses.size),
            activeWordStartIndex = activeSeg?.wordStartIndex ?: -1,
            activeWordEndIndex = activeSeg?.wordEndIndex ?: -1,
            hasWordTimingForCurrentSurah = supportsHighlight,
            isOfflineErrorVisible = player.isOfflineConnectionError,
            timingLoaded = timingLoaded
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuranUiState())

    init {
        viewModelScope.launch {
            timingRepository.ensureLoaded()
            timingLoadedFlow.value = true

            val saved = resumeDataStore.resumeStateFlow.first()
            selectedSurahIdFlow.value = saved.surahId
            selectedReciterIdFlow.value = saved.reciterId
            lastSavedPositionMsFlow.value = saved.positionMs
            lastSavedVerseFlow.value = saved.verseNumber

            playerController.loadSurah(
                surahId = saved.surahId,
                reciterId = saved.reciterId,
                startPositionMs = saved.positionMs,
                autoPlay = false
            )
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
        val startMs = timingRepository.findStartMsForWord(surahId, verseNumber, wordIndex)
            ?: timingRepository.findStartMsForVerse(surahId, verseNumber)
            ?: return

        lastSavedPositionMsFlow.value = startMs
        lastSavedVerseFlow.value = verseNumber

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

    fun onSelectReciter(reciter: ReciterInfo) {
        val surahId = uiState.value.currentSurah.id
        val currentPos = uiState.value.currentPositionMs

        if (!reciter.isOfflinePrimary) {
            val cdnUrl = reciter.buildCdnUrl(surahId)
            val isCached = QuranCacheProvider.isUrlCached(getApplication(), cdnUrl)
            if (!isCached && !playerController.isNetworkAvailable()) {
                // Offline and not cached -> show friendly offline alert with 1-tap switch back to Al-Faqih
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
            autoPlay = true
        )
    }

    fun onFallbackToOfflineReciter() {
        playerController.clearOfflineError()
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
        playerController.release()
        super.onCleared()
    }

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
