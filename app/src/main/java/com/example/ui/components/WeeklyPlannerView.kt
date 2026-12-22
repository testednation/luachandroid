package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.CityLocation
import com.example.calendar.DeviceCalendarEvent
import com.example.calendar.GregorianDate
import com.example.calendar.HavdalahOpinion
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.TorahAndDafEngine
import com.example.calendar.ZmanimEngine
import com.example.data.DailyPlannerEntry
import com.example.data.MilestoneCalculator
import com.example.data.MilestoneOccurrence
import com.example.ui.theme.HebrewTextStyle
import com.example.ui.theme.LocalLuachColors
import com.example.ui.theme.PlannerStyle

/**
 * Hemlock & Oak Weekly Planner Spread — supports both Vertical (stacked daily cards)
 * and Horizontal (side-by-side 7-column archival stationery spread) layouts.
 */
@Composable
fun WeeklyPlannerView(
    selectedDate: GregorianDate,
    todayDate: GregorianDate,
    isIsrael: Boolean,
    location: CityLocation,
    candleMinutes: Int,
    havdalahOpinion: HavdalahOpinion,
    plannerStyle: PlannerStyle,
    isHorizontal: Boolean,
    plannerEntries: Map<String, DailyPlannerEntry>,
    deviceEvents: Map<GregorianDate, List<DeviceCalendarEvent>>,
    milestones: List<MilestoneOccurrence>,
    onSelectDate: (GregorianDate) -> Unit,
    onShiftWeek: (Long) -> Unit
) {
    val luachColors = LocalLuachColors.current
    val sunday = selectedDate.minusDays(selectedDate.dayOfWeek.toLong())
    val weekDays = (0L..6L).map { sunday.plusDays(it) }
    val shabbat = weekDays.last()
    val parasha = TorahAndDafEngine.getParashaForWeek(shabbat, isIsrael)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Weekly Archival Header Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, luachColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onShiftWeek(-7L) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sunday.monthShortName()} ${sunday.day} – ${shabbat.monthShortName()} ${shabbat.day}, ${shabbat.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (parasha != null) {
                        Text(
                            text = "Parashat ${parasha.englishName} • ${parasha.hebrewName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = { onShiftWeek(7L) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                }
            }
        }

        if (isHorizontal) {
            // Hemlock & Oak Horizontal Weekly Spread (scrollable columns)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                weekDays.forEach { day ->
                    WeeklyDayCard(
                        date = day,
                        isSelected = day == selectedDate,
                        isToday = day == todayDate,
                        isIsrael = isIsrael,
                        location = location,
                        candleMinutes = candleMinutes,
                        havdalahOpinion = havdalahOpinion,
                        plannerStyle = plannerStyle,
                        entry = plannerEntries[MilestoneCalculator.formatDateKey(day)],
                        events = deviceEvents[day].orEmpty(),
                        milestones = milestones.filter { it.nextGregorianDate == day },
                        onClick = { onSelectDate(day) },
                        modifier = Modifier.width(176.dp)
                    )
                }
            }
        } else {
            // Hemlock & Oak Vertical Weekly Spread
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                weekDays.forEach { day ->
                    WeeklyDayCard(
                        date = day,
                        isSelected = day == selectedDate,
                        isToday = day == todayDate,
                        isIsrael = isIsrael,
                        location = location,
                        candleMinutes = candleMinutes,
                        havdalahOpinion = havdalahOpinion,
                        plannerStyle = plannerStyle,
                        entry = plannerEntries[MilestoneCalculator.formatDateKey(day)],
                        events = deviceEvents[day].orEmpty(),
                        milestones = milestones.filter { it.nextGregorianDate == day },
                        onClick = { onSelectDate(day) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyDayCard(
    date: GregorianDate,
    isSelected: Boolean,
    isToday: Boolean,
    isIsrael: Boolean,
    location: CityLocation,
    candleMinutes: Int,
    havdalahOpinion: HavdalahOpinion,
    plannerStyle: PlannerStyle,
    entry: DailyPlannerEntry?,
    events: List<DeviceCalendarEvent>,
    milestones: List<MilestoneOccurrence>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val hebrew = HebrewCalendarEngine.gregorianToHebrew(date)
    val holidays = HebrewCalendarEngine.getHolidaysForDate(date, isIsrael)
    val zmanim = if (date.isFriday || date.isShabbat) {
        ZmanimEngine.calculateDailyZmanim(date, location, candleMinutes, havdalahOpinion)
    } else null

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            date.isShabbat -> luachColors.goldSurface.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else luachColors.cardBorder
        )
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.day.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = date.dayOfWeekFull(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = hebrew.formatEnglishShort(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = hebrew.formatHebrewDay(),
                    style = HebrewTextStyle(16),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = luachColors.hairlineRule)

            if (date.isFriday && zmanim?.candleLightingMillis != null) {
                Text(
                    text = "Candles: ${ZmanimEngine.formatTime(zmanim.candleLightingMillis, location.timeZoneId)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = luachColors.goldAccent
                )
            }
            if (date.isShabbat && zmanim?.havdalahMillis != null) {
                Text(
                    text = "Havdalah: ${ZmanimEngine.formatTime(zmanim.havdalahMillis, location.timeZoneId)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = luachColors.shabbatAccent
                )
            }

            holidays.take(2).forEach { h ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = h.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            milestones.forEach { m ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "★ ${m.milestone.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (plannerStyle == PlannerStyle.SIGNATURE && entry != null) {
                if (entry.intention.isNotBlank()) {
                    Text(
                        text = "“${entry.intention}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                entry.priorities.take(3).forEachIndexed { idx, p ->
                    val done = idx in entry.completedPriorities
                    Text(
                        text = "${if (done) "✓" else "○"} $p",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            events.take(2).forEach { ev ->
                Text(
                    text = "• ${ev.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (holidays.isEmpty() && milestones.isEmpty() && events.isEmpty() && entry?.priorities.isNullOrEmpty() && !date.isFriday && !date.isShabbat) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Open day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                )
            }
        }
    }
}
