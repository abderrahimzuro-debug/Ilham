package com.ilham.app.audio

/**
 * Lightweight, offline-ready Quranic word tracker synchronized directly to
 * MediaPlayer playback position and ayah duration using phonetic letter weights.
 */
object QuranWordTracker {

    private val whitespaceRegex = Regex("\\s+")

    /**
     * Splits an ayah text into visible word tokens while ignoring empty entries.
     */
    fun splitWords(ayahText: String): List<String> =
        ayahText.trim()
            .split(whitespaceRegex)
            .filter { it.isNotBlank() }

    /**
     * Computes relative recitation duration weights for each word based on
     * Arabic base letters, long vowels (madd), shaddah, tanween, and waqf marks.
     */
    fun computeWordWeights(words: List<String>): DoubleArray {
        val weights = DoubleArray(words.size)
        for (i in words.indices) {
            val word = words[i]
            var weight = 0.35 // Base articulation padding per word
            for (ch in word) {
                weight += when {
                    ch == '\u0651' -> 0.65 // Shaddah
                    ch == '\u0653' -> 1.40 // Maddah above
                    ch == '\u0670' -> 0.75 // Superscript Alef (dagger alef)
                    ch == '\u064B' || ch == '\u064C' || ch == '\u064D' -> 0.40 // Tanween
                    ch == 'آ' -> 1.75 // Alef with maddah
                    ch == 'ا' || ch == 'و' || ch == 'ي' || ch == 'ى' -> 0.85 // Potential madd letter
                    ch in '\u06D6'..'\u06DC' -> 0.85 // Quranic waqf/pause marks
                    ch in '\u0621'..'\u064A' -> 1.00 // Base Arabic consonant
                    else -> 0.0 // Harakat / combining marks
                }
            }
            // Add slight natural breathing weight to the final word in the ayah.
            if (i == words.lastIndex) {
                weight += 0.60
            }
            weights[i] = weight.coerceAtLeast(0.5)
        }
        return weights
    }

    /**
     * Maps the current MediaPlayer playback position within an ayah to a 0-based word index.
     */
    fun getActiveWordIndex(
        weights: DoubleArray,
        positionMs: Int,
        durationMs: Int
    ): Int {
        if (weights.isEmpty()) return -1
        if (durationMs <= 0 || positionMs <= 0) return 0
        if (positionMs >= durationMs) return weights.lastIndex

        var totalWeight = 0.0
        for (w in weights) totalWeight += w
        if (totalWeight <= 0.0) return 0

        val progress = positionMs.toDouble() / durationMs.toDouble()
        val target = progress * totalWeight

        var cumulative = 0.0
        for (i in weights.indices) {
            cumulative += weights[i]
            if (target <= cumulative) {
                return i
            }
        }
        return weights.lastIndex
    }
}
