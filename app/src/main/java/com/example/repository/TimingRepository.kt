package com.example.repository

import android.content.Context
import com.example.data.ReciterCatalog
import com.example.data.TimingDocument
import com.example.data.WordSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

class TimingRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val segmentsByReciterAndSurah =
        ConcurrentHashMap<String, Map<Int, List<WordSegment>>>()

    private val audioTemplatesByReciter = ConcurrentHashMap<String, String>()

    private val loadedReciters = ConcurrentHashMap.newKeySet<String>()

    suspend fun ensureLoaded(reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID) {
        val reciter = ReciterCatalog.getById(reciterId)
        val key = reciter.id
        if (key in loadedReciters) return

        withContext(Dispatchers.IO) {
            if (key in loadedReciters) return@withContext
            val rawJson = readTimingAssetText(reciter.timingAssetBaseName) ?: return@withContext
            val doc = runCatching {
                json.decodeFromString<TimingDocument>(rawJson)
            }.getOrNull() ?: return@withContext

            if (doc.audioSource.isNotBlank()) {
                val cleaned = doc.audioSource.trim().substringBefore(" ")
                if (cleaned.startsWith("http")) {
                    audioTemplatesByReciter[key] = cleaned
                }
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

            // Sort segments by startMs ascending for Binary Search,
            // supporting repeated words on waqf/repetition in long verses.
            segmentsByReciterAndSurah[key] = grouped.mapValues { (_, list) ->
                list.sortedWith(compareBy<WordSegment> { it.startMs }.thenBy { it.endMs })
            }
            loadedReciters.add(key)
        }
    }

    private fun readTimingAssetText(baseName: String): String? {
        val assetFiles = runCatching { context.assets.list("")?.toSet() }.getOrNull().orEmpty()
        val gzName = "$baseName.json.gz"
        val jsonName = "$baseName.json"
        return when {
            gzName in assetFiles -> {
                context.assets.open(gzName).use { rawStream ->
                    GZIPInputStream(rawStream).use { gzipStream ->
                        BufferedReader(InputStreamReader(gzipStream, Charsets.UTF_8)).readText()
                    }
                }
            }
            jsonName in assetFiles -> {
                context.assets.open(jsonName).use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
            }
            else -> null
        }
    }

    fun getAudioSourceTemplate(reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID): String {
        val reciter = ReciterCatalog.getById(reciterId)
        return audioTemplatesByReciter[reciter.id] ?: reciter.cdnTemplate
    }

    fun hasTimingForSurah(
        surahId: Int,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): Boolean = segmentsByReciterAndSurah[reciterId]?.get(surahId)?.isNotEmpty() == true

    /**
     * Binary Search over segments sorted by startMs to find the active word segment at positionMs.
     */
    fun findActiveSegment(
        surahId: Int,
        positionMs: Long,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): WordSegment? {
        val list = segmentsByReciterAndSurah[reciterId]?.get(surahId) ?: return null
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

    fun findActiveVerseNumber(
        surahId: Int,
        positionMs: Long,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): Int? {
        val list = segmentsByReciterAndSurah[reciterId]?.get(surahId) ?: return null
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

    fun findStartMsForWord(
        surahId: Int,
        verseNumber: Int,
        wordIndex: Int,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): Long? {
        val list = segmentsByReciterAndSurah[reciterId]?.get(surahId) ?: return null
        return list.firstOrNull { seg ->
            seg.verseNumber == verseNumber &&
                wordIndex >= seg.wordStartIndex &&
                wordIndex < seg.wordEndIndex
        }?.startMs
    }

    fun findStartMsForVerse(
        surahId: Int,
        verseNumber: Int,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): Long? {
        val list = segmentsByReciterAndSurah[reciterId]?.get(surahId) ?: return null
        return list.firstOrNull { it.verseNumber == verseNumber }?.startMs
    }

    fun getVerseTimeBounds(
        surahId: Int,
        verseNumber: Int,
        reciterId: String = ReciterCatalog.OFFLINE_RECITER_ID
    ): Pair<Long, Long>? {
        val list = segmentsByReciterAndSurah[reciterId]?.get(surahId) ?: return null
        val verseSegments = list.filter { it.verseNumber == verseNumber }
        if (verseSegments.isEmpty()) return null
        val start = verseSegments.minOf { it.startMs }
        val end = verseSegments.maxOf { it.endMs }
        return start to end
    }
}
