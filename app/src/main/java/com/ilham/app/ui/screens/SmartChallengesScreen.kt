package com.ilham.app.ui.screens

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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ilham.app.data.ActiveChallengeProgress
import com.ilham.app.data.AgeGroup
import com.ilham.app.data.IlhamPreferences
import com.ilham.app.data.SmartChallengeEngine
import com.ilham.app.ui.components.IlhamHeroCard
import com.ilham.app.ui.components.IlhamScreenEntrance
import com.ilham.app.ui.components.IlhamSectionHeader
import com.ilham.app.ui.components.IlhamSettingsGroupCard
import com.ilham.app.ui.theme.IlhamColors

@Composable
fun SmartChallengesScreen(
    isArabic: Boolean,
    prefs: IlhamPreferences,
    onBack: () -> Unit
) {
    var ageGroup by remember { mutableStateOf(AgeGroup.fromId(prefs.ageGroupId)) }
    var hasIncome by remember { mutableStateOf(prefs.hasIncome) }
    var seedOffset by remember { mutableIntStateOf(0) }
    var activeList by remember { mutableStateOf(prefs.getActiveChallenges()) }
    var completedIds by remember { mutableStateOf(prefs.getCompletedChallengeIds()) }
    var totalCompleted by remember { mutableIntStateOf(prefs.getTotalSmartChallengesCompleted()) }

    val today = remember { prefs.todayKey() }
    val (ruleContext, suggestions) = remember(ageGroup, hasIncome, seedOffset, activeList, completedIds, totalCompleted) {
        SmartChallengeEngine.suggestChallenges(
            ageGroup = ageGroup,
            hasIncome = hasIncome,
            completedIds = completedIds,
            activeIds = activeList.map { it.challengeId }.toSet(),
            totalCompleted = totalCompleted,
            seedOffset = seedOffset,
            limit = 6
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = null)
                    }
                    Column {
                        Text(
                            text = if (isArabic) "التحديات الذكية" else "Smart Challenges",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isArabic) {
                                "بنك التحديات: ${SmartChallengeEngine.challengeBank.size} • المنجزة: $totalCompleted"
                            } else {
                                "Bank: ${SmartChallengeEngine.challengeBank.size} • Done: $totalCompleted"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            item {
                IlhamHeroCard {
                    Text(
                        text = if (isArabic) "سياق اليوم الشرعي والزمني" else "Today's Fiqh & Calendar Context",
                        style = MaterialTheme.typography.labelMedium,
                        color = IlhamColors.GoldLight
                    )
                    Text(
                        text = if (isArabic) ruleContext.statusNoteAr else ruleContext.statusNoteEn,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }

            item {
                IlhamSettingsGroupCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AgeGroup.entries) { group ->
                                FilterChip(
                                    selected = ageGroup == group,
                                    onClick = {
                                        ageGroup = group
                                        prefs.ageGroupId = group.id
                                    },
                                    label = { Text(if (isArabic) group.labelAr else group.labelEn) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "تفعيل تحديات الصدقة المالية" else "Enable financial charity challenges",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = hasIncome,
                                onCheckedChange = {
                                    hasIncome = it
                                    prefs.hasIncome = it
                                }
                            )
                        }
                    }
                }
            }

            if (activeList.isNotEmpty()) {
                item {
                    IlhamSectionHeader(
                        title = if (isArabic) "التحديات النشطة (${activeList.size})" else "Active Challenges (${activeList.size})"
                    )
                }
                items(activeList, key = { it.challengeId }) { active ->
                    val progress = if (active.durationDays == 0) 1f else active.completedDays.toFloat() / active.durationDays.toFloat()
                    val alreadyLoggedToday = active.lastLoggedDate == today
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, IlhamColors.GoldAntique.copy(alpha = 0.7f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = active.categoryNameAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = if (isArabic) active.titleAr else active.titleEn,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val next = activeList.filterNot { it.challengeId == active.challengeId }
                                        activeList = next
                                        prefs.saveActiveChallenges(next)
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "التقدم: ${active.completedDays} / ${active.durationDays} يوم"
                                    } else {
                                        "Progress: ${active.completedDays} / ${active.durationDays} days"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Button(
                                    enabled = !alreadyLoggedToday,
                                    onClick = {
                                        val newDays = active.completedDays + 1
                                        if (newDays >= active.durationDays) {
                                            prefs.markChallengeCompleted(active.challengeId)
                                            completedIds = prefs.getCompletedChallengeIds()
                                            totalCompleted = prefs.getTotalSmartChallengesCompleted()
                                            val next = activeList.filterNot { it.challengeId == active.challengeId }
                                            activeList = next
                                            prefs.saveActiveChallenges(next)
                                        } else {
                                            val next = activeList.map {
                                                if (it.challengeId == active.challengeId) {
                                                    it.copy(completedDays = newDays, lastLoggedDate = today)
                                                } else it
                                            }
                                            activeList = next
                                            prefs.saveActiveChallenges(next)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                    Text(
                                        if (alreadyLoggedToday) {
                                            if (isArabic) " سُجِّل اليوم" else " Done today"
                                        } else {
                                            if (isArabic) " إنجاز اليوم" else " Log day"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IlhamSectionHeader(
                        title = if (isArabic) "اقتراحات اليوم المناسبة لك" else "Today's Smart Picks",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { seedOffset += 1 }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Text(if (isArabic) " تنويع" else " Shuffle")
                    }
                }
            }

            items(suggestions, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (isArabic) item.category.labelAr else item.category.labelEn} • ${if (isArabic) item.difficulty.labelAr else item.difficulty.labelEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = if (isArabic) "${item.durationDays} ${if (item.durationDays == 1) "يوم" else "أيام"}" else "${item.durationDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (isArabic) item.titleAr else item.titleEn,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isArabic) item.descriptionAr else item.descriptionEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.evidenceRef.isNotBlank()) {
                            Text(
                                text = item.evidenceRef,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        }
                        Button(
                            onClick = {
                                val newActive = ActiveChallengeProgress(
                                    challengeId = item.id,
                                    titleAr = item.titleAr,
                                    titleEn = item.titleEn,
                                    categoryNameAr = item.category.labelAr,
                                    durationDays = item.durationDays,
                                    completedDays = 0,
                                    lastLoggedDate = ""
                                )
                                val updated = activeList + newActive
                                activeList = updated
                                prefs.saveActiveChallenges(updated)
                            }
                        ) {
                            Text(if (isArabic) "قبول التحدي" else "Accept Challenge")
                        }
                    }
                }
            }
        }
    }
}
