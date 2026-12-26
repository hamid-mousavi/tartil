package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DailyDhikrCatalog
import com.example.data.DuaCatalog
import com.example.data.QuranTextCatalog
import com.example.data.QuranVerse
import com.example.data.ReciterCatalog
import com.example.data.TimingDocument
import com.example.data.UserAccessibilityPrefs
import com.example.player.PromptAudioPlayer
import com.example.repository.TimingRepository
import com.example.ui.components.buildContinuousQuranChunks
import com.example.ui.components.computeContinuousScrollTarget
import com.example.ui.components.computeJustifiedGapPx
import com.example.viewmodel.QuranViewModel
import com.example.voice.VoiceDuaMatcher
import com.example.voice.VoiceDuaRecognitionOutcome
import com.example.voice.VoiceRecognitionOutcome
import com.example.voice.VoiceSurahMatcher
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Calendar
import java.util.zip.GZIPInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TimingAndAlignmentRobolectricTest {

    private lateinit var context: Context
    private lateinit var timingRepository: TimingRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        timingRepository = TimingRepository(context)
    }

    @Test
    fun reciterCatalogUsesFaqihMinshawiAndAbdulBasitWithValidUrls() {
        val ids = ReciterCatalog.reciters.map { it.id }
        assertEquals(listOf("faqih", "minshawi", "abdulbasit"), ids)

        assertEquals(
            "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/001.mp3",
            ReciterCatalog.getById("faqih").buildCdnUrl(1)
        )
        assertEquals(
            "https://download.quranicaudio.com/qdc/siddiq_minshawi/murattal/1.mp3",
            ReciterCatalog.getById("minshawi").buildCdnUrl(1)
        )
        assertEquals(
            "https://download.quranicaudio.com/qdc/abdul_baset/murattal/114.mp3",
            ReciterCatalog.getById("abdulbasit").buildCdnUrl(114)
        )
        // Legacy IDs fall back gracefully to default reciter
        assertEquals("faqih", ReciterCatalog.getById("afasy").id)
        assertEquals("faqih", ReciterCatalog.getById("husary").id)
    }

    @Test
    fun binarySearchFindsFirstWordInSurahFatihahAndHandlesGaps() = runBlocking {
        timingRepository.ensureLoaded("faqih")
        assertTrue("Timing should be loaded for Surah 1", timingRepository.hasTimingForSurah(1, "faqih"))

        val firstWord = timingRepository.findActiveSegment(surahId = 1, positionMs = 700L, reciterId = "faqih")
        assertNotNull(firstWord)
        assertEquals(1, firstWord!!.verseNumber)
        assertEquals(0, firstWord.wordStartIndex)
        assertEquals(1, firstWord.wordEndIndex)

        val beforeStart = timingRepository.findActiveSegment(surahId = 1, positionMs = 100L, reciterId = "faqih")
        assertNull(beforeStart)

        val tapSeekMs = timingRepository.findStartMsForWord(surahId = 1, verseNumber = 1, wordIndex = 0, reciterId = "faqih")
        assertEquals(firstWord.startMs, tapSeekMs)
    }

    @Test
    fun minshawiAndAbdulBasitSupportWordHighlightAndTapToSeek() = runBlocking {
        for (reciterId in listOf("minshawi", "abdulbasit")) {
            timingRepository.ensureLoaded(reciterId)
            assertTrue("Timing loaded for $reciterId Surah 1", timingRepository.hasTimingForSurah(1, reciterId))
            assertTrue("Timing loaded for $reciterId Surah 114", timingRepository.hasTimingForSurah(114, reciterId))

            val seg = timingRepository.findActiveSegment(surahId = 1, positionMs = 400L, reciterId = reciterId)
            assertNotNull("Expected active word in Surah 1:1 for $reciterId", seg)
            assertEquals(1, seg!!.verseNumber)
            assertEquals(0, seg.wordStartIndex)

            val bounds = timingRepository.getVerseTimeBounds(1, 1, reciterId)
            assertNotNull(bounds)
            assertTrue(bounds!!.first < bounds.second)
        }
    }

    @Test
    fun binarySearchHandlesRepeatedWordsOnWaqfInSurahBaqarahVerse23() = runBlocking {
        timingRepository.ensureLoaded("faqih")

        val firstPass = timingRepository.findActiveSegment(surahId = 2, positionMs = 287500L, reciterId = "faqih")
        val secondPass = timingRepository.findActiveSegment(surahId = 2, positionMs = 290850L, reciterId = "faqih")

        assertNotNull(firstPass)
        assertNotNull(secondPass)
        assertEquals(23, firstPass!!.verseNumber)
        assertEquals(23, secondPass!!.verseNumber)
        assertEquals(firstPass.wordStartIndex, secondPass.wordStartIndex)
        assertTrue("Second pass timestamp must be strictly later", secondPass.startMs > firstPass.startMs)
    }

    @Test
    fun getVerseTimeBoundsCoversEntireVerseForRepeatLoop() = runBlocking {
        timingRepository.ensureLoaded("faqih")

        val bounds = timingRepository.getVerseTimeBounds(surahId = 1, verseNumber = 1, reciterId = "faqih")
        assertNotNull(bounds)
        assertTrue(bounds!!.first < bounds.second)

        val verseStart = timingRepository.findStartMsForVerse(surahId = 1, verseNumber = 1, reciterId = "faqih")
        assertEquals(bounds.first, verseStart)
    }

    @Test
    fun pauseMarksAttachToPrecedingWordWithoutShiftingIndicesAndBomIsStripped() {
        val sampleWithWaqf = "\uFEFFذَٰلِكَ ٱلْكِتَـٰبُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ"
        val words = QuranVerse.tokenizeArabicWords(sampleWithWaqf)

        assertEquals(7, words.size)
        assertTrue(!words[0].startsWith("\uFEFF"))
        assertTrue(words[3].endsWith("ۛ"))
        assertTrue(words[4].endsWith("ۛ"))
    }

    @Test
    fun allRecitersTimingIndicesNeverOverflowUthmaniCorpusWordCounts() = runBlocking {
        val surahs = QuranTextCatalog.ensureLoaded(context)
        assertEquals(114, surahs.size)

        val verseLookup = surahs.associateBy { it.id }
            .mapValues { (_, s) -> s.verses.associateBy { it.verseNumber } }

        val json = Json { ignoreUnknownKeys = true }
        val assetFiles = context.assets.list("")?.toSet().orEmpty()

        for ((baseName, expectedVerses, requireExact) in listOf(
            Triple("faqih", 6194, true),
            Triple("minshawi", 6236, false),
            Triple("abdulbasit", 6236, false)
        )) {
            val gzName = "$baseName.json.gz"
            val jsonName = "$baseName.json"
            val rawTiming = when {
                gzName in assetFiles -> context.assets.open(gzName).use { raw ->
                    GZIPInputStream(raw).use { gzip ->
                        BufferedReader(InputStreamReader(gzip, Charsets.UTF_8)).readText()
                    }
                }
                else -> context.assets.open(jsonName).use { raw ->
                    BufferedReader(InputStreamReader(raw, Charsets.UTF_8)).readText()
                }
            }
            val doc = json.decodeFromString<TimingDocument>(rawTiming)
            assertEquals("Verse count for $baseName", expectedVerses, doc.verses.size)

            for (timedVerse in doc.verses) {
                val corpusVerse = verseLookup[timedVerse.surahId]?.get(timedVerse.verseNumber)
                assertNotNull(
                    "Missing corpus verse ${timedVerse.surahId}:${timedVerse.verseNumber}",
                    corpusVerse
                )
                val maxWordEnd = timedVerse.segments.maxOfOrNull { it[1].toInt() } ?: 0
                if (requireExact) {
                    assertEquals(
                        "Word count mismatch ($baseName) at ${timedVerse.surahId}:${timedVerse.verseNumber}",
                        maxWordEnd,
                        corpusVerse!!.words.size
                    )
                } else {
                    assertTrue(
                        "Word index overflow ($baseName) at ${timedVerse.surahId}:${timedVerse.verseNumber}: $maxWordEnd > ${corpusVerse!!.words.size}",
                        maxWordEnd <= corpusVerse.words.size
                    )
                }
            }
        }
    }

    @Test
    fun voiceSurahMatcherResolvesAliasesNumbersAndShortNames() = runBlocking {
        val surahs = QuranTextCatalog.ensureLoaded(context)
        assertEquals("ترتیل", context.getString(R.string.app_name))

        assertEquals(36, VoiceSurahMatcher.findBestMatch(listOf("یاسین"), surahs)?.id)
        assertEquals(112, VoiceSurahMatcher.findBestMatch(listOf("سوره توحید"), surahs)?.id)
        assertEquals(55, VoiceSurahMatcher.findBestMatch(listOf("الرحمن"), surahs)?.id)
        assertEquals(3, VoiceSurahMatcher.findBestMatch(listOf("آل عمران"), surahs)?.id)
        assertEquals(36, VoiceSurahMatcher.findBestMatch(listOf("سوره 36"), surahs)?.id)
        assertEquals(67, VoiceSurahMatcher.findBestMatch(listOf("تبارک"), surahs)?.id)
        assertNull(VoiceSurahMatcher.findBestMatch(listOf("", "متن نامرتبط هیچ"), surahs))

        assertEquals("یس", VoiceSurahMatcher.formatShortPersianName("سوره یس"))
        assertEquals("آل‌عمران", VoiceSurahMatcher.formatShortPersianName("سوره آل‌عمران"))
    }

    @Test
    fun promptAudioPlayerHandlesMissingAssetsAndStopSafely() {
        val player = PromptAudioPlayer(context)
        player.playPrompt("guide_home")
        player.playSurahName(surahId = 36, persianShortName = "یس", arabicName = "يس")
        player.stop()
        player.dismissHomeGuideDialog()
        player.dismissTtsUnavailablePrompt()
        assertNull(player.activePromptKey.value)
        assertNull(player.activeSurahSpeakerId.value)
        player.release()
    }

    @Test
    fun voskGrammarAndOutcomeEvaluationHandleConfidentAmbiguousAndNothingHeard() = runBlocking {
        val surahs = QuranTextCatalog.ensureLoaded(context)
        val grammar = VoiceSurahMatcher.buildVoskGrammarPhrases(surahs)
        assertEquals("[unk]", grammar.last())
        assertTrue("یاسین" in grammar)
        assertTrue("سوره یاسین" in grammar)
        assertTrue("توحید" in grammar)
        assertTrue("فاتحه" in grammar)
        assertTrue("القارعه" in grammar)
        assertTrue("قارعه" !in grammar)

        val confidentJson = """{"alternatives":[{"confidence":195.0,"text":"سوره یاسین"},{"confidence":130.0,"text":"یاسین"}]}"""
        val confident = VoiceSurahMatcher.evaluateVoskResult(confidentJson, surahs)
        assertTrue(confident is VoiceRecognitionOutcome.Confident)
        assertEquals(36, (confident as VoiceRecognitionOutcome.Confident).surah.id)

        val ambiguousJson = """{"alternatives":[{"confidence":150.0,"text":"فلق"},{"confidence":145.0,"text":"فیل"}]}"""
        val ambiguous = VoiceSurahMatcher.evaluateVoskResult(ambiguousJson, surahs)
        assertTrue(ambiguous is VoiceRecognitionOutcome.Ambiguous)
        assertEquals(listOf(113, 105), (ambiguous as VoiceRecognitionOutcome.Ambiguous).candidates.map { it.id })

        // Low-confidence single match must never auto-become Confident
        val lowScoreRawJson = """{"alternatives":[{"confidence":80.0,"text":"فلق"}]}"""
        assertTrue(VoiceSurahMatcher.evaluateVoskResult(lowScoreRawJson, surahs) is VoiceRecognitionOutcome.Ambiguous)

        val lowScoreNormJson = """{"alternatives":[{"confidence":0.45,"text":"فلق"}]}"""
        assertTrue(VoiceSurahMatcher.evaluateVoskResult(lowScoreNormJson, surahs) is VoiceRecognitionOutcome.Ambiguous)

        // Unscored text-only JSON must never auto-become Confident
        val textOnlyJson = """{"text":"سوره یاسین"}"""
        assertTrue(VoiceSurahMatcher.evaluateVoskResult(textOnlyJson, surahs) is VoiceRecognitionOutcome.Ambiguous)

        // Mixed [unk] in top alternative must not be treated as Confident
        val mixedUnkJson = """{"alternatives":[{"confidence":190.0,"text":"[unk] یاسین"}]}"""
        assertTrue(VoiceSurahMatcher.evaluateVoskResult(mixedUnkJson, surahs) is VoiceRecognitionOutcome.Ambiguous)

        // Moderate gap below 20% between two distinct Surahs stays Ambiguous
        val moderateGapJson = """{"alternatives":[{"confidence":170.0,"text":"نور"},{"confidence":145.0,"text":"طور"}]}"""
        assertTrue(VoiceSurahMatcher.evaluateVoskResult(moderateGapJson, surahs) is VoiceRecognitionOutcome.Ambiguous)

        val unkJson = """{"alternatives":[{"confidence":80.0,"text":"[unk]"}]}"""
        assertEquals(VoiceRecognitionOutcome.NothingHeard, VoiceSurahMatcher.evaluateVoskResult(unkJson, surahs))
        assertEquals(VoiceRecognitionOutcome.NothingHeard, VoiceRecognitionOutcome.NothingHeard)

        val player = PromptAudioPlayer(context)
        player.playSurahConfirmation(surahId = 36, persianShortName = "یس", arabicName = "يس")
        player.stop()
        assertNull(player.activeSurahSpeakerId.value)
        player.release()

        val modelAssets = context.assets.list("model-fa")?.toSet().orEmpty()
        assertTrue("uuid" in modelAssets)
        val amAssets = context.assets.list("model-fa/am")?.toSet().orEmpty()
        val graphAssets = context.assets.list("model-fa/graph")?.toSet().orEmpty()
        assertTrue("final.mdl" in amAssets)
        assertTrue("Gr.fst" in graphAssets)
    }

    @Test
    fun duaCatalogLoadsAllSixteenDuasWithValidUrlsAndPhraseTiming() = runBlocking {
        val duas = DuaCatalog.ensureLoaded(context)
        assertEquals(16, duas.size)

        val expectedSyncedKeys = setOf(
            "ashura", "ahad", "faraj", "kumayl",
            "tawassul", "kisa", "ameenallah", "waritha",
            "iftitah", "mujeer", "nudbah", "simaat",
            "baha", "jawshan_kabeer", "jamia_kabeera", "aal_yasin"
        )
        val actualSyncedKeys = duas.filter { it.hasPhraseTiming }.map { it.key }.toSet()
        assertEquals(expectedSyncedKeys, actualSyncedKeys)

        for (dua in duas) {
            assertTrue("Persian title missing for ${dua.key}", dua.persianTitle.isNotBlank())
            assertTrue(
                "Invalid HTTPS MP3 URL for ${dua.key}: ${dua.audioUrl}",
                dua.audioUrl.startsWith("https://mp3.duas.org/") && dua.audioUrl.endsWith(".mp3")
            )
            assertTrue("Expected phrases for ${dua.key}", dua.phrases.isNotEmpty())
            assertTrue("Expected non-zero audio size for ${dua.key}", dua.audioSizeBytes > 0L)

            assertTrue("Expected hasPhraseTiming for ${dua.key}", dua.hasPhraseTiming)
            var prevStart = -1L
            var timedCount = 0
            for (phrase in dua.phrases) {
                val start = phrase.startMs
                val end = phrase.endMs
                if (start != null) {
                    timedCount++
                    assertTrue(
                        "Expected monotonic phrase timing in ${dua.key} at phrase ${phrase.index}",
                        start >= prevStart
                    )
                    assertNotNull("Expected endMs for timed phrase in ${dua.key}", end)
                    assertTrue(
                        "Expected endMs >= startMs in ${dua.key} at phrase ${phrase.index}",
                        end!! >= start
                    )
                    prevStart = start
                }
            }
            assertTrue("Expected timed phrases in ${dua.key}", timedCount >= 8)
        }

        val ashura = duas.first { it.key == "ashura" }
        assertEquals(136, ashura.recitedPhraseCount)
        assertEquals(1, DuaCatalog.findActivePhraseIndex(ashura, 0L))
        assertEquals(1, DuaCatalog.findActivePhraseIndex(ashura, 6_000L))
        val phrase2Bounds = DuaCatalog.getPhraseBounds(ashura, 2)
        assertNotNull(phrase2Bounds)
        assertEquals(phrase2Bounds!!.first, DuaCatalog.getPhraseStartMs(ashura, 2))
        assertEquals(2, DuaCatalog.findActivePhraseIndex(ashura, phrase2Bounds.first))

        val kumayl = duas.first { it.key == "kumayl" }
        assertEquals(249, kumayl.recitedPhraseCount)
        assertEquals(1, DuaCatalog.findActivePhraseIndex(kumayl, 0L))
        val kumayl10Bounds = DuaCatalog.getPhraseBounds(kumayl, 10)
        assertNotNull(kumayl10Bounds)
        assertEquals(10, DuaCatalog.findActivePhraseIndex(kumayl, kumayl10Bounds!!.first + 50L))

        val kisa = duas.first { it.key == "kisa" }
        assertEquals(3, DuaCatalog.findActivePhraseIndex(kisa, 0L))

        val waritha = duas.first { it.key == "waritha" }
        assertEquals(59, waritha.recitedPhraseCount)

        val simaat = duas.first { it.key == "simaat" }
        assertEquals(132, simaat.recitedPhraseCount)

        val player = PromptAudioPlayer(context)
        player.playDuaName(duaId = ashura.id, persianTitle = ashura.persianTitle, arabicTitle = ashura.arabicTitle)
        player.stop()
        assertNull(player.activeDuaSpeakerId.value)
        player.release()
    }

    @Test
    fun offlineFallbackReciterPrefersDownloadedOrBundledRecitersAndReturnsNullWhenNoneReady() {
        // When no reciter has the current surah bundled or downloaded, no fallback exists
        assertNull(
            QuranViewModel.selectOfflineFallbackReciter(
                currentReciterId = "minshawi",
                readyReciterIdsForCurrentSurah = emptySet()
            )
        )
        assertNull(
            QuranViewModel.selectOfflineFallbackReciter(
                currentReciterId = "faqih",
                readyReciterIdsForCurrentSurah = setOf("faqih")
            )
        )

        // When Faqih has the surah offline (bundled or downloaded) alongside another reciter, Faqih is preferred
        assertEquals(
            "faqih",
            QuranViewModel.selectOfflineFallbackReciter(
                currentReciterId = "abdulbasit",
                readyReciterIdsForCurrentSurah = setOf("faqih", "minshawi")
            )?.id
        )

        // When Faqih has NOT downloaded the surah, fall back to whichever reciter IS downloaded
        assertEquals(
            "minshawi",
            QuranViewModel.selectOfflineFallbackReciter(
                currentReciterId = "abdulbasit",
                readyReciterIdsForCurrentSurah = setOf("minshawi")
            )?.id
        )
        assertEquals(
            "minshawi",
            QuranViewModel.selectOfflineFallbackReciter(
                currentReciterId = "faqih",
                readyReciterIdsForCurrentSurah = setOf("minshawi")
            )?.id
        )
    }

    @Test
    fun dailyDhikrCatalogAndPromptAudioPlayerWorkCorrectly() {
        assertEquals(11, DailyDhikrCatalog.items.size)

        val tasbih = DailyDhikrCatalog.getById("tasbih_zahra")
        assertTrue(tasbih.isMultiStage)
        assertEquals(100, tasbih.targetCount)

        val s0 = DailyDhikrCatalog.resolveActiveStage(tasbih, 0)
        assertEquals("الله اکبر", s0.persianReading)
        assertEquals(0, s0.stageCurrent)
        assertEquals(34, s0.stageTarget)

        val s33 = DailyDhikrCatalog.resolveActiveStage(tasbih, 33)
        assertEquals("الله اکبر", s33.persianReading)
        assertEquals(33, s33.stageCurrent)

        val s34 = DailyDhikrCatalog.resolveActiveStage(tasbih, 34)
        assertEquals("الحمدلله", s34.persianReading)
        assertEquals(0, s34.stageCurrent)
        assertEquals(33, s34.stageTarget)

        val s67 = DailyDhikrCatalog.resolveActiveStage(tasbih, 67)
        assertEquals("سبحان الله", s67.persianReading)
        assertEquals(0, s67.stageCurrent)
        assertEquals(33, s67.stageTarget)

        val s100 = DailyDhikrCatalog.resolveActiveStage(tasbih, 100)
        assertEquals("سبحان الله", s100.persianReading)
        assertEquals(33, s100.stageCurrent)

        val weekdays = mapOf(
            Calendar.SATURDAY to "saturday",
            Calendar.SUNDAY to "sunday",
            Calendar.MONDAY to "monday",
            Calendar.TUESDAY to "tuesday",
            Calendar.WEDNESDAY to "wednesday",
            Calendar.THURSDAY to "thursday",
            Calendar.FRIDAY to "friday"
        )
        for ((calDay, expectedId) in weekdays) {
            assertEquals(expectedId, DailyDhikrCatalog.getTodayWeekdayDhikr(calDay).id)
        }

        val player = PromptAudioPlayer(context)
        player.playPrompt(QuranViewModel.PROMPT_AUTO_NEXT_ON)
        player.playPrompt(QuranViewModel.PROMPT_SLEEP_15)
        player.playPrompt(QuranViewModel.PROMPT_TOUCH_LOCK_ON)
        player.playPrompt(QuranViewModel.PROMPT_GUIDE_DHIKR)
        player.playPrompt(QuranViewModel.PROMPT_DHIKR_COMPLETED)
        player.playDhikr(
            dhikrId = tasbih.id,
            spokenPersianText = s0.persianReading,
            spokenArabicText = s0.arabicText
        )
        player.stop()
        assertNull(player.activePromptKey.value)
        assertNull(player.activeDhikrSpeakerId.value)
        player.release()
    }

    @Test
    fun duaVoiceMatcherFiltersOovAppliesStrictConfidenceAndConfirmationPromptWorks() {
        val duas = runBlocking { DuaCatalog.ensureLoaded(context) }
        assertTrue(duas.size >= 16)
        val phrases = VoiceDuaMatcher.buildVoskGrammarPhrases(duas)
        assertEquals("[unk]", phrases.last())
        assertTrue(phrases.contains("زیارت عاشورا"))
        assertTrue(phrases.contains("عاشورا"))
        assertTrue(phrases.contains("دعای کمیل"))
        assertTrue(phrases.contains("کمیل"))
        assertTrue(phrases.contains("حدیث کسا"))
        assertTrue(phrases.contains("دعای جوشن کبیر"))
        assertTrue(phrases.contains("دعای فرج"))
        assertTrue(phrases.none { it.contains("اسالک") })

        val highScore = """
            {"alternatives":[{"confidence":195.0,"text":"کمیل"},{"confidence":40.0,"text":"توسل"}]}
        """.trimIndent()
        val confidentOutcome = VoiceDuaMatcher.evaluateVoskResult(highScore, duas)
        assertTrue(confidentOutcome is VoiceDuaRecognitionOutcome.Confident)
        assertEquals("kumayl", (confidentOutcome as VoiceDuaRecognitionOutcome.Confident).dua.key)

        val closeScores = """
            {"alternatives":[{"confidence":140.0,"text":"عاشورا"},{"confidence":132.0,"text":"وارث"}]}
        """.trimIndent()
        val closeOutcome = VoiceDuaMatcher.evaluateVoskResult(closeScores, duas)
        assertTrue(closeOutcome is VoiceDuaRecognitionOutcome.Ambiguous)
        assertTrue((closeOutcome as VoiceDuaRecognitionOutcome.Ambiguous).candidates.size >= 2)

        val lowRawScore = """
            {"alternatives":[{"confidence":80.0,"text":"کمیل"}]}
        """.trimIndent()
        assertTrue(VoiceDuaMatcher.evaluateVoskResult(lowRawScore, duas) is VoiceDuaRecognitionOutcome.Ambiguous)

        val lowNormalized = """
            {"alternatives":[{"confidence":0.45,"text":"ندبه"}]}
        """.trimIndent()
        assertTrue(VoiceDuaMatcher.evaluateVoskResult(lowNormalized, duas) is VoiceDuaRecognitionOutcome.Ambiguous)

        val textOnly = """{"text":"دعای فرج"}"""
        assertTrue(VoiceDuaMatcher.evaluateVoskResult(textOnly, duas) is VoiceDuaRecognitionOutcome.Ambiguous)

        val mixedUnk = """
            {"alternatives":[{"confidence":200.0,"text":"[unk] کمیل"}]}
        """.trimIndent()
        assertTrue(VoiceDuaMatcher.evaluateVoskResult(mixedUnk, duas) is VoiceDuaRecognitionOutcome.Ambiguous)

        val onlyUnk = """{"text":"[unk]"}"""
        assertTrue(VoiceDuaMatcher.evaluateVoskResult(onlyUnk, duas) is VoiceDuaRecognitionOutcome.NothingHeard)

        val kumayl = duas.first { it.key == "kumayl" }
        val player = PromptAudioPlayer(context)
        player.playPrompt(QuranViewModel.PROMPT_VOICE_LISTEN_DUA)
        player.playPrompt(QuranViewModel.PROMPT_VOICE_NOT_FOUND_DUA)
        player.playPrompt(QuranViewModel.PROMPT_VOICE_CHOOSE_OPTION_DUA)
        player.playPrompt(QuranViewModel.PROMPT_MIC_PERMISSION_EXPLAIN_DUA)
        player.playDuaConfirmation(
            duaId = kumayl.id,
            persianTitle = kumayl.persianTitle,
            arabicTitle = kumayl.arabicTitle
        )
        player.stop()
        assertNull(player.activePromptKey.value)
        assertNull(player.activeDuaSpeakerId.value)
        player.release()
    }

    @Test
    fun continuousQuranChunksPreserveAllVersesAndFastModePromptsWork() {
        val defaultPrefs = UserAccessibilityPrefs()
        assertEquals(false, defaultPrefs.isContinuousQuranMode)
        assertEquals(1.25f, QuranViewModel.FAST_PLAYBACK_SPEED, 0.001f)

        val verses = (1..25).map { num ->
            val words = List(if (num == 12) 110 else 10) { idx -> "کلمة_${num}_$idx" }
            QuranVerse(
                verseNumber = num,
                arabicText = words.joinToString(" ")
            )
        }
        val chunks = buildContinuousQuranChunks(verses, targetWordsPerChunk = 90)
        assertTrue(chunks.size >= 3)
        val flattened = chunks.flatMap { it.verses }.map { it.verseNumber }
        assertEquals((1..25).toList(), flattened)
        chunks.forEachIndexed { idx, chunk ->
            assertEquals(idx, chunk.chunkIndex)
            assertTrue(chunk.verses.isNotEmpty())
        }
        // Long single verse (110 words) stays intact in its own chunk
        val longChunk = chunks.first { c -> c.verses.any { it.verseNumber == 12 } }
        assertEquals(1, longChunk.verses.size)

        // Justified gap calculation:
        // Last line stays at base gap
        assertEquals(4f, computeJustifiedGapPx(5, 300, 360, baseGapPx = 4, maxExtraGapPerSpacePx = 10, isLastLine = true), 0.01f)
        // Very sparse 2-item line stays at base gap
        assertEquals(4f, computeJustifiedGapPx(2, 200, 360, baseGapPx = 4, maxExtraGapPerSpacePx = 10, isLastLine = false), 0.01f)
        // Normal full line distributes leftover evenly (24px across 4 gaps = +6px each -> 10px)
        assertEquals(10f, computeJustifiedGapPx(5, 320, 360, baseGapPx = 4, maxExtraGapPerSpacePx = 10, isLastLine = false), 0.01f)
        // Sparse 3-item line caps extra gap at maxExtraGapPerSpacePx (4 + 10 = 14px, never stretches huge rivers)
        assertEquals(14f, computeJustifiedGapPx(3, 180, 360, baseGapPx = 4, maxExtraGapPerSpacePx = 10, isLastLine = false), 0.01f)

        // Continuous auto-scroll calculation:
        // Active line comfortably visible inside [0, 65%] -> no scroll
        assertNull(
            computeContinuousScrollTarget(
                viewportStartOffset = 0,
                viewportEndOffset = 640,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = 0,
                targetTopInChunkPx = 180,
                targetHeightPx = 80,
                canScrollForward = true
            )
        )
        // Active line crosses 65% of visible height (600 * 0.65 = 390): 340 + 80 = 420 -> scroll to 340 - 120 = 220
        assertEquals(
            220,
            computeContinuousScrollTarget(
                viewportStartOffset = 0,
                viewportEndOffset = 640,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = 0,
                targetTopInChunkPx = 340,
                targetHeightPx = 80,
                canScrollForward = true
            )
        )
        // Active line scrolled above top edge -> scroll back up to anchor
        assertEquals(
            0,
            computeContinuousScrollTarget(
                viewportStartOffset = 0,
                viewportEndOffset = 640,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = -400,
                targetTopInChunkPx = 100,
                targetHeightPx = 80,
                canScrollForward = true
            )
        )
        // Chunk off-screen -> scroll directly to desired offset inside chunk
        assertEquals(
            380,
            computeContinuousScrollTarget(
                viewportStartOffset = 0,
                viewportEndOffset = 640,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = null,
                targetTopInChunkPx = 500,
                targetHeightPx = 80,
                canScrollForward = true
            )
        )
        // Cannot scroll forward further at end of list -> no redundant scroll
        assertNull(
            computeContinuousScrollTarget(
                viewportStartOffset = 0,
                viewportEndOffset = 640,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = 0,
                targetTopInChunkPx = 340,
                targetHeightPx = 80,
                canScrollForward = false
            )
        )
        // Word height/padding math works with negative viewportStartOffset (-beforeContentPadding)
        assertEquals(
            220,
            computeContinuousScrollTarget(
                viewportStartOffset = -20,
                viewportEndOffset = 620,
                beforeContentPadding = 20,
                afterContentPadding = 20,
                chunkItemOffset = 0,
                targetTopInChunkPx = 340,
                targetHeightPx = 80,
                canScrollForward = true
            )
        )

        val player = PromptAudioPlayer(context)
        player.playPrompt(QuranViewModel.PROMPT_FAST_ON)
        player.playPrompt(QuranViewModel.PROMPT_FAST_OFF)
        player.playPrompt(QuranViewModel.PROMPT_CONTINUOUS_ON)
        player.playPrompt(QuranViewModel.PROMPT_CONTINUOUS_OFF)
        player.stop()
        assertNull(player.activePromptKey.value)
        player.release()
    }
}
