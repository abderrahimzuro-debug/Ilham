package com.ilham.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSampleRepository

@Composable
fun AzkarScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences
) {
    val allLabel = if (isArabic) "الكل" else "All"
    val categories = remember(isArabic) {
        listOf(allLabel) + IlhamSampleRepository.adhkar.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf(allLabel) }

    val counters = remember {
        mutableStateMapOf<Int, Int>().apply {
            IlhamSampleRepository.adhkar.forEach { put(it.id, prefs.getDhikrCount(it.id)) }
        }
    }

    val visibleItems = remember(selectedCategory, allLabel) {
        if (selectedCategory == allLabel) IlhamSampleRepository.adhkar
        else IlhamSampleRepository.adhkar.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "الأذكار والأدعية" else "Adhkar & Duas",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }
        }

        items(visibleItems, key = { it.id }) { item ->
            val current = counters[item.id] ?: 0
            val completed = current >= item.targetCount
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (completed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = item.textArabic,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$current / ${item.targetCount}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    counters[item.id] = 0
                                    prefs.setDhikrCount(item.id, 0)
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                            }
                            Button(
                                onClick = {
                                    if (current < item.targetCount) {
                                        val next = current + 1
                                        counters[item.id] = next
                                        prefs.setDhikrCount(item.id, next)
                                    }
                                }
                            ) {
                                Text(if (isArabic) "تسبيح" else "Count")
                            }
                        }
                    }
                }
            }
        }
    }
}
