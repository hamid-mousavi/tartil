package com.example.voice

import com.example.data.DuaInfo
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface VoiceDuaRecognitionOutcome {
    data class Confident(val dua: DuaInfo) : VoiceDuaRecognitionOutcome
    data class Ambiguous(val candidates: List<DuaInfo>) : VoiceDuaRecognitionOutcome
    data object NothingHeard : VoiceDuaRecognitionOutcome
}

@Serializable
private data class VoskDuaAlternativeJson(
    val text: String = "",
    val confidence: Double = 0.0
)

@Serializable
private data class VoskDuaResultJson(
    val text: String = "",
    val alternatives: List<VoskDuaAlternativeJson> = emptyList()
)

object VoiceDuaMatcher {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Tokens verified absent from vosk-model-small-fa-0.42 (`Gr.fst` symbol table)
     * so grammar never emits OOV warnings.
     */
    private val MODEL_OOV_WORDS = setOf(
        "اسالک"
    )

    private val EXTRA_ALIASES: Map<String, List<String>> = mapOf(
        "ashura" to listOf("عاشورا", "زیارت عاشورا", "دعای عاشورا"),
        "ahad" to listOf("عهد", "دعای عهد"),
        "faraj" to listOf("فرج", "دعای فرج", "اللهم کن لولیک"),
        "kumayl" to listOf("کمیل", "دعای کمیل"),
        "tawassul" to listOf("توسل", "دعای توسل"),
        "kisa" to listOf("کسا", "کساء", "حدیث کسا", "حدیث کساء", "دعای کسا"),
        "ameenallah" to listOf("امین الله", "امین‌الله", "زیارت امین الله", "دعای امین الله"),
        "waritha" to listOf("وارث", "زیارت وارث"),
        "iftitah" to listOf("افتتاح", "دعای افتتاح"),
        "mujeer" to listOf("مجیر", "دعای مجیر"),
        "nudbah" to listOf("ندبه", "دعای ندبه"),
        "simaat" to listOf("سمات", "دعای سمات"),
        "baha" to listOf("سحر", "دعای سحر", "بها", "بهاء", "دعای بها", "دعای بهاء"),
        "jawshan_kabeer" to listOf("جوشن", "جوشن کبیر", "دعای جوشن", "دعای جوشن کبیر"),
        "jamia_kabeera" to listOf("جامعه", "جامعه کبیره", "زیارت جامعه", "زیارت جامعه کبیره"),
        "aal_yasin" to listOf("آل یاسین", "زیارت آل یاسین", "آل یس", "یاسین")
    )

    fun buildVoskGrammarPhrases(duas: List<DuaInfo>): List<String> {
        val phrases = linkedSetOf<String>()
        for (dua in duas) {
            val mainTitle = dua.persianTitle.substringBefore("(").trim()
            val perDuaForms = linkedSetOf<String>()
            if (mainTitle.isNotEmpty()) {
                perDuaForms.add(mainTitle)
                if ('\u200c' in mainTitle) {
                    perDuaForms.add(mainTitle.replace('\u200c', ' '))
                }
                val strippedPrefix = mainTitle
                    .removePrefix("دعای ")
                    .removePrefix("زیارت ")
                    .removePrefix("حدیث ")
                    .trim()
                if (strippedPrefix.isNotEmpty()) {
                    perDuaForms.add(strippedPrefix)
                }
            }
            EXTRA_ALIASES[dua.key]?.forEach { alias ->
                perDuaForms.add(alias.trim())
            }

            for (form in perDuaForms) {
                val words = form.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.isNotEmpty() && words.none { it in MODEL_OOV_WORDS }) {
                    phrases.add(words.joinToString(" "))
                }
            }
        }
        phrases.add("[unk]")
        return phrases.toList()
    }

    fun buildVoskGrammarJson(duas: List<DuaInfo>): String {
        return json.encodeToString(buildVoskGrammarPhrases(duas))
    }

    fun evaluateVoskResult(rawJson: String, duas: List<DuaInfo>): VoiceDuaRecognitionOutcome {
        if (rawJson.isBlank() || duas.isEmpty()) return VoiceDuaRecognitionOutcome.NothingHeard

        val parsed = runCatching { json.decodeFromString<VoskDuaResultJson>(rawJson) }.getOrNull()
            ?: return VoiceDuaRecognitionOutcome.NothingHeard

        val rawAlternatives = if (parsed.alternatives.isNotEmpty()) {
            parsed.alternatives
        } else if (parsed.text.isNotBlank()) {
            // Unscored text-only payload must never pass as high-confidence without confirmation.
            listOf(VoskDuaAlternativeJson(text = parsed.text, confidence = 0.0))
        } else {
            emptyList()
        }

        val meaningful = rawAlternatives
            .map { it.copy(text = cleanVoskText(it.text)) }
            .filter { it.text.isNotEmpty() && it.text != "[unk]" && it.text != "unk" }

        if (meaningful.isEmpty()) {
            return VoiceDuaRecognitionOutcome.NothingHeard
        }

        val topRawOriginal = rawAlternatives.firstOrNull()?.text.orEmpty()
        val topRawText = cleanVoskText(topRawOriginal)
        val topContainsUnk = Regex("\\[?unk]?").containsMatchIn(topRawOriginal.lowercase())
        val topWasUnknown = topRawText.isEmpty() || topContainsUnk

        data class ScoredMatch(val dua: DuaInfo, val score: Double, val isExact: Boolean)
        val bestByDuaId = linkedMapOf<Int, ScoredMatch>()
        for (alt in meaningful) {
            val exact = findExactMatch(alt.text, duas)
            val matched = exact ?: findBestMatch(listOf(alt.text), duas) ?: continue
            val existing = bestByDuaId[matched.id]
            if (existing == null || alt.confidence > existing.score) {
                bestByDuaId[matched.id] = ScoredMatch(
                    dua = matched,
                    score = alt.confidence,
                    isExact = exact != null
                )
            }
        }

        val ranked = bestByDuaId.values.sortedByDescending { it.score }
        if (ranked.isEmpty()) {
            return VoiceDuaRecognitionOutcome.NothingHeard
        }

        val top = ranked.first()
        val second = ranked.getOrNull(1)

        val isConfident = if (topWasUnknown || !top.isExact || top.score <= 0.0) {
            false
        } else if (second == null) {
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
            return VoiceDuaRecognitionOutcome.Confident(top.dua)
        }

        val candidates = ranked.map { it.dua }.take(3).toMutableList()
        if (candidates.size < 2) {
            val fallbackNeighbors = findTopSimilarDuas(
                spokenText = meaningful.first().text,
                duas = duas,
                excludeIds = candidates.map { it.id }.toSet(),
                limit = 2
            )
            candidates.addAll(fallbackNeighbors)
        }
        return VoiceDuaRecognitionOutcome.Ambiguous(candidates.take(3))
    }

    private fun cleanVoskText(raw: String): String {
        return raw.replace(Regex("\\b\\[?unk]?\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun findExactMatch(spokenText: String, duas: List<DuaInfo>): DuaInfo? {
        val cand = normalizePersianArabic(spokenText)
        if (cand.isEmpty()) return null
        for (dua in duas) {
            if (cand in buildSearchForms(dua)) return dua
        }
        return null
    }

    fun findBestMatch(spokenCandidates: List<String>, duas: List<DuaInfo>): DuaInfo? {
        if (spokenCandidates.isEmpty() || duas.isEmpty()) return null

        val normalizedCandidates = spokenCandidates
            .map { normalizePersianArabic(it) }
            .filter { it.isNotEmpty() }
        if (normalizedCandidates.isEmpty()) return null

        // 1. Exact match against normalized title or known aliases
        for (cand in normalizedCandidates) {
            for (dua in duas) {
                if (cand in buildSearchForms(dua)) return dua
            }
        }

        // 2. Substring containment match (prefer longest form match)
        var bestContains: Pair<DuaInfo, Int>? = null
        for (cand in normalizedCandidates) {
            for (dua in duas) {
                for (form in buildSearchForms(dua)) {
                    if (form.length >= 2 && (cand.contains(form) || form.contains(cand))) {
                        val score = form.length
                        if (bestContains == null || score > bestContains.second) {
                            bestContains = dua to score
                        }
                    }
                }
            }
        }
        if (bestContains != null) return bestContains.first

        // 3. Fuzzy Levenshtein match
        var bestFuzzy: Pair<DuaInfo, Int>? = null
        for (cand in normalizedCandidates) {
            for (dua in duas) {
                for (form in buildSearchForms(dua)) {
                    val maxAllowed = if (form.length <= 3) 1 else 2
                    val dist = levenshtein(cand, form)
                    if (dist <= maxAllowed) {
                        if (bestFuzzy == null || dist < bestFuzzy.second) {
                            bestFuzzy = dua to dist
                        }
                    }
                }
            }
        }
        return bestFuzzy?.first
    }

    private fun findTopSimilarDuas(
        spokenText: String,
        duas: List<DuaInfo>,
        excludeIds: Set<Int>,
        limit: Int
    ): List<DuaInfo> {
        val cand = normalizePersianArabic(spokenText)
        if (cand.isEmpty()) return emptyList()
        return duas
            .asSequence()
            .filter { it.id !in excludeIds }
            .map { dua ->
                val minDist = buildSearchForms(dua).minOfOrNull { form -> levenshtein(cand, form) } ?: Int.MAX_VALUE
                dua to minDist
            }
            .sortedBy { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    private fun buildSearchForms(dua: DuaInfo): List<String> {
        val forms = mutableListOf<String>()
        val mainTitle = dua.persianTitle.substringBefore("(").trim()
        val normTitle = normalizePersianArabic(mainTitle)
        if (normTitle.isNotEmpty()) {
            forms.add(normTitle)
        }
        val rawFull = VoiceSurahMatcher.normalizePersianArabic(dua.persianTitle.substringBefore("(").trim())
        if (rawFull.isNotEmpty()) {
            forms.add(rawFull)
        }
        EXTRA_ALIASES[dua.key]?.forEach { alias ->
            forms.add(normalizePersianArabic(alias))
        }
        return forms.distinct().filter { it.isNotEmpty() }
    }

    fun normalizePersianArabic(input: String): String {
        return VoiceSurahMatcher.normalizePersianArabic(input)
            .removePrefix("دعای ")
            .removePrefix("دعا ")
            .removePrefix("زیارت ")
            .removePrefix("حدیث ")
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
