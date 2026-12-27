package com.ilham.app.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.adhan.AdhanScheduler
import com.ilham.app.data.HijriDateHelper
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSampleRepository
import com.ilham.app.data.IlhamSearchEngine
import com.ilham.app.data.PrayerTimesCalculator
import com.ilham.app.data.SmartChallengeEngine
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun HomeScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences,
    methodId: String,
    cityId: String,
    hanafiAsr: Boolean,
    minuteOffset: Int,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var searchQuery by remember { mutableStateOf("") }
    var showQibla by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val city = remember(cityId) { PrayerTimesCalculator.cityById(cityId) }
    val hijriDate = remember(isArabic) { HijriDateHelper.formatToday(isArabic) }
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val dailyAyah = IlhamSampleRepository.dailyAyahs[dayOfYear % IlhamSampleRepository.dailyAyahs.size]
    val dailyHadith = IlhamSampleRepository.authenticHadiths[dayOfYear % IlhamSampleRepository.authenticHadiths.size]

    val prayers = remember(methodId, cityId, hanafiAsr, minuteOffset, nowMillis / 60_000L) {
        PrayerTimesCalculator.calculateToday(
            latitude = city.latitude,
            longitude = city.longitude,
            methodId = methodId,
            hanafiAsr = hanafiAsr,
            minuteOffset = minuteOffset,
            nowMillis = nowMillis
        )
    }
    val nextPrayer = prayers.firstOrNull { it.isNext } ?: prayers.first()

    val adhanStates = remember {
        mutableStateMapOf<String, Boolean>().apply {
            prayers.forEach { put(it.key, prefs.isAdhanEnabled(it.key)) }
        }
    }

    val challengeStates = remember {
        mutableStateMapOf<String, Boolean>().apply {
            IlhamSampleRepository.challenges.forEach { put(it.id, prefs.isChallengeDone(it.id)) }
        }
    }

    val activeSmartCount = remember { prefs.getActiveChallenges().size }

    val searchResults = remember(searchQuery, isArabic) {
        IlhamSearchEngine.search(searchQuery, isArabic)
    }

    if (showQibla) {
        QiblaDialog(
            isArabic = isArabic,
            city = city,
            onDismiss = { showQibla = false }
        )
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isArabic) "إلهام" else "Ilham",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$hijriDate • ${if (isArabic) city.nameAr else city.nameEn}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(onClick = { showQibla = true }) {
                    Icon(Icons.Rounded.Explore, contentDescription = null)
                    Text(if (isArabic) " القبلة" else " Qibla")
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isArabic) "الصلاة القادمة" else "Next Prayer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) nextPrayer.nameAr else nextPrayer.nameEn,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = nextPrayer.formatted,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = (if (isArabic) "المتبقي: " else "In: ") +
                            PrayerTimesCalculator.formatCountdown(nextPrayer.timeMillis, nowMillis),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(
                        if (isArabic) "ابحث في السور، الحديث، الأذكار، الفقه..."
                        else "Search Surahs, Hadith, Adhkar, Fiqh..."
                    )
                }
            )
        }

        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                item {
                    Text(
                        text = if (isArabic) "لا توجد نتائج مطابقة." else "No matching results.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(searchResults) { result ->
                    Card(
                        onClick = { onNavigate(result.targetRoute) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = result.subtitle,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        } else {
            items(prayers) { prayer ->
                val isEnabled = adhanStates[prayer.key] ?: false
                val cardColor by animateColorAsState(
                    targetValue = if (prayer.isNext) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    label = "prayer_row_bg"
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) prayer.nameAr else prayer.nameEn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = prayer.formatted,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (prayer.key != "sunrise") {
                            IconButton(
                                onClick = {
                                    val next = !isEnabled
                                    adhanStates[prayer.key] = next
                                    prefs.setAdhanEnabled(prayer.key, next)
                                    AdhanScheduler.schedulePrayer(context, prayer, next)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isEnabled) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (isEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    onClick = { onNavigate("challenges") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (isArabic) "محرك التحديات الذكي (2,000 تحدي)" else "Smart Challenges (2,000)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isArabic) {
                                        "متجدد حسب الوقت الهجري والعمر • نشطة: $activeSmartCount"
                                    } else {
                                        "Adapts to Hijri calendar & age • Active: $activeSmartCount"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Text(
                            text = "${SmartChallengeEngine.TARGET_BANK_SIZE}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "آية اليوم — ${dailyAyah.surahNameAr} (${dailyAyah.ayahNumber})"
                                else "Ayah of the Day — ${dailyAyah.surahNameAr} (${dailyAyah.ayahNumber})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            IconButton(onClick = { shareText("${dailyAyah.textArabic}\n[${dailyAyah.surahNameAr}: ${dailyAyah.ayahNumber}]") }) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                            }
                        }
                        Text(text = dailyAyah.textArabic, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "حديث اليوم — ${dailyHadith.sourceBook}"
                                else "Hadith of the Day — ${dailyHadith.sourceBook}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            IconButton(onClick = { shareText("${dailyHadith.textArabic}\n[${dailyHadith.sourceBook}]") }) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                            }
                        }
                        Text(text = dailyHadith.textArabic, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "التحدي اليومي والأسبوعي" else "Daily & Weekly Challenges",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = (if (isArabic) "السلسلة: " else "Streak: ") + prefs.getDailyStreak(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            items(IlhamSampleRepository.challenges) { challenge ->
                val done = challengeStates[challenge.id] ?: false
                Card(
                    onClick = { onNavigate(challenge.targetRoute) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) challenge.titleAr else challenge.titleEn,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isArabic) challenge.subtitleAr else challenge.subtitleEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = !done
                                challengeStates[challenge.id] = next
                                prefs.setChallengeDone(challenge.id, next)
                            }
                        ) {
                            Icon(
                                imageVector = if (done) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = null,
                                tint = if (done) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
