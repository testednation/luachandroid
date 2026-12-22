package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.DeviceCalendar
import com.example.calendar.HavdalahOpinion
import com.example.ui.LuachUiState
import com.example.ui.components.LuachCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoverColorway
import com.example.ui.theme.LocalLuachColors
import com.example.ui.theme.PlannerStyle
import com.example.ui.theme.ThemePreference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SyncAndSettingsScreen(
    state: LuachUiState,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onSelectCalendar: (DeviceCalendar) -> Unit,
    onUpdateSyncOptions: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onSyncNow: () -> Unit,
    onClearSynced: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onUpdateNotificationPrefs: (Boolean?, Boolean?, Int?, Boolean?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onRefreshNotificationSchedule: () -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onSetIsraelMode: (Boolean) -> Unit,
    onSetCandleMinutes: (Int) -> Unit,
    onSetHavdalahOpinion: (HavdalahOpinion) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetCoverColorway: (CoverColorway) -> Unit,
    onSetPlannerStyle: (PlannerStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val luachColors = LocalLuachColors.current
    val settings = state.settings
    var showCalendarDropdown by remember { mutableStateOf(false) }

    val selectedCalendar = remember(state.deviceCalendars, settings.selectedCalendarId) {
        state.deviceCalendars.firstOrNull { it.id == settings.selectedCalendarId }
            ?: state.deviceCalendars.firstOrNull()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Personalize your Hemlock & Oak stationery theme, sync Android Calendar, and manage cloud milestones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1) HEMLOCK & OAK ARCHIVAL STATIONERY STYLE & COVER COLORWAYS
        item {
            SectionHeader(
                title = stringResource(R.string.settings_appearance),
                hebrewAccent = "עיצוב"
            )
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Archival Cover Colorway",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoverColorway.entries.forEach { cw ->
                            val selected = settings.coverColorway == cw
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else luachColors.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSetCoverColorway(cw) }
                                    .testTag("colorway_${cw.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(cw.paperSwatch)
                                                .border(3.dp, cw.swatchHex, CircleShape)
                                        )
                                        Column {
                                            Text(cw.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(cw.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = luachColors.hairlineRule)

                    Text(
                        text = "Planner Style Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PlannerStyle.entries.forEachIndexed { idx, style ->
                            SegmentedButton(
                                selected = settings.plannerStyle == style,
                                onClick = { onSetPlannerStyle(style) },
                                shape = SegmentedButtonDefaults.itemShape(idx, PlannerStyle.entries.size),
                                modifier = Modifier.testTag("planner_style_${style.name.lowercase()}")
                            ) {
                                Text(style.title)
                            }
                        }
                    }
                    Text(
                        text = settings.plannerStyle.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = luachColors.hairlineRule)

                    Text(
                        text = "Light / Dark Preference",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemePreference.entries.forEachIndexed { idx, pref ->
                            SegmentedButton(
                                selected = settings.themePreference == pref,
                                onClick = { onSetTheme(pref) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size)
                            ) {
                                Text(
                                    when (pref) {
                                        ThemePreference.SYSTEM -> "System"
                                        ThemePreference.LIGHT -> "Paper"
                                        ThemePreference.DARK -> "Night"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2) CLOUD ACCOUNT & FIRESTORE SYNC CARD
        item {
            SectionHeader(title = "Cloud Account & Backup", hebrewAccent = "חשבון")
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = luachColors.oliveAccent)
                        Column {
                            Text(
                                text = userDisplayName.ifBlank { "Google Account" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = userEmail.ifBlank { "Cloud sync active for milestones, Omer & journal" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        // 3) ANDROID CALENDAR INTEGRATION HUB
        item {
            SectionHeader(title = stringResource(R.string.settings_calendar_sync), hebrewAccent = "סנכרון")
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.hasCalendarPermission) Icons.Outlined.CheckCircle else Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = if (state.hasCalendarPermission) luachColors.oliveAccent else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (state.hasCalendarPermission) "Android Calendar Connected" else "Calendar Access Required",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (state.hasCalendarPermission) {
                                    if (settings.lastSyncTimestamp > 0L) {
                                        val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                        "Last synced ${settings.lastSyncedCount} events • ${fmt.format(Date(settings.lastSyncTimestamp))}"
                                    } else {
                                        "Choose a calendar below and tap Sync."
                                    }
                                } else {
                                    "Grant permission to sync Jewish holidays & Shabbat times."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!state.hasCalendarPermission) {
                        Button(
                            onClick = onRequestCalendarPermission,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_grant_calendar_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(stringResource(R.string.settings_grant_calendar))
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, luachColors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable(enabled = state.deviceCalendars.isNotEmpty()) { showCalendarDropdown = true }
                                    .testTag("settings_calendar_picker")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selectedCalendar != null && selectedCalendar.color != 0) Color(selectedCalendar.color)
                                                    else MaterialTheme.colorScheme.primary
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(selectedCalendar?.displayName ?: "No writable calendar found", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            selectedCalendar?.accountName?.takeIf { it.isNotBlank() }?.let { acc ->
                                                Text(acc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                                }
                            }

                            DropdownMenu(expanded = showCalendarDropdown, onDismissRequest = { showCalendarDropdown = false }) {
                                state.deviceCalendars.forEach { cal ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(cal.displayName, style = MaterialTheme.typography.titleSmall)
                                                if (cal.accountName.isNotBlank()) Text(cal.accountName, style = MaterialTheme.typography.bodySmall)
                                            }
                                        },
                                        onClick = {
                                            showCalendarDropdown = false
                                            onSelectCalendar(cal)
                                        }
                                    )
                                }
                            }
                        }

                        SettingSwitchRow("Jewish Holidays & Fast Days", "All major Yom Tov, minor holidays, and fasts", settings.syncHolidays) { onUpdateSyncOptions(it, null, null, null) }
                        SettingSwitchRow("Shabbat Candle Lighting & Havdalah", "Timed weekly events for ${settings.location.name}", settings.syncShabbatTimes) { onUpdateSyncOptions(null, it, null, null) }
                        SettingSwitchRow("Rosh Chodesh", "Monthly new moon dates", settings.syncRoshChodesh) { onUpdateSyncOptions(null, null, it, null) }
                        SettingSwitchRow("Parashat HaShavua", "Weekly Torah portion on Saturdays", settings.syncParasha) { onUpdateSyncOptions(null, null, null, it) }

                        Button(
                            onClick = onSyncNow,
                            enabled = !state.isSyncingCalendar && selectedCalendar != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_sync_now_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            if (state.isSyncingCalendar) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing Events...")
                            } else {
                                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_sync_now))
                            }
                        }

                        OutlinedButton(
                            onClick = onClearSynced,
                            enabled = !state.isSyncingCalendar,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_clear_synced_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_clear_synced))
                        }
                    }
                }
            }
        }

        // 4) NOTIFICATIONS, SHABBAT COUNTDOWN, DND & OMER REMINDERS
        item {
            SectionHeader(title = stringResource(R.string.settings_notifications), hebrewAccent = "התראות")
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_grant_notifications_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_grant_notifications))
                        }
                    }

                    SettingSwitchRow(
                        "Enable Luach Reminders",
                        "Master switch for Shabbat, Holiday, Omer & Milestone alerts",
                        settings.notificationsEnabled
                    ) { onUpdateNotificationPrefs(it, null, null, null, null, null, null, null) }

                    if (settings.notificationsEnabled) {
                        HorizontalDivider(color = luachColors.hairlineRule)
                        SettingSwitchRow(
                            "Shabbat Candle Lighting & Havdalah",
                            "Reminder before Friday candle lighting & Motzei Shabbat",
                            settings.shabbatReminderEnabled
                        ) { onUpdateNotificationPrefs(null, it, null, null, null, null, null, null) }

                        if (settings.shabbatReminderEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Alert before:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                listOf(15, 30, 60).forEach { mins ->
                                    FilterChip(
                                        selected = settings.shabbatLeadMinutes == mins,
                                        onClick = { onUpdateNotificationPrefs(null, null, mins, null, null, null, null, null) },
                                        label = { Text("${mins}m") }
                                    )
                                }
                            }
                            SettingSwitchRow(
                                "Persistent Friday Countdown Banner",
                                "Shows countdown 3 hours before candles and auto-clears at Shabbat",
                                settings.shabbatCountdownEnabled
                            ) { onUpdateNotificationPrefs(null, null, null, it, null, null, null, null) }
                            SettingSwitchRow(
                                "Silent / Do Not Disturb Reminder",
                                "15 min pre-Shabbat tap-to-silence shortcut",
                                settings.dndReminderEnabled
                            ) { onUpdateNotificationPrefs(null, null, null, null, it, null, null, null) }
                        }

                        SettingSwitchRow(
                            "Jewish Holidays & Rosh Chodesh",
                            "Morning & Erev Chag alerts for festivals and fasts",
                            settings.holidayReminderEnabled
                        ) { onUpdateNotificationPrefs(null, null, null, null, null, it, null, null) }

                        SettingSwitchRow(
                            "Sefirat HaOmer Evening Reminder",
                            "Reminds you to count after Tzeit HaKochavim during Omer season",
                            settings.omerReminderEnabled
                        ) { onUpdateNotificationPrefs(null, null, null, null, null, null, it, null) }

                        SettingSwitchRow(
                            "Daily Morning Brief (7:30 AM)",
                            "Hebrew date, Daf Yomi, and latest Shema time",
                            settings.dailyMorningEnabled
                        ) { onUpdateNotificationPrefs(null, null, null, null, null, null, null, it) }

                        if (state.scheduledAlerts.isNotEmpty()) {
                            HorizontalDivider(color = luachColors.hairlineRule)
                            val dateTimeFmt = remember(settings.location.timeZoneId) {
                                SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()).apply {
                                    timeZone = java.util.TimeZone.getTimeZone(settings.location.timeZoneId)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Scheduled via WorkManager (${settings.location.name})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                state.scheduledAlerts.forEach { alert ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(alert.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(alert.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text(
                                                text = dateTimeFmt.format(Date(alert.triggerAtMillis)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = luachColors.goldAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onRefreshNotificationSchedule,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_refresh_schedule_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reschedule", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (!state.hasNotificationPermission) onRequestNotificationPermission()
                                else onSendTestNotification()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_test_notification_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Alert", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 5) LOCATION & HALACHIC PREFERENCES
        item {
            SectionHeader(title = stringResource(R.string.settings_halacha), hebrewAccent = "הלכה")
            Spacer(modifier = Modifier.height(10.dp))
            LuachCard {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenCityPicker)
                            .testTag("settings_city_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(settings.location.displayName(), style = MaterialTheme.typography.titleSmall)
                                    Text("Tap to change city or use GPS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Text("Observance Schedule", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(selected = !settings.isIsraelMode, onClick = { onSetIsraelMode(false) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                            Text("Diaspora (2-Day)")
                        }
                        SegmentedButton(selected = settings.isIsraelMode, onClick = { onSetIsraelMode(true) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                            Text("Israel (1-Day)")
                        }
                    }

                    Text("Candle Lighting Before Sunset", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(18, 20, 30, 40).forEach { mins ->
                            FilterChip(selected = settings.candleLightingMinutes == mins, onClick = { onSetCandleMinutes(mins) }, label = { Text("${mins}m") })
                        }
                    }

                    Text("Shabbat Ends (Havdalah)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HavdalahOpinion.entries.forEach { op ->
                            val selected = settings.havdalahOpinion == op
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onSetHavdalahOpinion(op) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(op.label, style = MaterialTheme.typography.titleSmall)
                                        Text(op.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
