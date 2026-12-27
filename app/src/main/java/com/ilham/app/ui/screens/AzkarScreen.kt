package com.ilham.app.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.IlhamSampleRepository
import com.ilham.app.ui.components.IlhamHeroCard
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.theme.IlhamColors

@Composable
fun AzkarScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val allLabel = if (isArabic) "الكل" else "All"
    val tasbihLabel = if (isArabic) "مسبحة حرة" else "Tasbih"
    val namesLabel = if (isArabic) "أسماء الله الحسنى" else "99 Names"

    val categories = remember(isArabic) {
        listOf(allLabel, tasbihLabel, namesLabel) + IlhamSampleRepository.adhkar.map { it.category }.distinct()
    }
    var selectedCategory by remember { mutableStateOf(allLabel) }
    var freeTasbihCount by remember { mutableIntStateOf(0) }
    var lifetimeCount by remember { mutableIntStateOf(prefs.lifetimeTasbihCount) }

    val counters = remember {
        mutableStateMapOf<Int, Int>().apply {
            IlhamSampleRepository.adhkar.forEach { put(it.id, prefs.getDhikrCount(it.id)) }
        }
    }

    val visibleItems = remember(selectedCategory, allLabel) {
        if (selectedCategory == allLabel) IlhamSampleRepository.adhkar
        else IlhamSampleRepository.adhkar.filter { it.category == selectedCategory }
    }

    IlhamScreenEntrance {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                IlhamSectionHeader(
                    title = if (isArabic) "الأذكار والأدعية" else "Adhkar & Duas"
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

            when (selectedCategory) {
                tasbihLabel -> {
                    item {
                        IlhamHeroCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "$freeTasbihCount",
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IlhamColors.GoldLight
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (isArabic) "الإجمالي الكلي: $lifetimeCount" else "Lifetime Total: $lifetimeCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            freeTasbihCount += 1
                                            lifetimeCount += 1
                                            prefs.lifetimeTasbihCount = lifetimeCount
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = IlhamColors.GoldAntique,
                                            contentColor = IlhamColors.EmeraldDeep
                                        )
                                    ) {
                                        Text(
                                            text = if (isArabic) "تسبيح" else "Tap",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(onClick = { freeTasbihCount = 0 }) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                namesLabel -> {
                    items(IlhamSampleRepository.namesOfAllah, key = { it.number }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.6.dp, IlhamColors.GoldAntique.copy(alpha = 0.35f)),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.number}. ${item.nameAr}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.meaningEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(visibleItems, key = { it.id }) { item ->
                        val current = counters[item.id] ?: 0
                        val completed = current >= item.targetCount
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = if (completed) {
                                BorderStroke(1.3.dp, IlhamColors.GoldAntique)
                            } else {
                                BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (completed) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (completed) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, item.textArabic)
                                                }
                                                context.startActivity(Intent.createChooser(intent, null))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null)
                                        }
                                    }
                                }
                                Text(
                                    text = item.textArabic,
                                    style = MaterialTheme.typography.bodyLarge,
                                    lineHeight = 27.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "$current / ${item.targetCount}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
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
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val next = current + 1
                                                    counters[item.id] = next
                                                    prefs.setDhikrCount(item.id, next)
                                                    lifetimeCount += 1
                                                    prefs.lifetimeTasbihCount = lifetimeCount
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
        }
    }
}
