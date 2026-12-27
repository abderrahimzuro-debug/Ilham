# مصادر ملفات تطبيق Ilham (الخارجية)

هذا المجلد الخارجي مخصّص لتجميع وتوثيق **المصادر الموثوقة والمفتوحة** التي ستُستخدم في تحميل الأصول الأساسية لتطبيق **Ilham** دون الاعتماد على مصادر مجهولة أو غير موثوقة.

> ملاحظة: نظراً لأن الملفات الصوتية والخطوط وقواعد البيانات الكبيرة لا يمكن سحبها ثنائياً مباشرةً دون اتصال شبكي في بيئة المساعد، تم حفظ **دليل المصادر الموثّقة** و**بيان JSON** و**سكربت التنزيل المباشر (`download_sources.sh`)** هنا لتشغيله محلياً أو عبر GitHub Actions عند تجهيز الحزمة.

---

## 1. المصحف والخطوط القرآنية
- **KFGQPC Quran Data (حفص، ورش، وغيرها + الخطوط بصيغ TTF/WOFF2 وJSON/SQL/XML):**
  - المستودع: https://github.com/thetruetruth/quran-data-kfgqpc
  - مثال خط حفص الذكي (CDN): `https://cdn.jsdelivr.net/gh/thetruetruth/quran-data-kfgqpc@main/hafs-smart/font/hafssmart.8.ttf`
- **خط Amiri (رخصة SIL OFL):**
  - الملف: https://github.com/google/fonts/blob/main/ofl/amiri/Amiri-Regular.ttf
- **Quranpedia API (مجاني بدون مفتاح API — نصوص وتفاسير وتلاوات):**
  - الموقع: https://api.quranpedia.net/

## 2. تلاوة القرآن وتحفيظ القرآن بالصوت
- **Al Quran Cloud CDN (صوت بالآية وصوت بالسورة بصيغة MP3):**
  - التوثيق: https://alquran.cloud/cdn
  - نمط الآية (مثالي للتكرار والتحفيظ): `https://cdn.islamic.network/quran/audio/{bitrate}/{edition}/{number}.mp3` (الأرقام 1 إلى 6236، والجودات: 32/40/48/64/128/192)
  - نمط السورة: `https://cdn.islamic.network/quran/audio-surah/{bitrate}/{edition}/{number}.mp3` (الأرقام 1 إلى 114)
  - قائمة القراء: `https://api.alquran.cloud/v1/edition/format/audio`
- **EveryAyah (ملفات MP3 بالآية + توقيتات + صور):**
  - الموقع: https://everyayah.com/
- **MP3Quran API v4 (قائمة القراء والروابط الرسمية):**
  - مواصفات OpenAPI: https://api.mp3quran.net/v4/openapi.json

## 3. الأذان (MP3)
- **Kiwifu/adhan-mp3 (أكثر من 200 تسجيل أذان MP3 لمؤذنين ومساجد مشهورة):**
  - المستودع: https://github.com/Kiwifu/adhan-mp3
- **abodehq/Athan-MP3 (مجموعة ملفات أذان MP3):**
  - المستودع: https://github.com/abodehq/Athan-MP3
- **mohammed-2-5/islamic-library-data (يحتوي 4 ملفات أذان MP3 جاهزة):**
  - المستودع: https://github.com/mohammed-2-5/islamic-library-data

## 4. الأحاديث الصحيحة فقط (صحيح البخاري وصحيح مسلم)
> تلتزم هذه القائمة بسياسة التطبيق بحصر القسم في **الأحاديث الصحيحة فقط** والنص العربي الأصلي.
- **fawazahmed0/hadith-api (رخصة Unlicense، بدون حدود استخدام، JSON وmin.json):**
  - المستودع: https://github.com/fawazahmed0/hadith-api
  - قائمة الإصدارات: `https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions.json`
- **AhmedBaset/hadith-json (مصنّف حسب الكتب والأبواب من Sunnah.com):**
  - المستودع: https://github.com/AhmedBaset/hadith-json
- **mohammed-2-5/islamic-library-data (ملفات جاهزة لصحيح البخاري 7,277 ومسلم 7,190):**
  - المستودع: https://github.com/mohammed-2-5/islamic-library-data

## 5. الأذكار والأدعية
- **Seen-Arabic/Morning-And-Evening-Adhkar-DB (رخصة MIT، عربي وإنجليزي، JSON/CSV/SQL/SQLite مع التكرار والفضل والمصدر):**
  - المستودع: https://github.com/Seen-Arabic/Morning-And-Evening-Adhkar-DB
- **rn0x/hisn_almuslim_json (كتاب حصن المسلم كاملاً بصيغة JSON عربية):**
  - المستودع: https://github.com/rn0x/hisn_almuslim_json
- **asellam/HisnElMuslim (حصن المسلم JSON مدقّق):**
  - المستودع: https://github.com/asellam/HisnElMuslim
- **mohammed-2-5/islamic-library-data (14 ملف JSON للأذكار والأدعية اليومية والرقية):**
  - المستودع: https://github.com/mohammed-2-5/islamic-library-data

## 6. أحكام الشريعة (الفقه)
- **mohammed-2-5/islamic-library-data (فهرس كتب إسلامية يضم 21 كتاباً في الفقه + التفسير الميسّر):**
  - المستودع: https://github.com/mohammed-2-5/islamic-library-data

---

## طريقة التشغيل المحلي أو عبر CI
```bash
chmod +x sources/download_sources.sh
./sources/download_sources.sh
```
سيقوم السكربت بتحميل المصادر الأساسية داخل `sources/downloaded/` منظّمة حسب القسم.
