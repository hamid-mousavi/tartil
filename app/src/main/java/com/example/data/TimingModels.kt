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

@Serializable
data class QuranCorpusJson(
    val surahs: List<SurahJson> = emptyList()
)

@Serializable
data class SurahJson(
    val id: Int,
    val arabicName: String,
    val persianName: String,
    val verses: List<VerseJson> = emptyList()
)

@Serializable
data class VerseJson(
    val n: Int,
    val t: String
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
    /**
     * Tokenizes Arabic words in exact alignment with forced-alignment timing indices:
     * standalone Quranic pause/waqf marks (ۖ ۗ ۘ ۙ ۚ ۛ ۜ ۞ ۩) are attached to the preceding word
     * so they stay visible without shifting wordIndex.
     */
    val words: List<String> = tokenizeArabicWords(arabicText)

    companion object {
        private val PAUSE_MARKS = setOf(
            '\u06d6', '\u06d7', '\u06d8', '\u06d9', '\u06da',
            '\u06db', '\u06dc', '\u06de', '\u06e9'
        )

        fun tokenizeArabicWords(text: String): List<String> {
            val cleaned = text.replace("\uFEFF", "").trim()
            val rawTokens = cleaned.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val result = mutableListOf<String>()
            for (token in rawTokens) {
                val isOnlyPauseMark = token.all { it in PAUSE_MARKS }
                if (isOnlyPauseMark && result.isNotEmpty()) {
                    result[result.lastIndex] = "${result.last()} $token"
                } else if (!isOnlyPauseMark) {
                    result.add(token)
                }
            }
            return result
        }
    }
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
    val cdnTemplate: String,
    val timingAssetBaseName: String
) {
    fun buildCdnUrl(surahId: Int): String {
        val padded = surahId.toString().padStart(3, '0')
        return cdnTemplate
            .replace("{SSS}", padded)
            .replace("{S}", surahId.toString())
    }

    fun downloadKey(surahId: Int): String {
        val padded = surahId.toString().padStart(3, '0')
        return "${id}_$padded"
    }
}

data class ResumeState(
    val surahId: Int = 1,
    val verseNumber: Int = 1,
    val positionMs: Long = 0L,
    val reciterId: String = "faqih"
)
