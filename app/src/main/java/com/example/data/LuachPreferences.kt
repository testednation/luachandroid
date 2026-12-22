package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.calendar.CityLocation
import com.example.calendar.HavdalahOpinion
import com.example.calendar.ZmanimEngine
import com.example.ui.theme.CoverColorway
import com.example.ui.theme.PlannerLayoutMode
import com.example.ui.theme.PlannerStyle
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.luachDataStore: DataStore<Preferences> by preferencesDataStore(name = "luach_prefs")

enum class ZmanimOpinion(val label: String, val subtitle: String) {
    GRA("Vilna Gaon (GRA)", "Halachic hours from sunrise to sunset"),
    MGA("Magen Avraham (MGA)", "Halachic hours from 72 min before sunrise to 72 min after sunset")
}

data class LuachSettings(
    val location: CityLocation = ZmanimEngine.WORLD_CITIES[2], // New York default
    val secondaryCity: CityLocation? = ZmanimEngine.WORLD_CITIES[0], // Jerusalem comparison default
    val isIsraelMode: Boolean = false,
    val candleLightingMinutes: Int = 18,
    val havdalahOpinion: HavdalahOpinion = HavdalahOpinion.STARS_8_5_DEG,
    val zmanimOpinion: ZmanimOpinion = ZmanimOpinion.GRA,
    val elevationMeters: Int = 0,
    val pinnedZmanIds: Set<String> = setOf("shema_gra", "chatzot", "plag", "sunset"),
    // Hemlock & Oak Appearance & Planner Style
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val coverColorway: CoverColorway = CoverColorway.NATURAL_PEARL,
    val plannerStyle: PlannerStyle = PlannerStyle.SIGNATURE,
    val plannerLayoutMode: PlannerLayoutMode = PlannerLayoutMode.MONTHLY,
    // Notifications
    val notificationsEnabled: Boolean = true,
    val shabbatReminderEnabled: Boolean = true,
    val shabbatLeadMinutes: Int = 30,
    val shabbatCountdownEnabled: Boolean = true,
    val dndReminderEnabled: Boolean = true,
    val holidayReminderEnabled: Boolean = true,
    val omerReminderEnabled: Boolean = true,
    val dailyMorningEnabled: Boolean = false,
    // Android Calendar Sync
    val selectedCalendarId: Long = -1L,
    val selectedCalendarName: String = "",
    val syncHolidays: Boolean = true,
    val syncShabbatTimes: Boolean = true,
    val syncRoshChodesh: Boolean = true,
    val syncParasha: Boolean = true,
    val lastSyncTimestamp: Long = 0L,
    val lastSyncedCount: Int = 0
)

class LuachPreferencesRepository(private val context: Context) {

    private object Keys {
        val CITY_NAME = stringPreferencesKey("city_name")
        val CITY_COUNTRY = stringPreferencesKey("city_country")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val IS_ISRAEL = booleanPreferencesKey("is_israel")

        val SEC_CITY_ENABLED = booleanPreferencesKey("sec_city_enabled")
        val SEC_CITY_NAME = stringPreferencesKey("sec_city_name")

        val CANDLE_MINUTES = intPreferencesKey("candle_minutes")
        val HAVDALAH_OPINION = stringPreferencesKey("havdalah_opinion")
        val ZMANIM_OPINION = stringPreferencesKey("zmanim_opinion")
        val ELEVATION_METERS = intPreferencesKey("elevation_meters")
        val PINNED_ZMANIM = stringSetPreferencesKey("pinned_zmanim")

        val THEME_PREF = stringPreferencesKey("theme_pref")
        val COVER_COLORWAY = stringPreferencesKey("cover_colorway")
        val PLANNER_STYLE = stringPreferencesKey("planner_style")
        val PLANNER_LAYOUT = stringPreferencesKey("planner_layout")

        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val SHABBAT_NOTIF = booleanPreferencesKey("shabbat_notif")
        val SHABBAT_LEAD_MIN = intPreferencesKey("shabbat_lead_min")
        val SHABBAT_COUNTDOWN = booleanPreferencesKey("shabbat_countdown")
        val DND_REMINDER = booleanPreferencesKey("dnd_reminder")
        val HOLIDAY_NOTIF = booleanPreferencesKey("holiday_notif")
        val OMER_NOTIF = booleanPreferencesKey("omer_notif")
        val DAILY_NOTIF = booleanPreferencesKey("daily_notif")

        val SELECTED_CAL_ID = longPreferencesKey("selected_cal_id")
        val SELECTED_CAL_NAME = stringPreferencesKey("selected_cal_name")
        val SYNC_HOLIDAYS = booleanPreferencesKey("sync_holidays")
        val SYNC_SHABBAT = booleanPreferencesKey("sync_shabbat")
        val SYNC_ROSH_CHODESH = booleanPreferencesKey("sync_rosh_chodesh")
        val SYNC_PARASHA = booleanPreferencesKey("sync_parasha")
        val LAST_SYNC_TS = longPreferencesKey("last_sync_ts")
        val LAST_SYNC_COUNT = intPreferencesKey("last_sync_count")
    }

    val settingsFlow: Flow<LuachSettings> = context.luachDataStore.data.map { prefs ->
        val defaultCity = ZmanimEngine.WORLD_CITIES[2] // New York
        val isIsrael = prefs[Keys.IS_ISRAEL] ?: defaultCity.isIsrael
        val location = CityLocation(
            name = prefs[Keys.CITY_NAME] ?: defaultCity.name,
            country = prefs[Keys.CITY_COUNTRY] ?: defaultCity.country,
            latitude = prefs[Keys.LATITUDE] ?: defaultCity.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaultCity.longitude,
            timeZoneId = prefs[Keys.TIMEZONE_ID] ?: defaultCity.timeZoneId,
            isIsrael = isIsrael
        )
        val secEnabled = prefs[Keys.SEC_CITY_ENABLED] ?: true
        val secondaryCity = if (secEnabled) {
            val secName = prefs[Keys.SEC_CITY_NAME] ?: "Jerusalem"
            ZmanimEngine.WORLD_CITIES.firstOrNull { it.name == secName } ?: ZmanimEngine.WORLD_CITIES[0]
        } else {
            null
        }

        val havdalah = prefs[Keys.HAVDALAH_OPINION]?.let { name ->
            HavdalahOpinion.entries.firstOrNull { it.name == name }
        } ?: HavdalahOpinion.STARS_8_5_DEG
        val zmanimOpinion = prefs[Keys.ZMANIM_OPINION]?.let { name ->
            ZmanimOpinion.entries.firstOrNull { it.name == name }
        } ?: ZmanimOpinion.GRA
        val theme = prefs[Keys.THEME_PREF]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
        } ?: ThemePreference.SYSTEM
        val colorway = prefs[Keys.COVER_COLORWAY]?.let { name ->
            CoverColorway.entries.firstOrNull { it.name == name }
        } ?: CoverColorway.NATURAL_PEARL
        val plannerStyle = prefs[Keys.PLANNER_STYLE]?.let { name ->
            PlannerStyle.entries.firstOrNull { it.name == name }
        } ?: PlannerStyle.SIGNATURE
        val plannerLayout = prefs[Keys.PLANNER_LAYOUT]?.let { name ->
            PlannerLayoutMode.entries.firstOrNull { it.name == name }
        } ?: PlannerLayoutMode.MONTHLY

        LuachSettings(
            location = location,
            secondaryCity = secondaryCity,
            isIsraelMode = isIsrael,
            candleLightingMinutes = prefs[Keys.CANDLE_MINUTES] ?: 18,
            havdalahOpinion = havdalah,
            zmanimOpinion = zmanimOpinion,
            elevationMeters = prefs[Keys.ELEVATION_METERS] ?: 0,
            pinnedZmanIds = prefs[Keys.PINNED_ZMANIM] ?: setOf("shema_gra", "chatzot", "plag", "sunset"),
            themePreference = theme,
            coverColorway = colorway,
            plannerStyle = plannerStyle,
            plannerLayoutMode = plannerLayout,
            notificationsEnabled = prefs[Keys.NOTIF_ENABLED] ?: true,
            shabbatReminderEnabled = prefs[Keys.SHABBAT_NOTIF] ?: true,
            shabbatLeadMinutes = prefs[Keys.SHABBAT_LEAD_MIN] ?: 30,
            shabbatCountdownEnabled = prefs[Keys.SHABBAT_COUNTDOWN] ?: true,
            dndReminderEnabled = prefs[Keys.DND_REMINDER] ?: true,
            holidayReminderEnabled = prefs[Keys.HOLIDAY_NOTIF] ?: true,
            omerReminderEnabled = prefs[Keys.OMER_NOTIF] ?: true,
            dailyMorningEnabled = prefs[Keys.DAILY_NOTIF] ?: false,
            selectedCalendarId = prefs[Keys.SELECTED_CAL_ID] ?: -1L,
            selectedCalendarName = prefs[Keys.SELECTED_CAL_NAME] ?: "",
            syncHolidays = prefs[Keys.SYNC_HOLIDAYS] ?: true,
            syncShabbatTimes = prefs[Keys.SYNC_SHABBAT] ?: true,
            syncRoshChodesh = prefs[Keys.SYNC_ROSH_CHODESH] ?: true,
            syncParasha = prefs[Keys.SYNC_PARASHA] ?: true,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TS] ?: 0L,
            lastSyncedCount = prefs[Keys.LAST_SYNC_COUNT] ?: 0
        )
    }

    suspend fun updateLocation(city: CityLocation) {
        context.luachDataStore.edit { prefs ->
            prefs[Keys.CITY_NAME] = city.name
            prefs[Keys.CITY_COUNTRY] = city.country
            prefs[Keys.LATITUDE] = city.latitude
            prefs[Keys.LONGITUDE] = city.longitude
            prefs[Keys.TIMEZONE_ID] = city.timeZoneId
            prefs[Keys.IS_ISRAEL] = city.isIsrael
            if (city.name == "Jerusalem") {
                prefs[Keys.CANDLE_MINUTES] = 40
            } else if ((prefs[Keys.CANDLE_MINUTES] ?: 18) == 40) {
                prefs[Keys.CANDLE_MINUTES] = 18
            }
        }
    }

    suspend fun updateSecondaryCity(city: CityLocation?) {
        context.luachDataStore.edit { prefs ->
            if (city == null) {
                prefs[Keys.SEC_CITY_ENABLED] = false
            } else {
                prefs[Keys.SEC_CITY_ENABLED] = true
                prefs[Keys.SEC_CITY_NAME] = city.name
            }
        }
    }

    suspend fun updateIsraelMode(isIsrael: Boolean) {
        context.luachDataStore.edit { it[Keys.IS_ISRAEL] = isIsrael }
    }

    suspend fun updateCandleMinutes(minutes: Int) {
        context.luachDataStore.edit { it[Keys.CANDLE_MINUTES] = minutes }
    }

    suspend fun updateHavdalahOpinion(opinion: HavdalahOpinion) {
        context.luachDataStore.edit { it[Keys.HAVDALAH_OPINION] = opinion.name }
    }

    suspend fun updateZmanimOpinion(opinion: ZmanimOpinion) {
        context.luachDataStore.edit { it[Keys.ZMANIM_OPINION] = opinion.name }
    }

    suspend fun updateElevationMeters(meters: Int) {
        context.luachDataStore.edit { it[Keys.ELEVATION_METERS] = meters.coerceIn(0, 4000) }
    }

    suspend fun togglePinnedZman(zmanId: String) {
        context.luachDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_ZMANIM] ?: setOf("shema_gra", "chatzot", "plag", "sunset")
            prefs[Keys.PINNED_ZMANIM] = if (zmanId in current) current - zmanId else current + zmanId
        }
    }

    suspend fun updateTheme(theme: ThemePreference) {
        context.luachDataStore.edit { it[Keys.THEME_PREF] = theme.name }
    }

    suspend fun updateCoverColorway(colorway: CoverColorway) {
        context.luachDataStore.edit { it[Keys.COVER_COLORWAY] = colorway.name }
    }

    suspend fun updatePlannerStyle(style: PlannerStyle) {
        context.luachDataStore.edit { it[Keys.PLANNER_STYLE] = style.name }
    }

    suspend fun updatePlannerLayoutMode(layoutMode: PlannerLayoutMode) {
        context.luachDataStore.edit { it[Keys.PLANNER_LAYOUT] = layoutMode.name }
    }

    suspend fun updateNotifications(
        enabled: Boolean? = null,
        shabbat: Boolean? = null,
        shabbatLeadMinutes: Int? = null,
        shabbatCountdown: Boolean? = null,
        dndReminder: Boolean? = null,
        holiday: Boolean? = null,
        omer: Boolean? = null,
        dailyMorning: Boolean? = null
    ) {
        context.luachDataStore.edit { prefs ->
            enabled?.let { prefs[Keys.NOTIF_ENABLED] = it }
            shabbat?.let { prefs[Keys.SHABBAT_NOTIF] = it }
            shabbatLeadMinutes?.let { prefs[Keys.SHABBAT_LEAD_MIN] = it }
            shabbatCountdown?.let { prefs[Keys.SHABBAT_COUNTDOWN] = it }
            dndReminder?.let { prefs[Keys.DND_REMINDER] = it }
            holiday?.let { prefs[Keys.HOLIDAY_NOTIF] = it }
            omer?.let { prefs[Keys.OMER_NOTIF] = it }
            dailyMorning?.let { prefs[Keys.DAILY_NOTIF] = it }
        }
    }

    suspend fun updateCalendarSelection(id: Long, name: String) {
        context.luachDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CAL_ID] = id
            prefs[Keys.SELECTED_CAL_NAME] = name
        }
    }

    suspend fun updateSyncOptions(
        holidays: Boolean? = null,
        shabbat: Boolean? = null,
        roshChodesh: Boolean? = null,
        parasha: Boolean? = null
    ) {
        context.luachDataStore.edit { prefs ->
            holidays?.let { prefs[Keys.SYNC_HOLIDAYS] = it }
            shabbat?.let { prefs[Keys.SYNC_SHABBAT] = it }
            roshChodesh?.let { prefs[Keys.SYNC_ROSH_CHODESH] = it }
            parasha?.let { prefs[Keys.SYNC_PARASHA] = it }
        }
    }

    suspend fun recordSyncResult(count: Int, timestamp: Long = System.currentTimeMillis()) {
        context.luachDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_COUNT] = count
            prefs[Keys.LAST_SYNC_TS] = timestamp
        }
    }
}
