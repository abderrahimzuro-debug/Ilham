package com.ilham.app.data

data class AdhanVoice(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val url: String
)

object AdhanVoices {
    // Verified recordings from abodehq/Athan-MP3
    val list = listOf(
        AdhanVoice(
            id = "makkah",
            nameAr = "أذان مكة المكرمة",
            nameEn = "Makkah Adhan",
            url = "https://raw.githubusercontent.com/abodehq/Athan-MP3/cf1a9dd4f1e5e10009439099c5af74479ad332c0/Sounds/Athan%20Makkah.mp3"
        ),
        AdhanVoice(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            nameEn = "Mishary Alafasy",
            url = "https://raw.githubusercontent.com/abodehq/Athan-MP3/cf1a9dd4f1e5e10009439099c5af74479ad332c0/Sounds/Athan%20Mishary%20Alafasi.mp3"
        ),
        AdhanVoice(
            id = "abdulbasit",
            nameAr = "عبد الباسط عبد الصمد",
            nameEn = "Abdul Basit",
            url = "https://raw.githubusercontent.com/abodehq/Athan-MP3/cf1a9dd4f1e5e10009439099c5af74479ad332c0/Sounds/Athan%20Abed%20Albase6.mp3"
        ),
        AdhanVoice(
            id = "minshawi",
            nameAr = "محمد صديق المنشاوي",
            nameEn = "Mohamed Al-Minshawi",
            url = "https://raw.githubusercontent.com/abodehq/Athan-MP3/cf1a9dd4f1e5e10009439099c5af74479ad332c0/Sounds/Athan%20Mohammad%20Almenshawy.mp3"
        ),
        AdhanVoice(
            id = "qatami",
            nameAr = "ناصر القطامي",
            nameEn = "Nasser Al-Qatami",
            url = "https://raw.githubusercontent.com/abodehq/Athan-MP3/cf1a9dd4f1e5e10009439099c5af74479ad332c0/Sounds/Athan%20Nasser%20Alqatami.mp3"
        )
    )

    fun byId(id: String): AdhanVoice = list.firstOrNull { it.id == id } ?: list.first()
}
