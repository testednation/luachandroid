package com.example.integration

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.calendar.CityLocation
import com.example.calendar.DeviceCalendar
import com.example.calendar.DeviceCalendarEvent
import com.example.calendar.GregorianDate
import com.example.calendar.HavdalahOpinion
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HolidayCategory
import com.example.calendar.TorahAndDafEngine
import com.example.calendar.ZmanimEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.TimeZone

/**
 * Full real Android CalendarContract integration:
 * - Reads device calendars & user events for display inside Luach
 * - Syncs Jewish holidays, Shabbat candle lighting & Havdalah, Rosh Chodesh, and Parasha
 * - Safely removes only Luach-created events via [LUACH_SYNC_MARKER]
 * - Supports zero-permission Intent.ACTION_INSERT for single-event export
 */
class AndroidCalendarManager(private val context: Context) {

    companion object {
        const val LUACH_SYNC_MARKER = "[Luach Jewish Calendar]"
    }

    fun hasReadPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCalendarPermissions(): Boolean = hasReadPermission() && hasWritePermission()

    suspend fun getWritableCalendars(): List<DeviceCalendar> = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) return@withContext emptyList()
        val list = mutableListOf<DeviceCalendar>()
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?"
        val args = arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString())

        try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                args,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                while (cursor.moveToNext()) {
                    list.add(
                        DeviceCalendar(
                            id = cursor.getLong(idIdx),
                            displayName = cursor.getString(nameIdx) ?: "Calendar",
                            accountName = cursor.getString(accIdx) ?: "",
                            color = cursor.getInt(colorIdx)
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext emptyList()
        }
        list
    }

    suspend fun getEventsInRange(
        startDate: GregorianDate,
        endDate: GregorianDate
    ): Map<GregorianDate, List<DeviceCalendarEvent>> = withContext(Dispatchers.IO) {
        if (!hasReadPermission()) return@withContext emptyMap()
        val tz = TimeZone.getDefault()
        val startMs = startDate.toEpochMillisStartOfDay(tz)
        val endMs = endDate.plusDays(1).toEpochMillisStartOfDay(tz) - 1L
        val result = mutableMapOf<GregorianDate, MutableList<DeviceCalendarEvent>>()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.DESCRIPTION
        )
        try {
            CalendarContract.Instances.query(
                context.contentResolver,
                projection,
                startMs,
                endMs
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val descIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)

                val cal = java.util.Calendar.getInstance(tz)
                val utcCal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC"))

                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIdx)?.takeIf { it.isNotBlank() } ?: continue
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val color = cursor.getInt(colorIdx)
                    val desc = cursor.getString(descIdx) ?: ""

                    val targetCal = if (allDay) utcCal else cal
                    targetCal.timeInMillis = begin
                    val dayKey = GregorianDate(
                        targetCal.get(java.util.Calendar.YEAR),
                        targetCal.get(java.util.Calendar.MONTH) + 1,
                        targetCal.get(java.util.Calendar.DAY_OF_MONTH)
                    )
                    val event = DeviceCalendarEvent(
                        id = cursor.getLong(idIdx),
                        title = title,
                        startMillis = begin,
                        endMillis = end,
                        allDay = allDay,
                        calendarColor = color,
                        isLuachSynced = desc.contains(LUACH_SYNC_MARKER)
                    )
                    result.getOrPut(dayKey) { mutableListOf() }.add(event)
                }
            }
        } catch (_: Exception) {
            return@withContext emptyMap()
        }
        result
    }

    /**
     * Syncs the next 365 days of selected Jewish calendar events into the chosen Android Calendar.
     * Clears any previously Luach-synced events in that calendar first to prevent duplicates.
     */
    suspend fun syncNextYearToCalendar(
        calendarId: Long,
        location: CityLocation,
        isIsrael: Boolean,
        candleLightingMinutes: Int,
        havdalahOpinion: HavdalahOpinion,
        syncHolidays: Boolean,
        syncShabbatTimes: Boolean,
        syncRoshChodesh: Boolean,
        syncParasha: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermissions()) {
            return@withContext Result.failure(SecurityException("Calendar permissions are not granted."))
        }
        try {
            clearSyncedEvents(calendarId)
            val today = GregorianDate.today()
            val tz = TimeZone.getTimeZone(location.timeZoneId)
            val utcTz = TimeZone.getTimeZone("UTC")
            var inserted = 0

            for (offset in 0L until 365L) {
                val date = today.plusDays(offset)
                val heb = HebrewCalendarEngine.gregorianToHebrew(date)
                val holidays = HebrewCalendarEngine.getHolidaysForDate(date, isIsrael)

                // 1) Holidays & Fasts & Rosh Chodesh
                for (holiday in holidays) {
                    val shouldInclude = when (holiday.category) {
                        HolidayCategory.ROSH_CHODESH -> syncRoshChodesh
                        HolidayCategory.SPECIAL_SHABBAT -> false
                        else -> syncHolidays
                    }
                    if (shouldInclude) {
                        val allDayStart = date.toEpochMillisStartOfDay(utcTz)
                        val allDayEnd = date.plusDays(1).toEpochMillisStartOfDay(utcTz)
                        val values = ContentValues().apply {
                            put(CalendarContract.Events.CALENDAR_ID, calendarId)
                            put(CalendarContract.Events.TITLE, "${holiday.name} (${holiday.hebrewName})")
                            put(
                                CalendarContract.Events.DESCRIPTION,
                                "${holiday.description}\nHebrew Date: ${heb.formatEnglish()} (${heb.formatHebrew()})\n\n$LUACH_SYNC_MARKER"
                            )
                            put(CalendarContract.Events.DTSTART, allDayStart)
                            put(CalendarContract.Events.DTEND, allDayEnd)
                            put(CalendarContract.Events.ALL_DAY, 1)
                            put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                        }
                        if (context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) {
                            inserted++
                        }
                    }
                }

                // 2) Weekly Shabbat Candle Lighting (Friday)
                if (syncShabbatTimes && date.isFriday) {
                    val zmanim = ZmanimEngine.calculateDailyZmanim(
                        date, location, candleLightingMinutes, havdalahOpinion
                    )
                    val candlesMs = zmanim.candleLightingMillis
                    if (candlesMs != null) {
                        val parasha = TorahAndDafEngine.getParashaForWeek(date, isIsrael)
                        val title = if (parasha != null) {
                            "Candle Lighting — Parashat ${parasha.englishName}"
                        } else {
                            "Shabbat Candle Lighting"
                        }
                        val values = ContentValues().apply {
                            put(CalendarContract.Events.CALENDAR_ID, calendarId)
                            put(CalendarContract.Events.TITLE, title)
                            put(
                                CalendarContract.Events.DESCRIPTION,
                                "Location: ${location.displayName()} ($candleLightingMinutes min before sunset)\n$LUACH_SYNC_MARKER"
                            )
                            put(CalendarContract.Events.DTSTART, candlesMs)
                            put(CalendarContract.Events.DTEND, candlesMs + 18L * 60_000L)
                            put(CalendarContract.Events.EVENT_TIMEZONE, tz.id)
                            put(CalendarContract.Events.EVENT_LOCATION, location.displayName())
                        }
                        if (context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) {
                            inserted++
                        }
                    }
                }

                // 3) Shabbat Havdalah & Weekly Parasha (Saturday)
                if (date.isShabbat) {
                    val parasha = TorahAndDafEngine.getParashaForWeek(date, isIsrael)
                    if (syncParasha && parasha != null) {
                        val allDayStart = date.toEpochMillisStartOfDay(utcTz)
                        val allDayEnd = date.plusDays(1).toEpochMillisStartOfDay(utcTz)
                        val values = ContentValues().apply {
                            put(CalendarContract.Events.CALENDAR_ID, calendarId)
                            put(CalendarContract.Events.TITLE, "Parashat ${parasha.englishName} (${parasha.hebrewName})")
                            put(
                                CalendarContract.Events.DESCRIPTION,
                                "Weekly Torah Portion: ${parasha.book} (${parasha.reference})\nHebrew Date: ${heb.formatEnglish()}\n\n$LUACH_SYNC_MARKER"
                            )
                            put(CalendarContract.Events.DTSTART, allDayStart)
                            put(CalendarContract.Events.DTEND, allDayEnd)
                            put(CalendarContract.Events.ALL_DAY, 1)
                            put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                        }
                        if (context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) {
                            inserted++
                        }
                    }
                    if (syncShabbatTimes) {
                        val zmanim = ZmanimEngine.calculateDailyZmanim(
                            date, location, candleLightingMinutes, havdalahOpinion
                        )
                        val havdalahMs = zmanim.havdalahMillis
                        if (havdalahMs != null) {
                            val values = ContentValues().apply {
                                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                                put(CalendarContract.Events.TITLE, "Havdalah — Shabbat Ends")
                                put(
                                    CalendarContract.Events.DESCRIPTION,
                                    "Shabbat concludes (${havdalahOpinion.label}) in ${location.displayName()}.\n$LUACH_SYNC_MARKER"
                                )
                                put(CalendarContract.Events.DTSTART, havdalahMs)
                                put(CalendarContract.Events.DTEND, havdalahMs + 15L * 60_000L)
                                put(CalendarContract.Events.EVENT_TIMEZONE, tz.id)
                                put(CalendarContract.Events.EVENT_LOCATION, location.displayName())
                            }
                            if (context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) {
                                inserted++
                            }
                        }
                    }
                }
            }
            Result.success(inserted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearSyncedEvents(calendarId: Long? = null): Result<Int> = withContext(Dispatchers.IO) {
        if (!hasCalendarPermissions()) {
            return@withContext Result.failure(SecurityException("Calendar permissions are not granted."))
        }
        try {
            val selection = if (calendarId != null && calendarId > 0L) {
                "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DESCRIPTION} LIKE ?"
            } else {
                "${CalendarContract.Events.DESCRIPTION} LIKE ?"
            }
            val args = if (calendarId != null && calendarId > 0L) {
                arrayOf(calendarId.toString(), "%$LUACH_SYNC_MARKER%")
            } else {
                arrayOf("%$LUACH_SYNC_MARKER%")
            }
            val deleted = context.contentResolver.delete(
                CalendarContract.Events.CONTENT_URI,
                selection,
                args
            )
            Result.success(deleted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Zero-permission native Android Calendar insert intent for exporting any single
     * holiday, Shabbat time, or converted Hebrew anniversary/Yahrzeit.
     */
    fun buildInsertEventIntent(
        title: String,
        description: String,
        startMillis: Long,
        endMillis: Long,
        allDay: Boolean,
        location: String? = null
    ): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, allDay)
            if (!location.isNullOrBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
