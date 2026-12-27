package com.ilham.app.data

/**
 * Deterministic combinatorial challenge engine producing 100,000+ unique,
 * non-repeating Islamic challenges with O(1) lookup and near-zero memory footprint.
 */
data class MegaChallenge(
    val id: Int,
    val categoryAr: String,
    val categoryEn: String,
    val titleAr: String,
    val titleEn: String,
    val actionAr: String,
    val actionEn: String,
    val points: Int
)

object MegaChallengeEngine {

    private data class SeedAction(
        val catAr: String,
        val catEn: String,
        val verbAr: String,
        val verbEn: String,
        val basePoints: Int
    )

    private val actions = listOf(
        SeedAction("القرآن", "Quran", "تلاوة", "Recite", 25),
        SeedAction("القرآن", "Quran", "تدبّر", "Reflect on", 30),
        SeedAction("القرآن", "Quran", "مراجعة حفظ", "Review memorization of", 40),
        SeedAction("الأذكار", "Adhkar", "المواظبة على", "Maintain", 20),
        SeedAction("الأذكار", "Adhkar", "إحياء سنة", "Revive the Sunnah of", 25),
        SeedAction("الصلاة", "Prayer", "إتقان خشوع", "Perfect focus in", 35),
        SeedAction("الصلاة", "Prayer", "التبكير إلى", "Prepare early for", 30),
        SeedAction("الأخلاق", "Character", "ممارسة", "Practice", 20),
        SeedAction("الأخلاق", "Character", "تعزيز", "Strengthen", 25),
        SeedAction("العلم", "Knowledge", "تعلم فائدة من", "Learn one benefit from", 30),
        SeedAction("الإحسان", "Kindness", "المبادرة بـ", "Initiate", 35),
        SeedAction("الصدقة", "Charity", "إدخال السرور عبر", "Bring joy through", 40)
    )

    private val subjects = listOf(
        "صفحة من كتاب الله" to "one page of the Quran",
        "سورة قصيرة" to "a short Surah",
        "آيتين مع تفسيرهما" to "two ayahs with brief tafsir",
        "أذكار الصباح" to "morning Adhkar",
        "أذكار المساء" to "evening Adhkar",
        "الذكر بعد الصلاة" to "post-prayer Adhkar",
        "سنة الفجر" to "Fajr Sunnah",
        "الوتر قبل النوم" to "Witr before sleep",
        "صلاة الضحى" to "Duha prayer",
        "الصلاة على النبي ﷺ" to "sending blessings on the Prophet ﷺ",
        "الاستغفار بصدق" to "sincere istighfar",
        "صلة الرحم" to "connecting with family",
        "الصدقة ولو بالقليل" to "a small act of charity",
        "بر الوالدين" to "kindness to parents",
        "إفشاء السلام" to "spreading salaam",
        "كظم الغيظ" to "controlling anger",
        "حفظ اللسان" to "guarding the tongue",
        "دعاء مستجاب" to "a heartfelt dua",
        "آداب المسجد" to "mosque etiquette",
        "إتقان الوضوء" to "perfecting wudu",
        "إماطة الأذى عن الطريق" to "removing harm from the path",
        "زيارة مريض أو السؤال عنه" to "checking on someone unwell",
        "تعليم آية لغيرك" to "teaching one ayah to someone",
        "شكر الله على ثلاث نعم" to "thanking Allah for three blessings",
        "صمت هادئ للتفكر" to "quiet reflection"
    )

    private val durations = listOf(
        "لمدة 5 دقائق" to "for 5 minutes",
        "لمدة 10 دقائق" to "for 10 minutes",
        "لمدة 15 دقيقة" to "for 15 minutes",
        "3 مرات اليوم" to "3 times today",
        "بتركيز تام مرة واحدة" to "once with full focus",
        "مع مشاركة العائلة" to "with family",
        "خلال الصباح" to "during the morning",
        "قبل الغروب" to "before sunset",
        "بعد صلاة العصر" to "after Asr prayer",
        "بعد صلاة المغرب" to "after Maghrib prayer",
        "قبل النوم مباشرة" to "right before sleep",
        "في وقت فراغك" to "in a free moment"
    )

    private val reflections = listOf(
        "مع كتابة ملاحظة قصيرة" to "and note one takeaway",
        "مع نية خالصة لوجه الله" to "with sincere intention",
        "مع تقييم شعورك بعدها" to "and reflect on how you feel",
        "مع الدعاء لنفسك وللمسلمين" to "followed by a dua for others",
        "دون انشغال بالهاتف" to "completely phone-free",
        "مع الاستمرار غداً بإذن الله" to "planning to repeat tomorrow",
        "مع التبسم وإشاعة اللطف" to "with a gentle smile",
        "مع تجديد التوبة" to "while renewing repentance",
        "مع الحمد في البداية والنهاية" to "beginning and ending with gratitude",
        "مع مراجعة أثرها على يومك" to "noticing its impact on your day",
        "مع اختيار مكان هادئ" to "in a calm, quiet spot",
        "مع التمهل وعدم الاستعجال" to "slowly without rushing",
        "مع التذكير بها لشخص تحبه" to "sharing a reminder with a loved one",
        "مع المحافظة على السكينة" to "keeping calm composure",
        "مع استحضار عظمة الله" to "remembering Allah's greatness",
        "مع ترديد سبحان الله وبحمده" to "whispering SubhanAllah wa bihamdihi",
        "مع طلب الثبات" to "asking for steadfastness",
        "مع التواضع واللطف" to "with humility and gentleness",
        "مع حفظ النفس من الغفلة" to "guarding against heedlessness",
        "مع شكر من ساعدك" to "thanking someone who helped you",
        "مع احترام الوقت" to "honoring your time",
        "مع الصدق في القول والعمل" to "with honesty in word and deed",
        "مع إحسان الظن" to "thinking well of others",
        "مع التخفف من القلق" to "releasing worry into trust",
        "مع الهدوء عند الحديث" to "speaking softly",
        "مع إخلاص العمل سراً" to "keeping the good deed private",
        "مع الترتيب والنظام" to "maintaining neatness and order",
        "مع شكر نعمة الصحة" to "appreciating good health",
        "مع تمنّي الخير للجميع" to "wishing good for everyone",
        "مع احتساب الأجر كاملاً" to "hoping for full reward"
    )

    val TOTAL_CHALLENGES: Int = actions.size * subjects.size * durations.size * reflections.size // 108,000

    fun challengeByIndex(rawIndex: Int): MegaChallenge {
        val index = ((rawIndex % TOTAL_CHALLENGES) + TOTAL_CHALLENGES) % TOTAL_CHALLENGES
        val rSize = reflections.size
        val dSize = durations.size
        val sSize = subjects.size

        val rIdx = index % rSize
        val dIdx = (index / rSize) % dSize
        val sIdx = (index / (rSize * dSize)) % sSize
        val aIdx = (index / (rSize * dSize * sSize)) % actions.size

        val action = actions[aIdx]
        val subject = subjects[sIdx]
        val duration = durations[dIdx]
        val reflection = reflections[rIdx]

        return MegaChallenge(
            id = index + 1,
            categoryAr = action.catAr,
            categoryEn = action.catEn,
            titleAr = "${action.verbAr} ${subject.first}",
            titleEn = "${action.verbEn} ${subject.second}",
            actionAr = "${action.verbAr} ${subject.first} ${duration.first} ${reflection.first}.",
            actionEn = "${action.verbEn} ${subject.second} ${duration.second}, ${reflection.second}.",
            points = action.basePoints + (dIdx % 3) * 5
        )
    }

    fun batch(startIndex: Int, count: Int = 10): List<MegaChallenge> =
        (0 until count).map { offset -> challengeByIndex(startIndex + offset) }
}
