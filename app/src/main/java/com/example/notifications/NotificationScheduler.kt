package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.calendar.DayDetails
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.ShabbatTimes
import com.example.calendar.ZmanimEngine
import com.example.data.LuachSettings
import com.example.data.MilestoneOccurrence
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

enum class ScheduledAlertType(val workName: String, val label: String) {
    SHABBAT_COUNTDOWN("luach_work_shabbat_countdown", "Shabbat Countdown Banner"),
    SHABBAT_CANDLES("luach_work_shabbat_candles", "Shabbat Candle Lighting"),
    SHABBAT_DND("luach_work_shabbat_dnd", "Silent / DND Reminder"),
    SHABBAT_HAVDALAH("luach_work_shabbat_havdalah", "Shabbat Ends (Havdalah)"),
    HOLIDAY("luach_work_next_holiday", "Upcoming Holiday"),
    OMER_EVENING("luach_work_omer_evening", "Sefirat HaOmer Evening Count"),
    MILESTONE("luach_work_next_milestone", "Personal Milestone Reminder"),
    DAILY_MORNING("luach_work_daily_morning", "Daily Morning Brief")
}

data class ScheduledAlertPreview(
    val type: ScheduledAlertType,
    val title: String,
    val subtitle: String,
    val triggerAtMillis: Long
)

/**
 * WorkManager-backed notification service scheduling location-accurate Shabbat,
 * Shabbat countdown, Silent/DND reminders, Holiday, Omer evening, Milestone, and
 * Daily Zmanim alerts with automatic periodic refresh & widget updates.
 */
object NotificationScheduler {

    const val CHANNEL_SHABBAT = "luach_shabbat_channel"
    const val CHANNEL_HOLIDAYS = "luach_holidays_channel"
    const val CHANNEL_DAILY = "luach_daily_channel"

    const val KEY_ALERT_TYPE = "key_alert_type"
    const val KEY_TITLE = "key_title"
    const val KEY_BODY = "key_body"

    const val NOTIF_ID_SHABBAT_CANDLES = 2001
    const val NOTIF_ID_SHABBAT_HAVDALAH = 2002
    const val NOTIF_ID_HOLIDAY = 2003
    const val NOTIF_ID_DAILY = 2004
    const val NOTIF_ID_SHABBAT_COUNTDOWN = 2005
    const val NOTIF_ID_SHABBAT_DND = 2006
    const val NOTIF_ID_OMER = 2007
    const val NOTIF_ID_MILESTONE = 2008

    private const val PERIODIC_REFRESH_WORK_NAME = "luach_work_periodic_schedule_refresh"
    private const val TAG_LUACH_NOTIFICATIONS = "luach_scheduled_notifications"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shabbatChannel = NotificationChannel(
                CHANNEL_SHABBAT,
                "Shabbat, Countdown & Silent Mode",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Location-based reminders before Shabbat candle lighting, DND switch, and Havdalah"
            }
            val holidayChannel = NotificationChannel(
                CHANNEL_HOLIDAYS,
                "Holidays, Omer & Milestones",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for Jewish holidays, Sefirat HaOmer counting, Yahrzeits, and Hebrew birthdays"
            }
            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY,
                "Daily Hebrew Date & Zmanim",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Morning summary with Hebrew date, Daf Yomi, and latest Shema"
            }
            nm.createNotificationChannels(listOf(shabbatChannel, holidayChannel, dailyChannel))
        }
    }

    fun computeUpcomingAlerts(
        settings: LuachSettings,
        milestones: List<MilestoneOccurrence> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<ScheduledAlertPreview> {
        if (!settings.notificationsEnabled) return emptyList()

        val alerts = mutableListOf<ScheduledAlertPreview>()
        val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
        val today = GregorianDate.today(tz)

        // 1) Shabbat Candle Lighting, Countdown, DND & Havdalah
        if (settings.shabbatReminderEnabled) {
            var shabbat = ZmanimEngine.getUpcomingShabbat(
                today,
                settings.location,
                settings.candleLightingMinutes,
                settings.havdalahOpinion,
                settings.elevationMeters
            )
            var candleTime = shabbat.candleLightingMillis
            if (candleTime == null || candleTime <= nowMillis) {
                shabbat = ZmanimEngine.getUpcomingShabbat(
                    shabbat.shabbatDate.plusDays(1),
                    settings.location,
                    settings.candleLightingMinutes,
                    settings.havdalahOpinion,
                    settings.elevationMeters
                )
                candleTime = shabbat.candleLightingMillis
            }

            if (candleTime != null && candleTime > nowMillis) {
                val candleStr = ZmanimEngine.formatTime(candleTime, settings.location.timeZoneId)
                val parashaStr = shabbat.parasha?.let { "Parashat ${it.englishName}" } ?: "Shabbat"

                val candleTrigger = candleTime - settings.shabbatLeadMinutes * 60_000L
                if (candleTrigger > nowMillis) {
                    alerts.add(
                        ScheduledAlertPreview(
                            type = ScheduledAlertType.SHABBAT_CANDLES,
                            title = "Candle Lighting ($parashaStr)",
                            subtitle = "${settings.shabbatLeadMinutes} min before $candleStr • ${settings.location.name}",
                            triggerAtMillis = candleTrigger
                        )
                    )
                }

                if (settings.shabbatCountdownEnabled) {
                    val countdownTrigger = (candleTime - 3L * 3600L * 1000L).coerceAtLeast(nowMillis + 5_000L)
                    if (countdownTrigger < candleTime) {
                        alerts.add(
                            ScheduledAlertPreview(
                                type = ScheduledAlertType.SHABBAT_COUNTDOWN,
                                title = "Shabbat Countdown Banner",
                                subtitle = "Shows Friday countdown until $candleStr • ${settings.location.name}",
                                triggerAtMillis = countdownTrigger
                            )
                        )
                    }
                }

                if (settings.dndReminderEnabled) {
                    val dndTrigger = candleTime - 15L * 60_000L
                    if (dndTrigger > nowMillis) {
                        alerts.add(
                            ScheduledAlertPreview(
                                type = ScheduledAlertType.SHABBAT_DND,
                                title = "Switch Phone to Silent / DND",
                                subtitle = "15 min before Shabbat ($candleStr) • Tap to open Sound/DND",
                                triggerAtMillis = dndTrigger
                            )
                        )
                    }
                }
            }

            var havdalahShabbat = ZmanimEngine.getUpcomingShabbat(
                today,
                settings.location,
                settings.candleLightingMinutes,
                settings.havdalahOpinion,
                settings.elevationMeters
            )
            var havdalahTrigger = havdalahShabbat.havdalahMillis
            if (havdalahTrigger == null || havdalahTrigger <= nowMillis) {
                havdalahShabbat = ZmanimEngine.getUpcomingShabbat(
                    havdalahShabbat.shabbatDate.plusDays(1),
                    settings.location,
                    settings.candleLightingMinutes,
                    settings.havdalahOpinion,
                    settings.elevationMeters
                )
                havdalahTrigger = havdalahShabbat.havdalahMillis
            }
            if (havdalahTrigger != null && havdalahTrigger > nowMillis) {
                val havdalahStr = ZmanimEngine.formatTime(havdalahTrigger, settings.location.timeZoneId)
                alerts.add(
                    ScheduledAlertPreview(
                        type = ScheduledAlertType.SHABBAT_HAVDALAH,
                        title = "Shabbat Ends (Havdalah)",
                        subtitle = "$havdalahStr (${settings.havdalahOpinion.label}) • ${settings.location.name}",
                        triggerAtMillis = havdalahTrigger
                    )
                )
            }
        }

        // 2) Next Holiday or Erev Chag alert
        if (settings.holidayReminderEnabled) {
            val upcomingList = HebrewCalendarEngine.getUpcomingHolidays(
                fromDate = today,
                isIsrael = settings.isIsraelMode,
                limit = 4,
                includeRoshChodesh = true
            )
            for (holiday in upcomingList) {
                val triggerAt = if (holiday.candleLightingApplies) {
                    val zmanim = ZmanimEngine.calculateDailyZmanim(
                        holiday.gregorianDate,
                        settings.location,
                        settings.candleLightingMinutes,
                        settings.havdalahOpinion,
                        settings.zmanimOpinion,
                        settings.elevationMeters
                    )
                    zmanim.candleLightingMillis?.minus(settings.shabbatLeadMinutes * 60_000L)
                        ?: (holiday.gregorianDate.toEpochMillisStartOfDay(tz) + 8L * 3600L * 1000L)
                } else {
                    holiday.gregorianDate.toEpochMillisStartOfDay(tz) + 8L * 3600L * 1000L
                }

                if (triggerAt > nowMillis) {
                    alerts.add(
                        ScheduledAlertPreview(
                            type = ScheduledAlertType.HOLIDAY,
                            title = "${holiday.name} (${holiday.hebrewName})",
                            subtitle = "${holiday.hebrewDate.formatEnglish()} • ${holiday.description}",
                            triggerAtMillis = triggerAt
                        )
                    )
                    break
                }
            }
        }

        // 3) Sefirat HaOmer evening alert after Tzeit HaKochavim (checks today and next day)
        if (settings.omerReminderEnabled) {
            for (dayOffset in 0L..1L) {
                val eveningDate = today.plusDays(dayOffset)
                val nextDayHebrew = HebrewCalendarEngine.gregorianToHebrew(eveningDate.plusDays(1))
                val nextDayOmer = HebrewCalendarEngine.getOmerDay(nextDayHebrew)
                if (nextDayOmer != null) {
                    val z = ZmanimEngine.calculateDailyZmanim(
                        eveningDate, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion
                    )
                    val tzeit = z.items.firstOrNull { it.id == "tzeit" }?.timeMillis
                        ?: (eveningDate.toEpochMillisStartOfDay(tz) + 20L * 3600L * 1000L)
                    if (tzeit > nowMillis) {
                        alerts.add(
                            ScheduledAlertPreview(
                                type = ScheduledAlertType.OMER_EVENING,
                                title = "Count the Omer — Night $nextDayOmer",
                                subtitle = "After Tzeit HaKochavim (${ZmanimEngine.formatTime(tzeit, settings.location.timeZoneId)})",
                                triggerAtMillis = tzeit
                            )
                        )
                        break
                    }
                }
            }
        }

        // 4) Next Personal Milestone (Yahrzeit / Hebrew Birthday / Bar-Bat Mitzvah) morning alert
        val nextMilestone = milestones
            .filter { it.milestone.reminderEnabled }
            .sortedBy { it.daysUntil }
            .firstOrNull()
        if (nextMilestone != null) {
            val triggerAt = nextMilestone.nextGregorianDate.toEpochMillisStartOfDay(tz) + 8L * 3600L * 1000L
            if (triggerAt > nowMillis) {
                alerts.add(
                    ScheduledAlertPreview(
                        type = ScheduledAlertType.MILESTONE,
                        title = "${nextMilestone.milestone.parsedType().label}: ${nextMilestone.milestone.title}",
                        subtitle = "${nextMilestone.nextHebrewDate.formatEnglish()} (${nextMilestone.nextGregorianDate.formatMedium()})",
                        triggerAtMillis = triggerAt
                    )
                )
            }
        }

        // 5) Daily Morning Hebrew Date & Zmanim Brief (next 7:30 AM local time)
        if (settings.dailyMorningEnabled) {
            val cal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 7)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= nowMillis) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alerts.add(
                ScheduledAlertPreview(
                    type = ScheduledAlertType.DAILY_MORNING,
                    title = "Daily Morning Zmanim Brief",
                    subtitle = "Hebrew date, Daf Yomi & Latest Shema • ${settings.location.name}",
                    triggerAtMillis = cal.timeInMillis
                )
            )
        }

        return alerts.sortedBy { it.triggerAtMillis }
    }

    fun scheduleAll(
        context: Context,
        settings: LuachSettings,
        milestones: List<MilestoneOccurrence> = emptyList()
    ): List<ScheduledAlertPreview> {
        ensureChannels(context)
        val workManager = WorkManager.getInstance(context)

        if (!settings.notificationsEnabled || !hasNotificationPermission(context)) {
            cancelAll(context)
            return emptyList()
        }

        val nowMillis = System.currentTimeMillis()
        val alerts = computeUpcomingAlerts(settings, milestones, nowMillis)
        val activeTypes = alerts.map { it.type }.toSet()

        for (type in ScheduledAlertType.entries) {
            if (type !in activeTypes) {
                workManager.cancelUniqueWork(type.workName)
            }
        }

        for (alert in alerts) {
            val delayMs = (alert.triggerAtMillis - nowMillis).coerceAtLeast(1_000L)
            val inputData = Data.Builder()
                .putString(KEY_ALERT_TYPE, alert.type.name)
                .putString(KEY_TITLE, alert.title)
                .putString(KEY_BODY, alert.subtitle)
                .build()

            val request = OneTimeWorkRequestBuilder<LuachNotificationWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(inputData)
                .addTag(TAG_LUACH_NOTIFICATIONS)
                .build()

            workManager.enqueueUniqueWork(
                alert.type.workName,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        val periodicRefresh = PeriodicWorkRequestBuilder<LuachScheduleRefreshWorker>(
            12, TimeUnit.HOURS
        )
            .addTag(TAG_LUACH_NOTIFICATIONS)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_REFRESH_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRefresh
        )

        return alerts
    }

    fun cancelAll(context: Context) {
        val workManager = WorkManager.getInstance(context)
        ScheduledAlertType.entries.forEach { workManager.cancelUniqueWork(it.workName) }
        workManager.cancelUniqueWork(PERIODIC_REFRESH_WORK_NAME)
    }

    fun showNotificationNow(
        context: Context,
        channelId: String,
        notifId: Int,
        title: String,
        body: String,
        ongoing: Boolean = false,
        timeoutAfterMillis: Long? = null,
        openDndSettings: Boolean = false
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val tapIntent = if (openDndSettings) {
            Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_luach_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_SHABBAT) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(contentPi)

        if (timeoutAfterMillis != null && timeoutAfterMillis > 0L) {
            builder.setTimeoutAfter(timeoutAfterMillis)
        }

        return try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun sendTestNotification(
        context: Context,
        shabbat: ShabbatTimes,
        today: DayDetails,
        timeZoneId: String,
        cityName: String
    ): Boolean {
        val candleStr = ZmanimEngine.formatTime(shabbat.candleLightingMillis, timeZoneId)
        val parashaStr = shabbat.parasha?.let { "Parashat ${it.englishName} (${it.hebrewName})" } ?: "Shabbat"
        return showNotificationNow(
            context = context,
            channelId = CHANNEL_SHABBAT,
            notifId = 9001,
            title = "Luach Reminder • ${today.hebrewDate.formatEnglish()}",
            body = "This week: $parashaStr. Candle lighting in $cityName is at $candleStr on ${shabbat.fridayDate.formatMedium()}."
        )
    }
}
