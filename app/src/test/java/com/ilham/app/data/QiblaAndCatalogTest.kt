package com.ilham.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaAndCatalogTest {

    @Test
    fun bearingFromAlgiersToKaabaIsAbout105Degrees() {
        val bearing = QiblaCalculator.bearingDegrees(36.7538, 3.0588)
        assertTrue("bearing=$bearing", kotlin.math.abs(bearing - 105.41) < 0.6)
    }

    @Test
    fun distanceFromAlgiersToMakkahIsAbout3926Km() {
        val distance = QiblaCalculator.distanceKm(36.7538, 3.0588)
        assertTrue("distance=$distance", kotlin.math.abs(distance - 3926.0) < 60.0)
    }

    @Test
    fun distanceToKaabaFromKaabaIsZero() {
        assertEquals(0.0, QiblaCalculator.distanceKm(21.4225, 39.8262), 0.001)
    }

    @Test
    fun catalogHas114SurahsTotalling6236Ayahs() {
        assertEquals(114, QuranCatalog.allSurahs.size)
        assertEquals(6236, QuranCatalog.allSurahs.sumOf { it.ayahCount })
        assertEquals((1..114).toList(), QuranCatalog.allSurahs.map { it.number })
    }

    @Test
    fun globalAyahNumberMatchesCatalogOffsets() {
        assertEquals(1, QuranContentRepository.globalAyahNumber(1, 1))
        assertEquals(8, QuranContentRepository.globalAyahNumber(2, 1))
        assertEquals(6236, QuranContentRepository.globalAyahNumber(114, 6))
        assertEquals(6225, QuranContentRepository.globalAyahNumber(112, 4))
    }

    @Test(expected = IllegalArgumentException::class)
    fun qiblaRejectsNonFiniteCoordinates() {
        QiblaCalculator.bearingDegrees(Double.NaN, 0.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun globalAyahNumberRejectsOutOfRangeAyah() {
        // Surah 114 has 6 ayahs; previously this silently returned 6237.
        QuranContentRepository.globalAyahNumber(114, 7)
    }

    @Test
    fun stripLeadingBismillahKeepsFatihahAndTawbahFirstAyah() {
        val text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
        assertEquals(text, QuranContentRepository.stripLeadingBismillah(1, 1, text))
        assertEquals(text, QuranContentRepository.stripLeadingBismillah(9, 1, text))
    }
}
