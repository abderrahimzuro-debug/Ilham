package com.ilham.app.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.adhan.AdhanScheduler
import com.ilham.app.data.HijriDateHelper
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSampleRepository
import com.ilham.app.data.IlhamSearchEngine
import com.ilham.app.data.CityLocation
import com.ilham.app.data.PrayerLocationResolver
import com.ilham.app.data.PrayerTimesCalculator
import com.ilham.app.data.SmartChallengeEngine
import com.ilham.app.ui.components.IlhamDayProgressRing
import com.ilham.app.ui.components.IlhamHeroCard
import com.ilham.app.ui.components.IlhamKhatamStar
import com.ilham.app.ui.components.IlhamOrnamentalDivider
import com.ilham.app.ui.components.IlhamRosette
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.theme.IlhamColors
import com.ilham.app.ui.theme.IlhamMotion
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

    // Local calendar day (yyyy-MM-dd in the device zone). Using it as a
    // remember key means day-scoped state refreshes when the app stays open
    // past midnight instead of showing yesterday's data.
    val todayKey = remember(nowMillis) {
        val c = Calendar.getInstance().apply { timeInMillis = nowMillis }
        "%04d-%02d-%02d".format(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
    }
    val city = remember(cityId) { PrayerTimesCalculator.cityById(cityId) }
    // Effective prayer location: stored GPS fix when auto-location is on,
    // otherwise the selected city (computed in the city's own time zone).
    val resolvedLocation = remember(cityId, prefs.useAutoLocation, prefs.autoLatitude, prefs.autoLongitude) {
        PrayerLocationResolver.resolve(prefs)
    }
    val hijriDate = remember(isArabic, todayKey) { HijriDateHelper.formatToday(isArabic) }
    val dayOfYear = remember(todayKey) { Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_YEAR) }
    val dailyAyah = IlhamSampleRepository.dailyAyahs[dayOfYear % IlhamSampleRepository.dailyAyahs.size]
    val dailyHadith = IlhamSampleRepository.authenticHadiths[dayOfYear % IlhamSampleRepository.authenticHadiths.size]

    val prayers = remember(methodId, resolvedLocation, hanafiAsr, minuteOffset, nowMillis / 60_000L) {
        PrayerTimesCalculator.calculateToday(
            latitude = resolvedLocation.latitude,
            longitude = resolvedLocation.longitude,
            methodId = methodId,
            hanafiAsr = hanafiAsr,
            minuteOffset = minuteOffset,
            nowMillis = nowMillis,
            timeZoneId = resolvedLocation.timeZoneId
        )
    }
    val nextPrayer = prayers.firstOrNull { it.isNext } ?: prayers.first()
    val isFallbackDay = prayers.firstOrNull()?.isFallback == true

    // Fraction of the current prayer interval already elapsed, drawn as the
    // gold arc in the hero's progress ring.
    val effectiveNextMs = if (nextPrayer.timeMillis > nowMillis) {
        nextPrayer.timeMillis
    } else {
        nextPrayer.timeMillis + 86_400_000L
    }
    val prevPrayerMs = prayers.filter { it.timeMillis <= nowMillis }
        .maxByOrNull { it.timeMillis }?.timeMillis
        ?: (prayers.last().timeMillis - 86_400_000L)
    val dayProgress = if (effectiveNextMs > prevPrayerMs) {
        ((nowMillis - prevPrayerMs).toFloat() / (effectiveNextMs - prevPrayerMs).toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedDayProgress by animateFloatAsState(
        targetValue = dayProgress,
        animationSpec = tween(900, easing = IlhamMotion.EmphasizedEasing),
        label = "day_progress"
    )

    val adhanStates = remember(todayKey) {
        mutableStateMapOf<String, Boolean>().apply {
            prayers.forEach { put(it.key, prefs.isAdhanEnabled(it.key)) }
        }
    }

    val challengeStates = remember(todayKey) {
        mutableStateMapOf<String, Boolean>().apply {
            IlhamSampleRepository.challenges.forEach { put(it.id, prefs.isChallengeDone(it.id)) }
        }
    }

    val activeSmartCount = remember(todayKey) { prefs.getActiveChallenges().size }

    val searchResults = remember(searchQuery, isArabic) {
        IlhamSearchEngine.search(searchQuery, isArabic)
    }

    if (showQibla) {
        // Qibla follows the same effective location as the prayer times.
        val qiblaLocation = PrayerTimesCalculator.CityLocation(
            id = resolvedLocation.cityId,
            nameAr = city.nameAr,
            nameEn = city.nameEn,
            latitude = resolvedLocation.latitude,
            longitude = resolvedLocation.longitude,
            tzId = resolvedLocation.timeZoneId ?: city.tzId
        )
        QiblaDialog(
            isArabic = isArabic,
            city = qiblaLocation,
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

    IlhamScreenEntrance {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IlhamRosette(
                            modifier = Modifier.size(38.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isArabic) "إلهام" else "Ilham",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(0.6.dp, IlhamColors.GoldAntique.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "$hijriDate • " + if (resolvedLocation.isGps) {
                                    if (isArabic) "موقعي الحالي (GPS)" else "My location (GPS)"
                                } else if (isArabic) city.nameAr else city.nameEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        }
                    }
                    Button(
                        onClick = { showQibla = true },
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null)
                        Text(if (isArabic) " القبلة" else " Qibla")
                    }
                }
            }

            item {
                IlhamHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "الصلاة القادمة" else "Next Prayer",
                                style = MaterialTheme.typography.labelMedium,
                                color = IlhamColors.GoldLight.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) nextPrayer.nameAr else nextPrayer.nameEn,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            text = nextPrayer.formatted,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                            color = IlhamColors.GoldLight
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isArabic) "المتبقي" else "Remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                            Text(
                                text = PrayerTimesCalculator.formatCountdown(nextPrayer.timeMillis, nowMillis),
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Monospace),
                                color = IlhamColors.GoldLight
                            )
                        }
                        IlhamDayProgressRing(progress = animatedDayProgress)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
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
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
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
                if (isFallbackDay) {
                    item {
                        Text(
                            text = if (isArabic) {
                                "ملاحظة: الشمس لا تصل اليوم إلى زاوية الفجر/العشاء (دوائر قطبية)؛ حُسبت المواقيت بقاعدة بديلة تقريبية — قد تختلف عن التقاويم المحلية."
                            } else {
                                "Note: today the sun never reaches the Fajr/Isha angle (polar region); times use an approximate fallback rule and may differ from local calendars."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                items(prayers) { prayer ->
                    val isEnabled = adhanStates[prayer.key] ?: false
                    val cardColor by animateColorAsState(
                        targetValue = if (prayer.isNext) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        label = "prayer_row_bg"
                    )

                    val isPast = !prayer.isNext && prayer.timeMillis <= nowMillis
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = if (prayer.isNext) {
                            BorderStroke(1.2.dp, IlhamColors.GoldAntique)
                        } else {
                            BorderStroke(
                                0.6.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = if (isPast) 0.25f else 0.45f)
                            )
                        },
                        colors = CardDefaults.cardColors(containerColor = cardColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) prayer.nameAr else prayer.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isPast) {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (prayer.isNext) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = IlhamColors.GoldContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IlhamKhatamStar(
                                                    modifier = Modifier.size(10.dp),
                                                    color = IlhamColors.GoldMuted
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isArabic) "القادمة" else "Next",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = IlhamColors.OnGoldContainer
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = prayer.formatted,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isPast) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPast) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = IlhamColors.EmeraldSoft.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                            if (prayer.key != "sunrise") {
                                IconButton(
                                    onClick = {
                                        val next = !isEnabled
                                        adhanStates[prayer.key] = next
                                        prefs.setAdhanEnabled(prayer.key, next)
                                        AdhanScheduler.scheduleUpcomingOccurrence(context, prayer.key)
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
                }

                item {
                    Card(
                        onClick = { onNavigate("challenges") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, IlhamColors.GoldAntique.copy(alpha = 0.65f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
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
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Text(
                                text = "${SmartChallengeEngine.TARGET_BANK_SIZE}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(0.8.dp, IlhamColors.GoldAntique.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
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
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                IconButton(onClick = { shareText("${dailyAyah.textArabic}\n[${dailyAyah.surahNameAr}: ${dailyAyah.ayahNumber}]") }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null)
                                }
                            }
                            IlhamOrnamentalDivider()
                            Text(
                                text = dailyAyah.textArabic,
                                style = MaterialTheme.typography.bodyLarge,
                                lineHeight = 28.sp
                            )
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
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
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                IconButton(onClick = { shareText("${dailyHadith.textArabic}\n[${dailyHadith.sourceBook}]") }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null)
                                }
                            }
                            Text(
                                text = dailyHadith.textArabic,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 25.sp
                            )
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
                        IlhamSectionHeader(
                            title = if (isArabic) "التحدي اليومي والأسبوعي" else "Daily & Weekly Challenges",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = (if (isArabic) "السلسلة: " else "Streak: ") + prefs.getDailyStreak(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(IlhamSampleRepository.challenges) { challenge ->
                    val done = challengeStates[challenge.id] ?: false
                    Card(
                        onClick = { onNavigate(challenge.targetRoute) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
}
