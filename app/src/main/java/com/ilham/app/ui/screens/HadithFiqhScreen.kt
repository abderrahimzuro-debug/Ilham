package com.ilham.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilham.app.data.IlhamSampleRepository
import com.ilham.app.data.IlhamSearchEngine

@Composable
fun HadithFiqhScreen(isArabic: Boolean) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBook by remember { mutableStateOf("الكل") }
    var expandedFiqhId by remember { mutableStateOf<Int?>(null) }

    val tabs = if (isArabic) listOf("الأحاديث الصحيحة", "أحكام الشريعة") else listOf("Authentic Hadith", "Sharia Rulings")
    val books = listOf("الكل", "صحيح البخاري", "صحيح مسلم")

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

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${hadith.sourceBook} — ${hadith.chapter}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = hadith.textArabic,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(filteredFiqh, key = { it.id }) { topic ->
                    val expanded = expandedFiqhId == topic.id
                    val details = if (isArabic) topic.detailsAr else topic.detailsEn
                    Card(
                        onClick = { expandedFiqhId = if (expanded) null else topic.id },
                        modifier = Modifier.fillMaxWidth()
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
                                style = MaterialTheme.typography.bodyMedium
                            )
                            AnimatedVisibility(visible = expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
