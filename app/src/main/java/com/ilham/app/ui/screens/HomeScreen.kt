package com.ilham.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ilham.app.data.IlhamSampleRepository

@Composable
fun HomeScreen(
    isArabic: Boolean,
    onNavigate: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val prayers = remember(searchQuery) {
        if (searchQuery.isBlank()) IlhamSampleRepository.prayerTimes
        else IlhamSampleRepository.prayerTimes.filter {
            it.nameAr.contains(searchQuery, ignoreCase = true) ||
                it.nameEn.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "إلهام" else "Ilham",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isArabic) "مواقيت الصلاة والأذان" else "Prayer Times & Adhan",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(if (isArabic) "بحث سريع داخل التطبيق..." else "Fast in-app search...")
                }
            )
        }

        items(prayers) { prayer ->
            val cardColor by animateColorAsState(
                targetValue = if (prayer.isNext) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface
                },
                label = "prayer_card_color"
            )
            val textColor = if (prayer.isNext) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = textColor
                        )
                        Text(
                            text = if (isArabic) prayer.nameAr else prayer.nameEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor
                        )
                    }
                    Text(
                        text = prayer.time,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isArabic) "التحدي اليومي والأسبوعي" else "Daily & Weekly Challenges",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(IlhamSampleRepository.challenges) { challenge ->
            Card(
                onClick = { onNavigate(challenge.targetRoute) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isArabic) challenge.titleAr else challenge.titleEn,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isArabic) challenge.subtitleAr else challenge.subtitleEn,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
