package com.example.data

import kotlinx.serialization.Serializable

@Serializable
data class TimingDocument(
    val schemaVersion: Int = 1,
    val audioSource: String = "",
    val verses: List<VerseTimingJson> = emptyList()
)

@Serializable
data class VerseTimingJson(
    val surahId: Int,
    val verseNumber: Int,
    val segments: List<List<Long>> = emptyList()
)

data class WordSegment(
    val surahId: Int,
    val verseNumber: Int,
    val wordStartIndex: Int,
    val wordEndIndex: Int,
    val startMs: Long,
    val endMs: Long
)

data class QuranVerse(
    val verseNumber: Int,
    val arabicText: String
) {
    val words: List<String> = arabicText.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
}

data class SurahInfo(
    val id: Int,
    val arabicName: String,
    val persianName: String,
    val verses: List<QuranVerse>
)

data class ReciterInfo(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isOfflinePrimary: Boolean,
    val cdnTemplate: String
) {
    fun buildCdnUrl(surahId: Int): String {
        val padded = surahId.toString().padStart(3, '0')
        return cdnTemplate.replace("{SSS}", padded)
    }
}

data class ResumeState(
    val surahId: Int = 1,
    val verseNumber: Int = 1,
    val positionMs: Long = 0L,
    val reciterId: String = "faqih"
)
