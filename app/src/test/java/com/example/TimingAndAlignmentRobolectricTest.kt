package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.QuranTextCatalog
import com.example.data.QuranVerse
import com.example.data.ReciterCatalog
import com.example.data.TimingDocument
import com.example.repository.TimingRepository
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
import java.util.zip.GZIPInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
}
