package com.ilham.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.data.QuranAyah
import com.ilham.app.tasmee.TasmeeEngine
import com.ilham.app.tasmee.TasmeeRecognizer
import com.ilham.app.tasmee.TasmeeSensitivity
import com.ilham.app.tasmee.TasmeeWordState
import com.ilham.app.ui.components.IlhamHeroCard
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSettingsGroupCard
import com.ilham.app.ui.theme.IlhamColors

private val TasmeeGreen = Color(0xFF198754)
private val TasmeeAmber = Color(0xFFD99A00)
private val TasmeeRed = Color(0xFFC62828)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasmeeScreen(
    isArabic: Boolean,
    surahNameAr: String,
    ayahs: List<QuranAyah>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val maxAyah = ayahs.size.coerceAtLeast(1)

    var startAyah by remember { mutableIntStateOf(1) }
    var endAyah by remember { mutableIntStateOf(maxAyah.coerceAtMost(5)) }
    var hideVerses by remember { mutableStateOf(true) }
    var sensitivity by remember { mutableStateOf(TasmeeSensitivity.NORMAL) }

    val rangeAyahs = remember(ayahs, startAyah, endAyah) {
        ayahs.filter { it.numberInSurah in startAyah..endAyah }
    }

    var words by remember(rangeAyahs) { mutableStateOf(TasmeeEngine.buildWords(rangeAyahs)) }
    var cursor by remember(rangeAyahs) { mutableIntStateOf(0) }
    var isListening by remember { mutableStateOf(false) }
    var lastHeard by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // The recognizer is created once, so always read the latest composition
    // state through updated-state holders instead of captured values.
    val currentWords by rememberUpdatedState(words)
    val currentCursor by rememberUpdatedState(cursor)
    val currentSensitivity by rememberUpdatedState(sensitivity)

    val recognizer = remember {
        TasmeeRecognizer(
            context = context,
            onResult = { spoken, isFinal ->
                lastHeard = spoken
                // Partials are display-only; score the final result exactly once.
                if (isFinal) {
                    val (updated, nextCursor) = TasmeeEngine.applySpokenText(
                        words = currentWords,
                        cursor = currentCursor,
                        spokenText = spoken,
                        sensitivity = currentSensitivity
                    )
                    words = updated
                    cursor = nextCursor
                }
            },
            onErrorMessage = { msg -> errorMsg = msg },
            onListeningChanged = { listening -> isListening = listening }
        )
    }

    DisposableEffect(Unit) {
        onDispose { recognizer.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            errorMsg = null
            recognizer.start()
        } else {
            errorMsg = if (isArabic) "صلاحية الميكروفون مطلوبة للتسميع الصوتي." else "Microphone permission is required."
        }
    }

    val stats = remember(words) { TasmeeEngine.computeStats(words) }
    val progress = if (stats.total == 0) 0f else (stats.total - stats.remaining).toFloat() / stats.total.toFloat()

    IlhamScreenEntrance {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        recognizer.stop()
                        onBack()
                    }
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                }
                Column {
                    Text(
                        text = if (isArabic) "تسميع سورة $surahNameAr" else "Tasmee — $surahNameAr",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isArabic) "اقرأ غيباً وتظهر الكلمات وتُصحَّح بالألوان فورياً"
                        else "Recite from memory for live color-coded feedback",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            IlhamSettingsGroupCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "نطاق الآيات: $startAyah – $endAyah" else "Ayahs: $startAyah – $endAyah",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (startAyah > 1) startAyah -= 1
                                }
                            ) { Text("-بداية") }
                            OutlinedButton(
                                onClick = {
                                    if (endAyah < maxAyah) endAyah += 1
                                }
                            ) { Text("+نهاية") }
                            OutlinedButton(
                                onClick = {
                                    if (endAyah > startAyah) endAyah -= 1
                                }
                            ) { Text("-نهاية") }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TasmeeSensitivity.entries.forEach { level ->
                            FilterChip(
                                selected = sensitivity == level,
                                onClick = { sensitivity = level },
                                label = { Text(if (isArabic) level.labelAr else level.labelEn) }
                            )
                        }
                    }
                }
            }

            IlhamHeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "نسبة الإتقان" else "Accuracy",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${stats.accuracyPercent}%",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = IlhamColors.GoldLight
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = IlhamColors.GoldAntique,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) "صحيح: ${stats.correct}" else "Correct: ${stats.correct}",
                            color = Color(0xFF9BE7B8),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "تردد/تلميح: ${stats.uncertain}" else "Uncertain: ${stats.uncertain}",
                            color = IlhamColors.GoldLight,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "أخطاء: ${stats.errors}" else "Errors: ${stats.errors}",
                            color = Color(0xFFFFB4AB),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isArabic) {
                            "هذه النسبة تقارن النصّ المسموع بالنصّ القرآني فقط؛ لا تقيّم التجويد أو مخارج الحروف ولا تضمن صحّة التلاوة."
                        } else {
                            "This score only matches the recognized transcript against the Quran text; it does not assess Tajweed or articulation and does not guarantee recitation accuracy."
                        },
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(0.9.dp, IlhamColors.GoldAntique.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    words.forEach { word ->
                        val showText = !hideVerses || word.state != TasmeeWordState.HIDDEN
                        val bgColor = when (word.state) {
                            TasmeeWordState.HIDDEN -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            TasmeeWordState.CORRECT -> TasmeeGreen.copy(alpha = 0.18f)
                            TasmeeWordState.UNCERTAIN,
                            TasmeeWordState.HINTED -> TasmeeAmber.copy(alpha = 0.22f)
                            TasmeeWordState.ERROR -> TasmeeRed.copy(alpha = 0.20f)
                        }
                        val txtColor = when (word.state) {
                            TasmeeWordState.HIDDEN -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            TasmeeWordState.CORRECT -> TasmeeGreen
                            TasmeeWordState.UNCERTAIN,
                            TasmeeWordState.HINTED -> TasmeeAmber
                            TasmeeWordState.ERROR -> TasmeeRed
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .clickable {
                                    val nextState = if (word.state == TasmeeWordState.HIDDEN) {
                                        TasmeeWordState.CORRECT
                                    } else {
                                        TasmeeWordState.ERROR
                                    }
                                    words = words.map {
                                        if (it.index == word.index) it.copy(state = nextState) else it
                                    }
                                    if (word.index >= cursor) {
                                        cursor = (word.index + 1).coerceAtMost(words.size)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (showText) word.original else "••••",
                                color = txtColor,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (isListening) {
                            recognizer.stop()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = null
                    )
                    Text(
                        if (isListening) {
                            if (isArabic) " إيقاف التسميع" else " Stop"
                        } else {
                            if (isArabic) " ابدأ التسميع" else " Start Tasmee"
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (cursor < words.size) {
                            val target = cursor
                            words = words.map {
                                if (it.index == target) it.copy(state = TasmeeWordState.HINTED) else it
                            }
                            cursor = target + 1
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null)
                    Text(if (isArabic) " تلميح" else " Hint")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { hideVerses = !hideVerses },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (hideVerses) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null
                    )
                    Text(
                        if (hideVerses) {
                            if (isArabic) " إظهار الكلمات" else " Show Words"
                        } else {
                            if (isArabic) " إخفاء الكلمات" else " Hide Words"
                        }
                    )
                }
                OutlinedButton(
                    onClick = {
                        recognizer.stop()
                        words = TasmeeEngine.buildWords(rangeAyahs)
                        cursor = 0
                        lastHeard = ""
                        errorMsg = null
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Text(if (isArabic) " إعادة الجلسة" else " Reset")
                }
            }

            if (lastHeard.isNotBlank()) {
                Text(
                    text = if (isArabic) "آخر ما سُمِع: $lastHeard" else "Heard: $lastHeard",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (stats.total > 0 && stats.remaining == 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.3.dp, TasmeeGreen),
                    colors = CardDefaults.cardColors(containerColor = TasmeeGreen.copy(alpha = 0.12f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isArabic) "اكتملت جلسة التسميع!" else "Tasmee Session Complete!",
                            style = MaterialTheme.typography.titleMedium,
                            color = TasmeeGreen
                        )
                        Text(
                            text = if (isArabic) {
                                "النسبة: ${stats.accuracyPercent}% • صحيح: ${stats.correct} • أخطاء: ${stats.errors} • تردد: ${stats.uncertain} • تلميح: ${stats.hinted}"
                            } else {
                                "Accuracy: ${stats.accuracyPercent}% • Correct: ${stats.correct} • Errors: ${stats.errors} • Uncertain: ${stats.uncertain} • Hinted: ${stats.hinted}"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
