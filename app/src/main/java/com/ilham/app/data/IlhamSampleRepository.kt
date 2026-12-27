package com.ilham.app.data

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
    val summaryEn: String,
    val detailsAr: List<String> = emptyList(),
    val detailsEn: List<String> = emptyList()
)

object IlhamSampleRepository {
    // Strictly authentic Hadith only (Sahih al-Bukhari & Sahih Muslim, Arabic text).
    val authenticHadiths = listOf(
        AuthenticHadithSample(
            1,
            "صحيح البخاري",
            "بدء الوحي",
            "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى."
        ),
        AuthenticHadithSample(
            2,
            "صحيح مسلم",
            "الإيمان",
            "لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ."
        ),
        AuthenticHadithSample(
            3,
            "صحيح البخاري",
            "الإيمان",
            "المُسْلِمُ مَنْ سَلِمَ المُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ."
        ),
        AuthenticHadithSample(
            4,
            "صحيح مسلم",
            "الطهارة",
            "الطُّهُورُ شَطْرُ الإِيمَانِ، وَالحَمْدُ لِلَّهِ تَمْلأُ المِيزَانَ."
        ),
        AuthenticHadithSample(
            5,
            "صحيح البخاري",
            "فضائل القرآن",
            "خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ."
        ),
        AuthenticHadithSample(
            6,
            "صحيح مسلم",
            "البر والصلة",
            "الدِّينُ النَّصِيحَةُ."
        )
    )

    val adhkar = listOf(
        DhikrItem(1, "أذكار الصباح", "أَصْبَحْنَا وَأَصْبَحَ المُلْكُ لِلَّهِ، وَالحَمْدُ لِلَّهِ، لا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ.", 1),
        DhikrItem(2, "أذكار الصباح", "بِسْمِ اللَّهِ الَّذِي لا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلا فِي السَّمَاءِ وَهُوَ السَّمِيعُ العَلِيمُ.", 3),
        DhikrItem(3, "أذكار المساء", "أَمْسَيْنَا وَأَمْسَى المُلْكُ لِلَّهِ، وَالحَمْدُ لِلَّهِ، لا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ.", 1),
        DhikrItem(4, "أذكار بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ.", 3),
        DhikrItem(5, "التسبيح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", 33),
        DhikrItem(6, "التسبيح", "الحَمْدُ لِلَّهِ.", 33),
        DhikrItem(7, "التسبيح", "اللَّهُ أَكْبَرُ.", 34),
        DhikrItem(8, "الأدعية", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.", 1),
        DhikrItem(9, "الأدعية", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الهُدَى وَالتُّقَى وَالعَفَافَ وَالغِنَى.", 1)
    )

    val fiqhTopics = listOf(
        FiqhTopic(
            1,
            "الطهارة والوضوء",
            "Purification & Wudu",
            "أركان الوضوء وسننه وشروط صحته.",
            "Obligatory acts, sunnah, and conditions of Wudu.",
            detailsAr = listOf(
                "النية: محلها القلب وهي شرط لصحة الوضوء.",
                "فروض الوضوء: غسل الوجه، غسل اليدين إلى المرفقين، مسح الرأس، غسل الرجلين إلى الكعبين.",
                "الترتيب والموالاة بين الأعضاء."
            ),
            detailsEn = listOf(
                "Intention (Niyyah) in the heart.",
                "Pillars: washing the face, arms to elbows, wiping the head, washing feet to ankles.",
                "Maintaining sequence and continuity."
            )
        ),
        FiqhTopic(
            2,
            "الصلاة",
            "Prayer (Salah)",
            "شروط الصلاة وأركانها وواجباتها.",
            "Conditions, pillars, and obligations of Salah.",
            detailsAr = listOf(
                "الشروط: الطهارة، دخول الوقت، ستر العورة، استقبال القبلة، النية.",
                "الأركان: تكبيرة الإحرام، القيام، قراءة الفاتحة، الركوع، الرفع، السجود، الجلوس بين السجدتين، التشهد الأخير والتسليم."
            ),
            detailsEn = listOf(
                "Conditions: purification, prayer time, covering awrah, facing Qiblah, intention.",
                "Pillars: opening Takbir, standing, Al-Fatihah, Ruku, Sujud, final Tashahhud, Salam."
            )
        ),
        FiqhTopic(
            3,
            "الزكاة",
            "Zakat",
            "نصاب الزكاة ومصارفها الشرعية.",
            "Zakat threshold (Nisab) and eligible recipients.",
            detailsAr = listOf(
                "تجب الزكاة عند بلوغ النصاب وحولان الحول الهجري.",
                "مقدار زكاة المال: ربع العشر (2.5%)."
            ),
            detailsEn = listOf(
                "Due when wealth reaches Nisab and completes one lunar year (Hawl).",
                "Standard rate on cash/gold/silver: 2.5%."
            )
        ),
        FiqhTopic(
            4,
            "الصيام",
            "Fasting (Sawm)",
            "أحكام الصيام ومبطلاته ورخص الإفطار.",
            "Rulings of fasting, invalidators, and exemptions.",
            detailsAr = listOf(
                "أركان الصيام: النية قبل الفجر، والإمساك عن المفطرات من طلوع الفجر إلى غروب الشمس.",
                "الرخص: السفر والمرض مع القضاء، والعجز المزمن مع الفدية."
            ),
            detailsEn = listOf(
                "Pillars: intention before Fajr and abstaining from invalidators until sunset.",
                "Exemptions: travel and illness (make up later), chronic inability (Fidyah)."
            )
        )
    )

    val challenges = listOf(
        FeatureCardItem("daily", "تحدي اليوم: أذكار الصباح", "Daily: Morning Adhkar", "أكمل قراءة أذكار الصباح اليوم", "Complete morning adhkar today", "azkar"),
        FeatureCardItem("weekly", "تحدي الأسبوع: حفظ آية يومياً", "Weekly: 1 Ayah / Day", "تحفيظ القرآن بالتكرار الصوتي", "Audio-assisted memorization", "quran")
    )
}
