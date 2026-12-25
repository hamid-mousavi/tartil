package com.example.voice

import com.example.data.SurahInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface VoiceRecognitionOutcome {
    data class Confident(val surah: SurahInfo) : VoiceRecognitionOutcome
    data class Ambiguous(val candidates: List<SurahInfo>) : VoiceRecognitionOutcome
    data object NothingHeard : VoiceRecognitionOutcome
}

@Serializable
private data class VoskAlternativeJson(
    val text: String = "",
    val confidence: Double = 0.0
)

@Serializable
private data class VoskResultJson(
    val text: String = "",
    val alternatives: List<VoskAlternativeJson> = emptyList()
)

object VoiceSurahMatcher {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Tokens verified absent from vosk-model-small-fa-0.42 (words.txt) so grammar
     * never emits OOV warnings; alternate in-vocab spellings (e.g. القارعه, فاتحه, بقره)
     * cover those Surahs instead.
     */
    private val MODEL_OOV_WORDS = setOf(
        "قارعه", "قارئه", "الفاتحه", "البقره", "سباء",
        "الواقعه", "نباء", "یتسائلون", "نشرح", "التین"
    )

    private val EXTRA_ALIASES: Map<Int, List<String>> = mapOf(
        1 to listOf("حمد", "فاتحه", "الحمد", "ام الکتاب"),
        2 to listOf("بقره"),
        3 to listOf("آل عمران", "آل\u200cعمران", "ال عمران", "عمران"),
        4 to listOf("نسا", "نساء", "النساء"),
        9 to listOf("توبه", "برائت"),
        17 to listOf("اسرا", "اسراء", "بنی اسرائیل"),
        20 to listOf("طاها", "طه"),
        34 to listOf("سبا", "سبأ"),
        36 to listOf("یاسین", "یس", "یا سین"),
        38 to listOf("ص", "صاد"),
        40 to listOf("غافر", "مومن", "مؤمن"),
        41 to listOf("فصلت", "حامیم"),
        47 to listOf("محمد", "قتال"),
        50 to listOf("ق", "قاف"),
        55 to listOf("الرحمن", "رحمن", "رحمان"),
        56 to listOf("واقعه"),
        67 to listOf("الملک", "ملک", "تبارک"),
        68 to listOf("قلم", "نون", "ن"),
        76 to listOf("انسان", "دهر"),
        78 to listOf("نبا", "نبأ", "عم"),
        87 to listOf("اعلی", "اعلا"),
        94 to listOf("شرح", "انشراح"),
        95 to listOf("تین"),
        99 to listOf("زلزال", "زلزله"),
        101 to listOf("القارعه"),
        103 to listOf("عصر", "والعصر"),
        105 to listOf("فیل"),
        108 to listOf("کوثر"),
        111 to listOf("مسد", "تبت", "لهب", "ابی لهب", "ابولهب"),
        112 to listOf("اخلاص", "توحید", "قل هوالله", "قل هو الله"),
        113 to listOf("فلق"),
        114 to listOf("ناس")
    )

    fun formatShortPersianName(persianName: String): String {
        return persianName
            .removePrefix("سوره ")
            .trim()
    }

    fun buildVoskGrammarPhrases(surahs: List<SurahInfo>): List<String> {
        val phrases = linkedSetOf<String>()
        for (surah in surahs) {
            val shortRaw = formatShortPersianName(surah.persianName)
            val mainName = shortRaw.substringBefore("(").trim()
            val parenAlias = shortRaw.substringAfter("(", "").substringBefore(")").trim()

            val perSurahForms = linkedSetOf<String>()
            if (mainName.isNotEmpty()) {
                perSurahForms.add(mainName)
                if ('\u200c' in mainName) {
                    perSurahForms.add(mainName.replace('\u200c', ' '))
                }
            }
            if (parenAlias.isNotEmpty()) {
                perSurahForms.add(parenAlias)
            }
            EXTRA_ALIASES[surah.id]?.forEach { alias ->
                perSurahForms.add(alias.trim())
            }

            for (form in perSurahForms) {
                val words = form.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isNotEmpty() && words.none { it in MODEL_OOV_WORDS }) {
                    phrases.add(words.joinToString(" "))
                    phrases.add("سوره ${words.joinToString(" ")}")
                }
            }
        }
        phrases.add("[unk]")
        return phrases.toList()
    }

    fun buildVoskGrammarJson(surahs: List<SurahInfo>): String {
        return json.encodeToString(buildVoskGrammarPhrases(surahs))
    }

    fun evaluateVoskResult(rawJson: String, surahs: List<SurahInfo>): VoiceRecognitionOutcome {
        if (rawJson.isBlank() || surahs.isEmpty()) return VoiceRecognitionOutcome.NothingHeard

        val parsed = runCatching { json.decodeFromString<VoskResultJson>(rawJson) }.getOrNull()
            ?: return VoiceRecognitionOutcome.NothingHeard

        val rawAlternatives = if (parsed.alternatives.isNotEmpty()) {
            parsed.alternatives
        } else if (parsed.text.isNotBlank()) {
            // Unscored text-only payload must never pass as high-confidence without confirmation.
            listOf(VoskAlternativeJson(text = parsed.text, confidence = 0.0))
        } else {
            emptyList()
        }

        val meaningful = rawAlternatives
            .map { it.copy(text = cleanVoskText(it.text)) }
            .filter { it.text.isNotEmpty() && it.text != "[unk]" && it.text != "unk" }

        if (meaningful.isEmpty()) {
            return VoiceRecognitionOutcome.NothingHeard
        }

        val topRawOriginal = rawAlternatives.firstOrNull()?.text.orEmpty()
        val topRawText = cleanVoskText(topRawOriginal)
        val topContainsUnk = Regex("\\[?unk]?").containsMatchIn(topRawOriginal.lowercase())
        val topWasUnknown = topRawText.isEmpty() || topContainsUnk

        // Deduplicate matched Surahs keeping highest score and whether it was an exact match
        data class ScoredMatch(val surah: SurahInfo, val score: Double, val isExact: Boolean)
        val bestBySurahId = linkedMapOf<Int, ScoredMatch>()
        for (alt in meaningful) {
            val exact = findExactMatch(alt.text, surahs)
            val matched = exact ?: findBestMatch(listOf(alt.text), surahs) ?: continue
            val existing = bestBySurahId[matched.id]
            if (existing == null || alt.confidence > existing.score) {
                bestBySurahId[matched.id] = ScoredMatch(
                    surah = matched,
                    score = alt.confidence,
                    isExact = exact != null
                )
            }
        }

        val ranked = bestBySurahId.values.sortedByDescending { it.score }
        if (ranked.isEmpty()) {
            return VoiceRecognitionOutcome.NothingHeard
        }

        val top = ranked.first()
        val second = ranked.getOrNull(1)

        val isConfident = if (topWasUnknown || !top.isExact || top.score <= 0.0) {
            false
        } else if (second == null) {
            // Single grammar match: require strong score on either normalized [0..1] or Vosk raw scale
            if (top.score <= 1.05) {
                top.score >= 0.72
            } else {
                top.score >= 120.0
            }
        } else if (top.score <= 1.05 && second.score <= 1.05) {
            top.score >= 0.72 && (top.score - second.score) >= 0.20
        } else {
            top.score >= 120.0 && ((top.score - second.score) / top.score) >= 0.20
        }

        if (isConfident) {
            return VoiceRecognitionOutcome.Confident(top.surah)
        }

        val candidates = ranked.map { it.surah }.take(3).toMutableList()
        if (candidates.size < 2) {
            // Supplement with closest neighbors from top recognized text so user sees clear choices
            val fallbackNeighbors = findTopSimilarSurahs(
                spokenText = meaningful.first().text,
                surahs = surahs,
                excludeIds = candidates.map { it.id }.toSet(),
                limit = 2
            )
            candidates.addAll(fallbackNeighbors)
        }
        return VoiceRecognitionOutcome.Ambiguous(candidates.take(3))
    }

    private fun cleanVoskText(raw: String): String {
        return raw.replace(Regex("\\b\\[?unk]?\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun findExactMatch(spokenText: String, surahs: List<SurahInfo>): SurahInfo? {
        val cand = normalizePersianArabic(spokenText)
        if (cand.isEmpty()) return null
        for (surah in surahs) {
            if (cand in buildSearchForms(surah)) return surah
        }
        return null
    }

    fun findBestMatch(spokenCandidates: List<String>, surahs: List<SurahInfo>): SurahInfo? {
        if (spokenCandidates.isEmpty() || surahs.isEmpty()) return null

        val normalizedCandidates = spokenCandidates
            .map { normalizePersianArabic(it) }
            .filter { it.isNotEmpty() }
        if (normalizedCandidates.isEmpty()) return null

        // 1. Check direct spoken Surah number (e.g., "36" or "سوره 36")
        for (cand in normalizedCandidates) {
            val digits = Regex("\\d+").find(cand)?.value?.toIntOrNull()
            if (digits != null && digits in 1..114) {
                surahs.firstOrNull { it.id == digits }?.let { return it }
            }
        }

        // 2. Exact match against normalized name or known aliases
        for (cand in normalizedCandidates) {
            for (surah in surahs) {
                val forms = buildSearchForms(surah)
                if (cand in forms) return surah
            }
        }

        // 3. Substring containment match (prefer longest form match)
        var bestContains: Pair<SurahInfo, Int>? = null
        for (cand in normalizedCandidates) {
            for (surah in surahs) {
                for (form in buildSearchForms(surah)) {
                    if (form.length >= 2 && (cand.contains(form) || form.contains(cand))) {
                        val score = form.length
                        if (bestContains == null || score > bestContains.second) {
                            bestContains = surah to score
                        }
                    }
                }
            }
        }
        if (bestContains != null) return bestContains.first

        // 4. Fuzzy Levenshtein match for minor pronunciation/ASR variations
        var bestFuzzy: Pair<SurahInfo, Int>? = null
        for (cand in normalizedCandidates) {
            for (surah in surahs) {
                for (form in buildSearchForms(surah)) {
                    val maxAllowed = when {
                        form.length <= 3 -> 1
                        else -> 2
                    }
                    val dist = levenshtein(cand, form)
                    if (dist <= maxAllowed) {
                        if (bestFuzzy == null || dist < bestFuzzy.second) {
                            bestFuzzy = surah to dist
                        }
                    }
                }
            }
        }
        return bestFuzzy?.first
    }

    private fun findTopSimilarSurahs(
        spokenText: String,
        surahs: List<SurahInfo>,
        excludeIds: Set<Int>,
        limit: Int
    ): List<SurahInfo> {
        val cand = normalizePersianArabic(spokenText)
        if (cand.isEmpty()) return emptyList()
        return surahs
            .asSequence()
            .filter { it.id !in excludeIds }
            .map { surah ->
                val minDist = buildSearchForms(surah).minOfOrNull { form -> levenshtein(cand, form) } ?: Int.MAX_VALUE
                surah to minDist
            }
            .sortedBy { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    private fun buildSearchForms(surah: SurahInfo): List<String> {
        val forms = mutableListOf<String>()
        val shortPersian = normalizePersianArabic(formatShortPersianName(surah.persianName))
        forms.add(shortPersian)
        val strippedParens = shortPersian.replace(Regex("\\([^)]*\\)"), " ").trim()
        if (strippedParens.isNotEmpty()) forms.add(normalizePersianArabic(strippedParens))
        Regex("\\(([^)]*)\\)").findAll(shortPersian).forEach { m ->
            val inner = normalizePersianArabic(m.groupValues[1])
            if (inner.isNotEmpty()) forms.add(inner)
        }
        val normalizedArabic = normalizePersianArabic(surah.arabicName)
        if (normalizedArabic.isNotEmpty()) {
            forms.add(normalizedArabic)
            if (normalizedArabic.startsWith("ال") && normalizedArabic.length > 3) {
                forms.add(normalizedArabic.removePrefix("ال"))
            }
        }
        EXTRA_ALIASES[surah.id]?.forEach { alias ->
            forms.add(normalizePersianArabic(alias))
        }
        return forms.distinct().filter { it.isNotEmpty() }
    }

    fun normalizePersianArabic(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                'ي', 'ى', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة', 'ۀ' -> sb.append('ه')
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ؤ' -> sb.append('و')
                '\u200c', '\u200f', '\u200e', '\uFEFF' -> sb.append(' ')
                in '\u064b'..'\u065f', '\u0670', in '\u06d6'..'\u06ed' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
            .removePrefix("سوره ")
            .removePrefix("سورة ")
            .trim()
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    curr[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + cost
                )
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }
}
