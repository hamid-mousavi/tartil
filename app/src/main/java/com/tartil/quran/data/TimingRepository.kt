package com.tartil.quran.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class TimingDocument(val schemaVersion: Int, val audioSource: String, val verses: List<VerseTiming>)
@Serializable data class VerseTiming(val surahId: Int, val verseNumber: Int, val segments: List<List<Long>>)
data class WordTiming(val wordStartIndex: Int, val wordEndIndex: Int, val startMs: Long, val endMs: Long, val surahId: Int, val verseNumber: Int)

class TimingRepository(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    val document: TimingDocument = context.assets.open("faqih.json").bufferedReader().use { json.decodeFromString(it.readText()) }
    private val segments: List<WordTiming> = document.verses.flatMap { verse ->
        verse.segments.mapNotNull { row -> if (row.size < 4) null else WordTiming(row[0].toInt(), row[1].toInt(), row[2], row[3], verse.surahId, verse.verseNumber) }
    }.sortedBy { it.startMs }

    /** Returns the segment active at a position. Duplicate word indices are retained as separate time segments. */
    fun activeAt(positionMs: Long): WordTiming? {
        var low = 0; var high = segments.lastIndex; var candidate = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (segments[mid].startMs <= positionMs) { candidate = mid; low = mid + 1 } else high = mid - 1
        }
        if (candidate < 0) return null
        // Search backwards among prior overlapping intervals; common timings are non-overlapping.
        for (i in candidate downTo maxOf(0, candidate - 16)) {
            val segment = segments[i]
            if (positionMs >= segment.startMs && positionMs < segment.endMs) return segment
        }
        return null
    }

    fun seekTimeForWord(surahId: Int, verse: Int, wordIndex: Int): Long? = segments.firstOrNull {
        it.surahId == surahId && it.verseNumber == verse && wordIndex >= it.wordStartIndex && wordIndex < it.wordEndIndex
    }?.startMs
}
