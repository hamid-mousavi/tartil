package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DailyDhikrCatalog
import com.example.data.DailyDhikrItem
import com.example.data.DuaCatalog
import com.example.data.DuaInfo
import com.example.data.QuranTextCatalog
import com.example.data.ReciterCatalog
import com.example.data.ReciterInfo
import com.example.data.ResumeDataStore
import com.example.data.SurahInfo
import com.example.data.UserAccessibilityPrefs
import com.example.player.AudioContentMode
import com.example.player.PromptAudioPlayer
import com.example.player.QuranCacheProvider
import com.example.player.QuranDownloadTracker
import com.example.player.QuranPlayerController
import com.example.repository.TimingRepository
import com.example.voice.VoiceDuaRecognitionOutcome
import com.example.voice.VoiceRecognitionOutcome
import com.example.voice.VoiceSurahMatcher
import com.example.voice.VoskSurahRecognizer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil

sealed interface VoiceSearchUiState {
    data object Idle : VoiceSearchUiState
    data object MicPermissionExplanation : VoiceSearchUiState
    data class Listening(val isPreparingModel: Boolean = false) : VoiceSearchUiState
    data class ConfirmMatch(val surah: SurahInfo) : VoiceSearchUiState
    data class AmbiguousCandidates(val candidates: List<SurahInfo>) : VoiceSearchUiState
}

sealed interface DuaVoiceSearchUiState {
    data object Idle : DuaVoiceSearchUiState
    data object MicPermissionExplanation : DuaVoiceSearchUiState
    data class Listening(val isPreparingModel: Boolean = false) : DuaVoiceSearchUiState
    data class ConfirmMatch(val dua: DuaInfo) : DuaVoiceSearchUiState
    data class AmbiguousCandidates(val candidates: List<DuaInfo>) : DuaVoiceSearchUiState
}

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
    val offlineFallbackReciter: ReciterInfo? = null,
    val arabicFontSizeSp: Float = 31f,
    val playbackSpeed: Float = 1.0f,
    val isSlowModeEnabled: Boolean = false,
    val isFastModeEnabled: Boolean = false,
    val isContinuousQuranMode: Boolean = false,
    val themeMode: String = "SYSTEM",
    val isRepeatVerseEnabled: Boolean = false,
    val repeatedVerseNumber: Int? = null,
    val isHomeGuideSpeaking: Boolean = false,
    val isDuaHomeGuideSpeaking: Boolean = false,
    val speakingSurahId: Int? = null,
    val speakingDuaId: Int? = null,
    val isHomeGuideDialogVisible: Boolean = false,
    val isTtsUnavailableDialogVisible: Boolean = false,
    val hasRequestedMicPermission: Boolean = false,
    val voiceSearchUiState: VoiceSearchUiState = VoiceSearchUiState.Idle,
    val duaVoiceSearchUiState: DuaVoiceSearchUiState = DuaVoiceSearchUiState.Idle,
    // Ad'iyah (Duas) state
    val duas: List<DuaInfo> = DuaCatalog.duas,
    val currentDua: DuaInfo = DuaCatalog.duas.first(),
    val favoriteDuas: List<DuaInfo> = emptyList(),
    val duaCatalogLoaded: Boolean = false,
    val activeContentMode: AudioContentMode = AudioContentMode.QURAN,
    val isDuaPlaying: Boolean = false,
    val isDuaBuffering: Boolean = false,
    val duaPositionMs: Long = 0L,
    val duaDurationMs: Long = 0L,
    val activeDuaPhraseIndex: Int = 1,
    val downloadedDuaIds: Set<Int> = emptySet(),
    val downloadingDuaProgressById: Map<Int, Float> = emptyMap(),
    val isRepeatDuaPhraseEnabled: Boolean = false,
    val repeatedDuaPhraseIndex: Int? = null,
    val isOfflineErrorForDua: Boolean = false,
    // Convenience & Ergonomics
    val isAutoPlayNextEnabled: Boolean = false,
    val sleepTimerMinutes: Int? = null,
    val sleepTimerRemainingMinutes: Int? = null,
    // Daily Dhikr & Tasbih
    val dailyDhikrs: List<DailyDhikrItem> = DailyDhikrCatalog.items,
    val selectedDhikr: DailyDhikrItem = DailyDhikrCatalog.items.first(),
    val todayWeekdayDhikr: DailyDhikrItem = DailyDhikrCatalog.getTodayWeekdayDhikr(),
    val selectedDhikrCount: Int = 0,
    val speakingDhikrId: String? = null,
    val isDhikrGuideSpeaking: Boolean = false
)

class QuranViewModel(application: Application) : AndroidViewModel(application) {

    private val timingRepository = TimingRepository(application.applicationContext)
    private val resumeDataStore = ResumeDataStore(application.applicationContext)
    private val playerController = QuranPlayerController(application.applicationContext)
    private val downloadTracker = QuranDownloadTracker(application.applicationContext)
    private val promptPlayer = PromptAudioPlayer(application.applicationContext)
    private val voskRecognizer = VoskSurahRecognizer(application.applicationContext)

    private val corpusReadyFlow = MutableStateFlow(false)
    private val duaCatalogReadyFlow = MutableStateFlow(false)
    private val loadedTimingRecitersFlow = MutableStateFlow<Set<String>>(emptySet())
    private val surahsFlow = MutableStateFlow(QuranTextCatalog.surahs)
    private val duasFlow = MutableStateFlow(DuaCatalog.duas)
    private val selectedSurahIdFlow = MutableStateFlow(1)
    private val selectedReciterIdFlow = MutableStateFlow(ReciterCatalog.OFFLINE_RECITER_ID)
    private val selectedDuaIdFlow = MutableStateFlow(1)
    private val lastSavedPositionMsFlow = MutableStateFlow(0L)
    private val lastSavedVerseFlow = MutableStateFlow(1)
    private val lastSavedDuaPositionMsFlow = MutableStateFlow(0L)
    private val lastSavedDuaPhraseIndexFlow = MutableStateFlow(1)
    private val repeatVerseTargetFlow = MutableStateFlow<Int?>(null)
    private val repeatDuaPhraseTargetFlow = MutableStateFlow<Int?>(null)
    private val sleepTimerMinutesFlow = MutableStateFlow<Int?>(null)
    private val sleepTimerRemainingSecondsFlow = MutableStateFlow<Int?>(null)
    private val selectedDhikrIdFlow = MutableStateFlow(DailyDhikrCatalog.items.first().id)
    private val selectedDhikrCountFlow = MutableStateFlow(0)
    private val voiceSearchUiStateFlow = MutableStateFlow<VoiceSearchUiState>(VoiceSearchUiState.Idle)
    private val duaVoiceSearchUiStateFlow = MutableStateFlow<DuaVoiceSearchUiState>(DuaVoiceSearchUiState.Idle)

    private var voiceSessionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var voiceSessionToken = 0L

    private var lastPersistedTimestampMs = 0L
    private var lastPersistedDuaTimestampMs = 0L
    private var lastLoopSeekTimestampMs = 0L
    private var lastDuaLoopSeekTimestampMs = 0L
    private var wasOfflineErrorVisible = false

    private val playbackAndSelectionFlow = combine(
        corpusReadyFlow,
        surahsFlow,
        selectedSurahIdFlow,
        selectedReciterIdFlow,
        playerController.state
    ) { corpusReady, surahs, surahId, reciterId, player ->
        PlaybackSelectionSnapshot(corpusReady, surahs, surahId, reciterId, player)
    }

    private val duaSelectionFlow = combine(
        duaCatalogReadyFlow,
        duasFlow,
        selectedDuaIdFlow,
        lastSavedDuaPositionMsFlow,
        repeatDuaPhraseTargetFlow
    ) { duaReady, duas, duaId, fallbackDuaPos, repeatDuaPhrase ->
        DuaSelectionSnapshot(duaReady, duas, duaId, fallbackDuaPos, repeatDuaPhrase)
    }

    private val downloadStateFlow = combine(
        downloadTracker.downloadedKeys,
        downloadTracker.downloadingProgress,
        downloadTracker.failedKey
    ) { downloadedKeys, progressMap, failedKey ->
        DownloadStateSnapshot(downloadedKeys, progressMap, failedKey)
    }

    private val promptBaseFlow = combine(
        promptPlayer.activePromptKey,
        promptPlayer.activeSurahSpeakerId,
        promptPlayer.activeDuaSpeakerId,
        promptPlayer.showHomeGuideDialog,
        promptPlayer.ttsUnavailablePrompt
    ) { activePrompt, speakingSurahId, speakingDuaId, showGuideDialog, ttsUnavailable ->
        PromptBaseSnapshot(activePrompt, speakingSurahId, speakingDuaId, showGuideDialog, ttsUnavailable)
    }

    private val promptStateFlow = combine(
        promptBaseFlow,
        voiceSearchUiStateFlow,
        duaVoiceSearchUiStateFlow
    ) { base, voiceSearchUi, duaVoiceSearchUi ->
        PromptStateSnapshot(
            activePromptKey = base.activePromptKey,
            speakingSurahId = base.speakingSurahId,
            speakingDuaSpeakerId = base.speakingDuaSpeakerId,
            showHomeGuideDialog = base.showHomeGuideDialog,
            ttsUnavailablePrompt = base.ttsUnavailablePrompt,
            voiceSearchUiState = voiceSearchUi,
            duaVoiceSearchUiState = duaVoiceSearchUi
        )
    }

    private val prefsFlow = combine(
        resumeDataStore.accessibilityPrefsFlow,
        repeatVerseTargetFlow,
        lastSavedPositionMsFlow,
        loadedTimingRecitersFlow,
        promptStateFlow
    ) { accessPrefs, repeatVerse, fallbackPos, loadedTimings, promptState ->
        PrefsSnapshot(accessPrefs, repeatVerse, fallbackPos, loadedTimings, promptState)
    }

    private val dhikrBaseFlow = combine(
        selectedDhikrIdFlow,
        selectedDhikrCountFlow,
        promptPlayer.activeDhikrSpeakerId
    ) { dhikrId, count, speakingDhikrId ->
        Triple(dhikrId, count, speakingDhikrId)
    }

    private val sleepAndDhikrFlow = combine(
        sleepTimerMinutesFlow,
        sleepTimerRemainingSecondsFlow,
        dhikrBaseFlow
    ) { sleepMins, sleepRemSecs, dhikrTriple ->
        SleepAndDhikrSnapshot(
            sleepTimerMinutes = sleepMins,
            sleepTimerRemainingSeconds = sleepRemSecs,
            selectedDhikrId = dhikrTriple.first,
            selectedDhikrCount = dhikrTriple.second,
            speakingDhikrId = dhikrTriple.third
        )
    }

    val uiState: StateFlow<QuranUiState> = combine(
        playbackAndSelectionFlow,
        duaSelectionFlow,
        downloadStateFlow,
        prefsFlow,
        sleepAndDhikrFlow
    ) { sel, duaSel, dl, prefs, extra ->
        val surah = QuranTextCatalog.getSurahById(sel.surahId)
        val reciter = ReciterCatalog.getById(sel.reciterId)
        val isQuranPlayerActive = sel.player.contentMode == AudioContentMode.QURAN
        val isQuranPlaying = isQuranPlayerActive && sel.player.isPlaying
        val isQuranBuffering = isQuranPlayerActive && sel.player.isBuffering
        val effectivePos = if (isQuranPlayerActive && sel.player.surahId == sel.surahId && sel.player.currentPositionMs > 0L) {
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

        val loopTargetVerse = prefs.repeatVerse
        if (supportsHighlight && isQuranPlaying && loopTargetVerse != null) {
            val bounds = timingRepository.getVerseTimeBounds(sel.surahId, loopTargetVerse, reciter.id)
            if (bounds != null && effectivePos >= bounds.second &&
                System.currentTimeMillis() - lastLoopSeekTimestampMs > 400L
            ) {
                lastLoopSeekTimestampMs = System.currentTimeMillis()
                playerController.seekTo(bounds.first)
            }
        }

        if (isQuranPlaying && kotlin.math.abs(effectivePos - lastPersistedTimestampMs) >= 1500L) {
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
        val offlineFallbackReciter = selectOfflineFallbackReciter(
            currentReciterId = reciter.id,
            readyReciterIdsForCurrentSurah = currentSurahReadyReciters
        )

        val quickSurahs = FAVORITE_SURAH_IDS.mapNotNull { id ->
            sel.surahs.firstOrNull { it.id == id }
        }

        val currentDua = DuaCatalog.getDuaById(duaSel.duaId)
        val isDuaPlayerActive = sel.player.contentMode == AudioContentMode.DUA
        val isDuaPlaying = isDuaPlayerActive && sel.player.isPlaying
        val isDuaBuffering = isDuaPlayerActive && sel.player.isBuffering
        val effectiveDuaPos = if (isDuaPlayerActive && sel.player.duaId == currentDua.id && sel.player.currentPositionMs > 0L) {
            sel.player.currentPositionMs
        } else {
            duaSel.fallbackDuaPos
        }

        val activeDuaPhrase = if (duaSel.duaReady && currentDua.hasPhraseTiming) {
            DuaCatalog.findActivePhraseIndex(currentDua, effectiveDuaPos) ?: lastSavedDuaPhraseIndexFlow.value
        } else {
            lastSavedDuaPhraseIndexFlow.value
        }.coerceIn(1, currentDua.phrases.size.coerceAtLeast(1))

        val loopTargetDuaPhrase = duaSel.repeatDuaPhrase
        if (duaSel.duaReady && currentDua.hasPhraseTiming && isDuaPlaying && loopTargetDuaPhrase != null) {
            val bounds = DuaCatalog.getPhraseBounds(currentDua, loopTargetDuaPhrase)
            if (bounds != null && effectiveDuaPos >= bounds.second &&
                System.currentTimeMillis() - lastDuaLoopSeekTimestampMs > 400L
            ) {
                lastDuaLoopSeekTimestampMs = System.currentTimeMillis()
                playerController.seekTo(bounds.first)
            }
        }

        if (isDuaPlaying && kotlin.math.abs(effectiveDuaPos - lastPersistedDuaTimestampMs) >= 1500L) {
            lastPersistedDuaTimestampMs = effectiveDuaPos
            lastSavedDuaPhraseIndexFlow.value = activeDuaPhrase
            viewModelScope.launch {
                resumeDataStore.saveDuaPlaybackPosition(
                    duaId = currentDua.id,
                    phraseIndex = activeDuaPhrase,
                    positionMs = effectiveDuaPos
                )
            }
        }

        val downloadedDuaIds = mutableSetOf<Int>()
        val progressByDuaId = mutableMapOf<Int, Float>()
        for (d in duaSel.duas) {
            val key = d.downloadKey()
            if (key in dl.downloadedKeys) {
                downloadedDuaIds.add(d.id)
            }
            dl.progressMap[key]?.let { pct ->
                progressByDuaId[d.id] = pct
            }
        }

        val isOfflineForDua = (sel.player.isOfflineConnectionError && isDuaPlayerActive) ||
            (dl.failedKey?.startsWith("dua_") == true)

        val isOfflineVisible = sel.player.isOfflineConnectionError || dl.failedKey != null
        if (isOfflineVisible && !wasOfflineErrorVisible) {
            promptPlayer.playPrompt(PROMPT_NO_INTERNET)
        }
        wasOfflineErrorVisible = isOfflineVisible

        QuranUiState(
            currentSurah = surah,
            selectedReciter = reciter,
            reciters = ReciterCatalog.reciters,
            surahs = sel.surahs,
            quickAccessSurahs = quickSurahs,
            isPlaying = isQuranPlaying,
            isBuffering = isQuranBuffering,
            currentPositionMs = effectivePos,
            durationMs = if (isQuranPlayerActive) sel.player.durationMs else 0L,
            activeVerseNumber = activeVerse.coerceIn(1, surah.verses.size),
            activeWordStartIndex = activeSeg?.wordStartIndex ?: -1,
            activeWordEndIndex = activeSeg?.wordEndIndex ?: -1,
            hasWordTimingForCurrentSurah = supportsHighlight,
            isOfflineErrorVisible = isOfflineVisible,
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
            offlineFallbackReciter = offlineFallbackReciter,
            arabicFontSizeSp = prefs.accessPrefs.arabicFontSizeSp,
            playbackSpeed = prefs.accessPrefs.playbackSpeed,
            isSlowModeEnabled = prefs.accessPrefs.playbackSpeed < 0.9f,
            isFastModeEnabled = prefs.accessPrefs.playbackSpeed > 1.1f,
            isContinuousQuranMode = prefs.accessPrefs.isContinuousQuranMode,
            themeMode = prefs.accessPrefs.themeMode,
            isRepeatVerseEnabled = loopTargetVerse != null,
            repeatedVerseNumber = loopTargetVerse,
            isHomeGuideSpeaking = prefs.promptState.activePromptKey == PROMPT_GUIDE_HOME,
            isDuaHomeGuideSpeaking = prefs.promptState.activePromptKey == PROMPT_GUIDE_DUA_HOME,
            speakingSurahId = prefs.promptState.speakingSurahId,
            speakingDuaId = prefs.promptState.speakingDuaSpeakerId,
            isHomeGuideDialogVisible = prefs.promptState.showHomeGuideDialog,
            isTtsUnavailableDialogVisible = prefs.promptState.ttsUnavailablePrompt,
            hasRequestedMicPermission = prefs.accessPrefs.hasRequestedMicPermission,
            voiceSearchUiState = prefs.promptState.voiceSearchUiState,
            duaVoiceSearchUiState = prefs.promptState.duaVoiceSearchUiState,
            duas = duaSel.duas,
            currentDua = currentDua,
            favoriteDuas = duaSel.duas.filter { it.isFavorite },
            duaCatalogLoaded = duaSel.duaReady,
            activeContentMode = sel.player.contentMode,
            isDuaPlaying = isDuaPlaying,
            isDuaBuffering = isDuaBuffering,
            duaPositionMs = effectiveDuaPos,
            duaDurationMs = if (isDuaPlayerActive) sel.player.durationMs else 0L,
            activeDuaPhraseIndex = activeDuaPhrase,
            downloadedDuaIds = downloadedDuaIds,
            downloadingDuaProgressById = progressByDuaId,
            isRepeatDuaPhraseEnabled = loopTargetDuaPhrase != null,
            repeatedDuaPhraseIndex = loopTargetDuaPhrase,
            isOfflineErrorForDua = isOfflineForDua,
            isAutoPlayNextEnabled = prefs.accessPrefs.autoPlayNextEnabled,
            sleepTimerMinutes = extra.sleepTimerMinutes,
            sleepTimerRemainingMinutes = extra.sleepTimerRemainingSeconds?.let { secs ->
                if (secs > 0) ceil(secs / 60.0).toInt().coerceAtLeast(1) else null
            },
            dailyDhikrs = DailyDhikrCatalog.items,
            selectedDhikr = DailyDhikrCatalog.getById(extra.selectedDhikrId),
            todayWeekdayDhikr = DailyDhikrCatalog.getTodayWeekdayDhikr(),
            selectedDhikrCount = extra.selectedDhikrCount,
            speakingDhikrId = extra.speakingDhikrId,
            isDhikrGuideSpeaking = prefs.promptState.activePromptKey == PROMPT_GUIDE_DHIKR
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuranUiState())

    init {
        viewModelScope.launch {
            playerController.activeSessionRestored.collect { restored ->
                when (restored.contentMode) {
                    AudioContentMode.QURAN -> {
                        val reciter = ReciterCatalog.getById(restored.reciterId)
                        selectedSurahIdFlow.value = restored.surahId
                        selectedReciterIdFlow.value = reciter.id
                        lastSavedPositionMsFlow.value = restored.currentPositionMs
                        ensureTimingLoaded(reciter.id)
                    }
                    AudioContentMode.DUA -> {
                        selectedDuaIdFlow.value = DuaCatalog.getDuaById(restored.duaId).id
                        lastSavedDuaPositionMsFlow.value = restored.currentPositionMs
                    }
                }
            }
        }

        viewModelScope.launch {
            playerController.playbackEndedEvents.collect { ended ->
                if (!uiState.value.isAutoPlayNextEnabled) return@collect
                when (ended.contentMode) {
                    AudioContentMode.QURAN -> {
                        if (repeatVerseTargetFlow.value == null) {
                            val nextId = QuranTextCatalog.getNextSurahId(ended.surahId)
                            onSelectSurah(nextId, autoPlay = true)
                        }
                    }
                    AudioContentMode.DUA -> {
                        if (repeatDuaPhraseTargetFlow.value == null) {
                            val nextId = DuaCatalog.getNextDuaId(ended.duaId)
                            onSelectDua(nextId, autoPlay = true)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            val allSurahs = QuranTextCatalog.ensureLoaded(getApplication())
            surahsFlow.value = allSurahs
            corpusReadyFlow.value = true

            val allDuas = DuaCatalog.ensureLoaded(getApplication())
            duasFlow.value = allDuas
            duaCatalogReadyFlow.value = true

            val saved = resumeDataStore.resumeStateFlow.first()
            val savedDua = resumeDataStore.duaResumeStateFlow.first()
            val savedDhikr = resumeDataStore.dhikrStateFlow.first()
            val resolvedReciter = ReciterCatalog.getById(saved.reciterId)
            val accessPrefs = resumeDataStore.accessibilityPrefsFlow.first()

            selectedSurahIdFlow.value = saved.surahId
            selectedReciterIdFlow.value = resolvedReciter.id
            lastSavedPositionMsFlow.value = saved.positionMs
            lastSavedVerseFlow.value = saved.verseNumber

            selectedDuaIdFlow.value = DuaCatalog.getDuaById(savedDua.duaId).id
            lastSavedDuaPositionMsFlow.value = savedDua.positionMs
            lastSavedDuaPhraseIndexFlow.value = savedDua.phraseIndex

            selectedDhikrIdFlow.value = DailyDhikrCatalog.getById(savedDhikr.dhikrId).id
            selectedDhikrCountFlow.value = savedDhikr.count

            playerController.setPlaybackSpeed(accessPrefs.playbackSpeed)

            ensureTimingLoaded(resolvedReciter.id)

            playerController.loadSurahIfIdle(
                surahId = saved.surahId,
                reciterId = resolvedReciter.id,
                startPositionMs = saved.positionMs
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

    fun onPlayHomeGuide() {
        pauseAnyActivePlayback()
        promptPlayer.playPrompt(PROMPT_GUIDE_HOME)
    }

    fun onPlayDuaHomeGuide() {
        pauseAnyActivePlayback()
        promptPlayer.playPrompt(PROMPT_GUIDE_DUA_HOME)
    }

    fun onPlayDuaName(duaId: Int) {
        pauseAnyActivePlayback()
        val dua = DuaCatalog.getDuaById(duaId)
        promptPlayer.playDuaName(
            duaId = duaId,
            persianTitle = dua.persianTitle,
            arabicTitle = dua.arabicTitle
        )
    }

    private fun pauseAnyActivePlayback() {
        if (uiState.value.isPlaying) {
            saveCurrentPositionNow()
            playerController.pause()
        } else if (uiState.value.isDuaPlaying) {
            saveCurrentDuaPositionNow()
            playerController.pause()
        }
    }

    fun onPlaySurahName(surahId: Int) {
        pauseAnyActivePlayback()
        val surah = QuranTextCatalog.getSurahById(surahId)
        val shortName = VoiceSurahMatcher.formatShortPersianName(surah.persianName)
        promptPlayer.playSurahName(
            surahId = surahId,
            persianShortName = shortName,
            arabicName = surah.arabicName
        )
    }

    fun onPlayVoicePrompt(promptKey: String) {
        promptPlayer.playPrompt(promptKey)
    }

    fun onVoiceSearchButtonClicked(hasMicPermission: Boolean) {
        pauseQuranForVoiceAction()
        promptPlayer.stop()
        if (!hasMicPermission) {
            if (!uiState.value.hasRequestedMicPermission) {
                voiceSearchUiStateFlow.value = VoiceSearchUiState.MicPermissionExplanation
                promptPlayer.playPrompt(PROMPT_MIC_PERMISSION_EXPLAIN)
            } else {
                // First-time permission request already happened previously; avoid nagging system dialog
                promptPlayer.playPrompt(PROMPT_MIC_PERMISSION_EXPLAIN)
            }
            return
        }
        beginOfflineVoiceListening()
    }

    fun onConfirmMicPermissionExplanation() {
        promptPlayer.stop()
        voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
        viewModelScope.launch {
            resumeDataStore.markMicPermissionRequested()
        }
    }

    fun onCancelMicPermissionExplanation() {
        promptPlayer.stop()
        voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
    }

    fun onMicPermissionResult(granted: Boolean) {
        if (granted) {
            beginOfflineVoiceListening()
        } else {
            voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
        }
    }

    fun beginOfflineVoiceListening() {
        voiceSessionJob?.cancel()
        voskRecognizer.stopListening()
        pauseQuranForVoiceAction()

        val token = ++voiceSessionToken
        voiceSearchUiStateFlow.value = VoiceSearchUiState.Listening(isPreparingModel = true)

        voiceSessionJob = viewModelScope.launch {
            val surahs = uiState.value.surahs
            val modelDeferred = async(Dispatchers.IO) {
                runCatching { voskRecognizer.ensureModelLoaded() }.getOrNull()
            }
            val promptDone = CompletableDeferred<Unit>()
            promptPlayer.playPrompt(PROMPT_VOICE_LISTEN) {
                promptDone.complete(Unit)
            }
            withTimeoutOrNull(3200L) {
                promptDone.await()
            }
            val loadedModel = modelDeferred.await()
            if (token != voiceSessionToken) return@launch
            if (loadedModel == null) {
                voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
                promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND)
                return@launch
            }

            voiceSearchUiStateFlow.value = VoiceSearchUiState.Listening(isPreparingModel = false)
            runCatching {
                voskRecognizer.startListening(surahs) { outcome ->
                    if (token != voiceSessionToken) return@startListening
                    when (outcome) {
                        is VoiceRecognitionOutcome.Confident -> {
                            showVoiceMatchConfirmation(outcome.surah)
                        }
                        is VoiceRecognitionOutcome.Ambiguous -> {
                            if (outcome.candidates.size == 1) {
                                showVoiceMatchConfirmation(outcome.candidates.first())
                            } else {
                                voiceSearchUiStateFlow.value = VoiceSearchUiState.AmbiguousCandidates(outcome.candidates)
                                promptPlayer.playPrompt(PROMPT_VOICE_CHOOSE_OPTION)
                            }
                        }
                        is VoiceRecognitionOutcome.NothingHeard -> {
                            voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
                            promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND)
                        }
                    }
                }
            }.onFailure {
                if (token == voiceSessionToken) {
                    voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
                    promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND)
                }
            }
        }
    }

    private fun showVoiceMatchConfirmation(surah: SurahInfo) {
        voiceSearchUiStateFlow.value = VoiceSearchUiState.ConfirmMatch(surah)
        val shortName = VoiceSurahMatcher.formatShortPersianName(surah.persianName)
        promptPlayer.playSurahConfirmation(
            surahId = surah.id,
            persianShortName = shortName,
            arabicName = surah.arabicName
        )
    }

    fun onStopVoiceListening() {
        voiceSessionToken++
        voiceSessionJob?.cancel()
        voiceSessionJob = null
        voskRecognizer.stopListening()
        promptPlayer.stop()
        voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
    }

    fun onDismissVoiceCandidates() {
        promptPlayer.stop()
        voiceSearchUiStateFlow.value = VoiceSearchUiState.Idle
    }

    fun onDuaVoiceSearchButtonClicked(hasMicPermission: Boolean) {
        pausePlaybackForVoiceAction()
        promptPlayer.stop()
        if (!hasMicPermission) {
            if (!uiState.value.hasRequestedMicPermission) {
                duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.MicPermissionExplanation
                promptPlayer.playPrompt(PROMPT_MIC_PERMISSION_EXPLAIN_DUA)
            } else {
                promptPlayer.playPrompt(PROMPT_MIC_PERMISSION_EXPLAIN_DUA)
            }
            return
        }
        beginOfflineDuaVoiceListening()
    }

    fun onConfirmDuaMicPermissionExplanation() {
        promptPlayer.stop()
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
        viewModelScope.launch {
            resumeDataStore.markMicPermissionRequested()
        }
    }

    fun onCancelDuaMicPermissionExplanation() {
        promptPlayer.stop()
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
    }

    fun onDuaMicPermissionResult(granted: Boolean) {
        if (granted) {
            beginOfflineDuaVoiceListening()
        } else {
            duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
        }
    }

    fun beginOfflineDuaVoiceListening() {
        voiceSessionJob?.cancel()
        voskRecognizer.stopListening()
        pausePlaybackForVoiceAction()

        val token = ++voiceSessionToken
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Listening(isPreparingModel = true)

        voiceSessionJob = viewModelScope.launch {
            val duas = uiState.value.duas
            val modelDeferred = async(Dispatchers.IO) {
                runCatching { voskRecognizer.ensureModelLoaded() }.getOrNull()
            }
            val promptDone = CompletableDeferred<Unit>()
            promptPlayer.playPrompt(PROMPT_VOICE_LISTEN_DUA) {
                promptDone.complete(Unit)
            }
            withTimeoutOrNull(3200L) {
                promptDone.await()
            }
            val loadedModel = modelDeferred.await()
            if (token != voiceSessionToken) return@launch
            if (loadedModel == null) {
                duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
                promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND_DUA)
                return@launch
            }

            duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Listening(isPreparingModel = false)
            runCatching {
                voskRecognizer.startListeningForDuas(duas) { outcome ->
                    if (token != voiceSessionToken) return@startListeningForDuas
                    when (outcome) {
                        is VoiceDuaRecognitionOutcome.Confident -> {
                            showDuaVoiceMatchConfirmation(outcome.dua)
                        }
                        is VoiceDuaRecognitionOutcome.Ambiguous -> {
                            if (outcome.candidates.size == 1) {
                                showDuaVoiceMatchConfirmation(outcome.candidates.first())
                            } else {
                                duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.AmbiguousCandidates(outcome.candidates)
                                promptPlayer.playPrompt(PROMPT_VOICE_CHOOSE_OPTION_DUA)
                            }
                        }
                        is VoiceDuaRecognitionOutcome.NothingHeard -> {
                            duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
                            promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND_DUA)
                        }
                    }
                }
            }.onFailure {
                if (token == voiceSessionToken) {
                    duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
                    promptPlayer.playPrompt(PROMPT_VOICE_NOT_FOUND_DUA)
                }
            }
        }
    }

    private fun showDuaVoiceMatchConfirmation(dua: DuaInfo) {
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.ConfirmMatch(dua)
        val spokenTitle = dua.persianTitle.substringBefore("(").trim()
        promptPlayer.playDuaConfirmation(
            duaId = dua.id,
            persianTitle = spokenTitle,
            arabicTitle = dua.arabicTitle
        )
    }

    fun onStopDuaVoiceListening() {
        voiceSessionToken++
        voiceSessionJob?.cancel()
        voiceSessionJob = null
        voskRecognizer.stopListening()
        promptPlayer.stop()
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
    }

    fun onDismissDuaVoiceCandidates() {
        promptPlayer.stop()
        duaVoiceSearchUiStateFlow.value = DuaVoiceSearchUiState.Idle
    }

    private fun pausePlaybackForVoiceAction() {
        if (uiState.value.isPlaying) {
            saveCurrentPositionNow()
            playerController.pause()
        }
        if (uiState.value.isDuaPlaying) {
            saveCurrentDuaPositionNow()
            playerController.pause()
        }
    }

    fun onSelectSurahWithNameAnnouncement(surahId: Int) {
        onDismissVoiceCandidates()
        onSelectSurah(surahId, autoPlay = false)
        val surah = QuranTextCatalog.getSurahById(surahId)
        val shortName = VoiceSurahMatcher.formatShortPersianName(surah.persianName)
        promptPlayer.playSurahName(
            surahId = surahId,
            persianShortName = shortName,
            arabicName = surah.arabicName,
            allowToggleStop = false
        ) {
            val state = uiState.value
            if (state.currentSurah.id == surahId && !state.isPlaying) {
                playerController.loadSurah(
                    surahId = surahId,
                    reciterId = state.selectedReciter.id,
                    startPositionMs = 0L,
                    autoPlay = true
                )
            }
        }
    }

    private fun pauseQuranForVoiceAction() {
        if (uiState.value.isPlaying) {
            saveCurrentPositionNow()
            playerController.pause()
        }
    }

    fun onDismissHomeGuideDialog() {
        promptPlayer.dismissHomeGuideDialog()
    }

    fun onDismissTtsUnavailableDialog() {
        promptPlayer.dismissTtsUnavailablePrompt()
    }

    fun onResumeSavedReading() {
        val state = uiState.value
        ensureTimingLoaded(state.selectedReciter.id)
        if (!state.isPlaying) {
            playerController.loadSurah(
                surahId = state.currentSurah.id,
                reciterId = state.selectedReciter.id,
                startPositionMs = state.currentPositionMs,
                autoPlay = true
            )
        }
    }

    fun onTogglePlayPause() {
        val state = uiState.value
        if (state.isPlaying) {
            saveCurrentPositionNow()
        } else if (state.isDuaPlaying) {
            saveCurrentDuaPositionNow()
        }
        playerController.togglePlayPause(
            surahId = state.currentSurah.id,
            reciterId = state.selectedReciter.id,
            fallbackPositionMs = state.currentPositionMs
        )
    }

    fun onResumeSavedDua() {
        val state = uiState.value
        if (!state.isDuaPlaying) {
            playerController.loadDua(
                dua = state.currentDua,
                startPositionMs = state.duaPositionMs,
                autoPlay = true
            )
        }
    }

    fun onToggleDuaPlayPause() {
        val state = uiState.value
        if (state.isDuaPlaying) {
            saveCurrentDuaPositionNow()
        } else if (state.isPlaying) {
            saveCurrentPositionNow()
        }
        playerController.toggleDuaPlayPause(
            dua = state.currentDua,
            fallbackPositionMs = state.duaPositionMs
        )
    }

    fun onSelectDua(duaId: Int, autoPlay: Boolean = true) {
        val dua = DuaCatalog.getDuaById(duaId)
        selectedDuaIdFlow.value = dua.id
        lastSavedDuaPositionMsFlow.value = 0L
        lastSavedDuaPhraseIndexFlow.value = 1
        lastPersistedDuaTimestampMs = 0L
        repeatDuaPhraseTargetFlow.value = null

        viewModelScope.launch {
            resumeDataStore.saveDuaPlaybackPosition(dua.id, 1, 0L)
        }
        playerController.loadDua(
            dua = dua,
            startPositionMs = 0L,
            autoPlay = autoPlay
        )
    }

    fun onPreviousDua() {
        val prevId = DuaCatalog.getPreviousDuaId(uiState.value.currentDua.id)
        onSelectDua(prevId, autoPlay = uiState.value.isDuaPlaying)
    }

    fun onNextDua() {
        val nextId = DuaCatalog.getNextDuaId(uiState.value.currentDua.id)
        onSelectDua(nextId, autoPlay = uiState.value.isDuaPlaying)
    }

    fun onTapDuaPhrase(phraseIndex: Int) {
        val state = uiState.value
        val dua = state.currentDua
        lastSavedDuaPhraseIndexFlow.value = phraseIndex
        if (dua.hasPhraseTiming) {
            val startMs = DuaCatalog.getPhraseStartMs(dua, phraseIndex) ?: return
            lastSavedDuaPositionMsFlow.value = startMs
            if (repeatDuaPhraseTargetFlow.value != null) {
                repeatDuaPhraseTargetFlow.value = phraseIndex
            }
            val playerState = playerController.state.value
            if (playerState.contentMode != AudioContentMode.DUA ||
                playerState.duaId != dua.id ||
                !playerState.isPlaying
            ) {
                playerController.loadDua(
                    dua = dua,
                    startPositionMs = startMs,
                    autoPlay = true
                )
            } else {
                playerController.seekTo(startMs)
            }
            saveCurrentDuaPositionNow(explicitPos = startMs, explicitPhrase = phraseIndex)
        } else {
            saveCurrentDuaPositionNow(explicitPos = state.duaPositionMs, explicitPhrase = phraseIndex)
        }
    }

    fun onToggleRepeatDuaPhrase() {
        val state = uiState.value
        if (!state.currentDua.hasPhraseTiming) return
        val currentTarget = repeatDuaPhraseTargetFlow.value
        val enableRepeat = currentTarget == null
        repeatDuaPhraseTargetFlow.value = if (enableRepeat) state.activeDuaPhraseIndex else null
        promptPlayer.playPrompt(if (enableRepeat) PROMPT_REPEAT_ON else PROMPT_REPEAT_OFF)
    }

    fun onDownloadDua(duaId: Int) {
        val dua = DuaCatalog.getDuaById(duaId)
        val state = uiState.value
        if (dua.id in state.downloadedDuaIds || dua.id in state.downloadingDuaProgressById) return
        if (!playerController.isNetworkAvailable()) {
            playerController.loadDua(dua = dua, startPositionMs = 0L, autoPlay = true)
            return
        }
        downloadTracker.startDuaDownload(dua)
    }

    fun onDownloadSyncedDuasBatch() {
        val state = uiState.value
        val pending = state.duas.filter { dua ->
            dua.hasPhraseTiming &&
                dua.id !in state.downloadedDuaIds &&
                dua.id !in state.downloadingDuaProgressById
        }
        if (pending.isEmpty()) return
        if (!playerController.isNetworkAvailable()) {
            playerController.loadDua(dua = pending.first(), startPositionMs = 0L, autoPlay = true)
            return
        }
        for (dua in pending) {
            downloadTracker.startDuaDownload(dua)
        }
    }

    fun onRemoveDuaDownload(duaId: Int) {
        val dua = DuaCatalog.getDuaById(duaId)
        downloadTracker.removeDuaDownload(dua)
    }

    fun onCancelDuaDownload(duaId: Int) {
        val dua = DuaCatalog.getDuaById(duaId)
        downloadTracker.cancelDuaDownload(dua)
    }

    fun onCancelAllDuaDownloads() {
        val keys = uiState.value.downloadingDuaProgressById.keys.map {
            DuaCatalog.getDuaById(it).downloadKey()
        }
        downloadTracker.cancelDownloadsByKeys(keys)
    }

    fun onClearAllDuaDownloads() {
        val state = uiState.value
        for (duaId in state.downloadedDuaIds) {
            downloadTracker.removeDuaDownload(DuaCatalog.getDuaById(duaId))
        }
    }

    fun onSelectSurah(surahId: Int, autoPlay: Boolean = true) {
        selectedSurahIdFlow.value = surahId
        lastSavedPositionMsFlow.value = 0L
        lastSavedVerseFlow.value = 1
        lastPersistedTimestampMs = 0L
        repeatVerseTargetFlow.value = null

        val reciterId = selectedReciterIdFlow.value
        ensureTimingLoaded(reciterId)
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

    fun onTapVerse(verseNumber: Int) {
        onTapWord(verseNumber = verseNumber, wordIndex = 0)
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
                reciterId = reciterId,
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

    fun onToggleSlowMode() {
        val enableSlow = !uiState.value.isSlowModeEnabled
        val nextSpeed = if (enableSlow) SLOW_PLAYBACK_SPEED else NORMAL_PLAYBACK_SPEED
        playerController.setPlaybackSpeed(nextSpeed)
        viewModelScope.launch { resumeDataStore.savePlaybackSpeed(nextSpeed) }
        promptPlayer.playPrompt(if (enableSlow) PROMPT_SLOW_ON else PROMPT_SLOW_OFF)
    }

    fun onToggleFastMode() {
        val enableFast = !uiState.value.isFastModeEnabled
        val nextSpeed = if (enableFast) FAST_PLAYBACK_SPEED else NORMAL_PLAYBACK_SPEED
        playerController.setPlaybackSpeed(nextSpeed)
        viewModelScope.launch { resumeDataStore.savePlaybackSpeed(nextSpeed) }
        promptPlayer.playPrompt(if (enableFast) PROMPT_FAST_ON else PROMPT_FAST_OFF)
    }

    fun onToggleContinuousQuranMode() {
        val nextEnabled = !uiState.value.isContinuousQuranMode
        viewModelScope.launch { resumeDataStore.saveContinuousQuranMode(nextEnabled) }
        promptPlayer.playPrompt(if (nextEnabled) PROMPT_CONTINUOUS_ON else PROMPT_CONTINUOUS_OFF)
    }

    fun onToggleRepeatVerse() {
        val currentTarget = repeatVerseTargetFlow.value
        val enableRepeat = currentTarget == null
        repeatVerseTargetFlow.value = if (enableRepeat) uiState.value.activeVerseNumber else null
        promptPlayer.playPrompt(if (enableRepeat) PROMPT_REPEAT_ON else PROMPT_REPEAT_OFF)
    }

    fun onToggleAutoPlayNext() {
        val nextEnabled = !uiState.value.isAutoPlayNextEnabled
        viewModelScope.launch { resumeDataStore.saveAutoPlayNext(nextEnabled) }
        promptPlayer.playPrompt(if (nextEnabled) PROMPT_AUTO_NEXT_ON else PROMPT_AUTO_NEXT_OFF)
    }

    fun onCycleSleepTimer() {
        val nextMinutes = when (sleepTimerMinutesFlow.value) {
            null -> 15
            15 -> 30
            else -> null
        }
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerMinutesFlow.value = nextMinutes
        if (nextMinutes == null) {
            sleepTimerRemainingSecondsFlow.value = null
            promptPlayer.playPrompt(PROMPT_SLEEP_OFF)
            return
        }

        val totalSeconds = nextMinutes * 60
        sleepTimerRemainingSecondsFlow.value = totalSeconds
        promptPlayer.playPrompt(if (nextMinutes == 15) PROMPT_SLEEP_15 else PROMPT_SLEEP_30)

        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                sleepTimerRemainingSecondsFlow.value = remaining
            }
            sleepTimerMinutesFlow.value = null
            sleepTimerRemainingSecondsFlow.value = null
            pauseAnyActivePlayback()
        }
    }

    fun onAnnounceTouchLock(isLocked: Boolean) {
        promptPlayer.playPrompt(if (isLocked) PROMPT_TOUCH_LOCK_ON else PROMPT_TOUCH_LOCK_OFF)
    }

    fun onPlayDhikrGuide() {
        pauseAnyActivePlayback()
        promptPlayer.playPrompt(PROMPT_GUIDE_DHIKR)
    }

    fun onSelectDailyDhikr(dhikrId: String) {
        val item = DailyDhikrCatalog.getById(dhikrId)
        val sameItem = selectedDhikrIdFlow.value == item.id
        val nextCount = if (sameItem) selectedDhikrCountFlow.value else 0
        selectedDhikrIdFlow.value = item.id
        selectedDhikrCountFlow.value = nextCount
        viewModelScope.launch {
            resumeDataStore.saveDhikrState(item.id, nextCount)
        }
    }

    fun onIncrementDailyDhikr() {
        val item = uiState.value.selectedDhikr
        val current = selectedDhikrCountFlow.value
        val nextCount = if (current >= item.targetCount) 1 else current + 1
        selectedDhikrCountFlow.value = nextCount
        if (nextCount == item.targetCount) {
            promptPlayer.playPrompt(PROMPT_DHIKR_COMPLETED)
        }
        viewModelScope.launch {
            resumeDataStore.saveDhikrState(item.id, nextCount)
        }
    }

    fun onResetDailyDhikr() {
        val item = uiState.value.selectedDhikr
        selectedDhikrCountFlow.value = 0
        viewModelScope.launch {
            resumeDataStore.saveDhikrState(item.id, 0)
        }
    }

    fun onPlayDailyDhikr(dhikrId: String) {
        pauseAnyActivePlayback()
        val item = DailyDhikrCatalog.getById(dhikrId)
        val activeStage = DailyDhikrCatalog.resolveActiveStage(item, selectedDhikrCountFlow.value)
        val spokenPersian = if (item.id == selectedDhikrIdFlow.value) {
            activeStage.persianReading
        } else {
            item.persianReading
        }
        val spokenArabic = if (item.id == selectedDhikrIdFlow.value) {
            activeStage.arabicText
        } else {
            item.arabicText
        }
        promptPlayer.playDhikr(
            dhikrId = item.id,
            spokenPersianText = spokenPersian,
            spokenArabicText = spokenArabic
        )
    }

    fun onCycleThemeMode() {
        val modes = listOf("SYSTEM", "LIGHT", "DARK")
        val idx = modes.indexOf(uiState.value.themeMode)
        val next = modes[(idx + 1) % modes.size]
        viewModelScope.launch { resumeDataStore.saveThemeMode(next) }
    }

    fun onSetThemeMode(mode: String) {
        viewModelScope.launch { resumeDataStore.saveThemeMode(mode) }
    }

    fun onSelectReciter(reciter: ReciterInfo, autoPlay: Boolean = false) {
        val surahId = uiState.value.currentSurah.id
        val currentPos = uiState.value.currentPositionMs
        ensureTimingLoaded(reciter.id)

        val isReadyOffline = surahId in (if (reciter.isOfflinePrimary) playerController.getBundledOfflineSurahIds() else emptySet()) ||
            reciter.downloadKey(surahId) in downloadTracker.downloadedKeys.value

        if (autoPlay && !isReadyOffline) {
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

    fun onDownloadFavoriteSurahsBatch() {
        startBatchDownload(listOf(1, 36, 55, 56, 67))
    }

    fun onDownloadShortSurahsBatch() {
        startBatchDownload((78..114).toList())
    }

    private fun startBatchDownload(targetIds: List<Int>) {
        val state = uiState.value
        val reciter = state.selectedReciter
        val pendingIds = targetIds.filter { id ->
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

    fun onCancelSurahDownload(surahId: Int, reciter: ReciterInfo = uiState.value.selectedReciter) {
        val surah = QuranTextCatalog.getSurahById(surahId)
        downloadTracker.cancelDownload(reciter, surah)
    }

    fun onCancelAllSurahDownloadsForSelectedReciter() {
        val state = uiState.value
        val reciter = state.selectedReciter
        val keys = state.downloadProgressBySurahId.keys.map { reciter.downloadKey(it) }
        downloadTracker.cancelDownloadsByKeys(keys)
    }

    fun onClearAllDownloadsForSelectedReciter() {
        val state = uiState.value
        val reciter = state.selectedReciter
        for (surahId in state.downloadedSurahIds) {
            downloadTracker.removeDownload(reciter, QuranTextCatalog.getSurahById(surahId))
        }
    }

    fun onFallbackToOfflineReciter() {
        val fallback = uiState.value.offlineFallbackReciter ?: return
        playerController.clearOfflineError()
        downloadTracker.clearFailedState()
        selectedReciterIdFlow.value = fallback.id
        ensureTimingLoaded(fallback.id)
        viewModelScope.launch {
            resumeDataStore.saveReciter(fallback.id)
        }
        playerController.loadSurah(
            surahId = uiState.value.currentSurah.id,
            reciterId = fallback.id,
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

    private fun saveCurrentDuaPositionNow(
        explicitPos: Long? = null,
        explicitPhrase: Int? = null
    ) {
        val state = uiState.value
        val pos = explicitPos ?: state.duaPositionMs
        val phrase = explicitPhrase ?: state.activeDuaPhraseIndex
        viewModelScope.launch {
            resumeDataStore.saveDuaPlaybackPosition(
                duaId = state.currentDua.id,
                phraseIndex = phrase,
                positionMs = pos
            )
        }
    }

    override fun onCleared() {
        if (uiState.value.activeContentMode == AudioContentMode.DUA) {
            saveCurrentDuaPositionNow()
        } else {
            saveCurrentPositionNow()
        }
        sleepTimerJob?.cancel()
        voiceSessionJob?.cancel()
        voskRecognizer.release()
        promptPlayer.release()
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

    private data class DuaSelectionSnapshot(
        val duaReady: Boolean,
        val duas: List<DuaInfo>,
        val duaId: Int,
        val fallbackDuaPos: Long,
        val repeatDuaPhrase: Int?
    )

    private data class DownloadStateSnapshot(
        val downloadedKeys: Set<String>,
        val progressMap: Map<String, Float>,
        val failedKey: String?
    )

    private data class PromptBaseSnapshot(
        val activePromptKey: String?,
        val speakingSurahId: Int?,
        val speakingDuaSpeakerId: Int?,
        val showHomeGuideDialog: Boolean,
        val ttsUnavailablePrompt: Boolean
    )

    private data class PromptStateSnapshot(
        val activePromptKey: String?,
        val speakingSurahId: Int?,
        val speakingDuaSpeakerId: Int?,
        val showHomeGuideDialog: Boolean,
        val ttsUnavailablePrompt: Boolean,
        val voiceSearchUiState: VoiceSearchUiState,
        val duaVoiceSearchUiState: DuaVoiceSearchUiState
    )

    private data class PrefsSnapshot(
        val accessPrefs: UserAccessibilityPrefs,
        val repeatVerse: Int?,
        val fallbackPos: Long,
        val loadedTimings: Set<String>,
        val promptState: PromptStateSnapshot
    )

    private data class SleepAndDhikrSnapshot(
        val sleepTimerMinutes: Int?,
        val sleepTimerRemainingSeconds: Int?,
        val selectedDhikrId: String,
        val selectedDhikrCount: Int,
        val speakingDhikrId: String?
    )

    companion object {
        val FAVORITE_SURAH_IDS = listOf(36, 55, 56, 67)
        const val SLOW_PLAYBACK_SPEED = 0.78f
        const val NORMAL_PLAYBACK_SPEED = 1.0f
        const val FAST_PLAYBACK_SPEED = 1.25f

        const val PROMPT_GUIDE_HOME = "guide_home"
        const val PROMPT_GUIDE_DUA_HOME = "guide_dua_home"
        const val PROMPT_GUIDE_DHIKR = "guide_dhikr"
        const val PROMPT_SLOW_ON = "slow_on"
        const val PROMPT_SLOW_OFF = "slow_off"
        const val PROMPT_FAST_ON = "fast_on"
        const val PROMPT_FAST_OFF = "fast_off"
        const val PROMPT_CONTINUOUS_ON = "continuous_quran_on"
        const val PROMPT_CONTINUOUS_OFF = "continuous_quran_off"
        const val PROMPT_REPEAT_ON = "repeat_on"
        const val PROMPT_REPEAT_OFF = "repeat_off"
        const val PROMPT_AUTO_NEXT_ON = "auto_next_on"
        const val PROMPT_AUTO_NEXT_OFF = "auto_next_off"
        const val PROMPT_SLEEP_15 = "sleep_timer_15"
        const val PROMPT_SLEEP_30 = "sleep_timer_30"
        const val PROMPT_SLEEP_OFF = "sleep_timer_off"
        const val PROMPT_TOUCH_LOCK_ON = "touch_lock_on"
        const val PROMPT_TOUCH_LOCK_OFF = "touch_lock_off"
        const val PROMPT_DHIKR_COMPLETED = "dhikr_completed"
        const val PROMPT_VOICE_LISTEN = "voice_listen"
        const val PROMPT_VOICE_NOT_FOUND = "voice_not_found"
        const val PROMPT_VOICE_CHOOSE_OPTION = "voice_choose_option"
        const val PROMPT_MIC_PERMISSION_EXPLAIN = "mic_permission_explain"
        const val PROMPT_VOICE_LISTEN_DUA = "voice_listen_dua"
        const val PROMPT_VOICE_NOT_FOUND_DUA = "voice_not_found_dua"
        const val PROMPT_VOICE_CHOOSE_OPTION_DUA = "voice_choose_option_dua"
        const val PROMPT_MIC_PERMISSION_EXPLAIN_DUA = "mic_permission_explain_dua"
        const val PROMPT_NO_INTERNET = "no_internet"

        fun selectOfflineFallbackReciter(
            currentReciterId: String,
            readyReciterIdsForCurrentSurah: Set<String>,
            reciters: List<ReciterInfo> = ReciterCatalog.reciters
        ): ReciterInfo? {
            return reciters
                .filter { it.id != currentReciterId && it.id in readyReciterIdsForCurrentSurah }
                .sortedByDescending { it.isOfflinePrimary }
                .firstOrNull()
        }

        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QuranViewModel(application) as T
                }
            }
    }
}
