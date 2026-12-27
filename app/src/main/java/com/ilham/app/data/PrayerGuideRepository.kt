package com.ilham.app.data

data class PrayerGuideStep(
    val number: Int,
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String
)

data class PrayerGuideSection(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val steps: List<PrayerGuideStep>
)

object PrayerGuideRepository {

    val sections: List<PrayerGuideSection> = listOf(
        PrayerGuideSection(
            id = "wudu",
            titleAr = "الوضوء خطوة بخطوة",
            titleEn = "Wudu Step-by-Step",
            steps = listOf(
                PrayerGuideStep(1, "النية والتسمية", "Intention & Bismillah", "انوِ الوضوء في قلبك وقل: بسم الله.", "Make the intention in your heart and say: Bismillah."),
                PrayerGuideStep(2, "غسل الكفين", "Wash Both Hands", "اغسل كفيك ثلاث مرات مع التخليل بين الأصابع.", "Wash both hands three times up to the wrists."),
                PrayerGuideStep(3, "المضمضة والاستنشاق", "Rinse Mouth & Nose", "تمضمض واستنشق واستنثر ثلاث مرات.", "Rinse your mouth and gently clean your nose three times."),
                PrayerGuideStep(4, "غسل الوجه", "Wash Face", "اغسل وجهك كاملاً ثلاث مرات من منابت الشعر إلى الذقن.", "Wash your entire face three times."),
                PrayerGuideStep(5, "غسل اليدين إلى المرفقين", "Wash Arms to Elbows", "اغسل يدك اليمنى ثم اليسرى إلى المرفقين ثلاث مرات.", "Wash the right arm then left arm up to the elbows three times."),
                PrayerGuideStep(6, "مسح الرأس والأذنين", "Wipe Head & Ears", "امسح رأسك مرة واحدة من الأمام إلى الخلف ثم العودة، وامسح أذنيك.", "Wipe your head once and gently wipe your ears."),
                PrayerGuideStep(7, "غسل القدمين", "Wash Both Feet", "اغسل رجلك اليمنى ثم اليسرى إلى الكعبين ثلاث مرات.", "Wash the right foot then left foot up to the ankles three times.")
            )
        ),
        PrayerGuideSection(
            id = "fard",
            titleAr = "صفة الصلاة المفروضة",
            titleEn = "How to Perform Obligatory Prayer",
            steps = listOf(
                PrayerGuideStep(1, "النية وتكبيرة الإحرام", "Intention & Takbir", "استقبل القبلة، ارفع يديك حذو منكبيك أو أذنيك وقل: الله أكبر.", "Face the Qibla, raise hands and say: Allahu Akbar."),
                PrayerGuideStep(2, "دعاء الاستفتاح والفاتحة", "Opening Dua & Al-Fatihah", "اقرأ دعاء الاستفتاح ثم سورة الفاتحة وما تيسر من القرآن.", "Recite the opening supplication, Surah Al-Fatihah, and a short passage."),
                PrayerGuideStep(3, "الركوع", "Ruku (Bowing)", "كبّر واركع مع استواء الظهر وقل: سبحان ربي العظيم (ثلاثاً).", "Bow with a level back and say: Subhana Rabbiyal Azeem (3x)."),
                PrayerGuideStep(4, "الاعتدال من الركوع", "Rising from Ruku", "ارفع قائلاً: سمع الله لمن حمده، ثم ربنا ولك الحمد.", "Rise saying: Sami'Allahu liman hamidah, Rabbana wa lakal hamd."),
                PrayerGuideStep(5, "السجود الأول", "First Sujud", "اسجد على الأعضاء السبعة وقل: سبحان ربي الأعلى (ثلاثاً).", "Prostrate on seven points and say: Subhana Rabbiyal A'la (3x)."),
                PrayerGuideStep(6, "الجلسة بين السجدتين", "Sitting Between Sujud", "ارفع جالساً وقل: رب اغفر لي (مرتين أو ثلاثاً)، ثم اسجد الثانية.", "Sit upright saying: Rabbighfir li, then perform the second prostration."),
                PrayerGuideStep(7, "التشهد والتسليم", "Tashahhud & Taslim", "في الجلسة الأخيرة اقرأ التشهد والصلاة الإبراهيمية ثم سلّم يميناً وشمالاً: السلام عليكم ورحمة الله.", "Recite Tashahhud and Salawat, then turn right and left saying: Assalamu alaikum wa rahmatullah.")
            )
        ),
        PrayerGuideSection(
            id = "special",
            titleAr = "صلوات أخرى مهمة",
            titleEn = "Other Important Prayers",
            steps = listOf(
                PrayerGuideStep(1, "صلاة الوتر", "Witr Prayer", "أقلها ركعة واحدة بعد صلاة العشاء، وأداؤها ثلاث ركعات أو أكثر مثنى مثنى ثم ركعة.", "At least one rak'ah after Isha, commonly prayed as three rak'ahs."),
                PrayerGuideStep(2, "صلاة المسافر", "Traveler Prayer", "تُقصر الصلاة الرباعية إلى ركعتين عند السفر المشروع، ويجوز الجمع بين الظهر والعصر أو المغرب والعشاء.", "Shorten 4-rak'ah prayers to 2 rak'ahs when traveling; combining is permitted."),
                PrayerGuideStep(3, "صلاة الجنازة", "Janazah Prayer", "أربع تكبيرات بدون ركوع ولا سجود: الفاتحة، الصلاة الإبراهيمية، الدعاء للميت، ثم التسليم.", "Four takbirs standing: Al-Fatihah, Salawat, dua for the deceased, and Taslim."),
                PrayerGuideStep(4, "التيمم", "Tayammum (Dry Ablution)", "عند فقد الماء أو العجز عن استعماله: النية، التسمية، ضربة واحدة على الصعيد الطاهر ومسح الوجه والكفين.", "When water is unavailable: make intention, strike clean earth once, wipe face and hands.")
            )
        )
    )
}
