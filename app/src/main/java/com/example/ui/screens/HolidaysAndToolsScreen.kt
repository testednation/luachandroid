package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.HebrewMonth
import com.example.calendar.HolidayCategory
import com.example.calendar.JewishHoliday
import com.example.calendar.ZmanimEngine
import com.example.data.MilestoneCalculator
import com.example.data.MilestoneOccurrence
import com.example.data.MilestoneType
import com.example.data.OmerNusach
import com.example.ui.HolidayFilter
import com.example.ui.HolidaysSubTab
import com.example.ui.LuachUiState
import com.example.ui.components.ChanukahMenorahView
import com.example.ui.components.ConversionDirection
import com.example.ui.components.DailyLearningHubView
import com.example.ui.components.DateConverter
import com.example.ui.components.HolidayCategoryBadge
import com.example.ui.components.LuachCard
import com.example.ui.components.MilestonesSection
import com.example.ui.components.OmerTrackerView
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.FrankRuhlLibreFamily
import com.example.ui.theme.LocalLuachColors

@Composable
fun HolidaysAndToolsScreen(
    state: LuachUiState,
    onSelectSubTab: (HolidaysSubTab) -> Unit,
    onAddMilestone: (String, MilestoneType, Int, Int, Int, Boolean, Boolean, String) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onExportMilestone: (MilestoneOccurrence) -> Unit,
    onToggleStudyCompleted: (String) -> Unit,
    onToggleOmerDay: (Int) -> Unit,
    onChangeOmerNusach: (OmerNusach) -> Unit,
    onSelectFilter: (HolidayFilter) -> Unit,
    onStepHolidayYear: (Int) -> Unit,
    onExportHoliday: (JewishHoliday) -> Unit,
    onChangeConverterDirection: (ConversionDirection) -> Unit,
    onUpdateConverterGreg: (Int, Int, Int, Boolean) -> Unit,
    onUpdateConverterHeb: (Int, HebrewMonth, Int) -> Unit,
    onResetConverterToToday: () -> Unit,
    onJumpToCalendarDate: (GregorianDate) -> Unit,
    onExportDate: (HebrewDate, GregorianDate, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val tzId = state.settings.location.timeZoneId
    val tzeitMillis = state.todayZmanim.items.firstOrNull { it.id == "tzeit" }?.timeMillis
    val tzeitFormatted = ZmanimEngine.formatTime(tzeitMillis, tzId)

    val filteredHolidays = remember(state.yearHolidays, state.holidayFilter) {
        when (state.holidayFilter) {
            HolidayFilter.ALL -> state.yearHolidays.filter { it.category != HolidayCategory.SPECIAL_SHABBAT }
            HolidayFilter.MAJOR -> state.yearHolidays.filter { it.category == HolidayCategory.MAJOR }
            HolidayFilter.MINOR -> state.yearHolidays.filter {
                it.category == HolidayCategory.MINOR || it.category == HolidayCategory.MODERN
            }
            HolidayFilter.FAST -> state.yearHolidays.filter { it.category == HolidayCategory.FAST }
            HolidayFilter.ROSH_CHODESH -> state.yearHolidays.filter { it.category == HolidayCategory.ROSH_CHODESH }
        }
    }

    val bannerMeta = when (state.holidaysSubTab) {
        HolidaysSubTab.MILESTONES -> "ציוני דרך" to "Family Milestones"
        HolidaysSubTab.STUDY -> "לימוד יומי" to "Daily Learning Hub"
        HolidaysSubTab.OMER -> "ספירת העומר" to "Sefirat HaOmer"
        HolidaysSubTab.CHANUKAH -> "נרות חנוכה" to "Chanukah Menorah"
        HolidaysSubTab.HOLIDAYS -> "חגי ישראל" to "Holidays & Seasons"
        HolidaysSubTab.CONVERTER -> "המרת תאריך" to "Date Converter"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1) Illuminated Archival Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_holidays_banner_1795789845972),
                    contentDescription = stringResource(R.string.cd_holidays_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xE00F2847), Color(0xB30F2847), Color(0x330F2847))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = bannerMeta.first,
                        fontFamily = FrankRuhlLibreFamily,
                        fontSize = 18.sp,
                        color = Color(0xFFFBE2A6)
                    )
                    Text(
                        text = bannerMeta.second,
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = Color.White
                    )
                    Text(
                        text = if (state.settings.isIsraelMode) "Israel Observance" else "Diaspora Observance",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD8E4F2)
                    )
                }
            }
        }

        // 2) Scrollable Life & Study Sub-Tab Bar
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HolidaysSubTab.entries) { tab ->
                    FilterChip(
                        selected = state.holidaysSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("life_subtab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (state.holidaysSubTab) {
            HolidaysSubTab.MILESTONES -> {
                item {
                    MilestonesSection(
                        milestones = state.milestones,
                        todayGregorian = state.todayDate,
                        onAddMilestone = onAddMilestone,
                        onDeleteMilestone = onDeleteMilestone,
                        onExportMilestoneToCalendar = onExportMilestone
                    )
                }
            }

            HolidaysSubTab.STUDY -> {
                item {
                    val todayEntry = state.plannerEntries[MilestoneCalculator.formatDateKey(state.todayDate)]
                    DailyLearningHubView(
                        dateLabel = "${state.todayDetails.hebrewDate.formatEnglish()} • ${state.todayDate.formatFull()}",
                        items = state.todayStudyItems,
                        completedIds = todayEntry?.completedStudies.orEmpty().toSet(),
                        onToggleStudyCompleted = onToggleStudyCompleted
                    )
                }
            }

            HolidaysSubTab.OMER -> {
                item {
                    OmerTrackerView(
                        hebrewYear = state.todayDetails.hebrewDate.year,
                        currentOmerDay = state.todayDetails.omerDay,
                        omerProgress = state.omerProgress,
                        tzeitTimeFormatted = tzeitFormatted,
                        onToggleDay = onToggleOmerDay,
                        onChangeNusach = onChangeOmerNusach
                    )
                }
            }

            HolidaysSubTab.CHANUKAH -> {
                item {
                    val chanukahNight = state.todayDetails.holidays.firstOrNull { it.chanukahCandles != null }?.chanukahCandles ?: 1
                    ChanukahMenorahView(
                        defaultNight = chanukahNight,
                        lightingTimeFormatted = tzeitFormatted,
                        cityName = state.settings.location.name
                    )
                }
            }

            HolidaysSubTab.HOLIDAYS -> {
                item {
                    LuachCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = { onStepHolidayYear(-1) }, modifier = Modifier.testTag("holiday_prev_year")) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous Hebrew year")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Year ${state.selectedHolidayYear}", style = MaterialTheme.typography.headlineMedium)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = HebrewCalendarEngine.toHebrewYear(state.selectedHolidayYear),
                                        fontFamily = FrankRuhlLibreFamily,
                                        fontSize = 20.sp,
                                        color = luachColors.goldAccent
                                    )
                                }
                                Text(
                                    text = HebrewCalendarEngine.yearTypeDescription(state.selectedHolidayYear),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onStepHolidayYear(1) }, modifier = Modifier.testTag("holiday_next_year")) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next Hebrew year")
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HolidayFilter.entries) { filter ->
                            FilterChip(
                                selected = state.holidayFilter == filter,
                                onClick = { onSelectFilter(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("holiday_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                items(filteredHolidays, key = { "${it.id}_${it.gregorianDate.toFixed()}" }) { holiday ->
                    val daysDiff = (holiday.gregorianDate.toFixed() - state.todayDate.toFixed()).toInt()
                    LuachCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HolidayCategoryBadge(category = holiday.category)
                                    if (daysDiff >= 0) {
                                        Text(
                                            text = when (daysDiff) {
                                                0 -> "Today"
                                                1 -> "Tomorrow"
                                                else -> "In $daysDiff days"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Text(holiday.name, style = MaterialTheme.typography.titleMedium)
                                Text(holiday.hebrewName, fontFamily = FrankRuhlLibreFamily, fontSize = 15.sp, color = luachColors.goldAccent)
                                Text(
                                    text = "${holiday.gregorianDate.formatFull()} • ${holiday.hebrewDate.formatEnglish()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(holiday.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = { onExportHoliday(holiday) },
                                modifier = Modifier.testTag("export_holiday_${holiday.id}")
                            ) {
                                Icon(Icons.Outlined.EventAvailable, contentDescription = stringResource(R.string.cd_add_to_calendar), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            HolidaysSubTab.CONVERTER -> {
                item {
                    DateConverter(
                        gregorianDate = state.converterGregDate,
                        hebrewDate = state.converterHebDate,
                        afterSunset = state.converterAfterSunset,
                        direction = state.converterDirection,
                        isIsraelObservance = state.settings.isIsraelMode,
                        onDirectionChange = onChangeConverterDirection,
                        onGregorianChange = onUpdateConverterGreg,
                        onHebrewChange = onUpdateConverterHeb,
                        onResetToToday = onResetConverterToToday,
                        onJumpToCalendarDate = onJumpToCalendarDate,
                        onAddToCalendar = { heb, greg -> onExportDate(heb, greg, "Hebrew Date") }
                    )
                }

                item {
                    SectionHeader(title = "Next 5 Hebrew Occurrences", hebrewAccent = "יארצייט / יום הולדת")
                    Spacer(modifier = Modifier.height(10.dp))
                    LuachCard(contentPadding = PaddingValues(vertical = 8.dp)) {
                        Column {
                            state.converterAnniversaries.forEachIndexed { idx, (hDate, gDate) ->
                                if (idx > 0) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = luachColors.hairlineRule)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${hDate.formatEnglish()} (${hDate.formatHebrew()})", style = MaterialTheme.typography.titleSmall)
                                        Text(gDate.formatFull(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onExportDate(hDate, gDate, "Hebrew Anniversary") }) {
                                        Icon(Icons.Outlined.EventAvailable, contentDescription = stringResource(R.string.cd_add_to_calendar), tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = stringResource(R.string.converter_molad_title), hebrewAccent = "מולד הלבנה")
                    Spacer(modifier = Modifier.height(10.dp))
                    LuachCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Outlined.NightsStay, contentDescription = null, tint = luachColors.goldAccent, modifier = Modifier.size(28.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Molad of ${state.currentMolad.hebrewMonth.displayEnglish(HebrewCalendarEngine.isHebrewLeapYear(state.currentMolad.hebrewYear))} ${state.currentMolad.hebrewYear}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(state.currentMolad.format(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = HebrewCalendarEngine.yearTypeDescription(state.todayDetails.hebrewDate.year),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
