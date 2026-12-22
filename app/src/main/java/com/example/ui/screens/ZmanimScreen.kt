package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.DailyZmanim
import com.example.calendar.ZmanGroup
import com.example.calendar.ZmanItem
import com.example.calendar.ZmanimEngine
import com.example.data.ZmanimOpinion
import com.example.ui.LuachUiState
import com.example.ui.ZmanimSubTab
import com.example.ui.components.LuachCard
import com.example.ui.components.MizrachCompassView
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FrankRuhlLibreFamily
import com.example.ui.theme.LocalLuachColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZmanimScreen(
    state: LuachUiState,
    onSelectSubTab: (ZmanimSubTab) -> Unit,
    onStepDate: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenSecondaryCityPicker: () -> Unit,
    onClearSecondaryCity: () -> Unit,
    onRequestGps: () -> Unit,
    onSetOpinion: (ZmanimOpinion) -> Unit,
    onSetElevation: (Int) -> Unit,
    onTogglePinZman: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val tzId = state.settings.location.timeZoneId
    val zmanim = state.zmanimData
    val nowMillis = remember(state.zmanimDate) { System.currentTimeMillis() }
    val isToday = state.zmanimDate == state.todayDate

    val grouped = remember(zmanim.items) {
        ZmanGroup.entries.map { group -> group to zmanim.items.filter { it.group == group } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1) Header + City & GPS Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.zmanim_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.settings.location.displayName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, luachColors.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenCityPicker)
                            .testTag("zmanim_city_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = stringResource(R.string.zmanim_change_city), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("City", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onRequestGps)
                            .testTag("zmanim_gps_button")
                    ) {
                        Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = stringResource(R.string.cd_detect_location), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // 2) Sub-tab switcher: Daily | Multi-City | Mizrach Compass
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ZmanimSubTab.entries.forEachIndexed { idx, tab ->
                    SegmentedButton(
                        selected = state.zmanimSubTab == tab,
                        onClick = { onSelectSubTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ZmanimSubTab.entries.size),
                        modifier = Modifier.testTag("zmanim_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label, maxLines = 1)
                    }
                }
            }
        }

        when (state.zmanimSubTab) {
            ZmanimSubTab.DAILY -> {
                // Date Stepper + Solar Arc
                item {
                    LuachCard(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { onStepDate(-1) }, modifier = Modifier.testTag("zmanim_prev_day")) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = stringResource(R.string.cd_previous_day))
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(state.zmanimHebrewDate.formatEnglish(), style = MaterialTheme.typography.headlineMedium)
                                    Text(
                                        text = "${state.zmanimDate.formatFull()} • ${state.zmanimHebrewDate.formatHebrew()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onStepDate(1) }, modifier = Modifier.testTag("zmanim_next_day")) {
                                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = stringResource(R.string.cd_next_day))
                                }
                            }

                            if (!isToday) {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = onJumpToday) { Text("Return to Today") }
                                }
                            }

                            SolarArcVisualizer(zmanim, nowMillis, isToday, tzId)

                            HorizontalDivider(color = luachColors.hairlineRule)

                            // GRA vs MGA Opinion & Elevation Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Primary Opinion", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ZmanimOpinion.entries.forEach { op ->
                                        FilterChip(
                                            selected = state.settings.zmanimOpinion == op,
                                            onClick = { onSetOpinion(op) },
                                            label = { Text(op.name) }
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Elevation:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                listOf(0 to "Sea level", 300 to "300m", 750 to "750m", 1600 to "1600m").forEach { (m, lbl) ->
                                    FilterChip(
                                        selected = state.settings.elevationMeters == m,
                                        onClick = { onSetElevation(m) },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Grouped Zmanim with Pin-to-Today Toggle
                grouped.forEach { (group, items) ->
                    item {
                        val hebrewSection = when (group) {
                            ZmanGroup.MORNING -> "שחרית"
                            ZmanGroup.MIDDAY -> "מנחה"
                            ZmanGroup.EVENING -> "ערבית"
                        }
                        SectionHeader(title = group.title, hebrewAccent = hebrewSection)
                        Spacer(modifier = Modifier.height(10.dp))
                        LuachCard(contentPadding = PaddingValues(vertical = 6.dp)) {
                            Column {
                                items.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = luachColors.hairlineRule
                                        )
                                    }
                                    ZmanRow(
                                        item = item,
                                        tzId = tzId,
                                        isPast = isToday && (item.timeMillis ?: Long.MAX_VALUE) < nowMillis,
                                        isPinned = item.id in state.settings.pinnedZmanIds,
                                        onTogglePin = { onTogglePinZman(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ZmanimSubTab.COMPARE -> {
                item {
                    val primary = state.settings.location
                    val secondary = state.settings.secondaryCity
                    LuachCard {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Multi-City Zmanim Compare", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "Side-by-side Shabbat & daily times for family or travel",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenSecondaryCityPicker,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pick_secondary_city_button")
                                ) {
                                    Text(if (secondary == null) "Pin Second City" else "Change: ${secondary.name}")
                                }
                                if (secondary != null) {
                                    OutlinedButton(onClick = onClearSecondaryCity) {
                                        Text("Hide")
                                    }
                                }
                            }

                            if (secondary != null && state.secondaryCityShabbat != null && state.secondaryCityZmanim != null) {
                                HorizontalDivider(color = luachColors.hairlineRule)
                                CompareRow("City", primary.name, secondary.name, isHeader = true)
                                CompareRow(
                                    "Local Time",
                                    ZmanimEngine.formatCurrentLocalTime(primary.timeZoneId),
                                    ZmanimEngine.formatCurrentLocalTime(secondary.timeZoneId)
                                )
                                CompareRow(
                                    "Shabbat Candles",
                                    ZmanimEngine.formatTime(state.upcomingShabbat.candleLightingMillis, primary.timeZoneId),
                                    ZmanimEngine.formatTime(state.secondaryCityShabbat.candleLightingMillis, secondary.timeZoneId)
                                )
                                CompareRow(
                                    "Havdalah",
                                    ZmanimEngine.formatTime(state.upcomingShabbat.havdalahMillis, primary.timeZoneId),
                                    ZmanimEngine.formatTime(state.secondaryCityShabbat.havdalahMillis, secondary.timeZoneId)
                                )
                                CompareRow(
                                    "Sunrise",
                                    ZmanimEngine.formatTime(state.todayZmanim.sunriseMillis, primary.timeZoneId),
                                    ZmanimEngine.formatTime(state.secondaryCityZmanim.sunriseMillis, secondary.timeZoneId)
                                )
                                CompareRow(
                                    "Sunset",
                                    ZmanimEngine.formatTime(state.todayZmanim.sunsetMillis, primary.timeZoneId),
                                    ZmanimEngine.formatTime(state.secondaryCityZmanim.sunsetMillis, secondary.timeZoneId)
                                )
                                val pShema = state.todayZmanim.items.firstOrNull { it.id == "shema_gra" }?.timeMillis
                                val sShema = state.secondaryCityZmanim.items.firstOrNull { it.id == "shema_gra" }?.timeMillis
                                CompareRow(
                                    "Shema (GRA)",
                                    ZmanimEngine.formatTime(pShema, primary.timeZoneId),
                                    ZmanimEngine.formatTime(sShema, secondary.timeZoneId)
                                )
                            }
                        }
                    }
                }
            }

            ZmanimSubTab.COMPASS -> {
                item {
                    MizrachCompassView(location = state.settings.location)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun CompareRow(label: String, left: String, right: String, isHeader: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1.1f)
        )
        Text(
            text = left,
            style = if (isHeader) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            style = if (isHeader) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = if (isHeader) LocalLuachColors.current.goldAccent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SolarArcVisualizer(
    zmanim: DailyZmanim,
    nowMillis: Long,
    isToday: Boolean,
    tzId: String
) {
    val luachColors = LocalLuachColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val goldColor = luachColors.goldAccent

    val sunrise = zmanim.sunriseMillis
    val sunset = zmanim.sunsetMillis
    val progress = remember(sunrise, sunset, nowMillis, isToday) {
        if (!isToday || sunrise == null || sunset == null || sunset <= sunrise) 0.5f
        else ((nowMillis - sunrise).toFloat() / (sunset - sunrise).toFloat()).coerceIn(0f, 1f)
    }

    val daylightLabel = remember(sunrise, sunset) {
        if (sunrise != null && sunset != null && sunset > sunrise) {
            val mins = ((sunset - sunrise) / 60_000L).toInt()
            "${mins / 60}h ${mins % 60}m daylight"
        } else "Solar cycle"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 24.dp.toPx()
                val horizonY = size.height - 16.dp.toPx()
                val arcWidth = size.width - padX * 2f
                val arcRadius = (arcWidth / 2f).coerceAtMost(size.height - 26.dp.toPx())
                val centerX = size.width / 2f
                val topLeft = Offset(centerX - arcRadius, horizonY - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

                drawLine(
                    color = trackColor,
                    start = Offset(padX * 0.5f, horizonY),
                    end = Offset(size.width - padX * 0.5f, horizonY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawArc(
                    color = trackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.horizontalGradient(listOf(goldColor, primaryColor)),
                    startAngle = 180f,
                    sweepAngle = 180f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )

                val angleRad = PI * (1.0 - progress)
                val sunX = centerX + (arcRadius * cos(angleRad)).toFloat()
                val sunY = horizonY - (arcRadius * sin(angleRad)).toFloat()
                drawCircle(color = goldColor.copy(alpha = 0.25f), radius = 13.dp.toPx(), center = Offset(sunX, sunY))
                drawCircle(color = goldColor, radius = 6.5.dp.toPx(), center = Offset(sunX, sunY))
            }
            Text(
                text = daylightLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Sunrise", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(ZmanimEngine.formatTime(sunrise, tzId), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Candles", style = MaterialTheme.typography.labelSmall, color = luachColors.goldAccent)
                Text(ZmanimEngine.formatTime(zmanim.candleLightingMillis, tzId), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = luachColors.goldAccent)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Sunset", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(ZmanimEngine.formatTime(sunset, tzId), style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
            }
        }
    }
}

@Composable
private fun ZmanRow(
    item: ZmanItem,
    tzId: String,
    isPast: Boolean,
    isPinned: Boolean,
    onTogglePin: () -> Unit
) {
    val luachColors = LocalLuachColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            item.isHighlighted -> luachColors.goldAccent
                            isPast -> MaterialTheme.colorScheme.outlineVariant
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        }
                    )
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.englishName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (item.isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.hebrewName,
                        fontFamily = FrankRuhlLibreFamily,
                        fontSize = 13.5.sp,
                        color = if (item.isHighlighted) luachColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            text = ZmanimEngine.formatTime(item.timeMillis, tzId),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = when {
                item.isHighlighted -> MaterialTheme.colorScheme.primary
                isPast -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurface
            }
        )

        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (isPinned) "Unpin from Today" else "Pin to Today",
                tint = if (isPinned) luachColors.goldAccent else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
