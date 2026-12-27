package com.ilham.app.tasmee

import com.ilham.app.data.QuranAyah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TasmeeEngineTest {

    private fun word(index: Int, normalized: String, state: TasmeeWordState = TasmeeWordState.HIDDEN) =
        TasmeeWord(
            index = index,
            ayahNumber = 1,
            original = normalized,
            normalized = normalized,
            state = state
        )

    @Test
    fun normalize_stripsDiacriticsAndUnifiesAlefForms() {
        // Normalization is per-token: callers split on whitespace first, and
        // the space character itself is stripped as a non-Arabic-word char.
        assertEquals("بسم", TasmeeEngine.normalizeForTasmee("بِسْمِ"))
        assertEquals("الله", TasmeeEngine.normalizeForTasmee("ٱللَّهِ"))
        assertEquals("الرحمن", TasmeeEngine.normalizeForTasmee("الرَّحْمَٰنِ"))
    }

    @Test
    fun similarity_exactMatchIsOneAndEmptyIsZero() {
        assertEquals(1.0, TasmeeEngine.similarity("الله", "الله"), 1e-9)
        assertEquals(0.0, TasmeeEngine.similarity("", "الله"), 1e-9)
        assertEquals(0.0, TasmeeEngine.similarity("الله", ""), 1e-9)
    }

    @Test
    fun buildWords_skipsTokensThatNormalizeToEmpty() {
        val ayahs = listOf(QuranAyah(numberInSurah = 1, globalNumber = 1, text = "بسم الله ۝ الرحمن"))
        val words = TasmeeEngine.buildWords(ayahs)
        assertEquals(3, words.size)
        assertEquals(listOf(0, 1, 2), words.map { it.index })
    }

    @Test
    fun currentWord_takesPriorityOverPreviousWordSelfCorrection() {
        // Previous word is UNCERTAIN and the spoken token matches BOTH it and
        // the identical current word. The token belongs to the current word:
        // it must be scored there, not consumed as a self-correction.
        val words = listOf(
            word(0, "الله", TasmeeWordState.UNCERTAIN),
            word(1, "الله"),
            word(2, "نور")
        )
        val (updated, cursor) = TasmeeEngine.applySpokenText(words, 1, "الله", TasmeeSensitivity.NORMAL)
        assertEquals(TasmeeWordState.CORRECT, updated[1].state)
        assertEquals(TasmeeWordState.UNCERTAIN, updated[0].state)
        assertEquals(2, cursor)
    }

    @Test
    fun selfCorrection_stillFixesPreviousWordWhenCurrentDoesNotMatch() {
        val words = listOf(
            word(0, "الله", TasmeeWordState.UNCERTAIN),
            word(1, "نور")
        )
        val (updated, cursor) = TasmeeEngine.applySpokenText(words, 1, "الله", TasmeeSensitivity.NORMAL)
        assertEquals(TasmeeWordState.CORRECT, updated[0].state)
        assertEquals(TasmeeWordState.HIDDEN, updated[1].state)
        assertEquals(1, cursor)
    }

    @Test
    fun lookahead_skippedWordIsMarkedErrorAndMatchAdvances() {
        val words = listOf(word(0, "بسم"), word(1, "الله"), word(2, "الرحمن"))
        val (updated, cursor) = TasmeeEngine.applySpokenText(words, 0, "الله", TasmeeSensitivity.NORMAL)
        assertEquals(TasmeeWordState.ERROR, updated[0].state)
        assertEquals(TasmeeWordState.CORRECT, updated[1].state)
        assertEquals(2, cursor)
    }

    @Test
    fun closeButBelowThreshold_isUncertainAndAdvances() {
        // similarity("نوم", "نور") = 1 - 1/3 ≈ 0.667: below NORMAL (0.72) but
        // within the uncertainty band (threshold - 0.18).
        val words = listOf(word(0, "نور"), word(1, "على"))
        val (updated, cursor) = TasmeeEngine.applySpokenText(words, 0, "نوم", TasmeeSensitivity.NORMAL)
        assertEquals(TasmeeWordState.UNCERTAIN, updated[0].state)
        assertEquals(1, cursor)
    }

    @Test
    fun computeStats_accuracyExcludesRemainingWords() {
        val words = listOf(
            word(0, "أ", TasmeeWordState.CORRECT),
            word(1, "ب", TasmeeWordState.UNCERTAIN),
            word(2, "ج", TasmeeWordState.ERROR),
            word(3, "د", TasmeeWordState.HIDDEN)
        )
        val stats = TasmeeEngine.computeStats(words)
        assertEquals(4, stats.total)
        assertEquals(1, stats.correct)
        assertEquals(1, stats.errors)
        assertEquals(1, stats.remaining)
        assertEquals(33, stats.accuracyPercent)
        assertTrue(stats.accuracyPercent in 0..100)
    }
}
