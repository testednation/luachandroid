package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewMonth
import com.example.data.MilestoneOccurrence
import com.example.data.MilestoneType
import com.example.ui.theme.HebrewTextStyle
import com.example.ui.theme.LocalLuachColors

/**
 * Personal & Family Milestones section (Yahrzeits, Hebrew Birthdays, Bar/Bat Mitzvah calculator,
 * Custom Hebrew Recurring Events) backed by Firestore with one-tap Android Calendar export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestonesSection(
    milestones: List<MilestoneOccurrence>,
    todayGregorian: GregorianDate,
    onAddMilestone: (
        title: String,
        type: MilestoneType,
        hebrewYear: Int,
        hebrewMonth: Int,
        hebrewDay: Int,
        afterSunset: Boolean,
        reminderEnabled: Boolean,
        notes: String
    ) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onExportMilestoneToCalendar: (MilestoneOccurrence) -> Unit
) {
    val luachColors = LocalLuachColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Personal & Family Milestones",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Yahrzeits, Hebrew birthdays, Bar/Bat Mitzvah Parasha & annual reminders",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_milestone_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add")
            }
        }

        if (milestones.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, luachColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = luachColors.goldAccent,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "No milestones recorded yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Add a loved one's Yahrzeit, a Hebrew birthday, or a child's birth date to automatically calculate their Bar/Bat Mitzvah date and weekly Torah portion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            milestones.sortedBy { it.daysUntil }.forEach { occ ->
                MilestoneCard(
                    occ = occ,
                    onExport = { onExportMilestoneToCalendar(occ) },
                    onDelete = { onDeleteMilestone(occ.milestone.id) }
                )
            }
        }
    }

    if (showAddDialog) {
        AddMilestoneDialog(
            todayGregorian = todayGregorian,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, type, hYear, hMonth, hDay, afterSunset, reminder, notes ->
                onAddMilestone(title, type, hYear, hMonth, hDay, afterSunset, reminder, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun MilestoneCard(
    occ: MilestoneOccurrence,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val luachColors = LocalLuachColors.current
    val type = occ.milestone.parsedType()
    val icon = when (type) {
        MilestoneType.YAHRZEIT -> Icons.Outlined.LocalFireDepartment
        MilestoneType.HEBREW_BIRTHDAY -> Icons.Outlined.Cake
        MilestoneType.BAR_MITZVAH, MilestoneType.BAT_MITZVAH -> Icons.Outlined.MenuBook
        MilestoneType.CUSTOM_RECURRING -> Icons.Outlined.StarOutline
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("milestone_card_${occ.milestone.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, luachColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = type.label, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text(
                            text = occ.milestone.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${type.label} • ${type.hebrewLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = luachColors.goldSurface
                ) {
                    Text(
                        text = if (occ.daysUntil == 0L) "Today" else "In ${occ.daysUntil}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = luachColors.hairlineRule)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = occ.nextHebrewDate.formatEnglish(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Next: ${occ.nextGregorianDate.formatFull()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = occ.nextHebrewDate.formatHebrew(),
                    style = HebrewTextStyle(16),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (occ.barBatMitzvahGregorianDate != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${type.label} Date: ${occ.barBatMitzvahHebrewDate?.formatEnglish()} (${occ.barBatMitzvahGregorianDate.formatMedium()})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        occ.barBatMitzvahParasha?.let { parasha ->
                            Text(
                                text = "Parashat ${parasha.englishName} • ${parasha.hebrewName} (${parasha.reference})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (occ.milestone.notes.isNotBlank()) {
                Text(
                    text = occ.milestone.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (occ.milestone.reminderEnabled) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = "Annual reminder active",
                            tint = luachColors.oliveAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Reminder active",
                            style = MaterialTheme.typography.labelSmall,
                            color = luachColors.oliveAccent
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = onExport, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Calendar", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete milestone",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMilestoneDialog(
    todayGregorian: GregorianDate,
    onDismiss: () -> Unit,
    onConfirm: (String, MilestoneType, Int, Int, Int, Boolean, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(MilestoneType.YAHRZEIT) }
    var gregYearText by remember { mutableStateOf(todayGregorian.year.toString()) }
    var gregMonth by remember { mutableIntStateOf(todayGregorian.month) }
    var gregDay by remember { mutableIntStateOf(todayGregorian.day) }
    var afterSunset by remember { mutableStateOf(false) }
    var reminderEnabled by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    val parsedYear = gregYearText.toIntOrNull()?.coerceIn(1900, 2100) ?: todayGregorian.year
    val maxDay = GregorianDate.daysInMonth(parsedYear, gregMonth)
    val clampedDay = gregDay.coerceIn(1, maxDay)
    val effectiveGreg = GregorianDate(parsedYear, gregMonth, clampedDay).let {
        if (afterSunset) it.plusDays(1) else it
    }
    val convertedHebrew = HebrewCalendarEngine.gregorianToHebrew(effectiveGreg)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Hebrew Milestone", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Name or Occasion") },
                    placeholder = { Text("e.g., Zeide Avraham, Noa's Bat Mitzvah") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("milestone_title_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MilestoneType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "Original Gregorian Date",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gregYearText,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) gregYearText = it },
                        label = { Text("Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = gregMonth.toString(),
                        onValueChange = { it.toIntOrNull()?.let { m -> gregMonth = m.coerceIn(1, 12) } },
                        label = { Text("Mo") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = clampedDay.toString(),
                        onValueChange = { it.toIntOrNull()?.let { d -> gregDay = d.coerceIn(1, 31) } },
                        label = { Text("Day") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Occurred after sunset", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = afterSunset, onCheckedChange = { afterSunset = it })
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Hebrew Date: ${convertedHebrew.formatEnglish()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = convertedHebrew.formatHebrew(),
                            style = HebrewTextStyle(15),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Annual morning reminder", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 500) notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            title.trim(),
                            selectedType,
                            convertedHebrew.year,
                            convertedHebrew.month.number,
                            convertedHebrew.day,
                            afterSunset,
                            reminderEnabled,
                            notes.trim()
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_milestone_button")
            ) {
                Text("Save Milestone")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
