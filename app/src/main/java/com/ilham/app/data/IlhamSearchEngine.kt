package com.ilham.app.data

data class SearchResultItem(
    val title: String,
    val subtitle: String,
    val targetRoute: String
)

object IlhamSearchEngine {
    private val diacriticsRegex = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    fun normalizeArabic(text: String): String =
        text.replace(diacriticsRegex, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .lowercase()
            .trim()

    fun search(query: String, isArabic: Boolean): List<SearchResultItem> {
        val q = normalizeArabic(query)
        if (q.isEmpty()) return emptyList()

        val results = mutableListOf<SearchResultItem>()

        QuranCatalog.allSurahs.forEach { surah ->
            if (normalizeArabic(surah.nameArabic).contains(q) ||
                surah.nameEnglish.lowercase().contains(q) ||
                surah.number.toString() == q
            ) {
                results.add(
                    SearchResultItem(
                        title = if (isArabic) "سورة ${surah.nameArabic}" else "Surah ${surah.nameEnglish}",
                        subtitle = if (isArabic) "${surah.ayahCount} آية" else "${surah.ayahCount} ayahs",
                        targetRoute = "quran"
                    )
                )
            }
        }

        IlhamSampleRepository.authenticHadiths.forEach { h ->
            if (normalizeArabic(h.textArabic).contains(q) ||
                normalizeArabic(h.chapter).contains(q) ||
                normalizeArabic(h.sourceBook).contains(q)
            ) {
                results.add(
                    SearchResultItem(
                        title = "${h.sourceBook} — ${h.chapter}",
                        subtitle = h.textArabic.take(70),
                        targetRoute = "hadith"
                    )
                )
            }
        }

        IlhamSampleRepository.adhkar.forEach { d ->
            if (normalizeArabic(d.textArabic).contains(q) ||
                normalizeArabic(d.category).contains(q)
            ) {
                results.add(
                    SearchResultItem(
                        title = d.category,
                        subtitle = d.textArabic.take(70),
                        targetRoute = "azkar"
                    )
                )
            }
        }

        IlhamSampleRepository.fiqhTopics.forEach { f ->
            if (normalizeArabic(f.titleAr).contains(q) ||
                f.titleEn.lowercase().contains(q) ||
                normalizeArabic(f.summaryAr).contains(q)
            ) {
                results.add(
                    SearchResultItem(
                        title = if (isArabic) f.titleAr else f.titleEn,
                        subtitle = if (isArabic) f.summaryAr else f.summaryEn,
                        targetRoute = "hadith"
                    )
                )
            }
        }

        return results.take(25)
    }
}
