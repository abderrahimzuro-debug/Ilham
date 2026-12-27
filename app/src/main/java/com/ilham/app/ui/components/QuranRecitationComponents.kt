package com.ilham.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.audio.QuranPlaybackPreferences
import com.ilham.app.audio.QuranPlaybackState
import com.ilham.app.audio.QuranWordTracker

/**
 * Top-of-Surah playback control card that reliably starts full-Surah recitation,
 * displays live ayah progress, and provides Pause/Resume, Stop, and Next Surah controls.
 */
@Composable
fun FullSurahPlaybackCard(
    surahNumber: Int,
    surahName: String,
    playbackState: QuranPlaybackState,
    onPlayFullSurah: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onNextSurah: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isThisSurahActive = playbackState.surahNumber == surahNumber &&
        (playbackState.isPlaying || playbackState.isPaused || playbackState.isLoading)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isThisSurahActive) {
                            "جاري تلاوة $surahName"
                        } else {
                            "تلاوة السورة كاملة"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isThisSurahActive && playbackState.currentAyahNumber > 0) {
                        Text(
                            text = "الآية ${playbackState.currentAyahNumber} من ${playbackState.totalAyahs}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Text(
                            text = "تشغيل متواصل مع تتبّع الكلمات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (playbackState.isLoading && playbackState.surahNumber == surahNumber) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp
                    )
                } else if (!isThisSurahActive) {
                    Button(onClick = onPlayFullSurah) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "تلاوة السورة كاملة"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "تشغيل")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) {
                                    Icons.Default.Pause
                                } else {
                                    Icons.Default.PlayArrow
                                },
                                contentDescription = if (playbackState.isPlaying) "إيقاف مؤقت" else "استئناف"
                            )
                        }
                        if (surahNumber < 114) {
                            IconButton(onClick = onNextSurah) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "السورة التالية"
                                )
                            }
                        }
                        IconButton(onClick = onStop) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "إيقاف"
                            )
                        }
                    }
                }
            }

            if (isThisSurahActive && playbackState.durationMs > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                val progress = (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            playbackState.errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Renders an ayah with real-time RTL word-by-word highlighting when active.
 */
@Composable
fun WordTrackedAyahText(
    ayahText: String,
    isActiveAyah: Boolean,
    activeWordIndex: Int,
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier
) {
    val words = remember(ayahText) { QuranWordTracker.splitWords(ayahText) }
    val highlightBg = MaterialTheme.colorScheme.primaryContainer
    val highlightFg = MaterialTheme.colorScheme.primary

    val annotated = remember(words, isActiveAyah, activeWordIndex, highlightBg, highlightFg) {
        buildAnnotatedString {
            words.forEachIndexed { index, word ->
                if (index > 0) append(" ")
                val start = length
                append(word)
                val end = length
                if (isActiveAyah && index == activeWordIndex) {
                    addStyle(
                        style = SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.Bold
                        ),
                        start = start,
                        end = end
                    )
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = annotated,
            modifier = modifier.fillMaxWidth(),
            fontSize = fontSize,
            lineHeight = fontSize * 1.85f,
            textAlign = TextAlign.Right
        )
    }
}

/**
 * Ready-to-embed Settings card for background/lock-screen playback,
 * auto-advance to the next Surah, and word-by-word tracking.
 */
@Composable
fun RecitationSettingsSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember(context) { QuranPlaybackPreferences(context) }

    var keepInBackground by remember { mutableStateOf(prefs.isKeepPlayingInBackgroundEnabled()) }
    var autoNextSurah by remember { mutableStateOf(prefs.isAutoNextSurahEnabled()) }
    var wordTracking by remember { mutableStateOf(prefs.isWordTrackingEnabled()) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "إعدادات التلاوة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            RecitationToggleRow(
                title = "استمرار التلاوة بعد قفل الشاشة",
                subtitle = "إبقاء التطبيق يشغّل الصوت في الخلفية مع إشعار تحكم",
                checked = keepInBackground,
                onCheckedChange = { enabled ->
                    keepInBackground = enabled
                    prefs.setKeepPlayingInBackgroundEnabled(enabled)
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            RecitationToggleRow(
                title = "الانتقال التلقائي إلى السورة التالية",
                subtitle = "بدء تلاوة السورة الموالية فور انتهاء السورة الحالية",
                checked = autoNextSurah,
                onCheckedChange = { enabled ->
                    autoNextSurah = enabled
                    prefs.setAutoNextSurahEnabled(enabled)
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            RecitationToggleRow(
                title = "تتبّع الكلمات أثناء التلاوة",
                subtitle = "تظليل كل كلمة تلقائياً مع تقدّم التلاوة",
                checked = wordTracking,
                onCheckedChange = { enabled ->
                    wordTracking = enabled
                    prefs.setWordTrackingEnabled(enabled)
                }
            )
        }
    }
}

@Composable
private fun RecitationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
