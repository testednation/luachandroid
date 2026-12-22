package com.example.notifications

import android.content.Context
import android.location.Location
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.calendar.CityLocation
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.ZmanimEngine
import com.example.data.LuachPreferencesRepository
import com.example.integration.LocationHelper
import com.example.widget.LuachWidgetProvider
import kotlinx.coroutines.flow.first
import java.util.TimeZone

/**
 * WorkManager worker that delivers scheduled Shabbat, Countdown, Silent/DND,
 * Holiday, Omer evening, Milestone, and Daily Zmanim notifications using the
 * user's current location, and immediately refreshes the next cycle & home widget.
 */
class LuachNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val alertTypeName = inputData.getString(NotificationScheduler.KEY_ALERT_TYPE)
            ?: return Result.failure()
        val alertType = ScheduledAlertType.entries.firstOrNull { it.name == alertTypeName }
            ?: return Result.failure()

        val prefsRepo = LuachPreferencesRepository(applicationContext)
        var settings = prefsRepo.settingsFlow.first()

        if (!settings.notificationsEnabled || !NotificationScheduler.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val activeLocation = resolveCurrentLocation(applicationContext, prefsRepo, settings.location)
        if (activeLocation != settings.location) {
            settings = settings.copy(location = activeLocation, isIsraelMode = activeLocation.isIsrael)
        }

        val tzId = settings.location.timeZoneId
        val today = GregorianDate.today(TimeZone.getTimeZone(tzId))

        when (alertType) {
            ScheduledAlertType.SHABBAT_COUNTDOWN -> {
                if (settings.shabbatCountdownEnabled) {
                    val shabbat = ZmanimEngine.getUpcomingShabbat(
                        today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion, settings.elevationMeters
                    )
                    val candleMillis = shabbat.candleLightingMillis
                    val remainingMs = candleMillis?.minus(System.currentTimeMillis())?.coerceAtLeast(60_000L)
                    val candleTime = ZmanimEngine.formatTime(candleMillis, tzId)
                    val parashaLabel = shabbat.parasha?.let { "Parashat ${it.englishName}" } ?: "Shabbat"
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_SHABBAT,
                        notifId = NotificationScheduler.NOTIF_ID_SHABBAT_COUNTDOWN,
                        title = "Shabbat Approaching • $parashaLabel",
                        body = "Candle lighting in ${settings.location.name} is at $candleTime. This banner clears automatically at candle lighting.",
                        ongoing = true,
                        timeoutAfterMillis = remainingMs
                    )
                }
            }

            ScheduledAlertType.SHABBAT_CANDLES -> {
                if (settings.shabbatReminderEnabled) {
                    val shabbat = ZmanimEngine.getUpcomingShabbat(
                        today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion, settings.elevationMeters
                    )
                    val candleTime = ZmanimEngine.formatTime(shabbat.candleLightingMillis, tzId)
                    val parashaLabel = shabbat.parasha?.let { " • Parashat ${it.englishName}" } ?: ""
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_SHABBAT,
                        notifId = NotificationScheduler.NOTIF_ID_SHABBAT_CANDLES,
                        title = "Shabbat Candle Lighting in ${settings.shabbatLeadMinutes} min",
                        body = "Light candles at $candleTime in ${settings.location.name}$parashaLabel. Shabbat Shalom!"
                    )
                }
            }

            ScheduledAlertType.SHABBAT_DND -> {
                if (settings.dndReminderEnabled) {
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_SHABBAT,
                        notifId = NotificationScheduler.NOTIF_ID_SHABBAT_DND,
                        title = "Prepare for Shabbat — Silent / DND",
                        body = "Candle lighting is in 15 minutes. Tap to open Sound & Do Not Disturb settings.",
                        openDndSettings = true
                    )
                }
            }

            ScheduledAlertType.SHABBAT_HAVDALAH -> {
                if (settings.shabbatReminderEnabled) {
                    val shabbat = ZmanimEngine.getUpcomingShabbat(
                        today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion, settings.elevationMeters
                    )
                    val havdalahTime = ZmanimEngine.formatTime(shabbat.havdalahMillis, tzId)
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_SHABBAT,
                        notifId = NotificationScheduler.NOTIF_ID_SHABBAT_HAVDALAH,
                        title = "Shabbat Ends — Havdalah",
                        body = "Shabbat concludes at $havdalahTime in ${settings.location.name} (${settings.havdalahOpinion.label}). Shavua Tov!"
                    )
                }
            }

            ScheduledAlertType.HOLIDAY -> {
                if (settings.holidayReminderEnabled) {
                    val fallbackTitle = inputData.getString(NotificationScheduler.KEY_TITLE)
                    val fallbackBody = inputData.getString(NotificationScheduler.KEY_BODY)
                    val todayHoliday = HebrewCalendarEngine.getHolidaysForDate(today, settings.isIsraelMode)
                        .firstOrNull()
                    val title = todayHoliday?.let { "${it.name} (${it.hebrewName})" }
                        ?: fallbackTitle
                        ?: "Jewish Holiday Reminder"
                    val body = if (todayHoliday != null) {
                        val extraCandle = if (todayHoliday.candleLightingApplies) {
                            val z = ZmanimEngine.calculateDailyZmanim(
                                today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion
                            )
                            val cStr = ZmanimEngine.formatTime(z.candleLightingMillis, tzId)
                            " Candle lighting at $cStr in ${settings.location.name}."
                        } else ""
                        "${todayHoliday.hebrewDate.formatEnglish()} — ${todayHoliday.description}$extraCandle"
                    } else {
                        fallbackBody ?: "Chag Sameach from Luach."
                    }
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_HOLIDAYS,
                        notifId = NotificationScheduler.NOTIF_ID_HOLIDAY,
                        title = title,
                        body = body
                    )
                }
            }

            ScheduledAlertType.OMER_EVENING -> {
                if (settings.omerReminderEnabled) {
                    val title = inputData.getString(NotificationScheduler.KEY_TITLE) ?: "Sefirat HaOmer"
                    val body = inputData.getString(NotificationScheduler.KEY_BODY)
                        ?: "Nightfall has arrived — open Luach to count tonight's Omer with blessing."
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_HOLIDAYS,
                        notifId = NotificationScheduler.NOTIF_ID_OMER,
                        title = title,
                        body = body
                    )
                }
            }

            ScheduledAlertType.MILESTONE -> {
                val title = inputData.getString(NotificationScheduler.KEY_TITLE) ?: "Hebrew Milestone Today"
                val body = inputData.getString(NotificationScheduler.KEY_BODY) ?: "Open Luach to view your family milestone."
                NotificationScheduler.showNotificationNow(
                    context = applicationContext,
                    channelId = NotificationScheduler.CHANNEL_HOLIDAYS,
                    notifId = NotificationScheduler.NOTIF_ID_MILESTONE,
                    title = title,
                    body = body
                )
            }

            ScheduledAlertType.DAILY_MORNING -> {
                if (settings.dailyMorningEnabled) {
                    val details = HebrewCalendarEngine.getDayDetails(today, settings.isIsraelMode)
                    val zmanim = ZmanimEngine.calculateDailyZmanim(
                        today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
                        settings.zmanimOpinion, settings.elevationMeters
                    )
                    val shema = zmanim.items.firstOrNull { it.id == "shema_gra" }?.timeMillis
                    val shemaStr = ZmanimEngine.formatTime(shema, tzId)
                    val omerPart = details.omerDay?.let { " • Omer Day $it" } ?: ""
                    NotificationScheduler.showNotificationNow(
                        context = applicationContext,
                        channelId = NotificationScheduler.CHANNEL_DAILY,
                        notifId = NotificationScheduler.NOTIF_ID_DAILY,
                        title = "${details.hebrewDate.formatEnglish()} • ${details.hebrewDate.formatHebrew()}",
                        body = "Latest Shema (GRA): $shemaStr (${settings.location.name}) • Daf Yomi: ${details.dafYomi.formatEnglish()}$omerPart"
                    )
                }
            }
        }

        LuachWidgetProvider.refreshAll(applicationContext)
        NotificationScheduler.scheduleAll(applicationContext, settings)
        return Result.success()
    }
}

class LuachScheduleRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsRepo = LuachPreferencesRepository(applicationContext)
        var settings = prefsRepo.settingsFlow.first()

        val activeLocation = resolveCurrentLocation(applicationContext, prefsRepo, settings.location)
        if (activeLocation != settings.location) {
            settings = settings.copy(location = activeLocation, isIsraelMode = activeLocation.isIsrael)
        }
        LuachWidgetProvider.refreshAll(applicationContext)
        if (settings.notificationsEnabled) {
            NotificationScheduler.scheduleAll(applicationContext, settings)
        }
        return Result.success()
    }
}

internal suspend fun resolveCurrentLocation(
    context: Context,
    prefsRepo: LuachPreferencesRepository,
    savedLocation: CityLocation
): CityLocation {
    val helper = LocationHelper(context)
    if (!helper.hasLocationPermission()) return savedLocation

    val detected = helper.detectCurrentCity().getOrNull() ?: return savedLocation
    val distanceMeters = FloatArray(1)
    Location.distanceBetween(
        savedLocation.latitude, savedLocation.longitude,
        detected.latitude, detected.longitude,
        distanceMeters
    )
    val movedSignificantly = distanceMeters[0] > 20_000f ||
        !savedLocation.timeZoneId.equals(detected.timeZoneId, ignoreCase = true)

    return if (movedSignificantly) {
        prefsRepo.updateLocation(detected)
        detected
    } else {
        savedLocation
    }
}
