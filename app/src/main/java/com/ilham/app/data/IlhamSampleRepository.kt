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

data class DailyAyahItem(
    val surahNameAr: String,
    val ayahNumber: Int,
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

data class NameOfAllah(
    val number: Int,
    val nameAr: String,
    val meaningEn: String
)

object IlhamSampleRepository {
    val dailyAyahs = listOf(
        DailyAyahItem("البقرة", 286, "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا"),
        DailyAyahItem("الشرح", 5, "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا"),
        DailyAyahItem("الرعد", 28, "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ"),
        DailyAyahItem("الطلاق", 3, "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ"),
        DailyAyahItem("إبراهيم", 7, "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ"),
        DailyAyahItem("الزمر", 53, "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا"),
        DailyAyahItem("البقرة", 152, "فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ")
    )

    // Strictly authentic Hadith only (Sahih al-Bukhari & Sahih Muslim, Arabic text).
    val authenticHadiths = listOf(
        AuthenticHadithSample(1, "صحيح البخاري", "بدء الوحي", "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى."),
        AuthenticHadithSample(2, "صحيح مسلم", "الإيمان", "لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ."),
        AuthenticHadithSample(3, "صحيح البخاري", "الإيمان", "المُسْلِمُ مَنْ سَلِمَ المُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ."),
        AuthenticHadithSample(4, "صحيح مسلم", "الطهارة", "الطُّهُورُ شَطْرُ الإِيمَانِ، وَالحَمْدُ لِلَّهِ تَمْلأُ المِيزَانَ."),
        AuthenticHadithSample(5, "صحيح البخاري", "فضائل القرآن", "خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ."),
        AuthenticHadithSample(6, "صحيح مسلم", "البر والصلة", "الدِّينُ النَّصِيحَةُ."),
        AuthenticHadithSample(7, "صحيح البخاري", "الأدب", "لَا تَغْضَبْ."),
        AuthenticHadithSample(8, "صحيح مسلم", "الزهد والرقائق", "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ."),
        AuthenticHadithSample(9, "صحيح البخاري", "الدعوات", "كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ."),
        AuthenticHadithSample(10, "صحيح مسلم", "الذكر والدعاء", "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الجَنَّةِ.")
    )

    val adhkar = listOf(
        DhikrItem(1, "أذكار الصباح", "أَصْبَحْنَا وَأَصْبَحَ المُلْكُ لِلَّهِ، وَالحَمْدُ لِلَّهِ، لا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ.", 1),
        DhikrItem(2, "أذكار الصباح", "بِسْمِ اللَّهِ الَّذِي لا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الأَرْضِ وَلا فِي السَّمَاءِ وَهُوَ السَّمِيعُ العَلِيمُ.", 3),
        DhikrItem(3, "أذكار المساء", "أَمْسَيْنَا وَأَمْسَى المُلْكُ لِلَّهِ، وَالحَمْدُ لِلَّهِ، لا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لا شَرِيكَ لَهُ.", 1),
        DhikrItem(4, "أذكار بعد الصلاة", "أَسْتَغْفِرُ اللَّهَ.", 3),
        DhikrItem(5, "أذكار النوم", "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.", 1),
        DhikrItem(6, "التسبيح", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", 33),
        DhikrItem(7, "التسبيح", "الحَمْدُ لِلَّهِ.", 33),
        DhikrItem(8, "التسبيح", "اللَّهُ أَكْبَرُ.", 34),
        DhikrItem(9, "الأدعية", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.", 1),
        DhikrItem(10, "الأدعية", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الهُدَى وَالتُّقَى وَالعَفَافَ وَالغِنَى.", 1)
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

    val namesOfAllah: List<NameOfAllah> = listOf(
        NameOfAllah(1, "الرَّحْمَنُ", "The Most Merciful"),
        NameOfAllah(2, "الرَّحِيمُ", "The Bestower of Mercy"),
        NameOfAllah(3, "المَلِكُ", "The King"),
        NameOfAllah(4, "القُدُّوسُ", "The Pure One"),
        NameOfAllah(5, "السَّلَامُ", "The Source of Peace"),
        NameOfAllah(6, "المُؤْمِنُ", "The Giver of Security"),
        NameOfAllah(7, "المُهَيْمِنُ", "The Guardian"),
        NameOfAllah(8, "العَزِيزُ", "The Almighty"),
        NameOfAllah(9, "الجَبَّارُ", "The Compeller"),
        NameOfAllah(10, "المُتَكَبِّرُ", "The Supreme"),
        NameOfAllah(11, "الخَالِقُ", "The Creator"),
        NameOfAllah(12, "البَارِئُ", "The Originator"),
        NameOfAllah(13, "المُصَوِّرُ", "The Fashioner"),
        NameOfAllah(14, "الغَفَّارُ", "The All-Forgiving"),
        NameOfAllah(15, "القَهَّارُ", "The Subduer"),
        NameOfAllah(16, "الوَهَّابُ", "The Bestower"),
        NameOfAllah(17, "الرَّزَّاقُ", "The Provider"),
        NameOfAllah(18, "الفَتَّاحُ", "The Opener"),
        NameOfAllah(19, "العَلِيمُ", "The All-Knowing"),
        NameOfAllah(20, "القَابِضُ", "The Withholder"),
        NameOfAllah(21, "البَاسِطُ", "The Extender"),
        NameOfAllah(22, "الخَافِضُ", "The Abaser"),
        NameOfAllah(23, "الرَّافِعُ", "The Exalter"),
        NameOfAllah(24, "المُعِزُّ", "The Honorer"),
        NameOfAllah(25, "المُذِلُّ", "The Humiliator"),
        NameOfAllah(26, "السَّمِيعُ", "The All-Hearing"),
        NameOfAllah(27, "البَصِيرُ", "The All-Seeing"),
        NameOfAllah(28, "الحَكَمُ", "The Judge"),
        NameOfAllah(29, "العَدْلُ", "The Utterly Just"),
        NameOfAllah(30, "اللَّطِيفُ", "The Subtle"),
        NameOfAllah(31, "الخَبِيرُ", "The All-Aware"),
        NameOfAllah(32, "الحَلِيمُ", "The Forbearing"),
        NameOfAllah(33, "العَظِيمُ", "The Magnificent"),
        NameOfAllah(34, "الغَفُورُ", "The Forgiving"),
        NameOfAllah(35, "الشَّكُورُ", "The Appreciative"),
        NameOfAllah(36, "العَلِيُّ", "The Most High"),
        NameOfAllah(37, "الكَبِيرُ", "The Most Great"),
        NameOfAllah(38, "الحَفِيظُ", "The Preserver"),
        NameOfAllah(39, "المُقِيتُ", "The Sustainer"),
        NameOfAllah(40, "الحَسِيبُ", "The Reckoner"),
        NameOfAllah(41, "الجَلِيلُ", "The Majestic"),
        NameOfAllah(42, "الكَرِيمُ", "The Generous"),
        NameOfAllah(43, "الرَّقِيبُ", "The Watchful"),
        NameOfAllah(44, "المُجِيبُ", "The Responsive"),
        NameOfAllah(45, "الوَاسِعُ", "The All-Encompassing"),
        NameOfAllah(46, "الحَكِيمُ", "The All-Wise"),
        NameOfAllah(47, "الوَدُودُ", "The Loving"),
        NameOfAllah(48, "المَجِيدُ", "The Glorious"),
        NameOfAllah(49, "البَاعِثُ", "The Resurrector"),
        NameOfAllah(50, "الشَّهِيدُ", "The Witness"),
        NameOfAllah(51, "الحَقُّ", "The Truth"),
        NameOfAllah(52, "الوَكِيلُ", "The Trustee"),
        NameOfAllah(53, "القَوِيُّ", "The All-Strong"),
        NameOfAllah(54, "المَتِينُ", "The Firm"),
        NameOfAllah(55, "الوَلِيُّ", "The Protecting Friend"),
        NameOfAllah(56, "الحَمِيدُ", "The Praiseworthy"),
        NameOfAllah(57, "المُحْصِي", "The Accounter"),
        NameOfAllah(58, "المُبْدِئُ", "The Originator"),
        NameOfAllah(59, "المُعِيدُ", "The Restorer"),
        NameOfAllah(60, "المُحْيِي", "The Giver of Life"),
        NameOfAllah(61, "المُمِيتُ", "The Taker of Life"),
        NameOfAllah(62, "الحَيُّ", "The Ever-Living"),
        NameOfAllah(63, "القَيُّومُ", "The Self-Subsisting"),
        NameOfAllah(64, "الوَاجِدُ", "The Finder"),
        NameOfAllah(65, "المَاجِدُ", "The Illustrious"),
        NameOfAllah(66, "الوَاحِدُ", "The One"),
        NameOfAllah(67, "الأَحَدُ", "The Unique"),
        NameOfAllah(68, "الصَّمَدُ", "The Eternal Refuge"),
        NameOfAllah(69, "القَادِرُ", "The Capable"),
        NameOfAllah(70, "المُقْتَدِرُ", "The Omnipotent"),
        NameOfAllah(71, "المُقَدِّمُ", "The Expediter"),
        NameOfAllah(72, "المُؤَخِّرُ", "The Delayer"),
        NameOfAllah(73, "الأَوَّلُ", "The First"),
        NameOfAllah(74, "الآخِرُ", "The Last"),
        NameOfAllah(75, "الظَّاهِرُ", "The Manifest"),
        NameOfAllah(76, "البَاطِنُ", "The Hidden"),
        NameOfAllah(77, "الوَالِي", "The Governor"),
        NameOfAllah(78, "المُتَعَالِي", "The Self Exalted"),
        NameOfAllah(79, "البَرُّ", "The Source of Goodness"),
        NameOfAllah(80, "التَّوَّابُ", "The Acceptor of Repentance"),
        NameOfAllah(81, "المُنْتَقِمُ", "The Avenger"),
        NameOfAllah(82, "العَفُوُّ", "The Pardoner"),
        NameOfAllah(83, "الرَّؤُوفُ", "The Most Kind"),
        NameOfAllah(84, "مَالِكُ المُلْكِ", "Master of the Kingdom"),
        NameOfAllah(85, "ذُو الجَلَالِ وَالإِكْرَامِ", "Lord of Majesty and Honor"),
        NameOfAllah(86, "المُقْسِطُ", "The Equitable"),
        NameOfAllah(87, "الجَامِعُ", "The Gatherer"),
        NameOfAllah(88, "الغَنِيُّ", "The Self-Sufficient"),
        NameOfAllah(89, "المُغْنِي", "The Enricher"),
        NameOfAllah(90, "المَانِعُ", "The Preventer"),
        NameOfAllah(91, "الضَّارُّ", "The Distresser"),
        NameOfAllah(92, "النَّافِعُ", "The Benefactor"),
        NameOfAllah(93, "النُّورُ", "The Light"),
        NameOfAllah(94, "الهَادِي", "The Guide"),
        NameOfAllah(95, "البَدِيعُ", "The Incomparable"),
        NameOfAllah(96, "البَاقِي", "The Everlasting"),
        NameOfAllah(97, "الوَارِثُ", "The Inheritor"),
        NameOfAllah(98, "الرَّشِيدُ", "The Guide to the Right Path"),
        NameOfAllah(99, "الصَّبُورُ", "The Patient")
    )

    val challenges = listOf(
        FeatureCardItem("daily", "تحدي اليوم: أذكار الصباح", "Daily: Morning Adhkar", "أكمل قراءة أذكار الصباح اليوم", "Complete morning adhkar today", "azkar"),
        FeatureCardItem("weekly", "تحدي الأسبوع: حفظ آية يومياً", "Weekly: 1 Ayah / Day", "تحفيظ القرآن بالتكرار الصوتي", "Audio-assisted memorization", "quran")
    )
}
