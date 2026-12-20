package com.example.repository

import android.content.Context
import com.example.data.TimingDocument
import com.example.data.WordSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

class TimingRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    @Volatile
    private var segmentsBySurah: Map<Int, List<WordSegment>> = emptyMap()

    @Volatile
    private var audioSourceTemplate: String =
        "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/{SSS}.mp3"

    @Volatile
    private var isLoaded = false

    suspend fun ensureLoaded() {
        if (isLoaded) return
        withContext(Dispatchers.IO) {
            if (isLoaded) return@withContext
            val rawJson = readTimingAssetText() ?: return@withContext
            val doc = runCatching {
                json.decodeFromString<TimingDocument>(rawJson)
            }.getOrNull() ?: return@withContext

            if (doc.audioSource.isNotBlank()) {
                audioSourceTemplate = doc.audioSource
            }

            val grouped = mutableMapOf<Int, MutableList<WordSegment>>()
            for (verse in doc.verses) {
                val list = grouped.getOrPut(verse.surahId) { mutableListOf() }
                for (seg in verse.segments) {
                    if (seg.size >= 4) {
                        val wordStart = seg[0].toInt()
                        val wordEnd = seg[1].toInt()
                        val startMs = seg[2]
                        val endMs = seg[3]
                        if (endMs > startMs) {
                            list.add(
                                WordSegment(
                                    surahId = verse.surahId,
                                    verseNumber = verse.verseNumber,
                                    wordStartIndex = wordStart,
                                    wordEndIndex = wordEnd,
                                    startMs = startMs,
                                    endMs = endMs
                                )
                            )
                        }
                    }
                }
            }

            // Always sort segments by startMs ascending for Binary Search,
            // supporting repeated words on waqf/repetition in long verses.
            segmentsBySurah = grouped.mapValues { (_, list) ->
                list.sortedWith(compareBy<WordSegment> { it.startMs }.thenBy { it.endMs })
            }
            isLoaded = true
        }
    }

    private fun readTimingAssetText(): String? {
        val assetFiles = runCatching { context.assets.list("")?.toSet() }.getOrNull().orEmpty()
        return when {
            "faqih.json.gz" in assetFiles -> {
                context.assets.open("faqih.json.gz").use { rawStream ->
                    GZIPInputStream(rawStream).use { gzipStream ->
                        BufferedReader(InputStreamReader(gzipStream, Charsets.UTF_8)).readText()
                    }
                }
            }
            "faqih.json" in assetFiles -> {
                context.assets.open("faqih.json").use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
            }
            else -> null
        }
    }

    fun getAudioSourceTemplate(): String = audioSourceTemplate

    fun hasTimingForSurah(surahId: Int): Boolean =
        segmentsBySurah[surahId]?.isNotEmpty() == true

    /**
     * Binary Search over segments sorted by startMs to find the active word segment at positionMs.
     * Handles half-open intervals [startMs, endMs) and repeated words in long verses.
     */
    fun findActiveSegment(surahId: Int, positionMs: Long): WordSegment? {
        val list = segmentsBySurah[surahId] ?: return null
        if (list.isEmpty() || positionMs < list.first().startMs) return null

        var low = 0
        var high = list.lastIndex
        var candidateIndex = -1

        while (low <= high) {
            val mid = (low + high) ushr 1
            val seg = list[mid]
            if (seg.startMs <= positionMs) {
                candidateIndex = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        if (candidateIndex == -1) return null

        // Check candidate and immediate neighbors in case of overlapping segments
        val candidate = list[candidateIndex]
        if (positionMs < candidate.endMs) {
            return candidate
        }

        var back = candidateIndex - 1
        while (back >= 0 && list[back].startMs == candidate.startMs) {
            if (positionMs < list[back].endMs) {
                return list[back]
            }
            back--
        }

        return null
    }

    /**
     * Finds the nearest verse number for a given playback position (even during brief pauses between words).
     */
    fun findActiveVerseNumber(surahId: Int, positionMs: Long): Int? {
        val list = segmentsBySurah[surahId] ?: return null
        if (list.isEmpty()) return null

        var low = 0
        var high = list.lastIndex
        var candidateIndex = 0

        while (low <= high) {
            val mid = (low + high) ushr 1
            if (list[mid].startMs <= positionMs) {
                candidateIndex = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return list[candidateIndex].verseNumber
    }

    /**
     * Finds the startMs of a tapped word for Tap-to-Seek.
     * Matches half-open range [wordStartIndex, wordEndIndex).
     */
    fun findStartMsForWord(surahId: Int, verseNumber: Int, wordIndex: Int): Long? {
        val list = segmentsBySurah[surahId] ?: return null
        return list.firstOrNull { seg ->
            seg.verseNumber == verseNumber &&
                wordIndex >= seg.wordStartIndex &&
                wordIndex < seg.wordEndIndex
        }?.startMs
    }

    fun findStartMsForVerse(surahId: Int, verseNumber: Int): Long? {
        val list = segmentsBySurah[surahId] ?: return null
        return list.firstOrNull { it.verseNumber == verseNumber }?.startMs
    }
}
