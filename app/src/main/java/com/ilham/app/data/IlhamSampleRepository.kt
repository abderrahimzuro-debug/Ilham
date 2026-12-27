package com.ilham.app.data

data class PrayerTimeItem(
    val nameAr: String,
    val nameEn: String,
    val time: String,
    val isNext: Boolean = false
)

data class FeatureCardItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val targetRoute: String
)

data class AuthenticHadithSample(
    val id: Int,
    val sourceBook: String,
    val chapter: String,
    val textArabic: String
)

data class DhikrItem(
    val id: Int,
    val category: String,
    val textArabic: String,
    val targetCount: Int
)

data class FiqhTopic(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val summaryAr: String,
    val summaryEn: String
)

object IlhamSampleRepository {
    val prayerTimes = listOf(
        PrayerTimeItem("الفجر", "Fajr", "06:18"),
        PrayerTimeItem("الظهر", "Dhuhr", "12:52", isNext = true),
        PrayerTimeItem("العصر", "Asr", "15:28"),
        PrayerTimeItem("المغرب", "Maghrib", "17:45"),
        PrayerTimeItem("العشاء", "Isha", "19:12")
    )

    val authenticHadiths = listOf(
        AuthenticHadithSample(
            id = 1,
            sourceBook = "صحيح البخاري",
            chapter = "بدء الوحي",
            textArabic = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى"
        ),
        AuthenticHadithSample(
            id = 2,
            sourceBook = "صحيح مسلم",
            chapter = "الإيمان",
            textArabic = "لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ"
        ),
        AuthenticHadithSample(
            id = 3,
            sourceBook = "صحيح البخاري",
            chapter = "الإيمان",
            textArabic = "المُسْلِمُ مَنْ سَلِمَ المُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ"
        )
    )

    val adhkar = listOf(
        DhikrItem(1, "أذكار الصباح", "أَصْبَحْنَا وَأَصْبَحَ المُلْكُ لِلَّهِ وَالحَمْدُ لِلَّهِ", 1),
        DhikrItem(2, "أذكار المساء", "أَمْسَيْنَا وَأَمْسَى المُلْكُ لِلَّهِ وَالحَمْدُ لِلَّهِ", 1),
        DhikrItem(3, "التسبيح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", 33),
        DhikrItem(4, "الأدعية", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", 1)
    )

    val fiqhTopics = listOf(
        FiqhTopic(1, "الطهارة والوضوء", "Purification & Wudu", "أركان الوضوء وسننه وشروط صحته.", "Obligatory acts, sunnah, and conditions of Wudu."),
        FiqhTopic(2, "الصلاة", "Prayer", "شروط الصلاة وأركانها وواجباتها.", "Conditions, pillars, and obligations of Salah."),
        FiqhTopic(3, "الزكاة", "Zakat", "نصاب الزكاة ومصارفها الشرعية.", "Zakat threshold (Nisab) and eligible recipients."),
        FiqhTopic(4, "الصيام", "Fasting", "أحكام الصيام ومبطلاته ورخص الإفطار.", "Rulings of fasting, invalidators, and exemptions.")
    )

    val challenges = listOf(
        FeatureCardItem("daily", "تحدي اليوم: أذكار الصباح", "Daily: Morning Adhkar", "أكمل قراءة أذكار الصباح اليوم", "Complete morning adhkar today", "azkar"),
        FeatureCardItem("weekly", "تحدي الأسبوع: حفظ آية يومياً", "Weekly: 1 Ayah / Day", "تحفيظ القرآن بالتكرار الصوتي", "Audio-assisted memorization", "quran")
    )
}
