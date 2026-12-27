package com.ilham.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.MegaChallengeEngine
import com.ilham.app.data.PrayerLocationResolver
import com.ilham.app.ui.components.IlhamLiveCompassCard
import com.ilham.app.ui.components.IlhamQuickActionTile
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.components.IlhamSecurityStatusCard
import com.ilham.app.update.AppUpdateInfo
import com.ilham.app.update.IlhamUpdatePromptDialog
import com.ilham.app.update.InAppUpdateManager
import kotlinx.coroutines.launch

/**
 * Dedicated Tools & More hub separating secondary features for cleaner,
 * faster one-tap navigation across Ilham.
 */
@Composable
fun IlhamMoreHubScreen(
    isArabic: Boolean,
    cityId: String,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Qibla/compass follows the same effective location as prayer times.
    val resolvedLocation = remember(cityId) {
        PrayerLocationResolver.resolve(IlhamPreferences(context))
    }

    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var foundUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isArabic) "الأدوات والمزيد" else "Tools & More",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) {
                            "وصول سريع ومنظّم لكل مزايا إلهام"
                        } else {
                            "Quick, organized access to every Ilham feature"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "العبادات والتطوير" else "Worship & Growth")
            }

            item {
                IlhamQuickActionTile(
                    icon = Icons.Rounded.Mosque,
                    title = if (isArabic) "طريقة الصلاة والطهارة" else "Prayer & Wudu Guide",
                    subtitle = if (isArabic) "خطوات الوضوء والصلاة المفروضة والوتر والمسافر" else "Step-by-step Wudu, Fard, Witr & traveler prayer",
                    onClick = { onNavigate("prayer_guide") }
                )
            }

            item {
                IlhamQuickActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    title = if (isArabic) "التحديات الذكية" else "Smart Challenges",
                    subtitle = if (isArabic) "تحديات متجددة بدون تكرار يومياً" else "Daily non-repeating Islamic challenges",
                    badgeText = "${MegaChallengeEngine.TOTAL_CHALLENGES / 1000}K+",
                    onClick = { onNavigate("challenges") }
                )
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "القبلة والموقع" else "Qibla & Location")
            }

            item {
                IlhamLiveCompassCard(
                    latitude = resolvedLocation.latitude,
                    longitude = resolvedLocation.longitude,
                    isArabic = isArabic
                )
            }

            item {
                IlhamSectionHeader(title = if (isArabic) "التطبيق والحماية" else "App & Security")
            }

            item {
                IlhamQuickActionTile(
                    icon = Icons.Rounded.Settings,
                    title = if (isArabic) "الإعدادات الكاملة" else "Full Settings",
                    subtitle = if (isArabic) "29 لغة، القارئ، المؤذن، المواقيت، والمظهر" else "29 languages, reciter, muezzin, prayer & theme",
                    onClick = { onNavigate("settings") }
                )
            }

            item {
                IlhamQuickActionTile(
                    icon = Icons.Rounded.SystemUpdate,
                    title = if (isArabic) "فحص التحديثات" else "Check for Updates",
                    subtitle = updateStatus ?: if (isArabic) {
                        "الإصدار الحالي: ${InAppUpdateManager.currentVersionName(context)}"
                    } else {
                        "Current version: ${InAppUpdateManager.currentVersionName(context)}"
                    },
                    badgeText = if (checkingUpdate) (if (isArabic) "..." else "...") else null,
                    onClick = {
                        if (!checkingUpdate) {
                            checkingUpdate = true
                            updateStatus = null
                            scope.launch {
                                val info = InAppUpdateManager.checkForUpdate(context, force = true)
                                checkingUpdate = false
                                if (info != null && info.isNewer) {
                                    foundUpdate = info
                                } else {
                                    updateStatus = if (isArabic) "أنت على أحدث إصدار متاح." else "You are on the latest release."
                                }
                            }
                        }
                    }
                )
            }

            item {
                IlhamSecurityStatusCard(isArabic = isArabic)
            }
        }
    }
}
