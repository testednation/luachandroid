package com.example.data

import androidx.annotation.Keep
import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.HebrewMonth
import com.example.calendar.ParashaInfo
import com.example.calendar.TorahAndDafEngine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MilestoneType(val label: String, val hebrewLabel: String, val badgeText: String) {
    YAHRZEIT("Yahrzeit", "יארצייט", "Memorial"),
    HEBREW_BIRTHDAY("Hebrew Birthday", "יום הולדת עברי", "Birthday"),
    BAR_MITZVAH("Bar Mitzvah", "בר מצווה", "Age 13"),
    BAT_MITZVAH("Bat Mitzvah", "בת מצווה", "Age 12"),
    CUSTOM_RECURRING("Custom Hebrew Event", "אירוע שנתי", "Annual");

    companion object {
        fun fromString(raw: String): MilestoneType =
            entries.firstOrNull { it.name == raw } ?: CUSTOM_RECURRING
    }
}

enum class OmerNusach(val label: String, val subtitle: String) {
    ASHKENAZ("Ashkenaz", "Standard Ashkenazi phrasing"),
    SEFARD("Sefard (Chassidic)", "Nusach Sefard phrasing"),
    EDOT_HAMIZRACH("Edot HaMizrach", "Sephardic / Mizrachi phrasing");

    companion object {
        fun fromString(raw: String): OmerNusach =
            entries.firstOrNull { it.name == raw } ?: ASHKENAZ
    }
}

@Keep
@IgnoreExtraProperties
data class PersonalMilestone(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val milestoneType: String = MilestoneType.YAHRZEIT.name,
    val hebrewYear: Int = 5785,
    val hebrewMonth: Int = 7,
    val hebrewDay: Int = 1,
    val afterSunset: Boolean = false,
    val reminderEnabled: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): MilestoneType = MilestoneType.fromString(milestoneType)
    fun parsedMonth(): HebrewMonth =
        HebrewMonth.entries.firstOrNull { it.number == hebrewMonth } ?: HebrewMonth.TISHREI
}

data class MilestoneOccurrence(
    val milestone: PersonalMilestone,
    val nextHebrewDate: HebrewDate,
    val nextGregorianDate: GregorianDate,
    val daysUntil: Long,
    val anniversaryNumber: Int,
    val barBatMitzvahHebrewDate: HebrewDate? = null,
    val barBatMitzvahGregorianDate: GregorianDate? = null,
    val barBatMitzvahParasha: ParashaInfo? = null
)

@Keep
@IgnoreExtraProperties
data class DailyPlannerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val intention: String = "",
    val gratitude: String = "",
    val priorities: List<String> = emptyList(),
    val completedPriorities: List<Int> = emptyList(),
    val completedStudies: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OmerProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hebrewYear: Int = 5786,
    val nusach: String = OmerNusach.ASHKENAZ.name,
    val countedDays: List<Int> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedNusach(): OmerNusach = OmerNusach.fromString(nusach)
}

object MilestoneCalculator {

    fun formatDateKey(date: GregorianDate): String {
        val m = date.month.toString().padStart(2, '0')
        val d = date.day.toString().padStart(2, '0')
        return "${date.year}-$m-$d"
    }

    fun resolveOccurrence(
        milestone: PersonalMilestone,
        today: GregorianDate,
        isIsrael: Boolean
    ): MilestoneOccurrence {
        val todayFixed = today.toFixed()
        val todayHebrew = HebrewCalendarEngine.gregorianToHebrew(today)
        val baseMonth = milestone.parsedMonth()

        fun buildHebrewForYear(targetYear: Int): HebrewDate {
            val resolvedMonth = when {
                baseMonth == HebrewMonth.ADAR_II && !HebrewCalendarEngine.isHebrewLeapYear(targetYear) ->
                    HebrewMonth.ADAR
                else -> baseMonth
            }
            val maxDay = HebrewCalendarEngine.lastDayOfHebrewMonth(targetYear, resolvedMonth.number)
            val resolvedDay = milestone.hebrewDay.coerceIn(1, maxDay)
            return HebrewDate(targetYear, resolvedMonth, resolvedDay)
        }

        val type = milestone.parsedType()
        var barBatHeb: HebrewDate? = null
        var barBatGreg: GregorianDate? = null
        var barBatParasha: ParashaInfo? = null

        if (type == MilestoneType.BAR_MITZVAH || type == MilestoneType.BAT_MITZVAH) {
            val ageOffset = if (type == MilestoneType.BAR_MITZVAH) 13 else 12
            val mitzvahYear = (milestone.hebrewYear + ageOffset).coerceAtMost(6000)
            val mHeb = buildHebrewForYear(mitzvahYear)
            val mGreg = mHeb.toGregorian()
            val shabbatDaysAway = (6 - mGreg.dayOfWeek) % 7
            val shabbatDate = mGreg.plusDays(shabbatDaysAway.toLong())
            barBatHeb = mHeb
            barBatGreg = mGreg
            barBatParasha = TorahAndDafEngine.getParashaForWeek(shabbatDate, isIsrael)
        }

        var candidateYear = todayHebrew.year
        var candidateHeb = buildHebrewForYear(candidateYear)
        var candidateGreg = candidateHeb.toGregorian()
        if (candidateGreg.toFixed() < todayFixed) {
            candidateYear += 1
            candidateHeb = buildHebrewForYear(candidateYear)
            candidateGreg = candidateHeb.toGregorian()
        }

        val nextHeb = if ((type == MilestoneType.BAR_MITZVAH || type == MilestoneType.BAT_MITZVAH) &&
            barBatGreg != null && barBatGreg.toFixed() >= todayFixed
        ) {
            barBatHeb!!
        } else {
            candidateHeb
        }
        val nextGreg = if ((type == MilestoneType.BAR_MITZVAH || type == MilestoneType.BAT_MITZVAH) &&
            barBatGreg != null && barBatGreg.toFixed() >= todayFixed
        ) {
            barBatGreg
        } else {
            candidateGreg
        }

        val daysUntil = (nextGreg.toFixed() - todayFixed).coerceAtLeast(0L)
        val anniversaryNumber = (nextHeb.year - milestone.hebrewYear).coerceAtLeast(0)

        return MilestoneOccurrence(
            milestone = milestone,
            nextHebrewDate = nextHeb,
            nextGregorianDate = nextGreg,
            daysUntil = daysUntil,
            anniversaryNumber = anniversaryNumber,
            barBatMitzvahHebrewDate = barBatHeb,
            barBatMitzvahGregorianDate = barBatGreg,
            barBatMitzvahParasha = barBatParasha
        )
    }
}
