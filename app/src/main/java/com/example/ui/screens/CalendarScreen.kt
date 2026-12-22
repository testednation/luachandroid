package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.ZmanimEngine
import com.example.data.MilestoneCalculator
import com.example.ui.CalendarDayCell
import com.example.ui.CalendarDisplayMode
import com.example.ui.LuachUiState
import com.example.ui.components.DailyReflectionCard
import com.example.ui.components.HolidayCategoryBadge
import com.example.ui.components.LuachCard
import com.example.ui.components.WeeklyPlannerView
import com.example.ui.theme.FrankRuhlLibreFamily
import com.example.ui.theme.LocalLuachColors
import com.example.ui.theme.PlannerLayoutMode
import com.example.ui.theme.PlannerStyle

@Composable
fun CalendarScreen(
    state: LuachUiState,
    onSetMode: (CalendarDisplayMode) -> Unit,
    onSetLayoutMode: (PlannerLayoutMode) -> Unit,
    onNavigateMonth: (Int) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (GregorianDate) -> Unit,
    onSaveDailyReflection: (GregorianDate, String, String, List<String>, List<Int>) -> Unit,
    onExportSelectedDay: (HebrewDate, GregorianDate, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val tzId = state.settings.location.timeZoneId
    val selectedEvents = state.monthDeviceEvents[state.selectedDate].orEmpty()
    val selectedMilestones = state.milestones.filter { it.nextGregorianDate == state.selectedDate }
    val selectedEntry = state.plannerEntries[MilestoneCalculator.formatDateKey(state.selectedDate)]

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1) Hemlock & Oak Layout Mode Switcher (Monthly / Weekly Vertical / Weekly Horizontal) + Today
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Archival Planner",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onJumpToToday,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("calendar_today_button")
                    ) {
                        Text(stringResource(R.string.calendar_today_btn))
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    PlannerLayoutMode.entries.forEachIndexed { idx, layout ->
                        SegmentedButton(
                            selected = state.settings.plannerLayoutMode == layout,
                            onClick = { onSetLayoutMode(layout) },
                            shape = SegmentedButtonDefaults.itemShape(idx, PlannerLayoutMode.entries.size),
                            modifier = Modifier.testTag("planner_layout_${layout.name.lowercase()}")
                        ) {
                            Text(
                                text = when (layout) {
                                    PlannerLayoutMode.MONTHLY -> "Monthly"
                                    PlannerLayoutMode.WEEKLY_VERTICAL -> "Vertical"
                                    PlannerLayoutMode.WEEKLY_HORIZONTAL -> "Horizontal"
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2) Monthly Dual Grid OR Weekly Vertical/Horizontal Spread
        if (state.settings.plannerLayoutMode == PlannerLayoutMode.MONTHLY) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = state.calendarMode == CalendarDisplayMode.GREGORIAN,
                        onClick = { onSetMode(CalendarDisplayMode.GREGORIAN) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("calendar_mode_gregorian")
                    ) {
                        Text(stringResource(R.string.calendar_mode_gregorian))
                    }
                    SegmentedButton(
                        selected = state.calendarMode == CalendarDisplayMode.HEBREW,
                        onClick = { onSetMode(CalendarDisplayMode.HEBREW) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("calendar_mode_hebrew")
                    ) {
                        Text(stringResource(R.string.calendar_mode_hebrew))
                    }
                }
            }

            item {
                LuachCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = { onNavigateMonth(-1) },
                                modifier = Modifier.testTag("calendar_prev_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_previous_month)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = state.monthHeaderTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = state.monthHeaderSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onNavigateMonth(1) },
                                modifier = Modifier.testTag("calendar_next_month")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_month)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            GregorianDate.DAY_NAMES_SHORT.forEachIndexed { idx, dayName ->
                                Text(
                                    text = dayName,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (idx == 6) FontWeight.Bold else FontWeight.Medium,
                                    color = if (idx == 6) luachColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val rows = state.monthCells.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    week.forEach { cell ->
                                        CalendarDayCellView(
                                            cell = cell,
                                            isSelected = cell.gregorianDate == state.selectedDate,
                                            preferHebrewPrimary = state.calendarMode == CalendarDisplayMode.HEBREW,
                                            onClick = { onSelectDate(cell.gregorianDate) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CalendarLegendDot(color = luachColors.goldAccent, label = "Holiday")
                            CalendarLegendDot(color = luachColors.oliveAccent, label = "Rosh Chodesh")
                            CalendarLegendDot(color = MaterialTheme.colorScheme.tertiary, label = "Milestone")
                            CalendarLegendDot(color = MaterialTheme.colorScheme.primary, label = "Event")
                        }
                    }
                }
            }
        } else {
            item {
                WeeklyPlannerView(
                    selectedDate = state.selectedDate,
                    todayDate = state.todayDate,
                    isIsrael = state.settings.isIsraelMode,
                    location = state.settings.location,
                    candleMinutes = state.settings.candleLightingMinutes,
                    havdalahOpinion = state.settings.havdalahOpinion,
                    plannerStyle = state.settings.plannerStyle,
                    isHorizontal = state.settings.plannerLayoutMode == PlannerLayoutMode.WEEKLY_HORIZONTAL,
                    plannerEntries = state.plannerEntries,
                    deviceEvents = state.monthDeviceEvents,
                    milestones = state.milestones,
                    onSelectDate = onSelectDate,
                    onShiftWeek = onShiftWeek
                )
            }
        }

        // 3) Selected Day Archival Inspector Card
        item {
            val details = state.selectedDayDetails
            val zmanim = state.selectedDayZmanim
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = details.hebrewDate.formatHebrew(),
                                fontFamily = FrankRuhlLibreFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = luachColors.goldAccent
                            )
                            Text(
                                text = details.hebrewDate.formatEnglish(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = details.gregorianDate.formatFull(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                val label = details.holidays.firstOrNull()?.name
                                    ?: details.parasha?.let { "Parashat ${it.englishName}" }
                                    ?: "Hebrew Date"
                                onExportSelectedDay(details.hebrewDate, details.gregorianDate, label)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("calendar_export_day_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = stringResource(R.string.cd_add_to_calendar),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add")
                        }
                    }

                    if (selectedMilestones.isNotEmpty()) {
                        selectedMilestones.forEach { occ ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "★ ${occ.milestone.parsedType().label}: ${occ.milestone.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    occ.barBatMitzvahParasha?.let { p ->
                                        Text(
                                            text = "Parashat ${p.englishName} (${p.hebrewName})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (details.holidays.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            details.holidays.forEach { holiday ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = holiday.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            HolidayCategoryBadge(category = holiday.category)
                                        }
                                        Text(
                                            text = holiday.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    details.omerDay?.let { omer ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = HebrewCalendarEngine.formatOmerFull(omer),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        details.parasha?.let { p ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Weekly Parasha", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(p.englishName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(p.hebrewName, fontFamily = FrankRuhlLibreFamily, fontSize = 13.sp, color = luachColors.goldAccent)
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Daf Yomi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(details.dafYomi.formatEnglish(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(details.dafYomi.formatHebrew(), fontFamily = FrankRuhlLibreFamily, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    HorizontalDivider(color = luachColors.hairlineRule)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniZmanChip(Icons.Outlined.WbSunny, "Sunrise", ZmanimEngine.formatTime(zmanim.sunriseMillis, tzId))
                        if (details.gregorianDate.isFriday) {
                            MiniZmanChip(Icons.Outlined.LocalFireDepartment, "Candles", ZmanimEngine.formatTime(zmanim.candleLightingMillis, tzId), true)
                        }
                        MiniZmanChip(
                            Icons.Outlined.WbTwilight,
                            if (details.gregorianDate.isShabbat) "Havdalah" else "Sunset",
                            ZmanimEngine.formatTime(if (details.gregorianDate.isShabbat) zmanim.havdalahMillis else zmanim.sunsetMillis, tzId),
                            details.gregorianDate.isShabbat
                        )
                    }

                    if (selectedEvents.isNotEmpty()) {
                        HorizontalDivider(color = luachColors.hairlineRule)
                        Text(
                            text = stringResource(R.string.calendar_personal_events),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        selectedEvents.forEach { ev ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (ev.calendarColor != 0) Color(ev.calendarColor) else MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (ev.allDay) "All day" else ZmanimEngine.formatTime(ev.startMillis, tzId),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4) Signature Mode Daily Reflection for Selected Date
        if (state.settings.plannerStyle == PlannerStyle.SIGNATURE) {
            item {
                DailyReflectionCard(
                    dateLabel = "${state.selectedDayDetails.hebrewDate.formatEnglish()} • ${state.selectedDate.formatMedium()}",
                    entry = selectedEntry,
                    onSave = { intention, gratitude, priorities, completed ->
                        onSaveDailyReflection(state.selectedDate, intention, gratitude, priorities, completed)
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun CalendarDayCellView(
    cell: CalendarDayCell,
    isSelected: Boolean,
    preferHebrewPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        cell.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        cell.hasMajorHoliday -> luachColors.goldSurface.copy(alpha = 0.65f)
        cell.isShabbat -> MaterialTheme.colorScheme.surfaceContainerLow
        else -> Color.Transparent
    }
    val primaryTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        cell.isShabbat -> luachColors.shabbatAccent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        cell.hasMajorHoliday -> luachColors.goldAccent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .aspectRatio(0.86f)
            .clip(RoundedCornerShape(11.dp))
            .alpha(if (cell.isInCurrentMonth) 1f else 0.35f)
            .background(bgColor)
            .then(
                if (cell.isToday && !isSelected) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(11.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (preferHebrewPrimary) {
                Text(
                    text = cell.hebrewDate.formatHebrewDay(),
                    fontFamily = FrankRuhlLibreFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = primaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = "${cell.gregorianDate.day}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            } else {
                Text(
                    text = "${cell.gregorianDate.day}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = primaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = cell.hebrewDate.formatHebrewDay(),
                    fontFamily = FrankRuhlLibreFamily,
                    fontSize = 11.5.sp,
                    color = secondaryTextColor,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cell.hasMajorHoliday || cell.hasMinorOrFast) {
                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSelected) Color(0xFFFBE2A6) else luachColors.goldAccent))
                }
                if (cell.isRoshChodesh) {
                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSelected) Color(0xFFB5E6C8) else luachColors.oliveAccent))
                }
                if (cell.hasMilestone) {
                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSelected) Color.White else MaterialTheme.colorScheme.tertiary))
                }
                if (cell.deviceEventsCount > 0) {
                    Box(Modifier.size(4.5.dp).clip(CircleShape).background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary))
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniZmanChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    time: String,
    highlight: Boolean = false
) {
    val luachColors = LocalLuachColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlight) luachColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = time,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (highlight) luachColors.goldAccent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
