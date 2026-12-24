package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

@Serializable
data class DuaCatalogJson(
    val schemaVersion: Int = 1,
    val source: String = "",
    val duas: List<DuaJson> = emptyList()
)

@Serializable
data class DuaJson(
    val id: Int,
    val key: String = "",
    val persianTitle: String,
    val arabicTitle: String = "",
    val reciterName: String = "",
    val occasion: String = "",
    val isFavorite: Boolean = false,
    val hasPhraseTiming: Boolean = false,
    val audioUrl: String = "",
    val audioSizeBytes: Long = 0L,
    val phrases: List<DuaPhraseJson> = emptyList()
)

@Serializable
data class DuaPhraseJson(
    val index: Int,
    val text: String,
    val isInstruction: Boolean = false,
    val startMs: Long? = null,
    val endMs: Long? = null
)

data class DuaPhrase(
    val index: Int,
    val displayNumber: Int?,
    val text: String,
    val isInstruction: Boolean,
    val startMs: Long?,
    val endMs: Long?
)

data class DuaInfo(
    val id: Int,
    val key: String,
    val persianTitle: String,
    val arabicTitle: String,
    val reciterName: String,
    val occasion: String,
    val isFavorite: Boolean,
    val hasPhraseTiming: Boolean,
    val audioUrl: String,
    val audioSizeBytes: Long,
    val phrases: List<DuaPhrase>
) {
    val recitedPhraseCount: Int
        get() = phrases.count { !it.isInstruction }.takeIf { it > 0 } ?: phrases.size

    fun downloadKey(): String = "dua_$id"
}

data class DuaResumeState(
    val duaId: Int = 1,
    val phraseIndex: Int = 1,
    val positionMs: Long = 0L
)

object DuaCatalog {

    private val json = Json { ignoreUnknownKeys = true }

    private val fallbackDuas: List<DuaInfo> = listOf(
        DuaInfo(
            id = 1,
            key = "ashura",
            persianTitle = "زیارت عاشورا",
            arabicTitle = "زِيَارَةُ عَاشُورَاءَ",
            reciterName = "قرائت مجلسی",
            occasion = "هر روز و ایام محرم",
            isFavorite = true,
            hasPhraseTiming = true,
            audioUrl = "https://mp3.duas.org/ziyarat-ashura-imam-hussain.mp3",
            audioSizeBytes = 2_192_660L,
            phrases = listOf(
                DuaPhrase(1, 1, "بِسْمِ اللهِ الرّحْمٰنِ الرّحِیْمِ", false, 5787L, 10670L),
                DuaPhrase(2, 2, "اَلسَّلاَمُ عَلَيْكَ يَا أَبَا عَبْدِ ٱللَّهِ", false, 10670L, 16095L)
            )
        )
    )

    @Volatile
    var duas: List<DuaInfo> = fallbackDuas
        private set

    @Volatile
    private var isCatalogLoaded = false

    suspend fun ensureLoaded(context: Context): List<DuaInfo> {
        if (isCatalogLoaded) return duas
        return withContext(Dispatchers.IO) {
            if (isCatalogLoaded) return@withContext duas
            val loaded = runCatching {
                val assetFiles = context.assets.list("")?.toSet().orEmpty()
                when {
                    "duas_catalog.json.gz" in assetFiles -> {
                        context.assets.open("duas_catalog.json.gz").use { raw ->
                            GZIPInputStream(raw).use { gzip ->
                                BufferedReader(InputStreamReader(gzip, Charsets.UTF_8)).readText()
                            }
                        }
                    }
                    "duas_catalog.json" in assetFiles -> {
                        context.assets.open("duas_catalog.json").use { raw ->
                            BufferedReader(InputStreamReader(raw, Charsets.UTF_8)).readText()
                        }
                    }
                    else -> null
                }
            }.mapCatching { rawText ->
                if (rawText == null) return@mapCatching null
                val parsed = json.decodeFromString<DuaCatalogJson>(rawText)
                parsed.duas.map { d ->
                    var displayCounter = 0
                    val mappedPhrases = d.phrases.map { p ->
                        val dispNum = if (!p.isInstruction) {
                            displayCounter++
                            displayCounter
                        } else {
                            null
                        }
                        DuaPhrase(
                            index = p.index,
                            displayNumber = dispNum,
                            text = p.text,
                            isInstruction = p.isInstruction,
                            startMs = p.startMs,
                            endMs = p.endMs
                        )
                    }
                    DuaInfo(
                        id = d.id,
                        key = d.key,
                        persianTitle = d.persianTitle,
                        arabicTitle = d.arabicTitle,
                        reciterName = d.reciterName,
                        occasion = d.occasion,
                        isFavorite = d.isFavorite,
                        hasPhraseTiming = d.hasPhraseTiming,
                        audioUrl = d.audioUrl,
                        audioSizeBytes = d.audioSizeBytes,
                        phrases = mappedPhrases
                    )
                }
            }.getOrNull()

            if (!loaded.isNullOrEmpty()) {
                duas = loaded
                isCatalogLoaded = true
            }
            duas
        }
    }

    fun getDuaById(duaId: Int): DuaInfo =
        duas.firstOrNull { it.id == duaId } ?: duas.first()

    fun getNextDuaId(currentDuaId: Int): Int {
        val list = duas
        val index = list.indexOfFirst { it.id == currentDuaId }
        return if (index in 0 until list.lastIndex) list[index + 1].id else list.first().id
    }

    fun getPreviousDuaId(currentDuaId: Int): Int {
        val list = duas
        val index = list.indexOfFirst { it.id == currentDuaId }
        return if (index > 0) list[index - 1].id else list.last().id
    }

    fun findActivePhraseIndex(dua: DuaInfo, positionMs: Long): Int? {
        if (!dua.hasPhraseTiming || dua.phrases.isEmpty()) return null
        var matched: Int? = null
        for (phrase in dua.phrases) {
            val start = phrase.startMs ?: continue
            if (positionMs >= start) {
                matched = phrase.index
            } else {
                break
            }
        }
        return matched ?: dua.phrases.firstOrNull()?.index
    }

    fun getPhraseBounds(dua: DuaInfo, phraseIndex: Int): Pair<Long, Long>? {
        val phrase = dua.phrases.firstOrNull { it.index == phraseIndex } ?: return null
        val start = phrase.startMs ?: return null
        val end = phrase.endMs ?: (start + 10_000L)
        return start to end
    }

    fun getPhraseStartMs(dua: DuaInfo, phraseIndex: Int): Long? =
        dua.phrases.firstOrNull { it.index == phraseIndex }?.startMs
}
