package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calendar.CityLocation
import com.example.calendar.DailyStudyEngine
import com.example.calendar.DailyStudyItem
import com.example.calendar.DailyZmanim
import com.example.calendar.DayDetails
import com.example.calendar.DeviceCalendar
import com.example.calendar.DeviceCalendarEvent
import com.example.calendar.GregorianDate
import com.example.calendar.HavdalahOpinion
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.HebrewMonth
import com.example.calendar.HolidayCategory
import com.example.calendar.JewishHoliday
import com.example.calendar.MoladInfo
import com.example.calendar.ShabbatTimes
import com.example.calendar.ZmanimEngine
import com.example.data.DailyPlannerEntry
import com.example.data.LuachFirestoreRepository
import com.example.data.LuachPreferencesRepository
import com.example.data.LuachSettings
import com.example.data.MilestoneCalculator
import com.example.data.MilestoneOccurrence
import com.example.data.MilestoneType
import com.example.data.OmerNusach
import com.example.data.OmerProgress
import com.example.data.PersonalMilestone
import com.example.data.ZmanimOpinion
import com.example.integration.AndroidCalendarManager
import com.example.integration.LocationHelper
import com.example.integration.ShareCardGenerator
import com.example.notifications.NotificationScheduler
import com.example.notifications.ScheduledAlertPreview
import com.example.ui.components.ConversionDirection
import com.example.ui.theme.CoverColorway
import com.example.ui.theme.PlannerLayoutMode
import com.example.ui.theme.PlannerStyle
import com.example.ui.theme.ThemePreference
import com.example.widget.LuachWidgetProvider
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

enum class LuachTab(val route: String) {
    TODAY("today"),
    CALENDAR("calendar"),
    ZMANIM("zmanim"),
    HOLIDAYS("holidays"),
    SYNC("sync")
}

enum class CalendarDisplayMode { GREGORIAN, HEBREW }

enum class ZmanimSubTab(val label: String) {
    DAILY("Daily"),
    COMPARE("Multi-City"),
    COMPASS("Mizrach")
}

enum class HolidaysSubTab(val label: String) {
    MILESTONES("Milestones"),
    STUDY("Study"),
    OMER("Omer"),
    CHANUKAH("Chanukah"),
    HOLIDAYS("Holidays"),
    CONVERTER("Converter")
}

enum class HolidayFilter(val label: String) {
    ALL("All"),
    MAJOR("Major"),
    MINOR("Minor"),
    FAST("Fasts"),
    ROSH_CHODESH("Rosh Chodesh")
}

data class CalendarDayCell(
    val gregorianDate: GregorianDate,
    val hebrewDate: HebrewDate,
    val isInCurrentMonth: Boolean,
    val isToday: Boolean,
    val isShabbat: Boolean,
    val hasMajorHoliday: Boolean,
    val hasMinorOrFast: Boolean,
    val isRoshChodesh: Boolean,
    val hasMilestone: Boolean,
    val deviceEventsCount: Int
)

data class LuachUiState(
    val activeTab: LuachTab = LuachTab.TODAY,
    val settings: LuachSettings = LuachSettings(),
    // Today
    val todayDate: GregorianDate = GregorianDate.today(),
    val todayDetails: DayDetails = HebrewCalendarEngine.getDayDetails(GregorianDate.today(), false),
    val todayZmanim: DailyZmanim = ZmanimEngine.calculateDailyZmanim(GregorianDate.today(), LuachSettings().location),
    val upcomingShabbat: ShabbatTimes = ZmanimEngine.getUpcomingShabbat(
        GregorianDate.today(), LuachSettings().location, 18, HavdalahOpinion.STARS_8_5_DEG
    ),
    val secondaryCityShabbat: ShabbatTimes? = null,
    val secondaryCityZmanim: DailyZmanim? = null,
    val upcomingHolidays: List<JewishHoliday> = emptyList(),
    val todayDeviceEvents: List<DeviceCalendarEvent> = emptyList(),
    val todayStudyItems: List<DailyStudyItem> = DailyStudyEngine.getDailyStudySchedule(GregorianDate.today(), false),
    // Firestore Cloud Data (per authenticated user)
    val rawMilestones: List<PersonalMilestone> = emptyList(),
    val milestones: List<MilestoneOccurrence> = emptyList(),
    val plannerEntries: Map<String, DailyPlannerEntry> = emptyMap(),
    val omerProgress: OmerProgress = OmerProgress(),
    // Month & Weekly Planner
    val calendarMode: CalendarDisplayMode = CalendarDisplayMode.GREGORIAN,
    val displayedGregYear: Int = GregorianDate.today().year,
    val displayedGregMonth: Int = GregorianDate.today().month,
    val displayedHebYear: Int = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).year,
    val displayedHebMonth: HebrewMonth = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).month,
    val selectedDate: GregorianDate = GregorianDate.today(),
    val selectedDayDetails: DayDetails = HebrewCalendarEngine.getDayDetails(GregorianDate.today(), false),
    val selectedDayZmanim: DailyZmanim = ZmanimEngine.calculateDailyZmanim(GregorianDate.today(), LuachSettings().location),
    val monthCells: List<CalendarDayCell> = emptyList(),
    val monthHeaderTitle: String = "",
    val monthHeaderSubtitle: String = "",
    val monthDeviceEvents: Map<GregorianDate, List<DeviceCalendarEvent>> = emptyMap(),
    // Zmanim & Compass Screen
    val zmanimSubTab: ZmanimSubTab = ZmanimSubTab.DAILY,
    val zmanimDate: GregorianDate = GregorianDate.today(),
    val zmanimData: DailyZmanim = ZmanimEngine.calculateDailyZmanim(GregorianDate.today(), LuachSettings().location),
    val zmanimHebrewDate: HebrewDate = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()),
    // Life, Milestones, Study, Omer, Chanukah, Holidays & Converter
    val holidaysSubTab: HolidaysSubTab = HolidaysSubTab.MILESTONES,
    val selectedHolidayYear: Int = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).year,
    val holidayFilter: HolidayFilter = HolidayFilter.ALL,
    val yearHolidays: List<JewishHoliday> = emptyList(),
    val converterDirection: ConversionDirection = ConversionDirection.GREGORIAN_TO_HEBREW,
    val converterGregDate: GregorianDate = GregorianDate.today(),
    val converterAfterSunset: Boolean = false,
    val converterHebDate: HebrewDate = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()),
    val converterAnniversaries: List<Pair<HebrewDate, GregorianDate>> = emptyList(),
    val currentMolad: MoladInfo = HebrewCalendarEngine.calculateMolad(
        HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).year,
        HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).month
    ),
    // Android Calendar & Permissions & Sync
    val hasCalendarPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val deviceCalendars: List<DeviceCalendar> = emptyList(),
    val scheduledAlerts: List<ScheduledAlertPreview> = emptyList(),
    val isSyncingCalendar: Boolean = false,
    val isDetectingLocation: Boolean = false,
    val showCityPicker: Boolean = false,
    val showSecondaryCityPicker: Boolean = false
)

class LuachViewModel(
    application: Application,
    private val uid: String
) : AndroidViewModel(application) {

    private val prefsRepo = LuachPreferencesRepository(application)
    private val firestoreRepo = LuachFirestoreRepository(application)
    val calendarManager = AndroidCalendarManager(application)
    private val locationHelper = LocationHelper(application)

    private val _uiState = MutableStateFlow(LuachUiState())
    val uiState: StateFlow<LuachUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        NotificationScheduler.ensureChannels(application)
        refreshPermissions()

        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                recomputeAll(settings)
                val alerts = NotificationScheduler.scheduleAll(
                    getApplication(), settings, _uiState.value.milestones
                )
                _uiState.update { it.copy(scheduledAlerts = alerts) }
                LuachWidgetProvider.refreshAll(getApplication())
            }
        }

        // Observe Firestore real-time streams for this signed-in user
        viewModelScope.launch {
            firestoreRepo.observeMilestones(uid).collect { rawList ->
                val state = _uiState.value
                val resolved = rawList.map {
                    MilestoneCalculator.resolveOccurrence(it, state.todayDate, state.settings.isIsraelMode)
                }
                _uiState.update { it.copy(rawMilestones = rawList, milestones = resolved) }
                rebuildMonthGridOnly()
                val alerts = NotificationScheduler.scheduleAll(getApplication(), state.settings, resolved)
                _uiState.update { it.copy(scheduledAlerts = alerts) }
            }
        }

        viewModelScope.launch {
            firestoreRepo.observePlannerDays(uid).collect { entries ->
                _uiState.update { it.copy(plannerEntries = entries) }
            }
        }

        val currentHebrewYear = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).year
        viewModelScope.launch {
            firestoreRepo.observeOmerProgress(uid, currentHebrewYear).collect { progress ->
                _uiState.update { it.copy(omerProgress = progress) }
            }
        }
    }

    fun selectTab(tab: LuachTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == LuachTab.SYNC || tab == LuachTab.CALENDAR || tab == LuachTab.TODAY) {
            refreshPermissions()
        }
    }

    fun openLifeSubTab(subTab: HolidaysSubTab) {
        _uiState.update { it.copy(activeTab = LuachTab.HOLIDAYS, holidaysSubTab = subTab) }
    }

    fun openZmanimSubTab(subTab: ZmanimSubTab) {
        _uiState.update { it.copy(activeTab = LuachTab.ZMANIM, zmanimSubTab = subTab) }
    }

    fun refreshPermissions() {
        val hasCal = calendarManager.hasCalendarPermissions()
        val hasNotif = NotificationScheduler.hasNotificationPermission(getApplication())
        val hasLoc = locationHelper.hasLocationPermission()
        _uiState.update {
            it.copy(
                hasCalendarPermission = hasCal,
                hasNotificationPermission = hasNotif,
                hasLocationPermission = hasLoc
            )
        }
        if (hasCal) {
            loadDeviceCalendarsAndEvents()
        }
        val alerts = NotificationScheduler.scheduleAll(
            getApplication(), _uiState.value.settings, _uiState.value.milestones
        )
        _uiState.update { it.copy(scheduledAlerts = alerts) }
    }

    private fun loadDeviceCalendarsAndEvents() {
        viewModelScope.launch {
            val calendars = calendarManager.getWritableCalendars()
            val currentSettings = _uiState.value.settings
            if (currentSettings.selectedCalendarId <= 0L && calendars.isNotEmpty()) {
                prefsRepo.updateCalendarSelection(calendars.first().id, calendars.first().displayName)
            }
            _uiState.update { it.copy(deviceCalendars = calendars) }
            refreshMonthDeviceEvents()
        }
    }

    private fun refreshMonthDeviceEvents() {
        if (!calendarManager.hasReadPermission()) return
        viewModelScope.launch {
            val state = _uiState.value
            val today = state.todayDate
            val todayMap = calendarManager.getEventsInRange(today, today)
            val cells = state.monthCells
            val rangeStart = cells.firstOrNull()?.gregorianDate ?: today.minusDays(7)
            val rangeEnd = cells.lastOrNull()?.gregorianDate ?: today.plusDays(35)
            val monthMap = calendarManager.getEventsInRange(rangeStart, rangeEnd)
            _uiState.update { s ->
                s.copy(
                    todayDeviceEvents = todayMap[today].orEmpty(),
                    monthDeviceEvents = monthMap,
                    monthCells = s.monthCells.map { cell ->
                        cell.copy(deviceEventsCount = monthMap[cell.gregorianDate]?.size ?: 0)
                    }
                )
            }
        }
    }

    private fun recomputeAll(settings: LuachSettings) {
        val tz = TimeZone.getTimeZone(settings.location.timeZoneId)
        val today = GregorianDate.today(tz)
        val todayDetails = HebrewCalendarEngine.getDayDetails(today, settings.isIsraelMode)
        val todayZmanim = ZmanimEngine.calculateDailyZmanim(
            today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
            settings.zmanimOpinion, settings.elevationMeters
        )
        val shabbat = ZmanimEngine.getUpcomingShabbat(
            today, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion, settings.elevationMeters
        )
        val secCity = settings.secondaryCity
        val secShabbat = secCity?.let {
            val secOffset = if (it.name == "Jerusalem") 40 else 18
            ZmanimEngine.getUpcomingShabbat(today, it, secOffset, settings.havdalahOpinion)
        }
        val secZmanim = secCity?.let {
            val secOffset = if (it.name == "Jerusalem") 40 else 18
            ZmanimEngine.calculateDailyZmanim(today, it, secOffset, settings.havdalahOpinion, settings.zmanimOpinion)
        }

        val upcoming = HebrewCalendarEngine.getUpcomingHolidays(
            today, settings.isIsraelMode, limit = 5, includeRoshChodesh = false
        )
        val studyItems = DailyStudyEngine.getDailyStudySchedule(today, settings.isIsraelMode)

        val s = _uiState.value
        val resolvedMilestones = s.rawMilestones.map {
            MilestoneCalculator.resolveOccurrence(it, today, settings.isIsraelMode)
        }
        val selectedDetails = HebrewCalendarEngine.getDayDetails(s.selectedDate, settings.isIsraelMode)
        val selectedZmanim = ZmanimEngine.calculateDailyZmanim(
            s.selectedDate, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
            settings.zmanimOpinion, settings.elevationMeters
        )
        val zmanimData = ZmanimEngine.calculateDailyZmanim(
            s.zmanimDate, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
            settings.zmanimOpinion, settings.elevationMeters
        )
        val yearHolidays = HebrewCalendarEngine.getHolidaysForHebrewYear(
            s.selectedHolidayYear, settings.isIsraelMode
        )

        val (cells, headerTitle, headerSubtitle) = buildMonthGrid(
            mode = s.calendarMode,
            gregYear = s.displayedGregYear,
            gregMonth = s.displayedGregMonth,
            hebYear = s.displayedHebYear,
            hebMonth = s.displayedHebMonth,
            today = today,
            isIsrael = settings.isIsraelMode,
            deviceEvents = s.monthDeviceEvents,
            milestones = resolvedMilestones
        )

        val anniversaries = computeAnniversaries(s.converterHebDate)
        val molad = HebrewCalendarEngine.calculateMolad(todayDetails.hebrewDate.year, todayDetails.hebrewDate.month)

        _uiState.update {
            it.copy(
                todayDate = today,
                todayDetails = todayDetails,
                todayZmanim = todayZmanim,
                upcomingShabbat = shabbat,
                secondaryCityShabbat = secShabbat,
                secondaryCityZmanim = secZmanim,
                upcomingHolidays = upcoming,
                todayStudyItems = studyItems,
                milestones = resolvedMilestones,
                selectedDayDetails = selectedDetails,
                selectedDayZmanim = selectedZmanim,
                monthCells = cells,
                monthHeaderTitle = headerTitle,
                monthHeaderSubtitle = headerSubtitle,
                zmanimData = zmanimData,
                zmanimHebrewDate = HebrewCalendarEngine.gregorianToHebrew(s.zmanimDate),
                yearHolidays = yearHolidays,
                converterAnniversaries = anniversaries,
                currentMolad = molad
            )
        }
        refreshMonthDeviceEvents()
    }

    // -------------------------------------------------------------------------
    // Firestore Actions: Milestones, Planner Reflection, Daily Study, & Omer
    // -------------------------------------------------------------------------

    fun addMilestone(
        title: String,
        type: MilestoneType,
        hebrewYear: Int,
        hebrewMonth: Int,
        hebrewDay: Int,
        afterSunset: Boolean,
        reminderEnabled: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            firestoreRepo.addMilestone(
                uid, title, type, hebrewYear, hebrewMonth, hebrewDay, afterSunset, reminderEnabled, notes
            ).onSuccess {
                _snackbarMessages.tryEmit("Saved \"$title\" to your Luach cloud milestones.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit("Could not save milestone: ${err.message}")
            }
        }
    }

    fun deleteMilestone(milestoneId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteMilestone(uid, milestoneId).onSuccess {
                _snackbarMessages.tryEmit("Milestone removed.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit("Could not remove milestone: ${err.message}")
            }
        }
    }

    fun saveDailyReflection(
        date: GregorianDate,
        intention: String,
        gratitude: String,
        priorities: List<String>,
        completedPriorities: List<Int>
    ) {
        val dateKey = MilestoneCalculator.formatDateKey(date)
        val existingStudies = _uiState.value.plannerEntries[dateKey]?.completedStudies.orEmpty()
        viewModelScope.launch {
            firestoreRepo.savePlannerEntry(
                uid, dateKey, intention, gratitude, priorities, completedPriorities, existingStudies
            ).onSuccess {
                _snackbarMessages.tryEmit("Daily journal saved.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit("Could not save journal: ${err.message}")
            }
        }
    }

    fun toggleStudyCompleted(studyId: String) {
        val today = _uiState.value.todayDate
        val dateKey = MilestoneCalculator.formatDateKey(today)
        val existing = _uiState.value.plannerEntries[dateKey]
        val current = existing?.completedStudies.orEmpty().toMutableList()
        if (studyId in current) current.remove(studyId) else current.add(studyId)
        viewModelScope.launch {
            firestoreRepo.savePlannerEntry(
                uid = uid,
                dateKey = dateKey,
                intention = existing?.intention.orEmpty(),
                gratitude = existing?.gratitude.orEmpty(),
                priorities = existing?.priorities.orEmpty(),
                completedPriorities = existing?.completedPriorities.orEmpty(),
                completedStudies = current
            )
        }
    }

    fun toggleOmerDay(dayNumber: Int) {
        val current = _uiState.value.omerProgress
        val nextDays = if (dayNumber in current.countedDays) {
            current.countedDays - dayNumber
        } else {
            (current.countedDays + dayNumber).distinct().sorted()
        }
        viewModelScope.launch {
            firestoreRepo.saveOmerProgress(
                uid = uid,
                hebrewYear = current.hebrewYear,
                nusach = current.parsedNusach(),
                countedDays = nextDays
            )
        }
    }

    fun setOmerNusach(nusach: OmerNusach) {
        val current = _uiState.value.omerProgress
        viewModelScope.launch {
            firestoreRepo.saveOmerProgress(
                uid = uid,
                hebrewYear = current.hebrewYear,
                nusach = nusach,
                countedDays = current.countedDays
            )
        }
    }

    // -------------------------------------------------------------------------
    // Planner Navigation & Layout Controls
    // -------------------------------------------------------------------------

    fun setCalendarMode(mode: CalendarDisplayMode) {
        val sel = _uiState.value.selectedDate
        val selHeb = HebrewCalendarEngine.gregorianToHebrew(sel)
        _uiState.update {
            it.copy(
                calendarMode = mode,
                displayedGregYear = sel.year,
                displayedGregMonth = sel.month,
                displayedHebYear = selHeb.year,
                displayedHebMonth = selHeb.month
            )
        }
        rebuildMonthGridOnly()
    }

    fun setPlannerLayoutMode(mode: PlannerLayoutMode) {
        viewModelScope.launch { prefsRepo.updatePlannerLayoutMode(mode) }
    }

    fun setPlannerStyle(style: PlannerStyle) {
        viewModelScope.launch { prefsRepo.updatePlannerStyle(style) }
    }

    fun setCoverColorway(colorway: CoverColorway) {
        viewModelScope.launch { prefsRepo.updateCoverColorway(colorway) }
    }

    fun shiftSelectedWeek(deltaDays: Long) {
        val next = _uiState.value.selectedDate.plusDays(deltaDays)
        val heb = HebrewCalendarEngine.gregorianToHebrew(next)
        _uiState.update {
            it.copy(
                displayedGregYear = next.year,
                displayedGregMonth = next.month,
                displayedHebYear = heb.year,
                displayedHebMonth = heb.month
            )
        }
        selectDate(next)
        rebuildMonthGridOnly()
    }

    fun navigateMonth(delta: Int) {
        val s = _uiState.value
        if (s.calendarMode == CalendarDisplayMode.GREGORIAN) {
            var y = s.displayedGregYear
            var m = s.displayedGregMonth + delta
            while (m > 12) { m -= 12; y++ }
            while (m < 1) { m += 12; y-- }
            _uiState.update { it.copy(displayedGregYear = y, displayedGregMonth = m) }
        } else {
            var y = s.displayedHebYear
            var months = HebrewMonth.monthsInYear(HebrewCalendarEngine.isHebrewLeapYear(y))
            var idx = months.indexOf(s.displayedHebMonth).coerceAtLeast(0) + delta
            if (idx >= months.size) {
                y++
                months = HebrewMonth.monthsInYear(HebrewCalendarEngine.isHebrewLeapYear(y))
                idx = 0
            } else if (idx < 0) {
                y--
                months = HebrewMonth.monthsInYear(HebrewCalendarEngine.isHebrewLeapYear(y))
                idx = months.lastIndex
            }
            _uiState.update { it.copy(displayedHebYear = y, displayedHebMonth = months[idx]) }
        }
        rebuildMonthGridOnly()
    }

    fun jumpCalendarToToday() {
        jumpCalendarToDate(_uiState.value.todayDate)
    }

    fun jumpCalendarToDate(date: GregorianDate) {
        val heb = HebrewCalendarEngine.gregorianToHebrew(date)
        _uiState.update {
            it.copy(
                activeTab = LuachTab.CALENDAR,
                displayedGregYear = date.year,
                displayedGregMonth = date.month,
                displayedHebYear = heb.year,
                displayedHebMonth = heb.month,
                selectedDate = date
            )
        }
        selectDate(date)
        rebuildMonthGridOnly()
    }

    fun selectDate(date: GregorianDate) {
        val settings = _uiState.value.settings
        val details = HebrewCalendarEngine.getDayDetails(date, settings.isIsraelMode)
        val zmanim = ZmanimEngine.calculateDailyZmanim(
            date, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
            settings.zmanimOpinion, settings.elevationMeters
        )
        _uiState.update {
            it.copy(
                selectedDate = date,
                selectedDayDetails = details,
                selectedDayZmanim = zmanim
            )
        }
    }

    private fun rebuildMonthGridOnly() {
        val s = _uiState.value
        val (cells, title, subtitle) = buildMonthGrid(
            mode = s.calendarMode,
            gregYear = s.displayedGregYear,
            gregMonth = s.displayedGregMonth,
            hebYear = s.displayedHebYear,
            hebMonth = s.displayedHebMonth,
            today = s.todayDate,
            isIsrael = s.settings.isIsraelMode,
            deviceEvents = s.monthDeviceEvents,
            milestones = s.milestones
        )
        _uiState.update {
            it.copy(
                monthCells = cells,
                monthHeaderTitle = title,
                monthHeaderSubtitle = subtitle
            )
        }
        refreshMonthDeviceEvents()
    }

    private fun buildMonthGrid(
        mode: CalendarDisplayMode,
        gregYear: Int,
        gregMonth: Int,
        hebYear: Int,
        hebMonth: HebrewMonth,
        today: GregorianDate,
        isIsrael: Boolean,
        deviceEvents: Map<GregorianDate, List<DeviceCalendarEvent>>,
        milestones: List<MilestoneOccurrence>
    ): Triple<List<CalendarDayCell>, String, String> {
        val firstDay: GregorianDate
        val totalDaysInMonth: Int
        val headerTitle: String
        val headerSubtitle: String

        if (mode == CalendarDisplayMode.GREGORIAN) {
            firstDay = GregorianDate(gregYear, gregMonth, 1)
            totalDaysInMonth = GregorianDate.daysInMonth(gregYear, gregMonth)
            val lastDay = GregorianDate(gregYear, gregMonth, totalDaysInMonth)
            val firstHeb = HebrewCalendarEngine.gregorianToHebrew(firstDay)
            val lastHeb = HebrewCalendarEngine.gregorianToHebrew(lastDay)
            headerTitle = "${GregorianDate.MONTH_NAMES[gregMonth - 1]} $gregYear"
            headerSubtitle = if (firstHeb.month == lastHeb.month && firstHeb.year == lastHeb.year) {
                "${firstHeb.monthEnglish()} ${firstHeb.year} • ${firstHeb.monthHebrew()}"
            } else if (firstHeb.year == lastHeb.year) {
                "${firstHeb.monthEnglish()} – ${lastHeb.monthEnglish()} ${firstHeb.year}"
            } else {
                "${firstHeb.monthEnglish()} ${firstHeb.year} – ${lastHeb.monthEnglish()} ${lastHeb.year}"
            }
        } else {
            val safeMonth = if (hebMonth == HebrewMonth.ADAR_II && !HebrewCalendarEngine.isHebrewLeapYear(hebYear)) {
                HebrewMonth.ADAR
            } else {
                hebMonth
            }
            val firstHeb = HebrewDate(hebYear, safeMonth, 1)
            firstDay = firstHeb.toGregorian()
            totalDaysInMonth = HebrewCalendarEngine.lastDayOfHebrewMonth(hebYear, safeMonth.number)
            val lastDay = firstDay.plusDays(totalDaysInMonth.toLong() - 1L)
            headerTitle = "${firstHeb.monthEnglish()} $hebYear"
            val hebLabel = "${firstHeb.monthHebrew()} ${HebrewCalendarEngine.toHebrewYear(hebYear)}"
            val gregRange = if (firstDay.month == lastDay.month) {
                "${firstDay.monthShortName()} ${firstDay.year}"
            } else {
                "${firstDay.monthShortName()} – ${lastDay.monthShortName()} ${lastDay.year}"
            }
            headerSubtitle = "$hebLabel • $gregRange"
        }

        val milestoneDates = milestones.map { it.nextGregorianDate }.toSet()
        val leadingBlanks = firstDay.dayOfWeek
        val gridStart = firstDay.minusDays(leadingBlanks.toLong())
        val totalCells = if (leadingBlanks + totalDaysInMonth > 35) 42 else 35
        val cells = ArrayList<CalendarDayCell>(totalCells)

        for (i in 0 until totalCells) {
            val gDate = gridStart.plusDays(i.toLong())
            val hDate = HebrewCalendarEngine.gregorianToHebrew(gDate)
            val inMonth = i >= leadingBlanks && i < leadingBlanks + totalDaysInMonth
            val holidays = HebrewCalendarEngine.getHolidaysForDate(gDate, isIsrael)
            val hasMajor = holidays.any { it.category == HolidayCategory.MAJOR }
            val hasMinor = holidays.any {
                it.category == HolidayCategory.MINOR ||
                    it.category == HolidayCategory.FAST ||
                    it.category == HolidayCategory.MODERN
            }
            val isRc = holidays.any { it.category == HolidayCategory.ROSH_CHODESH }

            cells.add(
                CalendarDayCell(
                    gregorianDate = gDate,
                    hebrewDate = hDate,
                    isInCurrentMonth = inMonth,
                    isToday = gDate == today,
                    isShabbat = gDate.isShabbat,
                    hasMajorHoliday = hasMajor,
                    hasMinorOrFast = hasMinor,
                    isRoshChodesh = isRc,
                    hasMilestone = gDate in milestoneDates,
                    deviceEventsCount = deviceEvents[gDate]?.size ?: 0
                )
            )
        }
        return Triple(cells, headerTitle, headerSubtitle)
    }

    // -------------------------------------------------------------------------
    // Zmanim, Multi-City, Elevation & Pin Controls
    // -------------------------------------------------------------------------

    fun setZmanimSubTab(subTab: ZmanimSubTab) {
        _uiState.update { it.copy(zmanimSubTab = subTab) }
    }

    fun stepZmanimDate(deltaDays: Long) {
        setZmanimDate(_uiState.value.zmanimDate.plusDays(deltaDays))
    }

    fun setZmanimDate(date: GregorianDate) {
        val settings = _uiState.value.settings
        val zmanim = ZmanimEngine.calculateDailyZmanim(
            date, settings.location, settings.candleLightingMinutes, settings.havdalahOpinion,
            settings.zmanimOpinion, settings.elevationMeters
        )
        _uiState.update {
            it.copy(
                zmanimDate = date,
                zmanimData = zmanim,
                zmanimHebrewDate = HebrewCalendarEngine.gregorianToHebrew(date)
            )
        }
    }

    fun setZmanimOpinion(opinion: ZmanimOpinion) {
        viewModelScope.launch { prefsRepo.updateZmanimOpinion(opinion) }
    }

    fun setElevationMeters(meters: Int) {
        viewModelScope.launch { prefsRepo.updateElevationMeters(meters) }
    }

    fun togglePinnedZman(zmanId: String) {
        viewModelScope.launch { prefsRepo.togglePinnedZman(zmanId) }
    }

    fun setShowSecondaryCityPicker(show: Boolean) {
        _uiState.update { it.copy(showSecondaryCityPicker = show) }
    }

    fun selectSecondaryCity(city: CityLocation?) {
        viewModelScope.launch {
            prefsRepo.updateSecondaryCity(city)
            _uiState.update { it.copy(showSecondaryCityPicker = false) }
            _snackbarMessages.tryEmit(
                if (city != null) "Comparing Zmanim with ${city.displayName()}"
                else "Secondary city comparison hidden"
            )
        }
    }

    // -------------------------------------------------------------------------
    // Holidays & Date Converter Controls
    // -------------------------------------------------------------------------

    fun setHolidaysSubTab(subTab: HolidaysSubTab) {
        _uiState.update { it.copy(holidaysSubTab = subTab) }
    }

    fun setHolidayFilter(filter: HolidayFilter) {
        _uiState.update { it.copy(holidayFilter = filter) }
    }

    fun stepHolidayYear(delta: Int) {
        val nextYear = (_uiState.value.selectedHolidayYear + delta).coerceIn(5700, 5900)
        val holidays = HebrewCalendarEngine.getHolidaysForHebrewYear(
            nextYear, _uiState.value.settings.isIsraelMode
        )
        _uiState.update { it.copy(selectedHolidayYear = nextYear, yearHolidays = holidays) }
    }

    fun setConverterDirection(direction: ConversionDirection) {
        _uiState.update { it.copy(converterDirection = direction) }
    }

    fun resetConverterToToday() {
        val today = _uiState.value.todayDate
        updateConverterGregorian(today.year, today.month, today.day, afterSunset = false)
    }

    fun updateConverterGregorian(year: Int, month: Int, day: Int, afterSunset: Boolean = _uiState.value.converterAfterSunset) {
        val clampedYear = year.coerceIn(1900, 2150)
        val clampedMonth = month.coerceIn(1, 12)
        val clampedDay = day.coerceIn(1, GregorianDate.daysInMonth(clampedYear, clampedMonth))
        val greg = GregorianDate(clampedYear, clampedMonth, clampedDay)
        val effectiveDate = if (afterSunset) greg.plusDays(1) else greg
        val heb = HebrewCalendarEngine.gregorianToHebrew(effectiveDate)
        _uiState.update {
            it.copy(
                converterGregDate = greg,
                converterAfterSunset = afterSunset,
                converterHebDate = heb,
                converterAnniversaries = computeAnniversaries(heb)
            )
        }
    }

    fun updateConverterHebrew(year: Int, month: HebrewMonth, day: Int) {
        val clampedYear = year.coerceIn(5660, 5910)
        val safeMonth = if (month == HebrewMonth.ADAR_II && !HebrewCalendarEngine.isHebrewLeapYear(clampedYear)) {
            HebrewMonth.ADAR
        } else {
            month
        }
        val maxDay = HebrewCalendarEngine.lastDayOfHebrewMonth(clampedYear, safeMonth.number)
        val clampedDay = day.coerceIn(1, maxDay)
        val heb = HebrewDate(clampedYear, safeMonth, clampedDay)
        val greg = heb.toGregorian()
        _uiState.update {
            it.copy(
                converterHebDate = heb,
                converterGregDate = greg,
                converterAfterSunset = false,
                converterAnniversaries = computeAnniversaries(heb)
            )
        }
    }

    private fun computeAnniversaries(baseHebrew: HebrewDate): List<Pair<HebrewDate, GregorianDate>> {
        val currentHebYear = HebrewCalendarEngine.gregorianToHebrew(GregorianDate.today()).year
        val results = mutableListOf<Pair<HebrewDate, GregorianDate>>()
        for (offset in 0..4) {
            val targetYear = currentHebYear + offset
            val targetMonth = when {
                baseHebrew.month == HebrewMonth.ADAR_II && !HebrewCalendarEngine.isHebrewLeapYear(targetYear) ->
                    HebrewMonth.ADAR
                else -> baseHebrew.month
            }
            val maxDay = HebrewCalendarEngine.lastDayOfHebrewMonth(targetYear, targetMonth.number)
            val targetDay = baseHebrew.day.coerceAtMost(maxDay)
            val h = HebrewDate(targetYear, targetMonth, targetDay)
            results.add(h to h.toGregorian())
        }
        return results
    }

    // -------------------------------------------------------------------------
    // Location, Preferences, Share Card, Calendar Sync & Notifications
    // -------------------------------------------------------------------------

    fun setShowCityPicker(show: Boolean) {
        _uiState.update { it.copy(showCityPicker = show) }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            prefsRepo.updateLocation(city)
            _uiState.update { it.copy(showCityPicker = false) }
            _snackbarMessages.tryEmit("Location set to ${city.displayName()}")
        }
    }

    fun detectGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isDetectingLocation = true) }
            val result = locationHelper.detectCurrentCity()
            _uiState.update { it.copy(isDetectingLocation = false) }
            result.onSuccess { city ->
                prefsRepo.updateLocation(city)
                _uiState.update { it.copy(showCityPicker = false) }
                _snackbarMessages.tryEmit("Detected location: ${city.displayName()}")
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.message ?: "Unable to detect GPS location")
            }
        }
    }

    fun setIsraelMode(isIsrael: Boolean) {
        viewModelScope.launch { prefsRepo.updateIsraelMode(isIsrael) }
    }

    fun setCandleLightingMinutes(minutes: Int) {
        viewModelScope.launch { prefsRepo.updateCandleMinutes(minutes) }
    }

    fun setHavdalahOpinion(opinion: HavdalahOpinion) {
        viewModelScope.launch { prefsRepo.updateHavdalahOpinion(opinion) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefsRepo.updateTheme(theme) }
    }

    fun updateNotificationPrefs(
        enabled: Boolean? = null,
        shabbat: Boolean? = null,
        shabbatLeadMinutes: Int? = null,
        shabbatCountdown: Boolean? = null,
        dndReminder: Boolean? = null,
        holiday: Boolean? = null,
        omer: Boolean? = null,
        dailyMorning: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updateNotifications(
                enabled, shabbat, shabbatLeadMinutes, shabbatCountdown, dndReminder, holiday, omer, dailyMorning
            )
        }
    }

    fun refreshNotificationSchedule() {
        viewModelScope.launch {
            if (locationHelper.hasLocationPermission()) {
                locationHelper.detectCurrentCity().onSuccess { city ->
                    prefsRepo.updateLocation(city)
                }
            }
            val s = _uiState.value
            val alerts = NotificationScheduler.scheduleAll(getApplication(), s.settings, s.milestones)
            _uiState.update { it.copy(scheduledAlerts = alerts) }
            LuachWidgetProvider.refreshAll(getApplication())
            _snackbarMessages.tryEmit(
                if (alerts.isNotEmpty()) {
                    "Scheduled ${alerts.size} alerts for ${s.settings.location.name} via WorkManager."
                } else {
                    "Enable notifications and grant permission to schedule alerts."
                }
            )
        }
    }

    fun sendTestNotification() {
        val state = _uiState.value
        val sent = NotificationScheduler.sendTestNotification(
            context = getApplication(),
            shabbat = state.upcomingShabbat,
            today = state.todayDetails,
            timeZoneId = state.settings.location.timeZoneId,
            cityName = state.settings.location.name
        )
        _snackbarMessages.tryEmit(
            if (sent) "Test Shabbat reminder sent to notification shade!"
            else "Enable notification permission first to receive alerts."
        )
    }

    fun buildShabbatShareCardIntent(): Result<Intent> {
        val s = _uiState.value
        return ShareCardGenerator.buildShabbatShareIntent(
            context = getApplication(),
            shabbat = s.upcomingShabbat,
            todayDetails = s.todayDetails,
            location = s.settings.location,
            colorway = s.settings.coverColorway
        )
    }

    fun selectTargetCalendar(cal: DeviceCalendar) {
        viewModelScope.launch { prefsRepo.updateCalendarSelection(cal.id, cal.displayName) }
    }

    fun updateSyncOptions(
        holidays: Boolean? = null,
        shabbat: Boolean? = null,
        roshChodesh: Boolean? = null,
        parasha: Boolean? = null
    ) {
        viewModelScope.launch { prefsRepo.updateSyncOptions(holidays, shabbat, roshChodesh, parasha) }
    }

    fun syncToAndroidCalendar() {
        val state = _uiState.value
        val targetId = state.settings.selectedCalendarId.takeIf { it > 0L }
            ?: state.deviceCalendars.firstOrNull()?.id
        if (targetId == null) {
            _snackbarMessages.tryEmit("No writable Android calendar found on this device.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCalendar = true) }
            val result = calendarManager.syncNextYearToCalendar(
                calendarId = targetId,
                location = state.settings.location,
                isIsrael = state.settings.isIsraelMode,
                candleLightingMinutes = state.settings.candleLightingMinutes,
                havdalahOpinion = state.settings.havdalahOpinion,
                syncHolidays = state.settings.syncHolidays,
                syncShabbatTimes = state.settings.syncShabbatTimes,
                syncRoshChodesh = state.settings.syncRoshChodesh,
                syncParasha = state.settings.syncParasha
            )
            _uiState.update { it.copy(isSyncingCalendar = false) }
            result.onSuccess { count ->
                prefsRepo.recordSyncResult(count)
                refreshMonthDeviceEvents()
                _snackbarMessages.tryEmit("Synced $count Jewish calendar events to Android Calendar!")
            }.onFailure { err ->
                _snackbarMessages.tryEmit("Sync failed: ${err.message ?: "Check calendar permissions"}")
            }
        }
    }

    fun clearSyncedCalendarEvents() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCalendar = true) }
            val calId = _uiState.value.settings.selectedCalendarId.takeIf { it > 0L }
            val result = calendarManager.clearSyncedEvents(calId)
            _uiState.update { it.copy(isSyncingCalendar = false) }
            result.onSuccess { deleted ->
                prefsRepo.recordSyncResult(0, 0L)
                refreshMonthDeviceEvents()
                _snackbarMessages.tryEmit("Removed $deleted Luach events from Android Calendar.")
            }.onFailure { err ->
                _snackbarMessages.tryEmit("Could not clear events: ${err.message}")
            }
        }
    }

    fun buildExportHolidayIntent(holiday: JewishHoliday): Intent {
        val utc = TimeZone.getTimeZone("UTC")
        val start = holiday.gregorianDate.toEpochMillisStartOfDay(utc)
        val end = holiday.gregorianDate.plusDays(1).toEpochMillisStartOfDay(utc)
        return calendarManager.buildInsertEventIntent(
            title = "${holiday.name} (${holiday.hebrewName})",
            description = "${holiday.description}\nHebrew Date: ${holiday.hebrewDate.formatEnglish()} (${holiday.hebrewDate.formatHebrew()})",
            startMillis = start,
            endMillis = end,
            allDay = true
        )
    }

    fun buildExportShabbatIntent(shabbat: ShabbatTimes): Intent {
        val settings = _uiState.value.settings
        val start = shabbat.candleLightingMillis
            ?: shabbat.fridayDate.toEpochMillisStartOfDay(TimeZone.getTimeZone(settings.location.timeZoneId))
        val end = start + 30L * 60_000L
        val parashaTitle = shabbat.parasha?.let { "Parashat ${it.englishName}" } ?: "Shabbat"
        val havdalahStr = ZmanimEngine.formatTime(shabbat.havdalahMillis, settings.location.timeZoneId)
        return calendarManager.buildInsertEventIntent(
            title = "Candle Lighting — $parashaTitle",
            description = "Shabbat Candle Lighting in ${settings.location.displayName()}.\nShabbat ends (Havdalah): $havdalahStr on ${shabbat.shabbatDate.formatMedium()}.",
            startMillis = start,
            endMillis = end,
            allDay = false,
            location = settings.location.displayName()
        )
    }

    fun buildExportMilestoneIntent(occ: MilestoneOccurrence): Intent {
        val utc = TimeZone.getTimeZone("UTC")
        val start = occ.nextGregorianDate.toEpochMillisStartOfDay(utc)
        val end = occ.nextGregorianDate.plusDays(1).toEpochMillisStartOfDay(utc)
        val extra = occ.barBatMitzvahParasha?.let { "\nTorah Portion: Parashat ${it.englishName} (${it.hebrewName})" }.orEmpty()
        return calendarManager.buildInsertEventIntent(
            title = "${occ.milestone.parsedType().label}: ${occ.milestone.title}",
            description = "Hebrew Date: ${occ.nextHebrewDate.formatEnglish()} (${occ.nextHebrewDate.formatHebrew()})$extra\n${occ.milestone.notes}",
            startMillis = start,
            endMillis = end,
            allDay = true
        )
    }

    fun buildExportDateIntent(hebrewDate: HebrewDate, gregorianDate: GregorianDate, label: String = "Hebrew Date"): Intent {
        val utc = TimeZone.getTimeZone("UTC")
        val start = gregorianDate.toEpochMillisStartOfDay(utc)
        val end = gregorianDate.plusDays(1).toEpochMillisStartOfDay(utc)
        return calendarManager.buildInsertEventIntent(
            title = "$label — ${hebrewDate.formatEnglish()} (${hebrewDate.formatHebrew()})",
            description = "Hebrew date ${hebrewDate.formatEnglish()} (${hebrewDate.formatHebrew()}) corresponding to ${gregorianDate.formatFull()}.",
            startMillis = start,
            endMillis = end,
            allDay = true
        )
    }
}
