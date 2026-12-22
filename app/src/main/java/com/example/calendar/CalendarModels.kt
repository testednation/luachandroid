package com.example.calendar

import java.util.Calendar
import java.util.TimeZone

/**
 * Pure immutable Gregorian date (works identically across API 24+ without desugaring).
 * month is 1..12, day is 1..31.
 */
data class GregorianDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<GregorianDate> {

    override fun compareTo(other: GregorianDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toFixed(): Long = HebrewCalendarEngine.gregorianToFixed(year, month, day)

    /** 0 = Sunday, 1 = Monday, ..., 5 = Friday, 6 = Saturday */
    val dayOfWeek: Int
        get() = Math.floorMod(toFixed(), 7L).toInt()

    val isFriday: Boolean get() = dayOfWeek == 5
    val isShabbat: Boolean get() = dayOfWeek == 6

    fun plusDays(days: Long): GregorianDate = HebrewCalendarEngine.fixedToGregorian(toFixed() + days)
    fun minusDays(days: Long): GregorianDate = plusDays(-days)

    fun dayOfWeekShort(): String = DAY_NAMES_SHORT[dayOfWeek]
    fun dayOfWeekFull(): String = DAY_NAMES_FULL[dayOfWeek]
    fun monthName(): String = MONTH_NAMES[month - 1]
    fun monthShortName(): String = MONTH_SHORT_NAMES[month - 1]

    fun formatMedium(): String = "${monthShortName()} $day, $year"
    fun formatFull(): String = "${dayOfWeekFull()}, ${monthName()} $day, $year"

    fun toEpochMillisStartOfDay(timeZone: TimeZone = TimeZone.getDefault()): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    companion object {
        val DAY_NAMES_SHORT = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val DAY_NAMES_FULL = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val MONTH_NAMES = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val MONTH_SHORT_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )

        fun today(timeZone: TimeZone = TimeZone.getDefault()): GregorianDate {
            val cal = Calendar.getInstance(timeZone)
            return GregorianDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (HebrewCalendarEngine.isGregorianLeapYear(year)) 29 else 28
            else -> 30
        }
    }
}

/**
 * Hebrew months numbered in biblical (Nisan = 1) order matching Dershowitz & Reingold.
 * In non-leap years month 12 is Adar and month 13 does not exist.
 * In leap years month 12 is Adar I and month 13 is Adar II.
 */
enum class HebrewMonth(
    val number: Int,
    val englishName: String,
    val hebrewName: String
) {
    NISAN(1, "Nisan", "ניסן"),
    IYYAR(2, "Iyyar", "אייר"),
    SIVAN(3, "Sivan", "סיון"),
    TAMMUZ(4, "Tammuz", "תמוז"),
    AV(5, "Av", "אב"),
    ELUL(6, "Elul", "אלול"),
    TISHREI(7, "Tishrei", "תשרי"),
    CHESHVAN(8, "Cheshvan", "חשון"),
    KISLEV(9, "Kislev", "כסלו"),
    TEVET(10, "Tevet", "טבת"),
    SHEVAT(11, "Shevat", "שבט"),
    ADAR(12, "Adar", "אדר"),
    ADAR_II(13, "Adar II", "אדר ב׳");

    fun displayEnglish(isLeapYear: Boolean): String = when {
        this == ADAR && isLeapYear -> "Adar I"
        else -> englishName
    }

    fun displayHebrew(isLeapYear: Boolean): String = when {
        this == ADAR && isLeapYear -> "אדר א׳"
        else -> hebrewName
    }

    companion object {
        fun fromNumber(number: Int): HebrewMonth = entries.first { it.number == number }

        /** Civil year order starting from Tishrei (7..12/13, 1..6) */
        fun monthsInYear(isLeapYear: Boolean): List<HebrewMonth> = buildList {
            add(TISHREI); add(CHESHVAN); add(KISLEV); add(TEVET); add(SHEVAT)
            add(ADAR)
            if (isLeapYear) add(ADAR_II)
            add(NISAN); add(IYYAR); add(SIVAN); add(TAMMUZ); add(AV); add(ELUL)
        }
    }
}

data class HebrewDate(
    val year: Int,
    val month: HebrewMonth,
    val day: Int
) : Comparable<HebrewDate> {

    val isLeapYear: Boolean get() = HebrewCalendarEngine.isHebrewLeapYear(year)

    fun toFixed(): Long = HebrewCalendarEngine.hebrewToFixed(year, month.number, day)
    fun toGregorian(): GregorianDate = HebrewCalendarEngine.fixedToGregorian(toFixed())

    fun monthEnglish(): String = month.displayEnglish(isLeapYear)
    fun monthHebrew(): String = month.displayHebrew(isLeapYear)

    fun formatEnglish(): String = "$day ${monthEnglish()} $year"
    fun formatEnglishShort(): String = "$day ${monthEnglish()}"
    fun formatHebrew(): String =
        "${HebrewCalendarEngine.toHebrewNumeral(day)} ${monthHebrew()} ${HebrewCalendarEngine.toHebrewYear(year)}"

    fun formatHebrewDay(): String = HebrewCalendarEngine.toHebrewNumeral(day)

    override fun compareTo(other: HebrewDate): Int = toFixed().compareTo(other.toFixed())
}

enum class HolidayCategory(val label: String) {
    MAJOR("Major"),
    MINOR("Minor"),
    FAST("Fast Day"),
    ROSH_CHODESH("Rosh Chodesh"),
    SPECIAL_SHABBAT("Special Shabbat"),
    MODERN("Modern")
}

data class JewishHoliday(
    val id: String,
    val name: String,
    val hebrewName: String,
    val category: HolidayCategory,
    val description: String,
    val gregorianDate: GregorianDate,
    val hebrewDate: HebrewDate,
    val isYomTov: Boolean = false,
    val candleLightingApplies: Boolean = false,
    val chanukahCandles: Int? = null
)

data class ParashaInfo(
    val englishName: String,
    val hebrewName: String,
    val book: String,
    val reference: String
)

data class DafYomiInfo(
    val tractateEnglish: String,
    val tractateHebrew: String,
    val page: Int
) {
    fun formatEnglish(): String = "$tractateEnglish $page"
    fun formatHebrew(): String = "$tractateHebrew דף ${HebrewCalendarEngine.toHebrewNumeral(page)}"
}

data class MoladInfo(
    val hebrewMonth: HebrewMonth,
    val hebrewYear: Int,
    val dayOfWeek: String,
    val hour: Int,
    val minutes: Int,
    val chalakim: Int
) {
    fun format(): String {
        val hh = hour.toString().padStart(2, '0')
        val mm = minutes.toString().padStart(2, '0')
        return "$dayOfWeek, $hh:$mm & $chalakim chalakim"
    }
}

data class DayDetails(
    val gregorianDate: GregorianDate,
    val hebrewDate: HebrewDate,
    val holidays: List<JewishHoliday>,
    val parasha: ParashaInfo?,
    val omerDay: Int?,
    val dafYomi: DafYomiInfo,
    val isRoshChodesh: Boolean
)

enum class ZmanGroup(val title: String) {
    MORNING("Morning"),
    MIDDAY("Midday & Afternoon"),
    EVENING("Evening & Nightfall")
}

data class ZmanItem(
    val id: String,
    val englishName: String,
    val hebrewName: String,
    val subtitle: String,
    val timeMillis: Long?,
    val group: ZmanGroup,
    val isHighlighted: Boolean = false
)

enum class HavdalahOpinion(val label: String, val description: String) {
    STARS_8_5_DEG("Standard (8.5°)", "Three medium stars (~42 min after sunset)"),
    FIFTY_MIN("50 Minutes", "50 minutes after sunset"),
    RABBEINU_TAM("Rabbeinu Tam (72 min)", "72 minutes after sunset")
}

data class DailyZmanim(
    val date: GregorianDate,
    val location: CityLocation,
    val sunriseMillis: Long?,
    val sunsetMillis: Long?,
    val candleLightingMillis: Long?,
    val havdalahMillis: Long?,
    val items: List<ZmanItem>
)

data class ShabbatTimes(
    val fridayDate: GregorianDate,
    val shabbatDate: GregorianDate,
    val parasha: ParashaInfo?,
    val candleLightingMillis: Long?,
    val havdalahMillis: Long?,
    val specialShabbatName: String?
)

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
    val isIsrael: Boolean
) {
    fun displayName(): String = "$name, $country"
}

data class DeviceCalendar(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val color: Int
)

data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val calendarColor: Int,
    val isLuachSynced: Boolean
)
