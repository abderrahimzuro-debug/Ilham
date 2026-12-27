package com.ilham.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSearchEngine
import com.ilham.app.data.QuranCatalog

@Composable
fun QuranScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences
) {
    var repeatCount by remember { mutableIntStateOf(prefs.memorizationRepeatCount) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSurahNumber by remember { mutableStateOf<Int?>(null) }

    val selectedSurah = selectedSurahNumber?.let { num ->
        QuranCatalog.allSurahs.firstOrNull { it.number == num }
    }

    if (selectedSurah != null) {
        // Mushaf text strictly stays in Arabic regardless of UI language setting.
        val bodyText = QuranCatalog.sampleAyahs[selectedSurah.number]
            ?: "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ — (${selectedSurah.ayahCount} آية، النص الكامل قيد الربط مع نسخة مجمع الملك فهد المعتمدة)."

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { selectedSurahNumber = null }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                }
                Text(
                    text = "سُورَةُ ${selectedSurah.nameArabic}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (selectedSurah.isMakki) "مكية • ${selectedSurah.ayahCount} آية" else "مدنية • ${selectedSurah.ayahCount} آية",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isArabic) "تحفيظ القرآن بالصوت" else "Audio Memorization",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isArabic) "عدد مرات التكرار: $repeatCount" else "Repeat count: $repeatCount",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Text(if (isArabic) " تشغيل" else " Play")
                        }
                        OutlinedButton(
                            onClick = {
                                val next = if (repeatCount >= 10) 1 else repeatCount + 1
                                repeatCount = next
                                prefs.memorizationRepeatCount = next
                            }
                        ) {
                            Icon(Icons.Rounded.Repeat, contentDescription = null)
                            Text(if (isArabic) " تكرار +" else " Repeat +")
                        }
                    }
                }
            }
        }
        return
    }

    val filteredSurahs = remember(searchQuery) {
        val q = IlhamSearchEngine.normalizeArabic(searchQuery)
        if (q.isEmpty()) QuranCatalog.allSurahs
        else QuranCatalog.allSurahs.filter {
            IlhamSearchEngine.normalizeArabic(it.nameArabic).contains(q) ||
                it.nameEnglish.lowercase().contains(q) ||
                it.number.toString() == q
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "فهرس المصحف (114 سورة)" else "Mushaf Index (114 Surahs)",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(if (isArabic) "ابحث باسم السورة أو رقمها..." else "Search Surah name or number...")
                }
            )
        }

        items(filteredSurahs, key = { it.number }) { surah ->
            Card(
                onClick = {
                    prefs.lastSurahNumber = surah.number
                    selectedSurahNumber = surah.number
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${surah.number}. سورة ${surah.nameArabic}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) {
                                "${if (surah.isMakki) "مكية" else "مدنية"} • ${surah.ayahCount} آية"
                            } else {
                                "${surah.nameEnglish} • ${surah.ayahCount} ayahs"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = surah.nameEnglish,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
