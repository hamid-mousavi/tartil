package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

/**
 * Plays pre-recorded bundled audio prompts and Surah name clips from assets when present,
 * and seamlessly falls back to Android TextToSpeech (Persian, or Arabic for Surah names)
 * with completion callbacks for sequential voice interactions.
 */
class PromptAudioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsState: TtsInitState = TtsInitState.INITIALIZING
    private var pendingTtsAction: (() -> Unit)? = null
    private var activeCompletionCallback: (() -> Unit)? = null
    private var activeUtteranceId: String? = null

    private val _activePromptKey = MutableStateFlow<String?>(null)
    val activePromptKey: StateFlow<String?> = _activePromptKey.asStateFlow()

    private val _activeSurahSpeakerId = MutableStateFlow<Int?>(null)
    val activeSurahSpeakerId: StateFlow<Int?> = _activeSurahSpeakerId.asStateFlow()

    private val _activeDuaSpeakerId = MutableStateFlow<Int?>(null)
    val activeDuaSpeakerId: StateFlow<Int?> = _activeDuaSpeakerId.asStateFlow()

    private val _activeDhikrSpeakerId = MutableStateFlow<String?>(null)
    val activeDhikrSpeakerId: StateFlow<String?> = _activeDhikrSpeakerId.asStateFlow()

    private val _showHomeGuideDialog = MutableStateFlow(false)
    val showHomeGuideDialog: StateFlow<Boolean> = _showHomeGuideDialog.asStateFlow()

    private val _ttsUnavailablePrompt = MutableStateFlow(false)
    val ttsUnavailablePrompt: StateFlow<Boolean> = _ttsUnavailablePrompt.asStateFlow()

    private val promptAssetSet: Set<String> by lazy {
        runCatching { appContext.assets.list("prompts")?.toSet() }.getOrNull().orEmpty()
    }

    private val surahNameAssetSet: Set<String> by lazy {
        runCatching { appContext.assets.list("surah_names")?.toSet() }.getOrNull().orEmpty()
    }

    private val duaNameAssetSet: Set<String> by lazy {
        runCatching { appContext.assets.list("dua_names")?.toSet() }.getOrNull().orEmpty()
    }

    private val dhikrAssetSet: Set<String> by lazy {
        runCatching { appContext.assets.list("dhikr")?.toSet() }.getOrNull().orEmpty()
    }

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        runCatching {
            val engine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsState = TtsInitState.READY
                    textToSpeech?.let { tts ->
                        tts.setAudioAttributes(SPEECH_AUDIO_ATTRIBUTES)
                        tts.setSpeechRate(0.92f)
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit

                            override fun onDone(utteranceId: String?) {
                                handleUtteranceFinished(utteranceId, fireCompletion = true)
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                handleUtteranceFinished(utteranceId, fireCompletion = true)
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                handleUtteranceFinished(utteranceId, fireCompletion = true)
                            }

                            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                                handleUtteranceFinished(utteranceId, fireCompletion = false)
                            }
                        })
                    }
                    val action = pendingTtsAction
                    pendingTtsAction = null
                    action?.invoke()
                } else {
                    ttsState = TtsInitState.FAILED
                    val action = pendingTtsAction
                    pendingTtsAction = null
                    action?.invoke()
                }
            }
            textToSpeech = engine
        }.onFailure {
            ttsState = TtsInitState.FAILED
        }
    }

    private fun handleUtteranceFinished(utteranceId: String?, fireCompletion: Boolean) {
        mainHandler.post {
            if (utteranceId == null || utteranceId == activeUtteranceId) {
                activeUtteranceId = null
                clearActiveIndicators()
                val cb = activeCompletionCallback
                activeCompletionCallback = null
                if (fireCompletion) cb?.invoke()
            }
        }
    }

    fun playPrompt(promptKey: String, onComplete: (() -> Unit)? = null) {
        if ((promptKey == PROMPT_GUIDE_HOME || promptKey == PROMPT_GUIDE_DUA_HOME) &&
            _activePromptKey.value == promptKey
        ) {
            stop()
            onComplete?.invoke()
            return
        }

        val fileName = findMatchingAsset(promptAssetSet, promptKey)
        if (fileName != null) {
            playAsset(
                assetPath = "prompts/$fileName",
                promptKey = promptKey,
                surahId = null,
                onComplete = onComplete
            )
            return
        }

        val persianText = PROMPT_TEXTS_FA[promptKey]
        if (persianText == null) {
            onComplete?.invoke()
            return
        }

        runWithTts {
            val spoken = speakText(
                text = persianText,
                preferredLocales = PERSIAN_LOCALES,
                promptKey = promptKey,
                surahId = null,
                onComplete = onComplete
            )
            if (!spoken) {
                if (promptKey == PROMPT_GUIDE_HOME || promptKey == PROMPT_GUIDE_DUA_HOME) {
                    _showHomeGuideDialog.value = true
                }
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun playDuaName(
        duaId: Int,
        persianTitle: String,
        arabicTitle: String,
        onComplete: (() -> Unit)? = null
    ) {
        if (_activeDuaSpeakerId.value == duaId) {
            stop()
            onComplete?.invoke()
            return
        }

        val padded = duaId.toString().padStart(2, '0')
        val fileName = findMatchingAsset(duaNameAssetSet, padded)
        if (fileName != null) {
            playAsset(
                assetPath = "dua_names/$fileName",
                promptKey = null,
                surahId = null,
                duaId = duaId,
                onComplete = onComplete
            )
            return
        }

        runWithTts {
            val spokePersian = speakText(
                text = persianTitle,
                preferredLocales = PERSIAN_LOCALES,
                promptKey = null,
                surahId = null,
                duaId = duaId,
                onComplete = onComplete
            )
            if (spokePersian) return@runWithTts

            val spokeArabic = if (arabicTitle.isNotBlank()) {
                speakText(
                    text = arabicTitle,
                    preferredLocales = ARABIC_LOCALES,
                    promptKey = null,
                    surahId = null,
                    duaId = duaId,
                    onComplete = onComplete
                )
            } else {
                false
            }
            if (!spokeArabic) {
                _ttsUnavailablePrompt.value = true
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun playDuaConfirmation(
        duaId: Int,
        persianTitle: String,
        arabicTitle: String,
        onComplete: (() -> Unit)? = null
    ) {
        val padded = duaId.toString().padStart(2, '0')
        val fileName = findMatchingAsset(duaNameAssetSet, padded)
        if (fileName != null) {
            playAsset(
                assetPath = "dua_names/$fileName",
                promptKey = null,
                surahId = null,
                duaId = duaId,
                onComplete = onComplete
            )
            return
        }

        runWithTts {
            val spokePersian = speakText(
                text = "آیا منظور شما $persianTitle است؟",
                preferredLocales = PERSIAN_LOCALES,
                promptKey = null,
                surahId = null,
                duaId = duaId,
                onComplete = onComplete
            )
            if (spokePersian) return@runWithTts

            val spokeArabic = if (arabicTitle.isNotBlank()) {
                speakText(
                    text = arabicTitle,
                    preferredLocales = ARABIC_LOCALES,
                    promptKey = null,
                    surahId = null,
                    duaId = duaId,
                    onComplete = onComplete
                )
            } else {
                false
            }
            if (!spokeArabic) {
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun playDhikr(
        dhikrId: String,
        spokenPersianText: String,
        spokenArabicText: String,
        onComplete: (() -> Unit)? = null
    ) {
        if (_activeDhikrSpeakerId.value == dhikrId) {
            stop()
            onComplete?.invoke()
            return
        }

        val fileName = findMatchingAsset(dhikrAssetSet, dhikrId)
        if (fileName != null) {
            playAsset(
                assetPath = "dhikr/$fileName",
                promptKey = null,
                surahId = null,
                dhikrId = dhikrId,
                onComplete = onComplete
            )
            return
        }

        runWithTts {
            val spokePersian = speakText(
                text = spokenPersianText,
                preferredLocales = PERSIAN_LOCALES,
                promptKey = null,
                surahId = null,
                dhikrId = dhikrId,
                onComplete = onComplete
            )
            if (spokePersian) return@runWithTts

            val spokeArabic = if (spokenArabicText.isNotBlank()) {
                speakText(
                    text = spokenArabicText,
                    preferredLocales = ARABIC_LOCALES,
                    promptKey = null,
                    surahId = null,
                    dhikrId = dhikrId,
                    onComplete = onComplete
                )
            } else {
                false
            }
            if (!spokeArabic) {
                _ttsUnavailablePrompt.value = true
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun playSurahName(
        surahId: Int,
        persianShortName: String,
        arabicName: String,
        allowToggleStop: Boolean = true,
        onComplete: (() -> Unit)? = null
    ) {
        if (allowToggleStop && _activeSurahSpeakerId.value == surahId) {
            stop()
            onComplete?.invoke()
            return
        }

        val padded = surahId.toString().padStart(3, '0')
        val fileName = findMatchingAsset(surahNameAssetSet, padded)
        if (fileName != null) {
            playAsset(
                assetPath = "surah_names/$fileName",
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            return
        }

        runWithTts {
            val spokePersian = speakText(
                text = "سوره $persianShortName",
                preferredLocales = PERSIAN_LOCALES,
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            if (spokePersian) return@runWithTts

            val spokeArabic = speakText(
                text = "سورة $arabicName",
                preferredLocales = ARABIC_LOCALES,
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            if (!spokeArabic) {
                if (allowToggleStop) {
                    _ttsUnavailablePrompt.value = true
                }
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun playSurahConfirmation(
        surahId: Int,
        persianShortName: String,
        arabicName: String,
        onComplete: (() -> Unit)? = null
    ) {
        val padded = surahId.toString().padStart(3, '0')
        val fileName = findMatchingAsset(surahNameAssetSet, padded)
        if (fileName != null) {
            playAsset(
                assetPath = "surah_names/$fileName",
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            return
        }

        runWithTts {
            val spokePersian = speakText(
                text = "آیا منظور شما سوره $persianShortName است؟",
                preferredLocales = PERSIAN_LOCALES,
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            if (spokePersian) return@runWithTts

            val spokeArabic = speakText(
                text = "سورة $arabicName",
                preferredLocales = ARABIC_LOCALES,
                promptKey = null,
                surahId = surahId,
                onComplete = onComplete
            )
            if (!spokeArabic) {
                onComplete?.let { cb -> mainHandler.post { cb() } }
            }
        }
    }

    fun dismissHomeGuideDialog() {
        _showHomeGuideDialog.value = false
    }

    fun dismissTtsUnavailablePrompt() {
        _ttsUnavailablePrompt.value = false
    }

    private fun runWithTts(action: () -> Unit) {
        when (ttsState) {
            TtsInitState.INITIALIZING -> {
                pendingTtsAction = action
            }
            TtsInitState.READY, TtsInitState.FAILED -> {
                action()
            }
        }
    }

    private fun speakText(
        text: String,
        preferredLocales: List<Locale>,
        promptKey: String?,
        surahId: Int?,
        duaId: Int? = null,
        dhikrId: String? = null,
        onComplete: (() -> Unit)?
    ): Boolean {
        val tts = textToSpeech
        if (tts == null || ttsState != TtsInitState.READY) {
            return false
        }

        val chosenLocale = preferredLocales.firstOrNull { locale ->
            val availability = runCatching { tts.isLanguageAvailable(locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            availability >= TextToSpeech.LANG_AVAILABLE
        } ?: return false

        stop()
        val langResult = runCatching { tts.setLanguage(chosenLocale) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (langResult < TextToSpeech.LANG_AVAILABLE) {
            return false
        }

        val utteranceId = "tartil_${promptKey ?: surahId?.let { "surah_$it" } ?: duaId?.let { "dua_$it" } ?: "dhikr_$dhikrId"}_${System.currentTimeMillis()}"
        activeUtteranceId = utteranceId
        activeCompletionCallback = onComplete
        _activePromptKey.value = promptKey
        _activeSurahSpeakerId.value = surahId
        _activeDuaSpeakerId.value = duaId
        _activeDhikrSpeakerId.value = dhikrId

        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val status = runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (status != TextToSpeech.SUCCESS) {
            activeUtteranceId = null
            activeCompletionCallback = null
            clearActiveIndicators()
            return false
        }
        return true
    }

    private fun findMatchingAsset(available: Set<String>, baseName: String): String? {
        for (ext in SUPPORTED_EXTENSIONS) {
            val candidate = "$baseName.$ext"
            if (candidate in available) return candidate
        }
        return null
    }

    private fun playAsset(
        assetPath: String,
        promptKey: String?,
        surahId: Int?,
        duaId: Int? = null,
        dhikrId: String? = null,
        onComplete: (() -> Unit)?
    ) {
        stop()
        _activePromptKey.value = promptKey
        _activeSurahSpeakerId.value = surahId
        _activeDuaSpeakerId.value = duaId
        _activeDhikrSpeakerId.value = dhikrId
        activeCompletionCallback = onComplete

        val started = runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(SPEECH_AUDIO_ATTRIBUTES)
                try {
                    val afd = appContext.assets.openFd(assetPath)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                } catch (_: Exception) {
                    val ext = assetPath.substringAfterLast('.', "tmp")
                    val cachedFile = File(appContext.cacheDir, "prompt_playback.$ext")
                    appContext.assets.open(assetPath).use { input ->
                        cachedFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    setDataSource(cachedFile.absolutePath)
                }
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    clearActiveIndicators()
                    val cb = activeCompletionCallback
                    activeCompletionCallback = null
                    mainHandler.post { cb?.invoke() }
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    clearActiveIndicators()
                    val cb = activeCompletionCallback
                    activeCompletionCallback = null
                    mainHandler.post { cb?.invoke() }
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
        }.isSuccess

        if (!started) {
            clearActiveIndicators()
            val cb = activeCompletionCallback
            activeCompletionCallback = null
            mainHandler.post { cb?.invoke() }
        }
    }

    private fun clearActiveIndicators() {
        _activePromptKey.value = null
        _activeSurahSpeakerId.value = null
        _activeDuaSpeakerId.value = null
        _activeDhikrSpeakerId.value = null
    }

    fun stop() {
        pendingTtsAction = null
        activeCompletionCallback = null
        activeUtteranceId = null
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
        runCatching {
            if (textToSpeech?.isSpeaking == true) {
                textToSpeech?.stop()
            }
        }
        clearActiveIndicators()
    }

    fun release() {
        stop()
        runCatching { textToSpeech?.shutdown() }
        textToSpeech = null
    }

    private enum class TtsInitState {
        INITIALIZING,
        READY,
        FAILED
    }

    companion object {
        private const val PROMPT_GUIDE_HOME = "guide_home"
        private const val PROMPT_GUIDE_DUA_HOME = "guide_dua_home"

        private val SUPPORTED_EXTENSIONS = listOf("opus", "m4a", "mp3", "ogg", "wav")

        private val PERSIAN_LOCALES = listOf(
            Locale.forLanguageTag("fa-IR"),
            Locale.forLanguageTag("fa")
        )

        private val ARABIC_LOCALES = listOf(
            Locale.forLanguageTag("ar-SA"),
            Locale.forLanguageTag("ar")
        )

        private val SPEECH_AUDIO_ATTRIBUTES = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        private val PROMPT_TEXTS_FA = mapOf(
            "guide_home" to "خوش آمدید به ترتیل. دکمه سبز ادامه قرآن، تلاوت را از آخرین جای خوانده‌شده پخش می‌کند. دکمه زرد انتخاب سوره، فهرست تمام سوره‌ها را باز می‌کند. دکمه پایین‌تر، سوره‌های پرکاربرد را نشان می‌دهد.",
            "guide_dua_home" to "بخش ادعیه و زیارات. دکمه سبز ادامه دعا، آخرین دعا را پخش می‌کند. دکمه زرد انتخاب دعا، فهرست تمام دعاها و زیارت‌ها را باز می‌کند. همچنین می‌توانید صوت هر دعا را برای پخش بدون اینترنت دانلود کنید.",
            "slow_on" to "پخش آهسته روشن شد",
            "slow_off" to "پخش آهسته خاموش شد",
            "fast_on" to "پخش سریع روشن شد",
            "fast_off" to "پخش سریع خاموش شد",
            "continuous_quran_on" to "نمایش پیوسته آیات روشن شد",
            "continuous_quran_off" to "نمایش کارتی آیات فعال شد",
            "repeat_on" to "تکرار روشن شد",
            "repeat_off" to "تکرار خاموش شد",
            "voice_listen" to "نام سوره را بگویید",
            "voice_not_found" to "چیزی شنیده نشد، دوباره بگویید",
            "voice_choose_option" to "کدام سوره را می‌خواهید؟ یکی را انتخاب کنید",
            "mic_permission_explain" to "برای پیدا کردن سوره با صدا، اجازه میکروفون را تأیید کنید",
            "voice_listen_dua" to "نام دعا یا زیارت را بگویید",
            "voice_not_found_dua" to "چیزی شنیده نشد، نام دعا را دوباره بگویید",
            "voice_choose_option_dua" to "کدام دعا را می‌خواهید؟ یکی را انتخاب کنید",
            "mic_permission_explain_dua" to "برای پیدا کردن دعا با صدا، اجازه میکروفون را تأیید کنید",
            "no_internet" to "اینترنت وصل نیست",
            "auto_next_on" to "ادامه خودکار به سوره بعدی روشن شد",
            "auto_next_off" to "ادامه خودکار خاموش شد",
            "sleep_timer_15" to "تایمر خواب روی ۱۵ دقیقه تنظیم شد",
            "sleep_timer_30" to "تایمر خواب روی ۳۰ دقیقه تنظیم شد",
            "sleep_timer_off" to "تایمر خواب خاموش شد",
            "touch_lock_on" to "قفل لمس صفحه روشن شد",
            "touch_lock_off" to "قفل لمس صفحه باز شد",
            "guide_dhikr" to "بخش ذکرهای روزانه و تسبیحات. برای شمردن هر ذکر، روی دایره بزرگ وسط صفحه بزنید.",
            "dhikr_completed" to "ذکر کامل شد، قبول باشد"
        )
    }
}
