package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.ZmanimEngine
import com.example.data.LuachPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.TimeZone

/**
 * Home screen App Widget displaying today's Hebrew & Gregorian date,
 * weekly Parasha, and upcoming Shabbat Candle Lighting & Havdalah times.
 */
class LuachWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LuachWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateAllWidgets(context, manager, ids)
            }
        }

        private fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val settings = runBlocking {
                LuachPreferencesRepository(context.applicationContext).settingsFlow.first()
            }
            val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
            val today = GregorianDate.today(tz)
            val details = HebrewCalendarEngine.getDayDetails(today, settings.isIsraelMode)
            val shabbat = ZmanimEngine.getUpcomingShabbat(
                today,
                settings.location,
                settings.candleLightingMinutes,
                settings.havdalahOpinion,
                settings.elevationMeters
            )
            val candles = ZmanimEngine.formatTime(shabbat.candleLightingMillis, settings.location.timeZoneId)
            val havdalah = ZmanimEngine.formatTime(shabbat.havdalahMillis, settings.location.timeZoneId)
            val parashaLine = buildString {
                shabbat.parasha?.let { append("Parashat ${it.englishName}") } ?: append("Shabbat")
                details.omerDay?.let { append(" • Omer Day $it") }
                details.holidays.firstOrNull()?.let { append(" • ${it.name}") }
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_luach).apply {
                    setTextViewText(R.id.widget_hebrew_date, "${details.hebrewDate.formatEnglish()} • ${details.hebrewDate.formatHebrew()}")
                    setTextViewText(R.id.widget_city, settings.location.name)
                    setTextViewText(R.id.widget_gregorian_date, today.formatFull())
                    setTextViewText(R.id.widget_parasha, parashaLine)
                    setTextViewText(R.id.widget_candles, "Candles: $candles")
                    setTextViewText(R.id.widget_havdalah, "Havdalah: $havdalah")
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
