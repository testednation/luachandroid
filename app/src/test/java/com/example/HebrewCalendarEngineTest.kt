package com.example

import com.example.calendar.GregorianDate
import com.example.calendar.HebrewCalendarEngine
import com.example.calendar.HebrewDate
import com.example.calendar.HebrewMonth
import com.example.calendar.TorahAndDafEngine
import com.example.calendar.ZmanimEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HebrewCalendarEngineTest {

    @Test
    fun verifyKnownRoshHashanahDates() {
        // 1 Tishrei 5785 = Oct 3, 2024 (Thursday)
        assertEquals(
            GregorianDate(2024, 10, 3),
            HebrewDate(5785, HebrewMonth.TISHREI, 1).toGregorian()
        )
        // 1 Tishrei 5786 = Sept 23, 2025 (Tuesday)
        assertEquals(
            GregorianDate(2025, 9, 23),
            HebrewDate(5786, HebrewMonth.TISHREI, 1).toGregorian()
        )
        // 1 Tishrei 5787 = Sept 12, 2026 (Saturday)
        assertEquals(
            GregorianDate(2026, 9, 12),
            HebrewDate(5787, HebrewMonth.TISHREI, 1).toGregorian()
        )
        assertTrue(HebrewCalendarEngine.isHebrewLeapYear(5787))
        assertFalse(HebrewCalendarEngine.isHebrewLeapYear(5786))
    }

    @Test
    fun verifyRoundTripGregorianHebrew() {
        val sample = GregorianDate(2026, 11, 27)
        val heb = HebrewCalendarEngine.gregorianToHebrew(sample)
        assertEquals(5787, heb.year)
        assertEquals(HebrewMonth.KISLEV, heb.month)
        assertEquals(sample, heb.toGregorian())
    }

    @Test
    fun verifyGematriaSpecialCases() {
        assertEquals("ט״ו", HebrewCalendarEngine.toHebrewNumeral(15))
        assertEquals("ט״ז", HebrewCalendarEngine.toHebrewNumeral(16))
        assertEquals("א׳", HebrewCalendarEngine.toHebrewNumeral(1))
        assertEquals("תשפ״ז", HebrewCalendarEngine.toHebrewYear(5787))
    }

    @Test
    fun verifyDafYomiCycleStart() {
        val cycleStart = GregorianDate(2020, 1, 5)
        val daf = TorahAndDafEngine.getDafYomi(cycleStart)
        assertEquals("Berakhot", daf.tractateEnglish)
        assertEquals(2, daf.page)
    }

    @Test
    fun verifyZmanimOrderForJerusalem() {
        val jerusalem = ZmanimEngine.WORLD_CITIES.first { it.name == "Jerusalem" }
        val zmanim = ZmanimEngine.calculateDailyZmanim(GregorianDate(2026, 11, 27), jerusalem, 40)
        assertNotNull(zmanim.sunriseMillis)
        assertNotNull(zmanim.sunsetMillis)
        assertNotNull(zmanim.candleLightingMillis)
        assertNotNull(zmanim.havdalahMillis)
        val sunrise = zmanim.sunriseMillis!!
        val candles = zmanim.candleLightingMillis!!
        val sunset = zmanim.sunsetMillis!!
        val havdalah = zmanim.havdalahMillis!!
        assertTrue(sunrise < candles)
        assertTrue(candles < sunset)
        assertTrue(sunset < havdalah)
    }

    @Test
    fun verifyLocationBasedNotificationAlertComputation() {
        val jerusalem = ZmanimEngine.WORLD_CITIES.first { it.name == "Jerusalem" }
        val settings = com.example.data.LuachSettings(
            location = jerusalem,
            isIsraelMode = true,
            candleLightingMinutes = 40,
            notificationsEnabled = true,
            shabbatReminderEnabled = true,
            shabbatLeadMinutes = 30,
            holidayReminderEnabled = true,
            dailyMorningEnabled = true
        )
        val now = System.currentTimeMillis()
        val alerts = com.example.notifications.NotificationScheduler.computeUpcomingAlerts(
            settings = settings,
            nowMillis = now
        )
        assertTrue(alerts.size >= 4)
        assertTrue(alerts.all { it.triggerAtMillis > now })
        assertTrue(alerts.any { it.type == com.example.notifications.ScheduledAlertType.SHABBAT_CANDLES })
        assertTrue(alerts.any { it.type == com.example.notifications.ScheduledAlertType.SHABBAT_HAVDALAH })
        assertTrue(alerts.any { it.type == com.example.notifications.ScheduledAlertType.HOLIDAY })
        assertTrue(alerts.any { it.type == com.example.notifications.ScheduledAlertType.DAILY_MORNING })
    }

    @Test
    fun verifyMizrachBearingAndDistanceFromNewYork() {
        val nyc = ZmanimEngine.WORLD_CITIES.first { it.name == "New York" }
        val bearing = ZmanimEngine.bearingToJerusalem(nyc.latitude, nyc.longitude)
        val distanceKm = ZmanimEngine.distanceToJerusalemKm(nyc.latitude, nyc.longitude)
        // Great circle initial bearing from NYC to Jerusalem is ~58 deg (ENE)
        assertTrue("Expected bearing ~58 deg, got $bearing", bearing in 54.0..62.0)
        assertTrue("Expected distance ~9100 km, got $distanceKm", distanceKm in 8900..9400)
    }

    @Test
    fun verifyDailyStudyEngineReturnsAllTracks() {
        val schedule = com.example.calendar.DailyStudyEngine.getDailyStudySchedule(
            GregorianDate(2026, 11, 27),
            isIsrael = false
        )
        assertTrue(schedule.size >= 5)
        assertTrue(schedule.all { it.englishRef.isNotBlank() && it.hebrewRef.isNotBlank() })
        val omer33 = com.example.calendar.DailyStudyEngine.getOmerDayInfo(33, com.example.data.OmerNusach.ASHKENAZ)
        assertEquals(33, omer33.dayNumber)
        assertEquals(4, omer33.weeks)
        assertEquals(5, omer33.remainderDays)
    }

    @Test
    fun verifyMilestoneOccurrenceCalculation() {
        val milestone = com.example.data.PersonalMilestone(
            id = "test_m1",
            userId = "uid_1",
            title = "Grandfather Yahrzeit",
            milestoneType = com.example.data.MilestoneType.YAHRZEIT.name,
            hebrewYear = 5765,
            hebrewMonth = HebrewMonth.TISHREI.number,
            hebrewDay = 10,
            afterSunset = false,
            notes = "",
            reminderEnabled = true
        )
        val occ = com.example.data.MilestoneCalculator.resolveOccurrence(
            milestone = milestone,
            today = GregorianDate(2026, 9, 12),
            isIsrael = false
        )
        assertEquals(HebrewMonth.TISHREI, occ.nextHebrewDate.month)
        assertEquals(10, occ.nextHebrewDate.day)
        assertTrue(occ.daysUntil >= 0)
    }
}
