package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.JewishHoliday
import com.example.calendar.ShabbatTimes
import com.example.calendar.ZmanimEngine
import com.example.data.MilestoneCalculator
import com.example.ui.HolidaysSubTab
import com.example.ui.LuachTab
import com.example.ui.LuachUiState
import com.example.ui.ZmanimSubTab
import com.example.ui.components.DailyReflectionCard
import com.example.ui.components.HolidayCategoryBadge
import com.example.ui.components.LuachCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.FrankRuhlLibreFamily
import com.example.ui.theme.LocalLuachColors
import com.example.ui.theme.PlannerStyle

@Composable
fun TodayScreen(
    state: LuachUiState,
    onOpenCityPicker: () -> Unit,
    onNavigateToTab: (LuachTab) -> Unit,
    onOpenLifeSubTab: (HolidaysSubTab) -> Unit,
    onOpenZmanimSubTab: (ZmanimSubTab) -> Unit,
    onSaveDailyReflection: (GregorianDate, String, String, List<String>, List<Int>) -> Unit,
    onShareShabbatCard: () -> Unit,
    onExportShabbat: (ShabbatTimes) -> Unit,
    onExportHoliday: (JewishHoliday) -> Unit,
    onRequestCalendarPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val tzId = state.settings.location.timeZoneId
    val nowMillis = remember(state.todayDate) { System.currentTimeMillis() }

    val nextZman = remember(state.todayZmanim, nowMillis) {
        state.todayZmanim.items.firstOrNull { (it.timeMillis ?: 0L) > nowMillis }
            ?: state.todayZmanim.items.lastOrNull()
    }
    val pinnedZmanim = remember(state.todayZmanim, state.settings.pinnedZmanIds) {
        state.todayZmanim.items.filter { it.id in state.settings.pinnedZmanIds }
    }
    val todayEntry = state.plannerEntries[MilestoneCalculator.formatDateKey(state.todayDate)]
    val nextMilestone = remember(state.milestones) {
        state.milestones.minByOrNull { it.daysUntil }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1) Top Bar: Brand + Location Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Luach",
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "לוח",
                        fontFamily = FrankRuhlLibreFamily,
                        fontSize = 22.sp,
                        color = luachColors.goldAccent,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, luachColors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenCityPicker)
                        .testTag("today_location_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = stringResource(R.string.zmanim_change_city),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = state.settings.location.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2) Editorial Jerusalem Twilight Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shabbat_hero_1795789844485),
                    contentDescription = stringResource(R.string.cd_shabbat_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    luachColors.heroScrimStart,
                                    Color(0x8A0A1B33),
                                    luachColors.heroScrimEnd
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0x33FFFFFF),
                            border = BorderStroke(1.dp, Color(0x4DF0C674))
                        ) {
                            Text(
                                text = state.todayDate.formatFull(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFAF5EA),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        if (state.todayDetails.isRoshChodesh) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xCC376649)
                            ) {
                                Text(
                                    text = "Rosh Chodesh",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = state.todayDetails.hebrewDate.formatHebrew(),
                            fontFamily = FrankRuhlLibreFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            color = Color(0xFFFBE2A6)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.todayDetails.hebrewDate.formatEnglish(),
                            fontFamily = CormorantGaramondFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            state.todayDetails.parasha?.let { parasha ->
                                HeroMetaPill(
                                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                                    text = "Parashat ${parasha.englishName}"
                                )
                            }
                            HeroMetaPill(
                                icon = Icons.Outlined.NightsStay,
                                text = "Daf: ${state.todayDetails.dafYomi.formatEnglish()}"
                            )
                        }
                    }
                }
            }
        }

        // 3) Quick Stationery Shortcuts Strip (Milestones, Study, Omer, Chanukah, Compass)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickToolPill(
                        icon = Icons.Outlined.StarOutline,
                        label = nextMilestone?.let { "${it.milestone.title} (${it.daysUntil}d)" } ?: "Milestones",
                        onClick = { onOpenLifeSubTab(HolidaysSubTab.MILESTONES) },
                        tag = "quick_milestones_chip"
                    )
                }
                item {
                    QuickToolPill(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        label = "Daily Study",
                        onClick = { onOpenLifeSubTab(HolidaysSubTab.STUDY) },
                        tag = "quick_study_chip"
                    )
                }
                item {
                    QuickToolPill(
                        icon = Icons.Outlined.Explore,
                        label = "Mizrach",
                        onClick = { onOpenZmanimSubTab(ZmanimSubTab.COMPASS) },
                        tag = "quick_mizrach_chip"
                    )
                }
                item {
                    QuickToolPill(
                        icon = Icons.Outlined.NightsStay,
                        label = state.todayDetails.omerDay?.let { "Omer Day $it" } ?: "Omer Tracker",
                        onClick = { onOpenLifeSubTab(HolidaysSubTab.OMER) },
                        tag = "quick_omer_chip"
                    )
                }
                item {
                    QuickToolPill(
                        icon = Icons.Outlined.LocalFireDepartment,
                        label = "Menorah",
                        onClick = { onOpenLifeSubTab(HolidaysSubTab.CHANUKAH) },
                        tag = "quick_chanukah_chip"
                    )
                }
            }
        }

        // 4) Hemlock & Oak Signature Daily Kavanah, Priorities & Gratitude Card
        if (state.settings.plannerStyle == PlannerStyle.SIGNATURE) {
            item {
                DailyReflectionCard(
                    dateLabel = "${state.todayDetails.hebrewDate.formatEnglish()} • ${state.todayDate.formatMedium()}",
                    entry = todayEntry,
                    onSave = { intention, gratitude, priorities, completed ->
                        onSaveDailyReflection(state.todayDate, intention, gratitude, priorities, completed)
                    }
                )
            }
        }

        // Optional Today's Holiday / Omer Banner
        if (state.todayDetails.holidays.isNotEmpty() || state.todayDetails.omerDay != null) {
            item {
                LuachCard(
                    containerColor = luachColors.goldSurface.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.todayDetails.holidays.forEach { holiday ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = holiday.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = holiday.hebrewName,
                                        fontFamily = FrankRuhlLibreFamily,
                                        fontSize = 15.sp,
                                        color = luachColors.goldAccent
                                    )
                                }
                                Text(
                                    text = holiday.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        state.todayDetails.omerDay?.let { omer ->
                            Text(
                                text = HebrewCalendarEngine.formatOmerFull(omer),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 5) This Week's Shabbat Card + Share Card CTA
        item {
            SectionHeader(
                title = stringResource(R.string.today_shabbat_this_week),
                hebrewAccent = "שבת שלום"
            )
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.upcomingShabbat.parasha?.let { "Parashat ${it.englishName}" }
                                    ?: "Shabbat Chol HaMoed / Yom Tov",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            state.upcomingShabbat.parasha?.let { p ->
                                Text(
                                    text = "${p.hebrewName} • ${p.reference}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            state.upcomingShabbat.specialShabbatName?.let { special ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = special,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = luachColors.goldAccent
                                )
                            }
                        }

                        val daysAway = (state.upcomingShabbat.shabbatDate.toFixed() - state.todayDate.toFixed()).toInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = when (daysAway) {
                                    0 -> "Today"
                                    1 -> "Tomorrow"
                                    else -> "In $daysAway days"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShabbatTimeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconTint = luachColors.goldAccent,
                            label = stringResource(R.string.today_candle_lighting),
                            sublabel = state.upcomingShabbat.fridayDate.formatMedium(),
                            timeText = ZmanimEngine.formatTime(state.upcomingShabbat.candleLightingMillis, tzId)
                        )
                        ShabbatTimeTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.WbTwilight,
                            iconTint = MaterialTheme.colorScheme.primary,
                            label = stringResource(R.string.today_havdalah),
                            sublabel = state.upcomingShabbat.shabbatDate.formatMedium(),
                            timeText = ZmanimEngine.formatTime(state.upcomingShabbat.havdalahMillis, tzId)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onExportShabbat(state.upcomingShabbat) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shabbat_add_calendar_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Calendar", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onShareShabbatCard,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shabbat_share_card_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.cd_share_shabbat_card),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = { onNavigateToTab(LuachTab.SYNC) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shabbat_notify_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = stringResource(R.string.cd_notifications),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6) Multi-City Shabbat Comparison Strip (if secondary city pinned)
        val secCity = state.settings.secondaryCity
        val secShabbat = state.secondaryCityShabbat
        if (secCity != null && secShabbat != null && secCity.name != state.settings.location.name) {
            item {
                LuachCard(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onOpenZmanimSubTab(ZmanimSubTab.COMPARE) },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Shabbat in ${secCity.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Local now: ${ZmanimEngine.formatCurrentLocalTime(secCity.timeZoneId)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Candles ${ZmanimEngine.formatTime(secShabbat.candleLightingMillis, secCity.timeZoneId)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = luachColors.goldAccent
                            )
                            Text(
                                text = "Ends ${ZmanimEngine.formatTime(secShabbat.havdalahMillis, secCity.timeZoneId)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 7) Pinned Favorite Zmanim & Next Zman
        if (nextZman != null || pinnedZmanim.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.today_next_zman),
                    hebrewAccent = "זמנים",
                    actionLabel = stringResource(R.string.today_view_all_zmanim),
                    onActionClick = { onNavigateToTab(LuachTab.ZMANIM) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (pinnedZmanim.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pinnedZmanim, key = { it.id }) { z ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, luachColors.cardBorder),
                                modifier = Modifier
                                    .width(142.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onNavigateToTab(LuachTab.ZMANIM) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = z.englishName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ZmanimEngine.formatTime(z.timeMillis, tzId),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = z.hebrewName,
                                        fontFamily = FrankRuhlLibreFamily,
                                        fontSize = 12.sp,
                                        color = luachColors.goldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (nextZman != null) {
                    LuachCard(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.large)
                            .clickable { onNavigateToTab(LuachTab.ZMANIM) }
                            .testTag("today_next_zman_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(luachColors.goldSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccessTime,
                                        contentDescription = null,
                                        tint = luachColors.goldAccent
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Next: ${nextZman.englishName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${nextZman.hebrewName} • ${nextZman.subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = ZmanimEngine.formatTime(nextZman.timeMillis, tzId),
                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // 8) Upcoming Holidays Carousel
        if (state.upcomingHolidays.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.today_upcoming_holidays),
                    hebrewAccent = "חגים",
                    actionLabel = "See All",
                    onActionClick = { onOpenLifeSubTab(HolidaysSubTab.HOLIDAYS) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.upcomingHolidays, key = { it.id }) { holiday ->
                        val daysUntil = (holiday.gregorianDate.toFixed() - state.todayDate.toFixed()).toInt()
                        Surface(
                            modifier = Modifier
                                .width(228.dp)
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onExportHoliday(holiday) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, luachColors.cardBorder.copy(alpha = 0.7f))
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
                                    HolidayCategoryBadge(category = holiday.category)
                                    Text(
                                        text = when {
                                            daysUntil <= 0 -> "Today"
                                            daysUntil == 1 -> "Tomorrow"
                                            else -> "In ${daysUntil}d"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = holiday.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = holiday.hebrewName,
                                    fontFamily = FrankRuhlLibreFamily,
                                    fontSize = 15.sp,
                                    color = luachColors.goldAccent
                                )
                                Text(
                                    text = "${holiday.gregorianDate.formatMedium()} • ${holiday.hebrewDate.formatEnglishShort()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9) Android Calendar Today Integration Card
        item {
            SectionHeader(
                title = stringResource(R.string.today_android_calendar),
                actionLabel = if (state.hasCalendarPermission) "Manage Sync" else null,
                onActionClick = { onNavigateToTab(LuachTab.SYNC) }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                if (!state.hasCalendarPermission) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.today_connect_calendar_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = stringResource(R.string.today_connect_calendar_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onRequestCalendarPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("today_connect_calendar_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(stringResource(R.string.today_connect_calendar_cta))
                        }
                    }
                } else if (state.todayDeviceEvents.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.EventAvailable, contentDescription = null, tint = luachColors.oliveAccent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.today_no_events),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Android Calendar is connected. Sync holidays & Shabbat times in Sync tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.todayDeviceEvents.take(5).forEachIndexed { idx, event ->
                            if (idx > 0) {
                                HorizontalDivider(color = luachColors.hairlineRule)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (event.calendarColor != 0) Color(event.calendarColor)
                                            else MaterialTheme.colorScheme.primary
                                        )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (event.allDay) "All day" else ZmanimEngine.formatTime(event.startMillis, tzId),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (event.isLuachSynced) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = luachColors.goldSurface
                                    ) {
                                        Text(
                                            text = "Luach",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = luachColors.goldAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickToolPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    val luachColors = LocalLuachColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, luachColors.cardBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeroMetaPill(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0x38000000),
        border = BorderStroke(1.dp, Color(0x33FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF3CA74),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFFAF5EA),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShabbatTimeTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    sublabel: String,
    timeText: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
