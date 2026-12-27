package com.ilham.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.data.IlhamSampleRepository
import com.ilham.app.data.IlhamSearchEngine
import com.ilham.app.ui.components.IlhamOrnamentalDivider
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSettingsGroupCard
import com.ilham.app.ui.theme.IlhamColors
import java.util.Locale

@Composable
fun HadithFiqhScreen(isArabic: Boolean) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf("الكل") }
    var expandedFiqhId by remember { mutableStateOf<Int?>(null) }

    var zakatCashInput by remember { mutableStateOf("") }
    var zakatNisabInput by remember { mutableStateOf("") }

    val tabs = if (isArabic) listOf("الأحاديث الصحيحة", "أحكام الشريعة") else listOf("Authentic Hadith", "Sharia Rulings")
    val books = listOf("الكل", "صحيح البخاري", "صحيح مسلم")

    fun copyText(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("hadith", text))
    }

    fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    val filteredHadiths = remember(searchQuery, selectedBook) {
        val q = IlhamSearchEngine.normalizeArabic(searchQuery)
        IlhamSampleRepository.authenticHadiths.filter { h ->
            val matchBook = selectedBook == "الكل" || h.sourceBook == selectedBook
            val matchQuery = q.isEmpty() ||
                IlhamSearchEngine.normalizeArabic(h.textArabic).contains(q) ||
                IlhamSearchEngine.normalizeArabic(h.chapter).contains(q) ||
                IlhamSearchEngine.normalizeArabic(h.sourceBook).contains(q)
            matchBook && matchQuery
        }
    }

    val filteredFiqh = remember(searchQuery) {
        val q = IlhamSearchEngine.normalizeArabic(searchQuery)
        if (q.isEmpty()) IlhamSampleRepository.fiqhTopics
        else IlhamSampleRepository.fiqhTopics.filter {
            IlhamSearchEngine.normalizeArabic(it.titleAr).contains(q) ||
                it.titleEn.lowercase().contains(q) ||
                IlhamSearchEngine.normalizeArabic(it.summaryAr).contains(q)
        }
    }

    IlhamScreenEntrance {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = {
                            Text(if (isArabic) "بحث في الأحاديث أو الأحكام..." else "Search Hadith or rulings...")
                        }
                    )
                }

                if (selectedTab == 0) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(books) { book ->
                                FilterChip(
                                    selected = selectedBook == book,
                                    onClick = { selectedBook = book },
                                    label = { Text(book) }
                                )
                            }
                        }
                    }

                    // Authentic Hadith text strictly stays in Arabic regardless of UI language.
                    items(filteredHadiths, key = { it.id }) { hadith ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(0.7.dp, IlhamColors.GoldAntique.copy(alpha = 0.35f)),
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
                                        text = "${hadith.sourceBook} — ${hadith.chapter}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Row {
                                        IconButton(onClick = { copyText("${hadith.textArabic}\n[${hadith.sourceBook}]") }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                                        }
                                        IconButton(onClick = { shareText("${hadith.textArabic}\n[${hadith.sourceBook} — ${hadith.chapter}]") }) {
                                            Icon(Icons.Rounded.Share, contentDescription = null)
                                        }
                                    }
                                }
                                IlhamOrnamentalDivider()
                                Text(
                                    text = hadith.textArabic,
                                    style = MaterialTheme.typography.bodyLarge,
                                    lineHeight = 27.sp
                                )
                            }
                        }
                    }
                } else {
                    item {
                        val cash = zakatCashInput.toDoubleOrNull() ?: 0.0
                        val nisab = zakatNisabInput.toDoubleOrNull() ?: 0.0
                        // Finite guard: a pasted "Infinity" previously rendered
                        // literally as the amount due. Negative/garbage parses
                        // collapse to 0, which the guard also covers.
                        val due = if (cash.isFinite() && nisab.isFinite() && cash > 0.0 && (nisab <= 0.0 || cash >= nisab)) cash * 0.025 else 0.0

                        // Paste-proof decimal filter (digits + at most one dot);
                        // the Decimal keyboard alone does not stop pasted text
                        // such as "Infinity" or "1e6" from reaching the parser.
                        val sanitizeDecimal: (String) -> String = { raw ->
                            val filtered = raw.filter { it in '0'..'9' || it == '.' }
                            if (filtered.count { it == '.' } <= 1) filtered else filtered.substringBeforeLast('.')
                        }

                        IlhamSettingsGroupCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isArabic) "حاسبة الزكاة (2.5%)" else "Zakat Calculator (2.5%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = zakatCashInput,
                                    onValueChange = { zakatCashInput = sanitizeDecimal(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    label = { Text(if (isArabic) "إجمالي المال المدخر" else "Total savings") }
                                )
                                OutlinedTextField(
                                    value = zakatNisabInput,
                                    onValueChange = { zakatNisabInput = sanitizeDecimal(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    label = { Text(if (isArabic) "النصاب الحالي (اختياري)" else "Current Nisab (optional)") }
                                )
                                IlhamOrnamentalDivider()
                                Text(
                                    text = if (isArabic) {
                                        "مقدار الزكاة المستحقة: ${String.format(Locale.US, "%.2f", due)}"
                                    } else {
                                        "Zakat Due: ${String.format(Locale.US, "%.2f", due)}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    items(filteredFiqh, key = { it.id }) { topic ->
                        val expanded = expandedFiqhId == topic.id
                        val details = if (isArabic) topic.detailsAr else topic.detailsEn
                        Card(
                            onClick = { expandedFiqhId = if (expanded) null else topic.id },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = if (expanded) {
                                BorderStroke(1.2.dp, IlhamColors.GoldAntique)
                            } else {
                                BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isArabic) topic.titleAr else topic.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isArabic) topic.summaryAr else topic.summaryEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AnimatedVisibility(visible = expanded) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IlhamOrnamentalDivider()
                                        details.forEach { point ->
                                            Text(
                                                text = "• $point",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
