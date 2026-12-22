package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.calendar.DailyStudyEngine
import com.example.data.OmerNusach
import com.example.data.OmerProgress
import com.example.ui.theme.HebrewTextStyle
import com.example.ui.theme.LocalLuachColors

/**
 * Interactive 49-day Sefirat HaOmer Tracker with Sefirot middah,
 * Ashkenaz/Sefard/Edot HaMizrach blessing text, and cloud-synced checklist.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OmerTrackerView(
    hebrewYear: Int,
    currentOmerDay: Int?,
    omerProgress: OmerProgress,
    tzeitTimeFormatted: String,
    onToggleDay: (Int) -> Unit,
    onChangeNusach: (OmerNusach) -> Unit
) {
    val luachColors = LocalLuachColors.current
    val nusach = omerProgress.parsedNusach()
    var focusedDay by remember(currentOmerDay) { mutableIntStateOf(currentOmerDay ?: 1) }
    val dayInfo = DailyStudyEngine.getOmerDayInfo(focusedDay, nusach)
    val blessing = DailyStudyEngine.getOmerBlessing(nusach)
    val countedSet = omerProgress.countedDays.toSet()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header & progress card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, luachColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SEFIRAT HAOMER • $hebrewYear",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (currentOmerDay != null) "Day $currentOmerDay of the Omer" else "Previewing Day $focusedDay of 49",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${countedSet.size}/49",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = luachColors.goldAccent
                    )
                }

                LinearProgressIndicator(
                    progress = { countedSet.size / 49f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                Text(
                    text = "Evening counting begins after Tzeit HaKochavim ($tzeitTimeFormatted).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Nusach selector
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OmerNusach.entries.forEach { n ->
                        FilterChip(
                            selected = nusach == n,
                            onClick = { onChangeNusach(n) },
                            label = { Text(n.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        }

        // Focused Day Blessing & Sefirah Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, luachColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dayInfo.sefirahEnglish,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dayInfo.middahReflection,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = dayInfo.sefirahHebrew,
                        style = HebrewTextStyle(18),
                        color = luachColors.goldAccent
                    )
                }

                HorizontalDivider(color = luachColors.hairlineRule)

                Text(
                    text = blessing.first,
                    style = HebrewTextStyle(19),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = blessing.second,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = dayInfo.hebrewCount,
                            style = HebrewTextStyle(20),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = dayInfo.englishCount,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                val isFocusedCounted = focusedDay in countedSet
                Button(
                    onClick = { onToggleDay(focusedDay) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("omer_toggle_day_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isFocusedCounted) Icons.Filled.CheckCircle else Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(if (isFocusedCounted) "Day $focusedDay Counted ✓" else "Mark Day $focusedDay as Counted")
                }
            }
        }

        // 7x7 Archival Sefirot Grid (49 days)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, luachColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "49-DAY COUNTING LEDGER (7 WEEKS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                for (week in 0 until 7) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (dow in 1..7) {
                            val d = week * 7 + dow
                            val counted = d in countedSet
                            val selected = d == focusedDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            counted -> MaterialTheme.colorScheme.primary
                                            selected -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                                        }
                                    )
                                    .clickable { focusedDay = d },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected || counted) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        counted -> MaterialTheme.colorScheme.onPrimary
                                        selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
