package com.ilham.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ilham.app.adhan.AdhanScheduler
import com.ilham.app.data.AdhanVoices
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.PrayerTimesCalculator
import com.ilham.app.data.QuranContentRepository
import com.ilham.app.ui.components.RecitationSettingsSection

@Composable
fun SettingsScreen(
    isArabic: Boolean,
    darkTheme: Boolean,
    methodId: String,
    cityId: String,
    reciterId: String,
    hanafiAsr: Boolean,
    minuteOffset: Int,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleHanafiAsr: () -> Unit,
    onMinuteOffsetChanged: (Int) -> Unit,
    onMethodChanged: (String) -> Unit,
    onCityChanged: (String) -> Unit,
    onReciterChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { IlhamPreferences(context) }
    var selectedAdhanVoice by remember { mutableStateOf(prefs.adhanVoiceId) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "الإعدادات" else "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            RecitationSettingsSection()
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "لغة الواجهة" else "UI Language",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) {
                                "العربية / English (لا تشمل المصحف أو الحديث)"
                            } else {
                                "English / Arabic (Mushaf & Hadith stay in Arabic)"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = !isArabic,
                        onCheckedChange = { onToggleLanguage() }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "الوضع الليلي" else "Dark Theme",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { onToggleTheme() }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "مذهب وقت العصر (حنفي)" else "Hanafi Asr Method",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) {
                                if (hanafiAsr) "حنفي (ظل المثلين)" else "الجمهور (ظل المثل)"
                            } else {
                                if (hanafiAsr) "Hanafi (2x shadow)" else "Standard (1x shadow)"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Switch(
                        checked = hanafiAsr,
                        onCheckedChange = { onToggleHanafiAsr() }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isArabic) "ضبط دقيق للمواقيت" else "Fine-Tune Prayer Times",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${if (minuteOffset >= 0) "+" else ""}$minuteOffset min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onMinuteOffsetChanged((minuteOffset - 1).coerceAtLeast(-15)) }) {
                            Text("-1")
                        }
                        OutlinedButton(onClick = { onMinuteOffsetChanged((minuteOffset + 1).coerceAtMost(15)) }) {
                            Text("+1")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) "اختبار صوت الأذان" else "Test Adhan Sound",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { AdhanScheduler.triggerTestAdhan(context) }) {
                            Text(if (isArabic) "تشغيل الأذان" else "Play Adhan")
                        }
                        OutlinedButton(onClick = { AdhanScheduler.stopAdhan(context) }) {
                            Text(if (isArabic) "إيقاف" else "Stop")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isArabic) "صوت المؤذن للأذان" else "Adhan Voice (Muezzin)",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(AdhanVoices.list, key = { it.id }) { voice ->
            Card(
                onClick = {
                    selectedAdhanVoice = voice.id
                    prefs.adhanVoiceId = voice.id
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = voice.id == selectedAdhanVoice,
                        onClick = {
                            selectedAdhanVoice = voice.id
                            prefs.adhanVoiceId = voice.id
                        }
                    )
                    Text(
                        text = if (isArabic) voice.nameAr else voice.nameEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text(
                text = if (isArabic) "قارئ القرآن الافتراضي" else "Default Quran Reciter",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(QuranContentRepository.reciters, key = { it.id }) { reciter ->
            Card(
                onClick = { onReciterChanged(reciter.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = reciter.id == reciterId,
                        onClick = { onReciterChanged(reciter.id) }
                    )
                    Text(
                        text = if (isArabic) reciter.nameAr else reciter.nameEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text(
                text = if (isArabic) "طريقة حساب مواقيت الصلاة" else "Prayer Calculation Method",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(PrayerTimesCalculator.methods, key = { it.id }) { method ->
            Card(
                onClick = { onMethodChanged(method.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = method.id == methodId,
                        onClick = { onMethodChanged(method.id) }
                    )
                    Text(
                        text = if (isArabic) method.nameAr else method.nameEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Text(
                text = if (isArabic) "المدينة لمواقيت الصلاة" else "City for Prayer Times",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(PrayerTimesCalculator.cities, key = { it.id }) { city ->
            Card(
                onClick = { onCityChanged(city.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = city.id == cityId,
                        onClick = { onCityChanged(city.id) }
                    )
                    Text(
                        text = if (isArabic) city.nameAr else city.nameEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
