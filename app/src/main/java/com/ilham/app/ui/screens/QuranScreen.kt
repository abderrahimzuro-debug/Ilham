package com.ilham.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.audio.QuranAudioController
import com.ilham.app.audio.QuranPlaybackPreferences
import com.ilham.app.audio.TrackedAyah
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSearchEngine
import com.ilham.app.data.QuranAyah
import com.ilham.app.data.QuranCatalog
import com.ilham.app.data.QuranContentRepository
import com.ilham.app.ui.components.FullSurahPlaybackCard
import com.ilham.app.ui.components.IlhamOrnamentalDivider
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.components.IlhamSettingsGroupCard
import com.ilham.app.ui.components.WordTrackedAyahText
import com.ilham.app.ui.theme.IlhamColors

@Composable
fun QuranScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences,
    reciterId: String
) {
    val context = LocalContext.current
    val playbackPrefs = remember(context) { QuranPlaybackPreferences(context) }
    val playbackState by QuranAudioController.state.collectAsState()
    val reciter = remember(reciterId) { QuranContentRepository.reciterById(reciterId) }

    var repeatCount by remember { mutableIntStateOf(prefs.memorizationRepeatCount) }
    var fontSizeSp by remember { mutableIntStateOf(prefs.quranFontSizeSp) }
    var playbackSpeed by remember { mutableFloatStateOf(prefs.audioSpeed) }
    var bookmarks by remember { mutableStateOf(prefs.getBookmarks()) }
    var showBookmarkedOnly by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedSurahNumber by remember { mutableStateOf<Int?>(null) }
    var showTasmeeMode by remember { mutableStateOf(false) }
    var ayahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(reciterId) {
        playbackPrefs.setSelectedReciterId(reciterId)
    }
    LaunchedEffect(playbackSpeed) {
        playbackPrefs.setPlaybackSpeed(playbackSpeed)
        QuranAudioController.setPlaybackSpeed(playbackSpeed)
    }

    DisposableEffect(Unit) {
        QuranAudioController.setOnSurahChangedListener { nextSurah ->
            prefs.lastSurahNumber = nextSurah
            selectedSurahNumber = nextSurah
        }
        onDispose {
            QuranAudioController.setOnSurahChangedListener(null)
            if (!playbackPrefs.isKeepPlayingInBackgroundEnabled()) {
                QuranAudioController.stop(context)
            }
        }
    }

    LaunchedEffect(selectedSurahNumber) {
        val number = selectedSurahNumber ?: return@LaunchedEffect
        isLoading = true
        statusMessage = null
        val result = QuranContentRepository.loadSurahAyahs(context, number)
        isLoading = false
        result.onSuccess { ayahs = it }
            .onFailure {
                ayahs = emptyList()
                statusMessage = if (isArabic) {
                    "تعذر تحميل نص السورة دون إنترنت. اتصل مرة واحدة وسيُحفظ تلقائياً."
                } else {
                    "Connect once to load and cache this Surah for offline reading."
                }
            }
    }

    LaunchedEffect(playbackState.surahNumber, playbackState.currentAyahIndex, showBookmarkedOnly) {
        val activeSurah = selectedSurahNumber ?: return@LaunchedEffect
        if (!showBookmarkedOnly &&
            playbackState.surahNumber == activeSurah &&
            playbackState.currentAyahIndex >= 0 &&
            playbackState.isFullSurahMode
        ) {
            val headerOffset = if (activeSurah != 1 && activeSurah != 9) 4 else 3
            val targetItem = headerOffset + playbackState.currentAyahIndex
            try {
                listState.animateScrollToItem(targetItem)
            } catch (_: Exception) {
            }
        }
    }

    fun copyText(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("ayah", text))
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    val selectedSurah = selectedSurahNumber?.let { num ->
        QuranCatalog.allSurahs.firstOrNull { it.number == num }
    }

    if (selectedSurah != null && showTasmeeMode && ayahs.isNotEmpty()) {
        TasmeeScreen(
            isArabic = isArabic,
            surahNameAr = selectedSurah.nameArabic,
            ayahs = ayahs,
            onBack = { showTasmeeMode = false }
        )
        return
    }

    if (selectedSurah != null) {
        val displayedAyahs = if (showBookmarkedOnly) {
            ayahs.filter { bookmarks.contains("${selectedSurah.number}:${it.numberInSurah}") }
        } else {
            ayahs
        }

        val trackedAyahs = remember(ayahs) {
            ayahs.map { TrackedAyah(it.numberInSurah, it.globalNumber, it.text) }
        }

        IlhamScreenEntrance {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                showTasmeeMode = false
                                selectedSurahNumber = null
                            }
                        ) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                        }
                        Column {
                            Text(
                                text = "سُورَةُ ${selectedSurah.nameArabic}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isArabic) "القارئ: ${reciter.nameAr}" else "Reciter: ${reciter.nameEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                item {
                    FullSurahPlaybackCard(
                        surahNumber = selectedSurah.number,
                        surahName = "سورة ${selectedSurah.nameArabic}",
                        playbackState = playbackState,
                        onPlayFullSurah = {
                            statusMessage = null
                            if (trackedAyahs.isNotEmpty()) {
                                QuranAudioController.playFullSurah(
                                    context = context,
                                    surahNumber = selectedSurah.number,
                                    surahName = "سورة ${selectedSurah.nameArabic}",
                                    ayahs = trackedAyahs,
                                    startIndex = 0,
                                    reciterId = reciterId
                                )
                            } else {
                                statusMessage = if (isArabic) {
                                    "حمّل آيات السورة أولاً لبدء التلاوة."
                                } else {
                                    "Load the Surah ayahs first to start recitation."
                                }
                            }
                        },
                        onTogglePlayPause = { QuranAudioController.togglePlayPause(context) },
                        onStop = { QuranAudioController.stop(context) },
                        onNextSurah = { QuranAudioController.skipNextSurah(context) }
                    )
                }

                item {
                    IlhamSettingsGroupCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        QuranAudioController.stop(context)
                                        if (ayahs.isNotEmpty()) {
                                            showTasmeeMode = true
                                        } else {
                                            statusMessage = if (isArabic) {
                                                "حمّل آيات السورة أولاً لبدء التسميع."
                                            } else {
                                                "Load the Surah ayahs first to start Tasmee."
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null)
                                    Text(if (isArabic) " تسميع" else " Tasmee")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = if (repeatCount >= 10) 1 else repeatCount + 1
                                        repeatCount = next
                                        prefs.memorizationRepeatCount = next
                                    }
                                ) {
                                    Icon(Icons.Rounded.Repeat, contentDescription = null)
                                    Text(" ${repeatCount}x")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = when (playbackSpeed) {
                                            0.75f -> 1.0f
                                            1.0f -> 1.25f
                                            else -> 0.75f
                                        }
                                        playbackSpeed = next
                                        prefs.audioSpeed = next
                                    }
                                ) { Text("${playbackSpeed}x") }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val next = (fontSizeSp - 2).coerceAtLeast(14)
                                        fontSizeSp = next
                                        prefs.quranFontSizeSp = next
                                    }
                                ) { Text("A-") }
                                OutlinedButton(
                                    onClick = {
                                        val next = (fontSizeSp + 2).coerceAtMost(30)
                                        fontSizeSp = next
                                        prefs.quranFontSizeSp = next
                                    }
                                ) { Text("A+") }
                                FilterChip(
                                    selected = showBookmarkedOnly,
                                    onClick = { showBookmarkedOnly = !showBookmarkedOnly },
                                    label = { Text(if (isArabic) "المحفوظة فقط" else "Bookmarked") }
                                )
                            }
                            statusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    if (!showBookmarkedOnly && selectedSurah.number != 1 && selectedSurah.number != 9) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IlhamOrnamentalDivider()
                                Text(
                                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = (fontSizeSp + 2).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IlhamOrnamentalDivider()
                            }
                        }
                    }

                    // Mushaf text strictly stays in Arabic regardless of UI language setting.
                    itemsIndexed(displayedAyahs, key = { _, item -> item.globalNumber }) { _, ayah ->
                        val bookmarked = bookmarks.contains("${selectedSurah.number}:${ayah.numberInSurah}")
                        val isActiveAyah = playbackState.surahNumber == selectedSurah.number &&
                            playbackState.currentAyahNumber == ayah.numberInSurah &&
                            (playbackState.isPlaying || playbackState.isPaused)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = if (isActiveAyah) {
                                BorderStroke(1.5.dp, IlhamColors.GoldAntique)
                            } else {
                                BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActiveAyah) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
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
                                        text = "آية ${ayah.numberInSurah}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isActiveAyah) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        }
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                prefs.toggleBookmark(selectedSurah.number, ayah.numberInSurah)
                                                bookmarks = prefs.getBookmarks()
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { copyText("${ayah.text} [${selectedSurah.nameArabic}: ${ayah.numberInSurah}]") }
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                        }
                                        IconButton(
                                            onClick = { shareText("${ayah.text}\n[سورة ${selectedSurah.nameArabic}: ${ayah.numberInSurah}]") }
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null)
                                        }
                                        IconButton(
                                            onClick = {
                                                statusMessage = null
                                                QuranAudioController.playSingleAyah(
                                                    context = context,
                                                    surahNumber = selectedSurah.number,
                                                    surahName = "سورة ${selectedSurah.nameArabic}",
                                                    ayah = TrackedAyah(ayah.numberInSurah, ayah.globalNumber, ayah.text),
                                                    reciterId = reciterId
                                                )
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                WordTrackedAyahText(
                                    ayahText = ayah.text,
                                    isActiveAyah = isActiveAyah,
                                    activeWordIndex = if (isActiveAyah) playbackState.activeWordIndex else -1,
                                    fontSize = fontSizeSp.sp
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val lastSurah = remember(prefs.lastSurahNumber) {
        QuranCatalog.allSurahs.firstOrNull { it.number == prefs.lastSurahNumber } ?: QuranCatalog.allSurahs.first()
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

    IlhamScreenEntrance {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                IlhamSectionHeader(
                    title = if (isArabic) "فهرس المصحف (114 سورة)" else "Mushaf Index (114 Surahs)"
                )
            }

            item {
                Card(
                    onClick = { selectedSurahNumber = lastSurah.number },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, IlhamColors.GoldAntique.copy(alpha = 0.55f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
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
                                text = if (isArabic) "متابعة القراءة" else "Continue Reading",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "سورة ${lastSurah.nameArabic}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isArabic) "المحفوظات: ${bookmarks.size}" else "Saved: ${bookmarks.size}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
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
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
