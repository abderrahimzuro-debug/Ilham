package com.ilham.app.tasmee

import com.ilham.app.data.QuranAyah
import kotlin.math.max
import kotlin.math.min

enum class TasmeeWordState {
    HIDDEN,
    CORRECT,
    UNCERTAIN,
    ERROR,
    HINTED
}

enum class TasmeeSensitivity(val labelAr: String, val labelEn: String, val threshold: Double) {
    LENIENT("متساهل", "Lenient", 0.55),
    NORMAL("عام", "Normal", 0.72),
    STRICT("حساس", "Strict", 0.88)
}

data class TasmeeWord(
    val index: Int,
    val ayahNumber: Int,
    val original: String,
    val normalized: String,
    val state: TasmeeWordState = TasmeeWordState.HIDDEN
)

data class TasmeeSessionStats(
    val total: Int,
    val correct: Int,
    val uncertain: Int,
    val errors: Int,
    val remaining: Int,
    val accuracyPercent: Int,
    /** Words revealed by the hint button. Tracked separately: a hint is
     *  neither a success nor a mistake, so it is excluded from the accuracy
     *  denominator (previously it silently counted as UNCERTAIN). */
    val hinted: Int = 0
)

object TasmeeEngine {
    // Strip Arabic diacritics, Uthmani marks, tatweel, and Quranic stop signs.
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonArabicWordRegex = Regex("[^\\u0621-\\u064A\\u0671\\s]")

    fun normalizeForTasmee(input: String): String =
        input
            .replace(diacriticsRegex, "")
            .replace('ٱ', 'ا')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace(nonArabicWordRegex, "")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun buildWords(ayahs: List<QuranAyah>): List<TasmeeWord> {
        val result = mutableListOf<TasmeeWord>()
        var idx = 0
        ayahs.forEach { ayah ->
            ayah.text.split(Regex("\\s+")).forEach { token ->
                val norm = normalizeForTasmee(token)
                if (norm.isNotEmpty()) {
                    result.add(
                        TasmeeWord(
                            index = idx++,
                            ayahNumber = ayah.numberInSurah,
                            original = token,
                            normalized = norm
                        )
                    )
                }
            }
        }
        return result
    }

    fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        // Bound the O(n*m) DP: real Quranic words are far shorter than this,
        // and a pathological multi-hundred-char token must not stall scoring.
        val aa = a.take(256)
        val bb = b.take(256)
        val dist = levenshtein(aa, bb)
        return 1.0 - dist.toDouble() / max(aa.length, bb.length).toDouble()
    }

    private fun levenshtein(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }

    /**
     * Evaluates a spoken token stream against expected words starting at [cursor].
     * Supports self-correction (fixing a recent ERROR/UNCERTAIN word) and small lookahead.
     */
    fun applySpokenText(
        words: List<TasmeeWord>,
        cursor: Int,
        spokenText: String,
        sensitivity: TasmeeSensitivity
    ): Pair<List<TasmeeWord>, Int> {
        if (words.isEmpty() || cursor >= words.size) return words to cursor

        val spokenTokens = spokenText
            .split(Regex("\\s+"))
            // Cap token length before scoring (see similarity()): spoken
            // tokens are words; anything beyond 64 chars is recognizer noise.
            .map { normalizeForTasmee(it).take(64) }
            .filter { it.isNotEmpty() }

        if (spokenTokens.isEmpty()) return words to cursor

        val mutable = words.toMutableList()
        var pos = cursor

        for (token in spokenTokens) {
            if (pos >= mutable.size) break

            // 1. Compare against the expected current word first. Giving the
            // previous word priority would mis-consume a token intended for the
            // current word whenever the two are similar or repeated.
            val currentSim = similarity(token, mutable[pos].normalized)
            if (currentSim >= sensitivity.threshold) {
                mutable[pos] = mutable[pos].copy(state = TasmeeWordState.CORRECT)
                pos += 1
                continue
            }

            // 2. Self-correction: the reciter repeats the previous word, which
            // was left ERROR or UNCERTAIN, instead of the current word.
            if (pos > 0 && (mutable[pos - 1].state == TasmeeWordState.ERROR || mutable[pos - 1].state == TasmeeWordState.UNCERTAIN)) {
                val prevSim = similarity(token, mutable[pos - 1].normalized)
                if (prevSim >= sensitivity.threshold) {
                    mutable[pos - 1] = mutable[pos - 1].copy(state = TasmeeWordState.CORRECT)
                    continue
                }
            }

            // 3. Look ahead up to 2 words in case the reciter skipped a word.
            var matchedAhead = -1
            for (ahead in 1..2) {
                val targetIdx = pos + ahead
                if (targetIdx < mutable.size) {
                    val sim = similarity(token, mutable[targetIdx].normalized)
                    if (sim >= max(sensitivity.threshold, 0.72)) {
                        matchedAhead = targetIdx
                        break
                    }
                }
            }

            if (matchedAhead != -1) {
                for (skipped in pos until matchedAhead) {
                    mutable[skipped] = mutable[skipped].copy(state = TasmeeWordState.ERROR)
                }
                mutable[matchedAhead] = mutable[matchedAhead].copy(state = TasmeeWordState.CORRECT)
                pos = matchedAhead + 1
            } else if (currentSim >= sensitivity.threshold - 0.18) {
                // Close pronunciation / partial match -> amber without blocking progression.
                mutable[pos] = mutable[pos].copy(state = TasmeeWordState.UNCERTAIN)
                pos += 1
            } else {
                // Genuine mismatch -> mark red and allow continuing or self-correcting.
                mutable[pos] = mutable[pos].copy(state = TasmeeWordState.ERROR)
            }
        }

        return mutable to pos
    }

    fun computeStats(words: List<TasmeeWord>): TasmeeSessionStats {
        val total = words.size
        val correct = words.count { it.state == TasmeeWordState.CORRECT }
        val uncertain = words.count { it.state == TasmeeWordState.UNCERTAIN }
        val errors = words.count { it.state == TasmeeWordState.ERROR }
        val remaining = words.count { it.state == TasmeeWordState.HIDDEN }
        val hinted = words.count { it.state == TasmeeWordState.HINTED }
        // Hints are excluded from the denominator: asking for a hint is not
        // a wrong attempt, it just means that word was not recited unaided.
        val attempted = correct + uncertain + errors
        val accuracy = if (attempted == 0) 0 else ((correct * 100.0) / attempted).toInt()
        return TasmeeSessionStats(
            total = total,
            correct = correct,
            uncertain = uncertain,
            errors = errors,
            remaining = remaining,
            accuracyPercent = accuracy,
            hinted = hinted
        )
    }
}
