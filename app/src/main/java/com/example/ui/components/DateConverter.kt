package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.HebrewMonth
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.FrankRuhlLibreFamily
import com.example.ui.theme.LocalLuachColors
import com.example.ui.theme.LuachTheme

enum class ConversionDirection(val fromLabel: String, val toLabel: String) {
    GREGORIAN_TO_HEBREW("Gregorian", "Hebrew"),
    HEBREW_TO_GREGORIAN("Hebrew", "Gregorian");

    fun toggled(): ConversionDirection = when (this) {
        GREGORIAN_TO_HEBREW -> HEBREW_TO_GREGORIAN
        HEBREW_TO_GREGORIAN -> GREGORIAN_TO_HEBREW
    }
}

/**
 * Self-contained state holder for [DateConverter] when used independently of a ViewModel.
 */
@Stable
class DateConverterState(
    initialGregorianDate: GregorianDate = GregorianDate.today(),
    initialDirection: ConversionDirection = ConversionDirection.GREGORIAN_TO_HEBREW
) {
    var direction by mutableStateOf(initialDirection)
    var gregorianDate by mutableStateOf(initialGregorianDate)
        private set
    var afterSunset by mutableStateOf(false)
        private set
    var hebrewDate by mutableStateOf(HebrewCalendarEngine.gregorianToHebrew(initialGregorianDate))
        private set

    fun updateGregorian(year: Int, month: Int, day: Int, isAfterSunset: Boolean = afterSunset) {
        val y = year.coerceIn(1900, 2150)
        val m = month.coerceIn(1, 12)
        val d = day.coerceIn(1, GregorianDate.daysInMonth(y, m))
        val greg = GregorianDate(y, m, d)
        gregorianDate = greg
        afterSunset = isAfterSunset
        val effective = if (isAfterSunset) greg.plusDays(1) else greg
        hebrewDate = HebrewCalendarEngine.gregorianToHebrew(effective)
    }

    fun updateHebrew(year: Int, month: HebrewMonth, day: Int) {
        val y = year.coerceIn(5660, 5910)
        val safeMonth = if (month == HebrewMonth.ADAR_II && !HebrewCalendarEngine.isHebrewLeapYear(y)) {
            HebrewMonth.ADAR
        } else {
            month
        }
        val maxDay = HebrewCalendarEngine.lastDayOfHebrewMonth(y, safeMonth.number)
        val d = day.coerceIn(1, maxDay)
        val heb = HebrewDate(y, safeMonth, d)
        hebrewDate = heb
        afterSunset = false
        gregorianDate = heb.toGregorian()
    }

    fun resetToToday() {
        val today = GregorianDate.today()
        updateGregorian(today.year, today.month, today.day, false)
    }
}

@Composable
fun rememberDateConverterState(
    initialGregorianDate: GregorianDate = GregorianDate.today(),
    initialDirection: ConversionDirection = ConversionDirection.GREGORIAN_TO_HEBREW
): DateConverterState = remember(initialGregorianDate, initialDirection) {
    DateConverterState(initialGregorianDate, initialDirection)
}

/**
 * Stateful convenience overload of [DateConverter] for drop-in usage on any screen.
 */
@Composable
fun DateConverter(
    modifier: Modifier = Modifier,
    state: DateConverterState = rememberDateConverterState(),
    isIsraelObservance: Boolean = false,
    onDateConverted: ((GregorianDate, HebrewDate) -> Unit)? = null,
    onAddToCalendar: ((HebrewDate, GregorianDate) -> Unit)? = null,
    onJumpToCalendarDate: ((GregorianDate) -> Unit)? = null
) {
    DateConverter(
        gregorianDate = state.gregorianDate,
        hebrewDate = state.hebrewDate,
        afterSunset = state.afterSunset,
        direction = state.direction,
        isIsraelObservance = isIsraelObservance,
        onDirectionChange = { state.direction = it },
        onGregorianChange = { y, m, d, sunset ->
            state.updateGregorian(y, m, d, sunset)
            onDateConverted?.invoke(state.gregorianDate, state.hebrewDate)
        },
        onHebrewChange = { y, month, d ->
            state.updateHebrew(y, month, d)
            onDateConverted?.invoke(state.gregorianDate, state.hebrewDate)
        },
        onResetToToday = {
            state.resetToToday()
            onDateConverted?.invoke(state.gregorianDate, state.hebrewDate)
        },
        onAddToCalendar = onAddToCalendar,
        onJumpToCalendarDate = onJumpToCalendarDate,
        modifier = modifier
    )
}

/**
 * Reusable bidirectional Hebrew ↔ Gregorian DateConverter component.
 * Supports switching conversion direction with an animated swap control, direct year entry,
 * halachic "after sunset" toggle, holiday/Parasha context, and calendar export hooks.
 */
@Composable
fun DateConverter(
    gregorianDate: GregorianDate,
    hebrewDate: HebrewDate,
    afterSunset: Boolean,
    direction: ConversionDirection,
    onDirectionChange: (ConversionDirection) -> Unit,
    onGregorianChange: (year: Int, month: Int, day: Int, afterSunset: Boolean) -> Unit,
    onHebrewChange: (year: Int, month: HebrewMonth, day: Int) -> Unit,
    modifier: Modifier = Modifier,
    isIsraelObservance: Boolean = false,
    onResetToToday: (() -> Unit)? = null,
    onAddToCalendar: ((HebrewDate, GregorianDate) -> Unit)? = null,
    onJumpToCalendarDate: ((GregorianDate) -> Unit)? = null
) {
    val luachColors = LocalLuachColors.current
    val effectiveGregForContext = remember(gregorianDate, afterSunset, direction) {
        if (direction == ConversionDirection.GREGORIAN_TO_HEBREW && afterSunset) {
            gregorianDate.plusDays(1)
        } else {
            gregorianDate
        }
    }
    val dayHolidays = remember(effectiveGregForContext, isIsraelObservance) {
        HebrewCalendarEngine.getHolidaysForDate(effectiveGregForContext, isIsraelObservance)
    }

    var showYearDialog by remember { mutableStateOf(false) }

    LuachCard(modifier = modifier.testTag("date_converter_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // 1) Direction Switcher Bar (Gregorian ⇄ Hebrew) + Reset Today
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, luachColors.cardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = direction.fromLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDirectionChange(direction.toggled()) },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .testTag("date_converter_swap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = "Switch conversion direction",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = direction.toLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = luachColors.goldAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (onResetToToday != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onResetToToday,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("date_converter_today_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Today,
                            contentDescription = "Reset to today",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2) Active Source Input Section (animated switch between Gregorian and Hebrew controls)
            AnimatedContent(
                targetState = direction,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "date_converter_input_switch"
            ) { currentDir ->
                when (currentDir) {
                    ConversionDirection.GREGORIAN_TO_HEBREW -> {
                        GregorianDateInputSection(
                            gregDate = gregorianDate,
                            afterSunset = afterSunset,
                            onUpdateGreg = onGregorianChange,
                            onEditYearClick = { showYearDialog = true }
                        )
                    }

                    ConversionDirection.HEBREW_TO_GREGORIAN -> {
                        HebrewDateInputSection(
                            hebDate = hebrewDate,
                            onUpdateHeb = onHebrewChange,
                            onEditYearClick = { showYearDialog = true }
                        )
                    }
                }
            }

            // 3) Luminous Converted Result Display
            Surface(
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, luachColors.goldAccent.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("date_converter_result_box")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (direction == ConversionDirection.GREGORIAN_TO_HEBREW) {
                                "HEBREW DATE"
                            } else {
                                "GREGORIAN DATE"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                            letterSpacing = 1.2.sp
                        )

                        if (direction == ConversionDirection.GREGORIAN_TO_HEBREW) {
                            Text(
                                text = hebrewDate.formatHebrew(),
                                fontFamily = FrankRuhlLibreFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = hebrewDate.formatEnglish(),
                                fontFamily = CormorantGaramondFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 23.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = gregorianDate.formatFull() + if (afterSunset) " • after sunset" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = gregorianDate.formatFull(),
                                fontFamily = CormorantGaramondFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${hebrewDate.formatEnglish()} • ${hebrewDate.formatHebrew()}",
                                fontFamily = FrankRuhlLibreFamily,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Contextual Holiday or Leap Year badge if applicable
                        if (dayHolidays.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = luachColors.goldSurface
                            ) {
                                Text(
                                    text = dayHolidays.first().let { "${it.name} (${it.hebrewName})" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = luachColors.goldAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (hebrewDate.isLeapYear) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${hebrewDate.year} is a Hebrew Leap Year (13 months)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // 4) Optional Quick Actions (View in Calendar / Add to Android Calendar)
            if (onJumpToCalendarDate != null || onAddToCalendar != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (onJumpToCalendarDate != null) {
                        OutlinedButton(
                            onClick = { onJumpToCalendarDate(effectiveGregForContext) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("date_converter_view_calendar_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Date", maxLines = 1)
                        }
                    }
                    if (onAddToCalendar != null) {
                        FilledTonalButton(
                            onClick = { onAddToCalendar(hebrewDate, effectiveGregForContext) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("date_converter_add_calendar_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Event", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Direct Year Entry Dialog for fast multi-decade jumping (e.g. birth years or Yahrzeits)
    if (showYearDialog) {
        val isGreg = direction == ConversionDirection.GREGORIAN_TO_HEBREW
        YearEntryDialog(
            title = if (isGreg) "Enter Gregorian Year" else "Enter Hebrew Year",
            currentYear = if (isGreg) gregorianDate.year else hebrewDate.year,
            range = if (isGreg) 1900..2150 else 5660..5910,
            onConfirm = { newYear ->
                showYearDialog = false
                if (isGreg) {
                    onGregorianChange(newYear, gregorianDate.month, gregorianDate.day, afterSunset)
                } else {
                    onHebrewChange(newYear, hebrewDate.month, hebrewDate.day)
                }
            },
            onDismiss = { showYearDialog = false }
        )
    }
}

@Composable
private fun GregorianDateInputSection(
    gregDate: GregorianDate,
    afterSunset: Boolean,
    onUpdateGreg: (Int, Int, Int, Boolean) -> Unit,
    onEditYearClick: () -> Unit
) {
    val luachColors = LocalLuachColors.current
    var showMonthMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Select Gregorian Date",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1.3f)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, luachColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showMonthMenu = true }
                        .testTag("converter_greg_month_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = gregDate.monthShortName(),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Choose Gregorian month",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showMonthMenu,
                    onDismissRequest = { showMonthMenu = false }
                ) {
                    GregorianDate.MONTH_NAMES.forEachIndexed { idx, name ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                showMonthMenu = false
                                onUpdateGreg(gregDate.year, idx + 1, gregDate.day, afterSunset)
                            }
                        )
                    }
                }
            }

            ConverterStepper(
                label = "${gregDate.day}",
                onMinus = { onUpdateGreg(gregDate.year, gregDate.month, gregDate.day - 1, afterSunset) },
                onPlus = { onUpdateGreg(gregDate.year, gregDate.month, gregDate.day + 1, afterSunset) },
                modifier = Modifier.weight(1f)
            )

            ConverterStepper(
                label = "${gregDate.year}",
                onMinus = { onUpdateGreg(gregDate.year - 1, gregDate.month, gregDate.day, afterSunset) },
                onPlus = { onUpdateGreg(gregDate.year + 1, gregDate.month, gregDate.day, afterSunset) },
                onLabelClick = onEditYearClick,
                modifier = Modifier.weight(1.25f)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = stringResource(R.string.converter_after_sunset),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Hebrew days begin at sundown",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = afterSunset,
                onCheckedChange = { onUpdateGreg(gregDate.year, gregDate.month, gregDate.day, it) },
                modifier = Modifier.testTag("converter_after_sunset_switch")
            )
        }
    }
}

@Composable
private fun HebrewDateInputSection(
    hebDate: HebrewDate,
    onUpdateHeb: (Int, HebrewMonth, Int) -> Unit,
    onEditYearClick: () -> Unit
) {
    val luachColors = LocalLuachColors.current
    var showMonthMenu by remember { mutableStateOf(false) }
    val isLeap = HebrewCalendarEngine.isHebrewLeapYear(hebDate.year)
    val monthsInYear = remember(isLeap) { HebrewMonth.monthsInYear(isLeap) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Select Hebrew Date",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1.35f)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, luachColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { showMonthMenu = true }
                        .testTag("converter_heb_month_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = hebDate.monthEnglish(),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Choose Hebrew month",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showMonthMenu,
                    onDismissRequest = { showMonthMenu = false }
                ) {
                    monthsInYear.forEach { month ->
                        DropdownMenuItem(
                            text = {
                                Text("${month.displayEnglish(isLeap)} (${month.displayHebrew(isLeap)})")
                            },
                            onClick = {
                                showMonthMenu = false
                                onUpdateHeb(hebDate.year, month, hebDate.day)
                            }
                        )
                    }
                }
            }

            ConverterStepper(
                label = "${hebDate.day}",
                onMinus = { onUpdateHeb(hebDate.year, hebDate.month, hebDate.day - 1) },
                onPlus = { onUpdateHeb(hebDate.year, hebDate.month, hebDate.day + 1) },
                modifier = Modifier.weight(0.95f)
            )

            ConverterStepper(
                label = "${hebDate.year}",
                onMinus = { onUpdateHeb(hebDate.year - 1, hebDate.month, hebDate.day) },
                onPlus = { onUpdateHeb(hebDate.year + 1, hebDate.month, hebDate.day) },
                onLabelClick = onEditYearClick,
                modifier = Modifier.weight(1.25f)
            )
        }
        Text(
            text = "Tip: Tap the year number to type any year directly.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ConverterStepper(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    onLabelClick: (() -> Unit)? = null
) {
    val luachColors = LocalLuachColors.current
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, luachColors.cardBorder)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                color = if (onLabelClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = if (onLabelClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onLabelClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            )
            IconButton(
                onClick = onPlus,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun YearEntryDialog(
    title: String,
    currentYear: Int,
    range: IntRange,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentYear) { mutableStateOf(currentYear.toString()) }
    val parsed = input.toIntOrNull()
    val isValid = parsed != null && parsed in range

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Valid range: ${range.first} – ${range.last}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { text -> input = text.filter { it.isDigit() }.take(4) },
                    singleLine = true,
                    isError = input.isNotEmpty() && !isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = isValid
            ) {
                Text("Set Year")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun DateConverterPreview() {
    LuachTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DateConverter(
                state = rememberDateConverterState(
                    initialGregorianDate = GregorianDate(2026, 11, 27)
                ),
                onAddToCalendar = { _, _ -> },
                onJumpToCalendarDate = { }
            )
        }
    }
}
