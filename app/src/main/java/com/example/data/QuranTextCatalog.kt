package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

object ReciterCatalog {
    const val OFFLINE_RECITER_ID = "faqih"

    val reciters: List<ReciterInfo> = listOf(
        ReciterInfo(
            id = OFFLINE_RECITER_ID,
            displayName = "شیخ محمد الفقیه",
            subtitle = "قاری پیش‌فرض • همراه با هایلایت کلمه‌به‌کلمه",
            isOfflinePrimary = true,
            cdnTemplate = "https://cdn.mp3quran.net/audio/muhammad-faqih/r1/{SSS}.mp3",
            timingAssetBaseName = "faqih"
        ),
        ReciterInfo(
            id = "minshawi",
            displayName = "شیخ محمد صدیق منشاوی",
            subtitle = "ترتیل • همراه با هایلایت کلمه‌به‌کلمه",
            isOfflinePrimary = false,
            cdnTemplate = "https://download.quranicaudio.com/qdc/siddiq_minshawi/murattal/{S}.mp3",
            timingAssetBaseName = "minshawi"
        ),
        ReciterInfo(
            id = "abdulbasit",
            displayName = "شیخ عبدالباسط عبدالصمد",
            subtitle = "ترتیل • همراه با هایلایت کلمه‌به‌کلمه",
            isOfflinePrimary = false,
            cdnTemplate = "https://download.quranicaudio.com/qdc/abdul_baset/murattal/{S}.mp3",
            timingAssetBaseName = "abdulbasit"
        )
    )

    fun getById(id: String): ReciterInfo =
        reciters.firstOrNull { it.id == id } ?: reciters.first()
}

object QuranTextCatalog {

    private val json = Json { ignoreUnknownKeys = true }

    private val initialFallbackSurahs: List<SurahInfo> = listOf(
        SurahInfo(
            id = 1,
            arabicName = "الفَاتِحَة",
            persianName = "سوره حمد (فاتحه)",
            verses = listOf(
                QuranVerse(1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"),
                QuranVerse(2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَـٰلَمِينَ"),
                QuranVerse(3, "ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"),
                QuranVerse(4, "مَـٰلِكِ يَوْمِ ٱلدِّينِ"),
                QuranVerse(5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ"),
                QuranVerse(6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ"),
                QuranVerse(7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ")
            )
        )
    )

    @Volatile
    var surahs: List<SurahInfo> = initialFallbackSurahs
        private set

    @Volatile
    private var isFullCorpusLoaded = false

    suspend fun ensureLoaded(context: Context): List<SurahInfo> {
        if (isFullCorpusLoaded) return surahs
        return withContext(Dispatchers.IO) {
            if (isFullCorpusLoaded) return@withContext surahs
            val loaded = runCatching {
                val assetFiles = context.assets.list("")?.toSet().orEmpty()
                when {
                    "quran_uthmani.json.gz" in assetFiles -> {
                        context.assets.open("quran_uthmani.json.gz").use { raw ->
                            GZIPInputStream(raw).use { gzip ->
                                BufferedReader(InputStreamReader(gzip, Charsets.UTF_8)).readText()
                            }
                        }
                    }
                    "quran_uthmani.json" in assetFiles -> {
                        context.assets.open("quran_uthmani.json").use { raw ->
                            BufferedReader(InputStreamReader(raw, Charsets.UTF_8)).readText()
                        }
                    }
                    else -> null
                }
            }.mapCatching { text ->
                if (text == null) return@mapCatching null
                val corpus = json.decodeFromString<QuranCorpusJson>(text)
                corpus.surahs.map { s ->
                    SurahInfo(
                        id = s.id,
                        arabicName = s.arabicName,
                        persianName = s.persianName,
                        verses = s.verses.map { v -> QuranVerse(v.n, v.t) }
                    )
                }
            }.getOrNull()

            if (!loaded.isNullOrEmpty()) {
                surahs = loaded
                isFullCorpusLoaded = true
            }
            surahs
        }
    }

    fun getSurahById(surahId: Int): SurahInfo =
        surahs.firstOrNull { it.id == surahId } ?: surahs.first()

    fun getNextSurahId(currentSurahId: Int): Int {
        val list = surahs
        val index = list.indexOfFirst { it.id == currentSurahId }
        return if (index in 0 until list.lastIndex) list[index + 1].id else list.first().id
    }

    fun getPreviousSurahId(currentSurahId: Int): Int {
        val list = surahs
        val index = list.indexOfFirst { it.id == currentSurahId }
        return if (index > 0) list[index - 1].id else list.last().id
    }
}
