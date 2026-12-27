package com.ilham.app.i18n

/**
 * UI & settings localization registry supporting 29 languages (Arabic + English + 27 additional).
 * IMPORTANT: Strictly applies to UI labels and settings only.
 * Arabic Quran (Mushaf) and Authentic Hadith texts remain in original Arabic.
 */
data class IlhamLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean
)

data class IlhamUiStrings(
    val appName: String,
    val home: String,
    val quran: String,
    val azkar: String,
    val hadith: String,
    val challenges: String,
    val settings: String,
    val prayerGuide: String,
    val nextPrayer: String,
    val qibla: String,
    val updateAvailable: String,
    val downloadNow: String,
    val later: String,
    val language: String,
    val locationAuto: String
)

object IlhamLanguageRegistry {

    val supportedLanguages: List<IlhamLanguage> = listOf(
        IlhamLanguage("ar", "العربية", "Arabic", true),
        IlhamLanguage("en", "English", "English", false),
        IlhamLanguage("fr", "Français", "French", false),
        IlhamLanguage("es", "Español", "Spanish", false),
        IlhamLanguage("tr", "Türkçe", "Turkish", false),
        IlhamLanguage("id", "Bahasa Indonesia", "Indonesian", false),
        IlhamLanguage("ms", "Bahasa Melayu", "Malay", false),
        IlhamLanguage("ur", "اردو", "Urdu", true),
        IlhamLanguage("fa", "فارسی", "Persian", true),
        IlhamLanguage("bn", "বাংলা", "Bengali", false),
        IlhamLanguage("hi", "हिन्दी", "Hindi", false),
        IlhamLanguage("ru", "Русский", "Russian", false),
        IlhamLanguage("de", "Deutsch", "German", false),
        IlhamLanguage("it", "Italiano", "Italian", false),
        IlhamLanguage("pt", "Português", "Portuguese", false),
        IlhamLanguage("nl", "Nederlands", "Dutch", false),
        IlhamLanguage("pl", "Polski", "Polish", false),
        IlhamLanguage("sv", "Svenska", "Swedish", false),
        IlhamLanguage("zh", "中文", "Chinese", false),
        IlhamLanguage("ja", "日本語", "Japanese", false),
        IlhamLanguage("ko", "한국어", "Korean", false),
        IlhamLanguage("sw", "Kiswahili", "Swahili", false),
        IlhamLanguage("ha", "Hausa", "Hausa", false),
        IlhamLanguage("so", "Soomaali", "Somali", false),
        IlhamLanguage("sq", "Shqip", "Albanian", false),
        IlhamLanguage("bs", "Bosanski", "Bosnian", false),
        IlhamLanguage("uz", "Oʻzbekcha", "Uzbek", false),
        IlhamLanguage("kk", "Қазақша", "Kazakh", false),
        IlhamLanguage("az", "Azərbaycanca", "Azerbaijani", false)
    )

    private val arabic = IlhamUiStrings(
        "إلهام", "الرئيسية", "القرآن", "الأذكار", "الحديث", "التحديات",
        "الإعدادات", "طريقة الصلاة", "الصلاة القادمة", "القبلة",
        "تحديث جديد متاح", "تحميل التحديث", "لاحقاً", "اللغة", "تحديد الموقع تلقائياً"
    )

    private val english = IlhamUiStrings(
        "Ilham", "Home", "Quran", "Adhkar", "Hadith", "Challenges",
        "Settings", "Prayer Guide", "Next Prayer", "Qibla",
        "New Update Available", "Download Update", "Later", "Language", "Auto-detect Location"
    )

    private val map: Map<String, IlhamUiStrings> = mapOf(
        "ar" to arabic,
        "en" to english,
        "fr" to IlhamUiStrings("Ilham", "Accueil", "Coran", "Adhkar", "Hadith", "Défis", "Paramètres", "Guide de prière", "Prochaine prière", "Qibla", "Nouvelle mise à jour", "Télécharger", "Plus tard", "Langue", "Localisation auto"),
        "es" to IlhamUiStrings("Ilham", "Inicio", "Corán", "Adhkar", "Hadiz", "Retos", "Ajustes", "Guía de oración", "Próxima oración", "Qibla", "Actualización disponible", "Descargar", "Más tarde", "Idioma", "Ubicación automática"),
        "tr" to IlhamUiStrings("İlham", "Ana Sayfa", "Kur'an", "Zikirler", "Hadis", "Görevler", "Ayarlar", "Namaz Rehberi", "Sıradaki Namaz", "Kıble", "Yeni Güncelleme", "İndir", "Sonra", "Dil", "Otomatik Konum"),
        "id" to IlhamUiStrings("Ilham", "Beranda", "Al-Qur'an", "Dzikir", "Hadits", "Tantangan", "Pengaturan", "Panduan Shalat", "Shalat Berikutnya", "Kiblat", "Pembaruan Tersedia", "Unduh", "Nanti", "Bahasa", "Lokasi Otomatis"),
        "ms" to IlhamUiStrings("Ilham", "Utama", "Al-Quran", "Zikir", "Hadis", "Cabaran", "Tetapan", "Panduan Solat", "Solat Seterusnya", "Kiblat", "Kemas Kini Baharu", "Muat Turun", "Nanti", "Bahasa", "Lokasi Automatik"),
        "ur" to IlhamUiStrings("الہام", "ہوم", "قرآن", "اذکار", "حدیث", "چیلنجز", "ترتیبات", "نماز کا طریقہ", "اگلی نماز", "قبلہ", "نیا اپ ڈیٹ دستیاب ہے", "ڈاؤن لوڈ", "بعد میں", "زبان", "خودکار مقام"),
        "fa" to IlhamUiStrings("الهام", "خانه", "قرآن", "اذکار", "حدیث", "چالش‌ها", "تنظیمات", "آموزش نماز", "نماز بعدی", "قبله", "به‌روزرسانی جدید", "دانلود", "بعداً", "زبان", "تشخیص خودکار موقعیت"),
        "bn" to IlhamUiStrings("ইলহাম", "হোম", "কুরআন", "যিকির", "হাদিস", "চ্যালেঞ্জ", "সেটিংস", "নামাজ গাইড", "পরবর্তী নামাজ", "কিবলা", "নতুন আপডেট", "ডাউনলোড", "পরে", "ভাষা", "স্বয়ংক্রিয় অবস্থান"),
        "hi" to IlhamUiStrings("इलहाम", "होम", "क़ुरआन", "अज़कार", "हदीस", "चुनौतियाँ", "सेटिंग्स", "नमाज़ गाइड", "अगली नमाज़", "क़िबला", "नया अपडेट उपलब्ध", "डाउनलोड करें", "बाद में", "भाषा", "ऑटो लोकेशन"),
        "ru" to IlhamUiStrings("Ильхам", "Главная", "Коран", "Азкары", "Хадисы", "Задания", "Настройки", "Как молиться", "Следующий намаз", "Кибла", "Доступно обновление", "Скачать", "Позже", "Язык", "Авто-геолокация"),
        "de" to IlhamUiStrings("Ilham", "Start", "Koran", "Adhkar", "Hadith", "Aufgaben", "Einstellungen", "Gebetsanleitung", "Nächstes Gebet", "Qibla", "Update verfügbar", "Herunterladen", "Später", "Sprache", "Standort automatisch"),
        "it" to IlhamUiStrings("Ilham", "Home", "Corano", "Adhkar", "Hadith", "Sfide", "Impostazioni", "Guida alla preghiera", "Prossima preghiera", "Qibla", "Aggiornamento disponibile", "Scarica", "Più tardi", "Lingua", "Posizione automatica"),
        "pt" to IlhamUiStrings("Ilham", "Início", "Alcorão", "Adhkar", "Hadith", "Desafios", "Configurações", "Guia de oração", "Próxima oração", "Qibla", "Nova atualização", "Baixar", "Depois", "Idioma", "Localização automática"),
        "nl" to IlhamUiStrings("Ilham", "Home", "Koran", "Adhkar", "Hadith", "Uitdagingen", "Instellingen", "Gebedsgids", "Volgend gebed", "Qibla", "Update beschikbaar", "Downloaden", "Later", "Taal", "Automatische locatie"),
        "pl" to IlhamUiStrings("Ilham", "Start", "Koran", "Adhkar", "Hadis", "Wyzwania", "Ustawienia", "Przewodnik modlitwy", "Następna modlitwa", "Qibla", "Dostępna aktualizacja", "Pobierz", "Później", "Język", "Auto lokalizacja"),
        "sv" to IlhamUiStrings("Ilham", "Hem", "Koranen", "Adhkar", "Hadith", "Utmaningar", "Inställningar", "Böneguide", "Nästa bön", "Qibla", "Uppdatering tillgänglig", "Ladda ner", "Senare", "Språk", "Automatisk plats"),
        "zh" to IlhamUiStrings("Ilham", "首页", "古兰经", "赞念", "圣训", "挑战", "设置", "礼拜指南", "下一次礼拜", "朝向", "发现新版本", "下载更新", "稍后", "语言", "自动定位"),
        "ja" to IlhamUiStrings("Ilham", "ホーム", "クルアーン", "ズィクル", "ハディース", "チャレンジ", "設定", "礼拝ガイド", "次の礼拝", "キブラ", "新しいアップデート", "ダウンロード", "後で", "言語", "自動位置情報"),
        "ko" to IlhamUiStrings("Ilham", "홈", "꾸란", "아즈카르", "하디스", "챌린지", "설정", "예배 가이드", "다음 예배", "키블라", "새 업데이트", "다운로드", "나중에", "언어", "자동 위치"),
        "sw" to IlhamUiStrings("Ilham", "Nyumbani", "Qurani", "Adhkar", "Hadithi", "Changamoto", "Mipangilio", "Mwongozo wa Swala", "Swala Ijayo", "Qibla", "Sasisho Jipya", "Pakua", "Baadaye", "Lugha", "Mahali Otomatiki"),
        "ha" to IlhamUiStrings("Ilham", "Gida", "Alkur'ani", "Azkar", "Hadisi", "Kalubale", "Saituna", "Koyon Sallah", "Sallah ta Gaba", "Alƙibla", "Sabon Sabuntawa", "Zazzage", "Daga Baya", "Harshe", "Gano Wuri Kai Tsaye"),
        "so" to IlhamUiStrings("Ilham", "Guriga", "Quraanka", "Adkaar", "Xadiis", "Tartamo", "Dejinta", "Hagaha Salaadda", "Salaadda Xigta", "Qiblada", "Cusboonaysiin Cusub", "Soo Deji", "Hadhow", "Luqadda", "Goobta Tooska ah"),
        "sq" to IlhamUiStrings("Ilham", "Kreu", "Kurani", "Adhkar", "Hadith", "Sfida", "Cilësimet", "Udhëzuesi i namazit", "Namazi i ardhshëm", "Kibla", "Përditësim i ri", "Shkarko", "Më vonë", "Gjuha", "Vendndodhja automatike"),
        "bs" to IlhamUiStrings("Ilham", "Početna", "Kur'an", "Zikrovi", "Hadis", "Izazovi", "Postavke", "Vodič za namaz", "Sljedeći namaz", "Kibla", "Novo ažuriranje", "Preuzmi", "Kasnije", "Jezik", "Automatska lokacija"),
        "uz" to IlhamUiStrings("Ilham", "Asosiy", "Qur'on", "Zikrlar", "Hadis", "Sinovlar", "Sozlamalar", "Namoz qo'llanmasi", "Keyingi namoz", "Qibla", "Yangi yangilanish", "Yuklab olish", "Keyinroq", "Til", "Avtomatik joylashuv"),
        "kk" to IlhamUiStrings("Ilham", "Басты", "Құран", "Зікірлер", "Хадис", "Тапсырмалар", "Баптаулар", "Намаз нұсқаулығы", "Келесі намаз", "Құбыла", "Жаңа жаңарту", "Жүктеу", "Кейінірек", "Тіл", "Автоматты орын"),
        "az" to IlhamUiStrings("İlham", "Əsas", "Quran", "Zikrlər", "Hədis", "Tapşırıqlar", "Ayarlar", "Namaz bələdçisi", "Növbəti namaz", "Qiblə", "Yeni yeniləmə", "Yüklə", "Sonra", "Dil", "Avtomatik məkan")
    )

    fun stringsFor(code: String): IlhamUiStrings = map[code] ?: english

    fun languageByCode(code: String): IlhamLanguage =
        supportedLanguages.firstOrNull { it.code == code } ?: supportedLanguages.first()
}
