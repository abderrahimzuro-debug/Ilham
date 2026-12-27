package com.ilham.app.ui.screens

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ilham.app.adhan.AdhanScheduler
import com.ilham.app.data.AdhanVoices
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.PrayerLocationResolver
import com.ilham.app.data.PrayerTimesCalculator
import com.ilham.app.data.QuranContentRepository
import com.ilham.app.sensors.LocationAndCompassHelper
import com.ilham.app.i18n.IlhamLanguageRegistry
import com.ilham.app.ui.components.IlhamLanguageSelectorCard
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.components.IlhamSecurityStatusCard
import com.ilham.app.ui.components.IlhamSettingsGroupCard
import com.ilham.app.ui.components.RecitationSettingsSection
import com.ilham.app.update.AppUpdateInfo
import com.ilham.app.update.IlhamUpdatePromptDialog
import com.ilham.app.update.InAppUpdateManager
import kotlinx.coroutines.launch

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
    onReciterChanged: (String) -> Unit,
    selectedLanguageCode: String = if (isArabic) "ar" else "en",
    onLanguageSelected: (String) -> Unit = { onToggleLanguage() },
    onOpenPrayerGuide: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { IlhamPreferences(context) }
    val scope = rememberCoroutineScope()

    var selectedAdhanVoice by remember { mutableStateOf(prefs.adhanVoiceId) }
    var useAutoLocation by remember { mutableStateOf(prefs.useAutoLocation) }
    var locationStatus by remember { mutableStateOf<String?>(null) }

    fun enableAutoLocation() {
        useAutoLocation = true
        prefs.useAutoLocation = true
        locationStatus = if (isArabic) "جارٍ الحصول على موقعك الفلكي…" else "Getting your location…"
        PrayerLocationResolver.requestAndStoreLocation(context) { ok ->
            locationStatus = if (ok) {
                if (isArabic) "تم حفظ الموقع. ستُحسب المواقيت منه." else "Location saved. Prayer times now use it."
            } else {
                if (isArabic) {
                    "تعذّر الحصول على موقع دقيق الآن؛ جرّب فتح GPS أو اضغط «تحديث الموقع» لاحقًا."
                } else {
                    "Couldn't get an accurate fix right now; enable GPS or tap “Refresh location” later."
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            enableAutoLocation()
        } else {
            useAutoLocation = false
            prefs.useAutoLocation = false
            locationStatus = if (isArabic) {
                "تم رفض إذن الموقع. فعّله من إعدادات النظام ثم أعد المحاولة."
            } else {
                "Location permission denied. Enable it in system Settings, then try again."
            }
        }
    }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var foundUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val currentLang = remember(selectedLanguageCode) {
        IlhamLanguageRegistry.languageByCode(selectedLanguageCode)
    }

    foundUpdate?.let { info ->
        IlhamUpdatePromptDialog(
            updateInfo = info,
            isArabic = isArabic,
            onApproveDownload = {
                foundUpdate = null
                InAppUpdateManager.openDownloadUrl(context, info.downloadUrl)
            },
            onDismissLater = {
                InAppUpdateManager.dismissVersion(context, info.latestVersion)
                foundUpdate = null
            }
        )
    }

    IlhamScreenEntrance {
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
                IlhamSectionHeader(title = if (isArabic) "التلاوة والمتابعة" else "Recitation & Tracking")
            }

            item {
                RecitationSettingsSection()
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "المظهر واللغة" else "Appearance & Language")
            }

            item {
                IlhamSettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "لغة الواجهة" else "UI Language",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${currentLang.nativeName} • " +
                                    if (isArabic) "(لا تشمل المصحف أو الحديث)" else "(Mushaf & Hadith stay in Arabic)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !isArabic,
                            onCheckedChange = { onToggleLanguage() }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { showLanguagePicker = !showLanguagePicker }) {
                            Text(
                                if (showLanguagePicker) {
                                    if (isArabic) "إخفاء اللغات" else "Hide Languages"
                                } else {
                                    if (isArabic) "اختيار من 29 لغة" else "Choose from 29 Languages"
                                }
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                AnimatedVisibility(visible = showLanguagePicker) {
                    IlhamLanguageSelectorCard(
                        selectedCode = selectedLanguageCode,
                        isArabic = isArabic,
                        onSelectLanguage = { code ->
                            onLanguageSelected(code)
                            showLanguagePicker = false
                        }
                    )
                }
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "الدليل والتحديثات والحماية" else "Guide, Updates & Security")
            }

            item {
                IlhamSettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "دليل طريقة الصلاة والطهارة" else "Prayer & Wudu Guide",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = onOpenPrayerGuide) {
                            Text(if (isArabic) "فتح" else "Open")
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) {
                                "التحديثات (الإصدار الحالي: ${InAppUpdateManager.currentVersionName(context)})"
                            } else {
                                "Updates (Current: ${InAppUpdateManager.currentVersionName(context)})"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedButton(
                            enabled = !checkingUpdate,
                            onClick = {
                                checkingUpdate = true
                                updateStatus = null
                                scope.launch {
                                    val info = InAppUpdateManager.checkForUpdate(context, force = true)
                                    checkingUpdate = false
                                    if (info != null && info.isNewer) {
                                        foundUpdate = info
                                    } else {
                                        updateStatus = if (isArabic) {
                                            "لا يوجد إصدار أحدث حالياً."
                                        } else {
                                            "No newer release found."
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(
                                if (checkingUpdate) {
                                    if (isArabic) "جارٍ الفحص..." else "Checking..."
                                } else {
                                    if (isArabic) "فحص التحديثات الآن" else "Check for Updates"
                                }
                            )
                        }
                        updateStatus?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                IlhamSecurityStatusCard(isArabic = isArabic)
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "مواقيت الصلاة والأذان" else "Prayer Times & Adhan")
            }

            item {
                IlhamSettingsGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "الموقع الفلكي التلقائي (GPS)" else "Auto Location (GPS)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isArabic) {
                                    if (useAutoLocation) "مفعّل: المواقيت من موقعك الحالي" else "معطّل: المواقيت من المدينة المختارة بالأسفل"
                                } else {
                                    if (useAutoLocation) "On: times come from your current location" else "Off: times come from the city below"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = useAutoLocation,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (LocationAndCompassHelper.hasLocationPermission(context)) {
                                        enableAutoLocation()
                                    } else {
                                        // Permission is requested only here, when
                                        // the user explicitly turns GPS mode on.
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                } else {
                                    useAutoLocation = false
                                    prefs.useAutoLocation = false
                                    locationStatus = null
                                }
                            }
                        )
                    }
                    if (useAutoLocation) {
                        Text(
                            text = if (isArabic) {
                                "سيُطلب إذن الموقع عند التفعيل فقط. عند اختيار مدينة بالأسفل سيُعطّل GPS تلقائيًا."
                            } else {
                                "Location permission is requested only when you turn this on. Picking a city below turns GPS off automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { enableAutoLocation() },
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(if (isArabic) "تحديث الموقع الآن" else "Refresh Location")
                        }
                    }
                    locationStatus?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (!LocationAndCompassHelper.hasLocationPermission(context)) {
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = android.net.Uri.parse("package:" + context.packageName)
                                        }
                                    )
                                },
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(if (isArabic) "فتح إعدادات التطبيق" else "Open App Settings")
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hanafiAsr,
                            onCheckedChange = { onToggleHanafiAsr() }
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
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
                                style = MaterialTheme.typography.bodySmall,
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
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        if (!AdhanScheduler.canScheduleExactAlarms(context)) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = if (isArabic) {
                                    "إذن المنبّهات الدقيقة غير مفعّل: قد يتأخر الأذان عن وقته بسبب توفير الطاقة. فعّله من إعدادات النظام."
                                } else {
                                    "Exact alarm permission is off: the adhan may be delayed by battery optimization. Enable it in system Settings."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = { AdhanScheduler.openExactAlarmSettings(context) }) {
                                Text(if (isArabic) "فتح إعدادات المنبّهات الدقيقة" else "Open Exact Alarm Settings")
                            }
                        }
                    }
                }
            }

            item {
                IlhamSettingsGroupCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isArabic) "إشعارات الأذان" else "Adhan Notifications",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) {
                                "إذا أوقفت الإشعارات، فعّلها من إعدادات النظام حتى يصلك تنبيه الأذان."
                            } else {
                                "If notifications are off, enable them in system Settings so the adhan alert can reach you."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                            )
                        }) {
                            Text(if (isArabic) "فتح إعدادات الإشعارات" else "Open Notification Settings")
                        }
                    }
                }
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "صوت المؤذن للأذان" else "Adhan Voice (Muezzin)")
            }

            items(AdhanVoices.list, key = { it.id }) { voice ->
                Card(
                    onClick = {
                        selectedAdhanVoice = voice.id
                        prefs.adhanVoiceId = voice.id
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                IlhamSectionHeader(title = if (isArabic) "قارئ القرآن الافتراضي" else "Default Quran Reciter")
            }

            items(QuranContentRepository.reciters, key = { it.id }) { reciter ->
                Card(
                    onClick = { onReciterChanged(reciter.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                IlhamSectionHeader(title = if (isArabic) "طريقة حساب مواقيت الصلاة" else "Prayer Calculation Method")
            }

            items(PrayerTimesCalculator.methods, key = { it.id }) { method ->
                Card(
                    onClick = { onMethodChanged(method.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                IlhamSectionHeader(title = if (isArabic) "المدينة لمواقيت الصلاة" else "City for Prayer Times")
            }

            items(PrayerTimesCalculator.cities, key = { it.id }) { city ->
                Card(
                    onClick = {
                        onCityChanged(city.id)
                        // Choosing a city manually turns GPS mode off so the
                        // two location sources never silently fight.
                        if (useAutoLocation) {
                            useAutoLocation = false
                            prefs.useAutoLocation = false
                            locationStatus = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = city.id == cityId,
                            onClick = {
                                onCityChanged(city.id)
                                if (useAutoLocation) {
                                    useAutoLocation = false
                                    prefs.useAutoLocation = false
                                    locationStatus = null
                                }
                            }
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
}
