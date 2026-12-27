package com.ilham.app.data

import android.icu.util.Calendar as IcuCalendar
import android.icu.util.IslamicCalendar
import java.util.Calendar

enum class AgeGroup(val id: String, val labelAr: String, val labelEn: String) {
    CHILD("child", "طفل", "Child"),
    YOUTH("youth", "شاب", "Youth"),
    ADULT("adult", "بالغ", "Adult"),
    SENIOR("senior", "كبير سن", "Senior");

    companion object {
        fun fromId(id: String): AgeGroup = entries.firstOrNull { it.id == id } ?: ADULT
    }
}

enum class ChallengeCategory(val labelAr: String, val labelEn: String) {
    QURAN_MEMO("حفظ القرآن", "Memorization"),
    QURAN_READ("تلاوة وتدبّر", "Reading"),
    ADHKAR("أذكار وتسبيح", "Adhkar"),
    CHARITY("صدقة وخير", "Charity"),
    FASTING("صيام تطوعي", "Fasting"),
    PRAYER("صلاة وسنن", "Prayer"),
    CHARACTER("بر وأخلاق", "Character"),
    KNOWLEDGE("علم وحديث صحيح", "Knowledge")
}

enum class ChallengeDifficulty(val level: Int, val labelAr: String, val labelEn: String) {
    EASY(1, "سهل", "Easy"),
    MEDIUM(2, "متوسط", "Medium"),
    HARD(3, "متقدم", "Advanced")
}

data class SmartChallenge(
    val id: String,
    val category: ChallengeCategory,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val durationDays: Int,
    val difficulty: ChallengeDifficulty,
    val allowedAges: Set<AgeGroup>,
    val requiresIncome: Boolean = false,
    val isVoluntaryFasting: Boolean = false,
    val fridayBoost: Boolean = false,
    val ramadanBoost: Boolean = false,
    val eidBoost: Boolean = false,
    val morningBoost: Boolean = false,
    val eveningBoost: Boolean = false,
    val evidenceRef: String = ""
)

data class ActiveChallengeProgress(
    val challengeId: String,
    val titleAr: String,
    val titleEn: String,
    val categoryNameAr: String,
    val durationDays: Int,
    val completedDays: Int,
    val lastLoggedDate: String
)

data class HijriRuleContext(
    val hijriMonth: Int, // 1..12
    val hijriDay: Int,   // 1..30
    val isRamadan: Boolean,
    val isForbiddenFastingDay: Boolean,
    val isFriday: Boolean,
    val isMondayOrThursdayTomorrow: Boolean,
    val isWhiteDays: Boolean,
    val isMorning: Boolean,
    val statusNoteAr: String,
    val statusNoteEn: String
)

object SmartChallengeEngine {
    const val TARGET_BANK_SIZE = 2000

    private val allAges = setOf(AgeGroup.CHILD, AgeGroup.YOUTH, AgeGroup.ADULT, AgeGroup.SENIOR)
    private val nonChildAges = setOf(AgeGroup.YOUTH, AgeGroup.ADULT, AgeGroup.SENIOR)
    private val fastingAges = setOf(AgeGroup.YOUTH, AgeGroup.ADULT)

    val challengeBank: List<SmartChallenge> by lazy { buildChallengeBank() }

    fun getRuleContext(nowMillis: Long = System.currentTimeMillis()): HijriRuleContext {
        val hijri = IslamicCalendar().apply { timeInMillis = nowMillis }
        val hMonth = hijri.get(IcuCalendar.MONTH) + 1 // ICU month is 0-based
        val hDay = hijri.get(IcuCalendar.DAY_OF_MONTH)

        val tomorrowHijri = IslamicCalendar().apply { timeInMillis = nowMillis + 86_400_000L }
        val tMonth = tomorrowHijri.get(IcuCalendar.MONTH) + 1
        val tDay = tomorrowHijri.get(IcuCalendar.DAY_OF_MONTH)

        val greg = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = greg.get(Calendar.DAY_OF_WEEK)
        val hour = greg.get(Calendar.HOUR_OF_DAY)

        val isRamadan = hMonth == 9
        val isEidAlFitr = hMonth == 10 && hDay == 1
        val isEidOrTashreeq = hMonth == 12 && hDay in 10..13
        val isTomorrowEid = (tMonth == 10 && tDay == 1) || (tMonth == 12 && tDay in 10..13)
        val isForbiddenFasting = isEidAlFitr || isEidOrTashreeq || isTomorrowEid
        val isFriday = dayOfWeek == Calendar.FRIDAY
        val isMondayOrThursdayTomorrow =
            dayOfWeek == Calendar.SUNDAY || dayOfWeek == Calendar.WEDNESDAY
        val isWhiteDays = hDay in 12..15

        val noteAr = when {
            isEidAlFitr -> "اليوم عيد الفطر: تم منع تحديات الصيام تلقائياً وتفعيل تحديات التكبير وصلة الرحم."
            isEidOrTashreeq -> "أيام عيد الأضحى والتشريق: تم منع الصيام تلقائياً وتفعيل تحديات الذكر وصلة الرحم."
            isRamadan -> "شهر رمضان المبارك: تم إيقاف تحديات صيام التطوع تلقائياً وتفعيل تحديات القرآن والقيام والصدقة."
            isFriday -> "اليوم الجمعة: أولوية سورة الكهف والصلاة على النبي ﷺ والدعاء."
            isWhiteDays -> "قرب الأيام البيض (13–15 هـ): تم تفعيل اقتراحات الصيام والذكر المناسبة."
            else -> "التقويم الهجري نشط: جميع التحديات تخضع تلقائياً للوقت والعمر."
        }
        val noteEn = when {
            isEidAlFitr -> "Eid al-Fitr: fasting challenges are blocked; Takbir & kinship are prioritized."
            isEidOrTashreeq -> "Eid al-Adha / Tashreeq: fasting challenges are blocked; Dhikr & kinship are prioritized."
            isRamadan -> "Ramadan: voluntary fasting is disabled; Quran, Qiyam & charity are prioritized."
            isFriday -> "Friday: Surah Al-Kahf, Salawat & Dua are prioritized."
            isWhiteDays -> "White Days (13–15 Hijri): suitable fasting & dhikr challenges enabled."
            else -> "Hijri rules active: challenges automatically adapt to time & age."
        }

        return HijriRuleContext(
            hijriMonth = hMonth,
            hijriDay = hDay,
            isRamadan = isRamadan,
            isForbiddenFastingDay = isForbiddenFasting,
            isFriday = isFriday,
            isMondayOrThursdayTomorrow = isMondayOrThursdayTomorrow,
            isWhiteDays = isWhiteDays,
            isMorning = hour in 4..12,
            statusNoteAr = noteAr,
            statusNoteEn = noteEn
        )
    }

    private fun buildChallengeBank(): List<SmartChallenge> {
        val list = ArrayList<SmartChallenge>(TARGET_BANK_SIZE)
        var counter = 1
        fun nextId(prefix: String) = "${prefix}_${counter++}"

        // 1. Quran Memorization across all 114 Surahs (respecting actual ayah counts!)
        val memoCounts = listOf(1, 2, 3, 5, 10)
        val memoDurations = listOf(1, 3, 7)
        for (surah in QuranCatalog.allSurahs) {
            for (count in memoCounts) {
                if (count > surah.ayahCount) continue
                val dur = memoDurations[(surah.number + count) % memoDurations.size]
                val diff = when {
                    count <= 2 -> ChallengeDifficulty.EASY
                    count <= 5 -> ChallengeDifficulty.MEDIUM
                    else -> ChallengeDifficulty.HARD
                }
                val ages = if (count >= 10) nonChildAges else allAges
                list.add(
                    SmartChallenge(
                        id = nextId("qm"),
                        category = ChallengeCategory.QURAN_MEMO,
                        titleAr = "احفظ $count آيات من سورة ${surah.nameArabic}",
                        titleEn = "Memorize $count ayah(s) of Surah ${surah.nameEnglish}",
                        descriptionAr = "قسّم الحفظ خلال $dur أيام واستخدم وضع «تسميع» للتثبيت.",
                        descriptionEn = "Split across $dur day(s) and verify with Tasmee mode.",
                        durationDays = dur,
                        difficulty = diff,
                        allowedAges = ages,
                        ramadanBoost = true,
                        evidenceRef = "صحيح البخاري: خيركم من تعلم القرآن وعلمه"
                    )
                )
            }
        }

        // 2. Quran Reading & Reflection across all 114 Surahs
        val readModes = listOf(
            Triple("تلاوة سورة", "Read Surah", 1),
            Triple("استماع وتدبّر سورة", "Listen & reflect on Surah", 1),
            Triple("تلاوة يومية لسورة", "Daily reading of Surah", 3),
            Triple("مراجعة محفوظك من سورة", "Revise Surah", 7)
        )
        for (surah in QuranCatalog.allSurahs) {
            for ((labelAr, labelEn, dur) in readModes) {
                val isKahf = surah.number == 18
                val isMulk = surah.number == 67
                list.add(
                    SmartChallenge(
                        id = nextId("qr"),
                        category = ChallengeCategory.QURAN_READ,
                        titleAr = "$labelAr ${surah.nameArabic}",
                        titleEn = "$labelEn ${surah.nameEnglish}",
                        descriptionAr = if (dur == 1) "اقرأ السورة بخشوع وتدبّر معانيها اليوم." else "واظب على السورة لمدة $dur أيام متتالية.",
                        descriptionEn = if (dur == 1) "Read attentively today." else "Keep consistent for $dur days.",
                        durationDays = dur,
                        difficulty = if (surah.ayahCount <= 40) ChallengeDifficulty.EASY else ChallengeDifficulty.MEDIUM,
                        allowedAges = allAges,
                        fridayBoost = isKahf,
                        eveningBoost = isMulk,
                        ramadanBoost = true,
                        evidenceRef = "سورة ص: كتاب أنزلناه إليك مبارك ليدبروا آياته"
                    )
                )
            }
        }

        // 3. Adhkar & Tasbih (authentic vetted phrases x counts x durations)
        val dhikrPhrases = listOf(
            "سبحان الله وبحمده" to "SubhanAllah wa bihamdihi",
            "الحمد لله" to "Alhamdulillah",
            "الله أكبر" to "Allahu Akbar",
            "أستغفر الله وأتوب إليه" to "Astaghfirullah wa atubu ilayh",
            "لا حول ولا قوة إلا بالله" to "La hawla wa la quwwata illa billah",
            "لا إله إلا الله وحده لا شريك له" to "La ilaha illallah wahdahu la sharika lah",
            "اللهم صلّ وسلّم على نبينا محمد" to "Salawat upon Prophet Muhammad (peace be upon him)",
            "سبحان الله والحمد لله ولا إله إلا الله والله أكبر" to "Al-Baqiyat al-Salihat",
            "يا حي يا قيوم برحمتك أستغيث" to "Ya Hayyu Ya Qayyum",
            "رب اغفر لي ولوالدي" to "Rabbi ighfir li wa liwalidayya"
        )
        val dhikrCounts = listOf(33, 50, 70, 100)
        val dhikrDurations = listOf(1, 3, 5, 7)
        for ((ar, en) in dhikrPhrases) {
            for (cnt in dhikrCounts) {
                for (dur in dhikrDurations) {
                    val isSalawat = ar.contains("صلّ")
                    list.add(
                        SmartChallenge(
                            id = nextId("az"),
                            category = ChallengeCategory.ADHKAR,
                            titleAr = "قل «$ar» $cnt مرة",
                            titleEn = "Say '$en' $cnt times",
                            descriptionAr = if (dur == 1) "أكملها اليوم باستخدام المسبحة الحرة." else "حافظ على هذا الذكر يومياً لمدة $dur أيام.",
                            descriptionEn = if (dur == 1) "Complete today with the free Tasbih." else "Repeat daily for $dur days.",
                            durationDays = dur,
                            difficulty = when {
                                cnt <= 33 && dur <= 3 -> ChallengeDifficulty.EASY
                                cnt <= 70 -> ChallengeDifficulty.MEDIUM
                                else -> ChallengeDifficulty.HARD
                            },
                            allowedAges = allAges,
                            fridayBoost = isSalawat,
                            eidBoost = ar.contains("الله أكبر"),
                            morningBoost = true,
                            eveningBoost = true,
                            evidenceRef = "صحيح مسلم: لا يزال لسانك رطباً من ذكر الله"
                        )
                    )
                }
            }
        }

        // 4. Charity & Good Deeds (strictly age & income gated!)
        val financialCharity = listOf(
            Triple("حصالة الصدقة اليومية (مبلغ بسيط)", "Daily charity jar (small amount)", 30),
            Triple("ضع مبلغاً يومياً في حصالة وتصدق به للمسجد", "Save daily for mosque charity", 30),
            Triple("صدقة مالية خفية لأسرة محتاجة", "Hidden charity to a needy family", 1),
            Triple("ساهم في توفير ماء شرب", "Provide drinking water as charity", 1),
            Triple("إطعام صائم أو وجبة لمحتاج", "Feed a fasting person or someone in need", 1),
            Triple("اشترِ مصحفاً أو ساهم في وقف خيري", "Donate a Mushaf or support Waqf", 7),
            Triple("تصدّق بمبلغ بسيط لمدة أسبوع", "Give a small charity for 7 days", 7)
        )
        for ((ar, en, dur) in financialCharity) {
            list.add(
                SmartChallenge(
                    id = nextId("ch"),
                    category = ChallengeCategory.CHARITY,
                    titleAr = ar,
                    titleEn = en,
                    descriptionAr = "المدة: $dur ${if (dur == 1) "يوم" else "يوماً"} — النية الخالصة تضاعف الأجر.",
                    descriptionEn = "Duration: $dur day(s) — sincerity multiplies the reward.",
                    durationDays = dur,
                    difficulty = if (dur >= 14) ChallengeDifficulty.HARD else ChallengeDifficulty.MEDIUM,
                    allowedAges = nonChildAges,
                    requiresIncome = true,
                    ramadanBoost = true,
                    evidenceRef = "صحيح مسلم: ما نقصت صدقة من مال"
                )
            )
        }
        val nonFinancialCharity = listOf(
            "تبسّم في وجه 5 أشخاص اليوم" to "Smile at 5 people today",
            "أمِط أذى عن الطريق" to "Remove something harmful from the path",
            "اسقِ نبتة أو طيراً أو حيواناً" to "Water a plant or give water to an animal",
            "علّم شخصاً آية أو ذكراً مفيداً" to "Teach someone an ayah or beneficial dhikr",
            "ساعد في ترتيب البيت دون أن يُطلب منك" to "Help organize the home proactively",
            "أفشِ السلام على من تعرف ومن لا تعرف" to "Spread Salam warmly"
        )
        for ((ar, en) in nonFinancialCharity) {
            for (dur in listOf(1, 3, 7)) {
                list.add(
                    SmartChallenge(
                        id = nextId("nf"),
                        category = ChallengeCategory.CHARITY,
                        titleAr = ar,
                        titleEn = en,
                        descriptionAr = if (dur == 1) "صدقة بغير مال يمكنك فعلها اليوم." else "كرّر هذا العمل الطيب لمدة $dur أيام.",
                        descriptionEn = if (dur == 1) "Non-financial charity for today." else "Repeat for $dur days.",
                        durationDays = dur,
                        difficulty = ChallengeDifficulty.EASY,
                        allowedAges = allAges,
                        requiresIncome = false,
                        evidenceRef = "صحيح مسلم: كل معروف صدقة"
                    )
                )
            }
        }

        // 5. Voluntary Fasting (STRICTLY blocked during Ramadan, Eid, Tashreeq & unsuitable ages)
        val fastingTemplates = listOf(
            "صيام يوم الاثنين القادم (تطوّع)" to "Fast next Monday (voluntary)",
            "صيام يوم الخميس القادم (تطوّع)" to "Fast next Thursday (voluntary)",
            "صيام يوم من الأيام البيض (13–15 هـ)" to "Fast one of the White Days (13–15 Hijri)",
            "صيام يوم تطوّع بنية القربة إلى الله" to "Voluntary day of fasting",
            "صيام الاثنين والخميس هذا الأسبوع" to "Fast Monday & Thursday this week"
        )
        for ((ar, en) in fastingTemplates) {
            list.add(
                SmartChallenge(
                    id = nextId("fs"),
                    category = ChallengeCategory.FASTING,
                    titleAr = ar,
                    titleEn = en,
                    descriptionAr = "يُقترح فقط خارج رمضان والأعياد وأيام التشريق.",
                    descriptionEn = "Suggested only outside Ramadan, Eid & Tashreeq days.",
                    durationDays = if (ar.contains("الاثنين والخميس")) 7 else 1,
                    difficulty = ChallengeDifficulty.MEDIUM,
                    allowedAges = fastingAges,
                    isVoluntaryFasting = true,
                    evidenceRef = "صحيح مسلم: تُعرض الأعمال يوم الاثنين والخميس"
                )
            )
        }

        // 6. Prayer & Sunnah
        val prayerTemplates = listOf(
            "صلِّ ركعتي الضحى" to "Pray 2 rak'at of Duha",
            "حافظ على صلاة الوتر قبل النوم" to "Pray Witr before sleeping",
            "بكّر إلى الصلاة وانتظر الأذان" to "Prepare early before Adhan",
            "حافظ على السنن الرواتب اليوم" to "Keep the Sunnah Rawatib prayers",
            "صلِّ الفجر في وقتها جماعة أو بخشوع" to "Pray Fajr on time with focus",
            "اقرأ أذكار ما بعد كل صلاة مفروضة" to "Recite post-prayer Adhkar after each salah",
            "أطل السجود وادعُ بخير الدنيا والآخرة" to "Lengthen Sujud with heartfelt Dua"
        )
        for ((ar, en) in prayerTemplates) {
            for (dur in listOf(1, 3, 5, 7)) {
                list.add(
                    SmartChallenge(
                        id = nextId("pr"),
                        category = ChallengeCategory.PRAYER,
                        titleAr = ar,
                        titleEn = en,
                        descriptionAr = if (dur == 1) "تحدٍ يومي لتقوية صلتك بالله." else "واظب على هذه السنة لمدة $dur أيام.",
                        descriptionEn = if (dur == 1) "Daily habit to strengthen Salah." else "Keep for $dur days.",
                        durationDays = dur,
                        difficulty = if (dur <= 3) ChallengeDifficulty.EASY else ChallengeDifficulty.MEDIUM,
                        allowedAges = allAges,
                        morningBoost = ar.contains("الضحى") || ar.contains("الفجر"),
                        eveningBoost = ar.contains("الوتر"),
                        ramadanBoost = true,
                        evidenceRef = "صحيح البخاري: أحب الأعمال إلى الله أدومها وإن قل"
                    )
                )
            }
        }

        // 7. Character, Birr al-Walidayn & Kinship
        val characterTemplates = listOf(
            "تواصل مع أحد والديك وأدخِل السرور عليهما" to "Call or delight your parents",
            "تواصل مع قريب لم تتحدث معه منذ مدة" to "Reconnect with a relative",
            "امسك لسانك عن الغضب والجدال اليوم" to "Avoid anger and arguments today",
            "سامِح شخصاً أخطأ في حقك وادعُ له" to "Forgive someone and pray for them",
            "زُر مريضاً أو اطمئن عليه برسالة" to "Check on someone who is ill",
            "قل كلمة طيبة تشجّع بها غيرك" to "Say an encouraging kind word"
        )
        for ((ar, en) in characterTemplates) {
            for (dur in listOf(1, 3, 7)) {
                list.add(
                    SmartChallenge(
                        id = nextId("cr"),
                        category = ChallengeCategory.CHARACTER,
                        titleAr = ar,
                        titleEn = en,
                        descriptionAr = "المدة: $dur ${if (dur == 1) "يوم" else "أيام"} — حسن الخلق يثقل الميزان.",
                        descriptionEn = "Duration: $dur day(s) — good character weighs heavy.",
                        durationDays = dur,
                        difficulty = ChallengeDifficulty.EASY,
                        allowedAges = allAges,
                        eidBoost = ar.contains("قريب") || ar.contains("والديك"),
                        evidenceRef = "صحيح البخاري: لا تغضب"
                    )
                )
            }
        }

        // 8. Authentic Hadith & Fiqh Knowledge
        for (hadith in IlhamSampleRepository.authenticHadiths) {
            for (dur in listOf(1, 2, 3)) {
                list.add(
                    SmartChallenge(
                        id = nextId("kn"),
                        category = ChallengeCategory.KNOWLEDGE,
                        titleAr = "احفظ وطبّق حديثاً من ${hadith.sourceBook} (${hadith.chapter})",
                        titleEn = "Memorize & apply a Hadith from ${hadith.sourceBook}",
                        descriptionAr = "راجع النص الصحيح لمدة $dur ${if (dur == 1) "يوم" else "أيام"} وطبّق معناه في يومك.",
                        descriptionEn = "Review the authentic Arabic text for $dur day(s).",
                        durationDays = dur,
                        difficulty = ChallengeDifficulty.EASY,
                        allowedAges = allAges,
                        evidenceRef = "${hadith.sourceBook} — ${hadith.chapter}"
                    )
                )
            }
        }
        for (topic in IlhamSampleRepository.fiqhTopics) {
            for (dur in listOf(1, 3)) {
                list.add(
                    SmartChallenge(
                        id = nextId("fq"),
                        category = ChallengeCategory.KNOWLEDGE,
                        titleAr = "راجع أحكام: ${topic.titleAr}",
                        titleEn = "Review Fiqh: ${topic.titleEn}",
                        descriptionAr = topic.summaryAr,
                        descriptionEn = topic.summaryEn,
                        durationDays = dur,
                        difficulty = ChallengeDifficulty.EASY,
                        allowedAges = nonChildAges,
                        evidenceRef = "قسم أحكام الشريعة في إلهام"
                    )
                )
            }
        }

        // Top up deterministically to EXACTLY TARGET_BANK_SIZE (2,000) using vetted Quran+Dhikr pairings
        var pairIdx = 0
        while (list.size < TARGET_BANK_SIZE) {
            val surah = QuranCatalog.allSurahs[pairIdx % QuranCatalog.allSurahs.size]
            val phrase = dhikrPhrases[pairIdx % dhikrPhrases.size]
            val dur = listOf(1, 2, 3, 5, 7)[pairIdx % 5]
            val cnt = listOf(10, 33, 50)[pairIdx % 3]
            list.add(
                SmartChallenge(
                    id = nextId("mix"),
                    category = ChallengeCategory.ADHKAR,
                    titleAr = "اقرأ سورة ${surah.nameArabic} ثم قل «${phrase.first}» $cnt مرة",
                    titleEn = "Read Surah ${surah.nameEnglish} then say '${phrase.second}' ${cnt}x",
                    descriptionAr = "ورد متكامل يجمع التلاوة والذكر لمدة $dur ${if (dur == 1) "يوم" else "أيام"}.",
                    descriptionEn = "Combined reading & dhikr routine for $dur day(s).",
                    durationDays = dur,
                    difficulty = if (dur <= 2) ChallengeDifficulty.EASY else ChallengeDifficulty.MEDIUM,
                    allowedAges = allAges,
                    ramadanBoost = true,
                    fridayBoost = surah.number == 18,
                    evidenceRef = "القرآن والذكر الموثّق"
                )
            )
            pairIdx++
        }

        return list.take(TARGET_BANK_SIZE)
    }

    fun suggestChallenges(
        ageGroup: AgeGroup,
        hasIncome: Boolean,
        completedIds: Set<String>,
        activeIds: Set<String>,
        totalCompleted: Int,
        seedOffset: Int = 0,
        limit: Int = 6
    ): Pair<HijriRuleContext, List<SmartChallenge>> {
        val ctx = getRuleContext()
        val maxAllowedDiff = when {
            ageGroup == AgeGroup.CHILD -> 1
            totalCompleted < 3 -> 1
            totalCompleted < 10 -> 2
            else -> 3
        }

        val eligible = challengeBank.filter { c ->
            if (!c.allowedAges.contains(ageGroup)) return@filter false
            if (c.requiresIncome && !hasIncome) return@filter false
            if (c.isVoluntaryFasting && (ctx.isRamadan || ctx.isForbiddenFastingDay)) return@filter false
            if (c.id in completedIds || c.id in activeIds) return@filter false
            // Difficulty gate applies regardless of duration: previously a
            // HARD long-duration challenge stayed eligible for beginners (and
            // children capped at EASY), defeating the progression entirely.
            if (c.difficulty.level > maxAllowedDiff) return@filter false
            true
        }

        val scored = eligible.sortedByDescending { c ->
            var score = ((c.id.hashCode() + seedOffset * 997) and 0x7FFFFFFF) % 100
            if (ctx.isRamadan && c.ramadanBoost) score += 200
            if (ctx.isFriday && c.fridayBoost) score += 250
            if (ctx.isForbiddenFastingDay && c.eidBoost) score += 250
            if (ctx.isMorning && c.morningBoost) score += 60
            if (!ctx.isMorning && c.eveningBoost) score += 60
            if (c.isVoluntaryFasting && (ctx.isMondayOrThursdayTomorrow || ctx.isWhiteDays)) score += 180
            score
        }

        // Ensure category diversity in the returned suggestions.
        val picked = mutableListOf<SmartChallenge>()
        val usedCategories = mutableSetOf<ChallengeCategory>()
        for (item in scored) {
            if (picked.size >= limit) break
            if (usedCategories.add(item.category)) {
                picked.add(item)
            }
        }
        if (picked.size < limit) {
            for (item in scored) {
                if (picked.size >= limit) break
                if (picked.none { it.id == item.id }) {
                    picked.add(item)
                }
            }
        }
        return ctx to picked
    }
}
