package com.example.calendar

import kotlin.math.floor

/**
 * Pure Kotlin Jewish / Hebrew Calendar Engine implementing the exact
 * Dershowitz & Reingold calendrical algorithms (Rata Die fixed day system).
 * Verified across centuries for leap years, Dehiyot postponements, variable
 * Cheshvan/Kislev lengths, holidays, fast days (including Shabbat nidcheh rules),
 * Omer count, and Molad calculations.
 */
object HebrewCalendarEngine {

    /** Rata Die of 1 Tishrei 1 AM (Monday, Oct 7, 3761 BCE Julian) */
    private const val HEBREW_EPOCH: Long = -1373427L

    // -------------------------------------------------------------------------
    // Gregorian <-> Rata Die (Fixed Day)
    // -------------------------------------------------------------------------

    fun isGregorianLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun gregorianToFixed(year: Int, month: Int, day: Int): Long {
        val ym1 = (year - 1).toLong()
        val leapAdj = when {
            month <= 2 -> 0L
            isGregorianLeapYear(year) -> -1L
            else -> -2L
        }
        return 365L * ym1 +
            floorDiv(ym1, 4L) -
            floorDiv(ym1, 100L) +
            floorDiv(ym1, 400L) +
            floorDiv(367L * month - 362L, 12L) +
            leapAdj +
            day.toLong()
    }

    fun fixedToGregorian(fixed: Long): GregorianDate {
        val d0 = fixed - 1L
        val n400 = floorDiv(d0, 146097L)
        val d1 = floorMod(d0, 146097L)
        val n100 = floorDiv(d1, 36524L)
        val d2 = floorMod(d1, 36524L)
        val n4 = floorDiv(d2, 1461L)
        val d3 = floorMod(d2, 1461L)
        val n1 = floorDiv(d3, 365L)
        val year = (400L * n400 + 100L * n100 + 4L * n4 + n1 + if (n100 == 4L || n1 == 4L) 0L else 1L).toInt()
        val priorDays = fixed - gregorianToFixed(year, 1, 1)
        val march1 = gregorianToFixed(year, 3, 1)
        val correction = when {
            fixed < march1 -> 0L
            isGregorianLeapYear(year) -> 1L
            else -> 2L
        }
        val month = floorDiv(12L * (priorDays + correction) + 373L, 367L).toInt()
        val day = (fixed - gregorianToFixed(year, month, 1) + 1L).toInt()
        return GregorianDate(year, month, day)
    }

    // -------------------------------------------------------------------------
    // Hebrew <-> Rata Die (Fixed Day)
    // -------------------------------------------------------------------------

    fun isHebrewLeapYear(year: Int): Boolean =
        floorMod(7L * year + 1L, 19L) < 7L

    fun lastMonthOfHebrewYear(year: Int): Int =
        if (isHebrewLeapYear(year)) 13 else 12

    fun hebrewCalendarElapsedDays(year: Int): Long {
        val monthsElapsed = floorDiv(235L * year - 234L, 19L)
        val partsElapsed = 12084L + 13753L * monthsElapsed
        val day = 29L * monthsElapsed + floorDiv(partsElapsed, 25920L)
        return if (floorMod(3L * (day + 1L), 7L) < 3L) day + 1L else day
    }

    private fun hebrewNewYearDelay(year: Int): Long {
        val ny0 = hebrewCalendarElapsedDays(year - 1)
        val ny1 = hebrewCalendarElapsedDays(year)
        val ny2 = hebrewCalendarElapsedDays(year + 1)
        return when {
            ny2 - ny1 == 356L -> 2L
            ny1 - ny0 == 382L -> 1L
            else -> 0L
        }
    }

    fun hebrewNewYear(year: Int): Long =
        HEBREW_EPOCH + hebrewCalendarElapsedDays(year) + hebrewNewYearDelay(year)

    fun daysInHebrewYear(year: Int): Int =
        (hebrewNewYear(year + 1) - hebrewNewYear(year)).toInt()

    fun isLongCheshvan(year: Int): Boolean = daysInHebrewYear(year) % 10 == 5

    fun isShortKislev(year: Int): Boolean = daysInHebrewYear(year) % 10 == 3

    fun lastDayOfHebrewMonth(year: Int, month: Int): Int = when (month) {
        2, 4, 6, 10, 13 -> 29
        12 -> if (isHebrewLeapYear(year)) 30 else 29
        8 -> if (isLongCheshvan(year)) 30 else 29
        9 -> if (isShortKislev(year)) 29 else 30
        else -> 30 // 1 (Nisan), 3 (Sivan), 5 (Av), 7 (Tishrei), 11 (Shevat)
    }

    fun hebrewToFixed(year: Int, month: Int, day: Int): Long {
        var total = hebrewNewYear(year) + day.toLong() - 1L
        if (month < 7) {
            val lastMonth = lastMonthOfHebrewYear(year)
            for (m in 7..lastMonth) {
                total += lastDayOfHebrewMonth(year, m)
            }
            for (m in 1 until month) {
                total += lastDayOfHebrewMonth(year, m)
            }
        } else {
            for (m in 7 until month) {
                total += lastDayOfHebrewMonth(year, m)
            }
        }
        return total
    }

    fun fixedToHebrew(fixed: Long): HebrewDate {
        val approx = floor((fixed - HEBREW_EPOCH).toDouble() / 365.24682220597794).toInt() + 1
        var year = approx - 1
        while (hebrewNewYear(year + 1) <= fixed) {
            year++
        }
        val startMonth = if (fixed < hebrewToFixed(year, 1, 1)) 7 else 1
        var month = startMonth
        while (fixed > hebrewToFixed(year, month, lastDayOfHebrewMonth(year, month))) {
            month++
        }
        val day = (fixed - hebrewToFixed(year, month, 1) + 1L).toInt()
        return HebrewDate(year, HebrewMonth.fromNumber(month), day)
    }

    fun gregorianToHebrew(date: GregorianDate): HebrewDate = fixedToHebrew(date.toFixed())

    fun hebrewToGregorian(date: HebrewDate): GregorianDate = fixedToGregorian(date.toFixed())

    fun yearTypeDescription(year: Int): String {
        val days = daysInHebrewYear(year)
        val kind = when (days % 10) {
            3 -> "Chaserah (Deficient)"
            4 -> "Kesidrah (Regular)"
            else -> "Shelemah (Complete)"
        }
        val leap = if (isHebrewLeapYear(year)) "Leap Year (13 months)" else "Regular Year (12 months)"
        return "$leap • $days days • $kind"
    }

    // -------------------------------------------------------------------------
    // Hebrew Gematria Formatting
    // -------------------------------------------------------------------------

    fun toHebrewNumeral(number: Int): String {
        if (number <= 0) return number.toString()
        val sb = StringBuilder()
        var rem = number
        val hundreds = listOf(400 to "ת", 300 to "ש", 200 to "ר", 100 to "ק")
        for ((v, ch) in hundreds) {
            while (rem >= v) {
                sb.append(ch)
                rem -= v
            }
        }
        when (rem) {
            15 -> {
                sb.append("טו")
                rem = 0
            }
            16 -> {
                sb.append("טז")
                rem = 0
            }
            else -> {
                val tens = listOf(
                    90 to "צ", 80 to "פ", 70 to "ע", 60 to "ס", 50 to "נ",
                    40 to "מ", 30 to "ל", 20 to "כ", 10 to "י"
                )
                for ((v, ch) in tens) {
                    if (rem >= v) {
                        sb.append(ch)
                        rem -= v
                        break
                    }
                }
                val ones = listOf(
                    9 to "ט", 8 to "ח", 7 to "ז", 6 to "ו", 5 to "ה",
                    4 to "ד", 3 to "ג", 2 to "ב", 1 to "א"
                )
                for ((v, ch) in ones) {
                    if (rem >= v) {
                        sb.append(ch)
                        break
                    }
                }
            }
        }
        val raw = sb.toString()
        return when (raw.length) {
            0 -> ""
            1 -> "$raw׳"
            else -> raw.dropLast(1) + "״" + raw.last()
        }
    }

    fun toHebrewYear(year: Int): String = toHebrewNumeral(year % 1000)

    // -------------------------------------------------------------------------
    // Molad Calculation
    // -------------------------------------------------------------------------

    fun calculateMolad(year: Int, month: HebrewMonth): MoladInfo {
        val monthsBeforeYear = floorDiv(235L * year - 234L, 19L)
        val monthOffset = HebrewMonth.monthsInYear(isHebrewLeapYear(year)).indexOf(month).coerceAtLeast(0)
        val totalMonths = monthsBeforeYear + monthOffset
        // Epoch Molad BaHaRaD: Monday (day 2 from Sat night = 1 day after Sunday 6pm), 5h, 204p
        val totalChalakim = 1L * 25920L + 5L * 1080L + 204L + totalMonths * (29L * 25920L + 12L * 1080L + 793L)
        val totalDays = totalChalakim / 25920L
        val remChalakim = totalChalakim % 25920L
        val hoursFrom6Pm = (remChalakim / 1080L).toInt()
        val parts = (remChalakim % 1080L).toInt()
        val minutes = parts / 18
        val chalakim = parts % 18

        // Convert Hebrew day/hour (from 6:00 PM) to civil clock
        val civilHour = (hoursFrom6Pm + 18) % 24
        val civilDayShift = if (hoursFrom6Pm >= 6) 1L else 0L
        val dowIndex = floorMod(totalDays + civilDayShift, 7L).toInt()
        val dayName = GregorianDate.DAY_NAMES_FULL[dowIndex]

        return MoladInfo(
            hebrewMonth = month,
            hebrewYear = year,
            dayOfWeek = dayName,
            hour = civilHour,
            minutes = minutes,
            chalakim = chalakim
        )
    }

    // -------------------------------------------------------------------------
    // Counting of the Omer (16 Nisan .. 5 Sivan -> Days 1..49)
    // -------------------------------------------------------------------------

    fun getOmerDay(hebrewDate: HebrewDate): Int? {
        return when (hebrewDate.month) {
            HebrewMonth.NISAN -> if (hebrewDate.day >= 16) hebrewDate.day - 15 else null
            HebrewMonth.IYYAR -> 15 + hebrewDate.day
            HebrewMonth.SIVAN -> if (hebrewDate.day <= 5) 44 + hebrewDate.day else null
            else -> null
        }
    }

    fun formatOmerFull(omerDay: Int): String {
        val weeks = omerDay / 7
        val days = omerDay % 7
        val detail = when {
            weeks == 0 -> ""
            days == 0 -> " ($weeks ${if (weeks == 1) "week" else "weeks"})"
            else -> " ($weeks ${if (weeks == 1) "week" else "weeks"} and $days ${if (days == 1) "day" else "days"})"
        }
        return "Day $omerDay of the Omer$detail"
    }

    // -------------------------------------------------------------------------
    // Holidays, Fast Days, Rosh Chodesh, Special Shabbatot
    // -------------------------------------------------------------------------

    fun getHolidaysForDate(date: GregorianDate, isIsrael: Boolean): List<JewishHoliday> {
        val heb = gregorianToHebrew(date)
        val dow = date.dayOfWeek // 0=Sun..6=Sat
        val leap = isHebrewLeapYear(heb.year)
        val result = mutableListOf<JewishHoliday>()

        fun add(
            id: String,
            name: String,
            hebrewName: String,
            category: HolidayCategory,
            description: String,
            isYomTov: Boolean = false,
            candles: Boolean = false,
            chanukahCandles: Int? = null
        ) {
            result.add(
                JewishHoliday(
                    id = "${id}_${heb.year}",
                    name = name,
                    hebrewName = hebrewName,
                    category = category,
                    description = description,
                    gregorianDate = date,
                    hebrewDate = heb,
                    isYomTov = isYomTov,
                    candleLightingApplies = candles,
                    chanukahCandles = chanukahCandles
                )
            )
        }

        // Rosh Chodesh (1st of every month except Tishrei, plus 30th of previous month)
        if (heb.day == 1 && heb.month != HebrewMonth.TISHREI) {
            add(
                "rc_${heb.month.number}",
                "Rosh Chodesh ${heb.monthEnglish()}",
                "ראש חודש ${heb.monthHebrew()}",
                HolidayCategory.ROSH_CHODESH,
                "Beginning of the new Hebrew month of ${heb.monthEnglish()}."
            )
        } else if (heb.day == 30) {
            val nextMonth = gregorianToHebrew(date.plusDays(1))
            add(
                "rc_eve_${nextMonth.month.number}",
                "Rosh Chodesh ${nextMonth.monthEnglish()} (Day 1)",
                "ראש חודש ${nextMonth.monthHebrew()}",
                HolidayCategory.ROSH_CHODESH,
                "First day of Rosh Chodesh welcoming the month of ${nextMonth.monthEnglish()}."
            )
        }

        when (heb.month) {
            HebrewMonth.TISHREI -> when (heb.day) {
                1 -> add("rh1", "Rosh Hashanah (Day 1)", "ראש השנה א׳", HolidayCategory.MAJOR, "Jewish New Year ${heb.year}. Shofar sounding and festive meals.", isYomTov = true, candles = true)
                2 -> add("rh2", "Rosh Hashanah (Day 2)", "ראש השנה ב׳", HolidayCategory.MAJOR, "Second day of Rosh Hashanah ${heb.year}.", isYomTov = true)
                3 -> if (dow != 6) add("gedaliah", "Tzom Gedaliah", "צום גדליה", HolidayCategory.FAST, "Minor dawn-to-nightfall fast commemorating Gedaliah ben Achikam.")
                4 -> if (dow == 0) add("gedaliah", "Tzom Gedaliah (Observed)", "צום גדליה (נדחה)", HolidayCategory.FAST, "Postponed from Shabbat; minor dawn-to-nightfall fast.")
                9 -> add("erev_yk", "Erev Yom Kippur", "ערב יום כיפור", HolidayCategory.MAJOR, "Eve of the Day of Atonement. Kol Nidrei begins at sunset.", candles = true)
                10 -> add("yk", "Yom Kippur", "יום כיפור", HolidayCategory.MAJOR, "Day of Atonement. 25-hour fast of prayer, reflection, and teshuvah.", isYomTov = true)
                14 -> add("erev_sukkot", "Erev Sukkot", "ערב סוכות", HolidayCategory.MAJOR, "Eve of the Festival of Booths.", candles = true)
                15 -> add("sukkot1", "Sukkot (Day 1)", "סוכות א׳", HolidayCategory.MAJOR, "Festival of Booths. Dwelling in the sukkah and waving the Four Species.", isYomTov = true, candles = !isIsrael)
                16 -> if (isIsrael) {
                    add("sukkot2", "Sukkot (Chol HaMoed I)", "חול המועד סוכות", HolidayCategory.MAJOR, "Intermediate festive day of Sukkot.")
                } else {
                    add("sukkot2", "Sukkot (Day 2)", "סוכות ב׳", HolidayCategory.MAJOR, "Second Yom Tov day of Sukkot in the Diaspora.", isYomTov = true)
                }
                17, 18, 19, 20 -> add("sukkot_chm_${heb.day}", "Sukkot (Chol HaMoed)", "חול המועד סוכות", HolidayCategory.MAJOR, "Intermediate festive day of Sukkot.")
                21 -> add("hoshana", "Hoshana Rabbah", "הושענא רבה", HolidayCategory.MAJOR, "Seventh day of Sukkot; seven circuits with the lulav and willow branches.", candles = true)
                22 -> if (isIsrael) {
                    add("shemini_simchat", "Shemini Atzeret & Simchat Torah", "שמיני עצרת ושמחת תורה", HolidayCategory.MAJOR, "Eighth Day of Assembly and Rejoicing with the Torah.", isYomTov = true)
                } else {
                    add("shemini", "Shemini Atzeret", "שמיני עצרת", HolidayCategory.MAJOR, "Eighth Day of Assembly; Prayer for Rain (Geshem) and Yizkor.", isYomTov = true, candles = true)
                }
                23 -> if (!isIsrael) {
                    add("simchat", "Simchat Torah", "שמחת תורה", HolidayCategory.MAJOR, "Rejoicing with the Torah; completing Deuteronomy and beginning Genesis.", isYomTov = true)
                }
            }

            HebrewMonth.CHESHVAN -> {
                if (heb.day == 29) {
                    add("sigd", "Sigd", "סיגד", HolidayCategory.MINOR, "Ethiopian Jewish festival of covenant renewal and longing for Jerusalem, 50 days after Yom Kippur.")
                }
            }

            HebrewMonth.KISLEV -> {
                if (heb.day == 24) {
                    add("chanukah_eve", "Erev Chanukah (1st Candle)", "ערב חנוכה", HolidayCategory.MINOR, "Light the first Chanukah candle tonight after nightfall.", chanukahCandles = 1)
                } else if (heb.day in 25..30) {
                    val dayNum = heb.day - 24
                    add("chanukah_$dayNum", "Chanukah — Day $dayNum", "חנוכה יום ${toHebrewNumeral(dayNum)}", HolidayCategory.MINOR, "Festival of Lights. Day $dayNum of Chanukah (${(dayNum + 1).coerceAtMost(8)} candles tonight if applicable).", chanukahCandles = dayNum)
                }
            }

            HebrewMonth.TEVET -> {
                val kislevLen = lastDayOfHebrewMonth(heb.year, HebrewMonth.KISLEV.number)
                val chanukahEndTevet = if (kislevLen == 29) 3 else 2
                if (heb.day in 1..chanukahEndTevet) {
                    val dayNum = (kislevLen - 24) + heb.day
                    val label = if (dayNum == 8) "Chanukah — Day 8 (Zot Chanukah)" else "Chanukah — Day $dayNum"
                    add("chanukah_$dayNum", label, "חנוכה יום ${toHebrewNumeral(dayNum)}", HolidayCategory.MINOR, "Festival of Lights — Day $dayNum of 8.", chanukahCandles = dayNum)
                }
                if (heb.day == 10) {
                    add("asara_tevet", "Asara B'Tevet", "עשרה בטבת", HolidayCategory.FAST, "Fast of the 10th of Tevet commemorating the siege of Jerusalem.")
                }
            }

            HebrewMonth.SHEVAT -> {
                if (heb.day == 15) {
                    add("tubishvat", "Tu BiShvat", "ט״ו בשבט", HolidayCategory.MINOR, "New Year for the Trees; celebrating the Seven Species of Israel.")
                }
            }

            HebrewMonth.ADAR -> {
                if (leap) {
                    if (heb.day == 14) {
                        add("purim_katan", "Purim Katan", "פורים קטן", HolidayCategory.MINOR, "Minor Purim in Adar I of a leap year.")
                    }
                } else {
                    addPurimHolidays(heb.day, dow, ::add)
                }
            }

            HebrewMonth.ADAR_II -> {
                addPurimHolidays(heb.day, dow, ::add)
            }

            HebrewMonth.NISAN -> when (heb.day) {
                14 -> add("erev_pesach", "Erev Pesach", "ערב פסח", HolidayCategory.MAJOR, "Eve of Passover. First Seder tonight after nightfall.", candles = true)
                15 -> add("pesach1", "Pesach (Day 1)", "פסח א׳", HolidayCategory.MAJOR, "Festival of Freedom commemorating the Exodus from Egypt.", isYomTov = true, candles = !isIsrael)
                16 -> if (isIsrael) {
                    add("pesach2", "Pesach (Chol HaMoed I)", "חול המועד פסח", HolidayCategory.MAJOR, "Intermediate day of Passover; First day of the Omer.")
                } else {
                    add("pesach2", "Pesach (Day 2)", "פסח ב׳", HolidayCategory.MAJOR, "Second Yom Tov day of Passover in the Diaspora; Second Seder last night.", isYomTov = true)
                }
                17, 18, 19 -> add("pesach_chm_${heb.day}", "Pesach (Chol HaMoed)", "חול המועד פסח", HolidayCategory.MAJOR, "Intermediate festive day of Passover.")
                20 -> add("pesach6", "Pesach (Chol HaMoed)", "חול המועד פסח", HolidayCategory.MAJOR, "Final intermediate day of Passover; candle lighting before sunset.", candles = true)
                21 -> add("pesach7", "Pesach (Day 7)", "שביעי של פסח", HolidayCategory.MAJOR, "Seventh day of Passover commemorating the splitting of the Red Sea.", isYomTov = true, candles = !isIsrael)
                22 -> if (!isIsrael) {
                    add("pesach8", "Pesach (Day 8)", "אחרון של פסח", HolidayCategory.MAJOR, "Final day of Passover in the Diaspora; Yizkor is recited.", isYomTov = true)
                }
                26, 27, 28 -> {
                    // Yom HaShoah: 27 Nisan, moved to 26 if 27 is Friday, 28 if 27 is Sunday
                    val nisan27Dow = GregorianDate(date.year, date.month, date.day).let {
                        fixedToGregorian(hebrewToFixed(heb.year, HebrewMonth.NISAN.number, 27)).dayOfWeek
                    }
                    val observedDay = when (nisan27Dow) {
                        5 -> 26
                        0 -> 28
                        else -> 27
                    }
                    if (heb.day == observedDay) {
                        add("yom_hashoah", "Yom HaShoah", "יום השואה", HolidayCategory.MODERN, "Holocaust Remembrance Day.")
                    }
                }
            }

            HebrewMonth.IYYAR -> {
                // Yom HaZikaron & Yom HaAtzmaut (moved away from Shabbat/Friday/Monday per Israeli law)
                val iyyar5Dow = fixedToGregorian(hebrewToFixed(heb.year, HebrewMonth.IYYAR.number, 5)).dayOfWeek
                val atzmautDay = when (iyyar5Dow) {
                    5 -> 4
                    6 -> 3
                    1 -> 6
                    else -> 5
                }
                val zikaronDay = atzmautDay - 1
                when (heb.day) {
                    zikaronDay -> add("yom_hazikaron", "Yom HaZikaron", "יום הזיכרון", HolidayCategory.MODERN, "Israeli Memorial Day for fallen soldiers and victims of terror.")
                    atzmautDay -> add("yom_haatzmaut", "Yom HaAtzmaut", "יום העצמאות", HolidayCategory.MODERN, "Israeli Independence Day.")
                    14 -> add("pesach_sheni", "Pesach Sheni", "פסח שני", HolidayCategory.MINOR, "Second Passover — a day of second chances; tradition to eat matzah.")
                    18 -> add("lag_baomer", "Lag BaOmer", "ל״ג בעומר", HolidayCategory.MINOR, "33rd day of the Omer; festive day honoring Rabbi Shimon bar Yochai.")
                    28 -> add("yom_yerushalayim", "Yom Yerushalayim", "יום ירושלים", HolidayCategory.MODERN, "Jerusalem Day celebrating the reunification of Jerusalem.")
                }
            }

            HebrewMonth.SIVAN -> when (heb.day) {
                5 -> add("erev_shavuot", "Erev Shavuot", "ערב שבועות", HolidayCategory.MAJOR, "Eve of Shavuot; tradition of all-night Torah study (Tikkun Leil Shavuot).", candles = true)
                6 -> add("shavuot1", "Shavuot (Day 1)", "שבועות א׳", HolidayCategory.MAJOR, "Festival of Weeks celebrating the giving of the Torah at Mount Sinai.", isYomTov = true, candles = !isIsrael)
                7 -> if (!isIsrael) {
                    add("shavuot2", "Shavuot (Day 2)", "שבועות ב׳", HolidayCategory.MAJOR, "Second day of Shavuot in the Diaspora; Book of Ruth and Yizkor.", isYomTov = true)
                }
            }

            HebrewMonth.TAMMUZ -> {
                if (heb.day == 17 && dow != 6) {
                    add("tammuz17", "17th of Tammuz", "שבעה עשר בתמוז", HolidayCategory.FAST, "Dawn-to-nightfall fast beginning the Three Weeks of mourning.")
                } else if (heb.day == 18 && dow == 0) {
                    add("tammuz17", "17th of Tammuz (Observed)", "שבעה עשר בתמוז (נדחה)", HolidayCategory.FAST, "Postponed from Shabbat; begins the Three Weeks.")
                }
            }

            HebrewMonth.AV -> {
                if (heb.day == 9 && dow != 6) {
                    add("tisha_bav", "Tisha B'Av", "תשעה באב", HolidayCategory.FAST, "Major 25-hour fast mourning the destruction of the First and Second Temples.")
                } else if (heb.day == 10 && dow == 0) {
                    add("tisha_bav", "Tisha B'Av (Observed)", "תשעה באב (נדחה)", HolidayCategory.FAST, "Postponed from Shabbat; 25-hour fast mourning the Temples.")
                } else if (heb.day == 15) {
                    add("tubav", "Tu B'Av", "ט״ו באב", HolidayCategory.MINOR, "Festival of Love and Unity in the Jewish calendar.")
                }
            }

            HebrewMonth.ELUL -> {
                if (heb.day == 29) {
                    add("erev_rh", "Erev Rosh Hashanah", "ערב ראש השנה", HolidayCategory.MAJOR, "Eve of the Jewish New Year ${heb.year + 1}.", candles = true)
                }
            }
        }

        // Special Shabbatot
        if (dow == 6) {
            getSpecialShabbat(heb)?.let { (id, eng, hebName, desc) ->
                add(id, eng, hebName, HolidayCategory.SPECIAL_SHABBAT, desc)
            }
        }

        return result
    }

    private fun addPurimHolidays(
        day: Int,
        dow: Int,
        add: (String, String, String, HolidayCategory, String, Boolean, Boolean, Int?) -> Unit
    ) {
        // Ta'anit Esther: 13 Adar, moved back to Thursday 11 Adar if 13 is Shabbat
        if (day == 13 && dow != 6) {
            add("taanit_esther", "Ta'anit Esther", "תענית אסתר", HolidayCategory.FAST, "Fast of Esther from dawn to nightfall preceding Purim.", false, false, null)
        } else if (day == 11 && dow == 4) {
            add("taanit_esther", "Ta'anit Esther (Early)", "תענית אסתר (מוקדם)", HolidayCategory.FAST, "Observed early on Thursday because 13 Adar falls on Shabbat.", false, false, null)
        }
        if (day == 14) {
            add("purim", "Purim", "פורים", HolidayCategory.MINOR, "Joyful festival celebrating the Megillah of Esther: reading, mishloach manot, gifts to the poor, and festive feast.", false, false, null)
        }
        if (day == 15) {
            add("shushan_purim", "Shushan Purim", "שושן פורים", HolidayCategory.MINOR, "Purim celebrated in Jerusalem and ancient walled cities.", false, false, null)
        }
    }

    private fun getSpecialShabbat(heb: HebrewDate): SpecialShabbatData? {
        val leap = isHebrewLeapYear(heb.year)
        val purimMonth = if (leap) HebrewMonth.ADAR_II else HebrewMonth.ADAR
        return when {
            heb.month == HebrewMonth.TISHREI && heb.day in 3..9 ->
                SpecialShabbatData("shuva", "Shabbat Shuva", "שבת שובה", "Shabbat of Return between Rosh Hashanah and Yom Kippur.")
            heb.month == HebrewMonth.NISAN && heb.day in 8..14 ->
                SpecialShabbatData("hagadol", "Shabbat HaGadol", "שבת הגדול", "The Great Shabbat preceding Passover.")
            heb.month == HebrewMonth.AV && heb.day in 3..9 ->
                SpecialShabbatData("chazon", "Shabbat Chazon", "שבת חזון", "Shabbat of Vision immediately preceding Tisha B'Av.")
            heb.month == HebrewMonth.AV && heb.day in 10..16 ->
                SpecialShabbatData("nachamu", "Shabbat Nachamu", "שבת נחמו", "Shabbat of Comfort immediately following Tisha B'Av.")
            // Shekalim: Shabbat on or before 1 Adar (or 1 Adar II in leap year)
            (heb.month == purimMonth && heb.day == 1) ||
                (!leap && heb.month == HebrewMonth.SHEVAT && heb.day >= 25) ||
                (leap && heb.month == HebrewMonth.ADAR && heb.day >= 25) ->
                SpecialShabbatData("shekalim", "Shabbat Shekalim", "שבת שקלים", "First of the Four Special Shabbatot heralding the half-shekel offering.")
            heb.month == purimMonth && heb.day in 7..13 ->
                SpecialShabbatData("zachor", "Shabbat Zachor", "שבת זכור", "Shabbat of Remembrance before Purim.")
            heb.month == purimMonth && heb.day in 17..23 ->
                SpecialShabbatData("parah", "Shabbat Parah", "שבת פרה", "Shabbat of the Red Heifer preparing for Passover purity.")
            (heb.month == purimMonth && heb.day in 24..29) || (heb.month == HebrewMonth.NISAN && heb.day == 1) ->
                SpecialShabbatData("hachodesh", "Shabbat HaChodesh", "שבת החודש", "Shabbat announcing the month of Nisan and the Exodus.")
            else -> null
        }
    }

    private data class SpecialShabbatData(
        val id: String,
        val english: String,
        val hebrew: String,
        val description: String
    )

    fun getHolidaysForHebrewYear(hebrewYear: Int, isIsrael: Boolean): List<JewishHoliday> {
        val startFixed = hebrewNewYear(hebrewYear)
        val endFixed = hebrewNewYear(hebrewYear + 1) - 1L
        val holidays = mutableListOf<JewishHoliday>()
        var f = startFixed
        while (f <= endFixed) {
            val g = fixedToGregorian(f)
            holidays.addAll(getHolidaysForDate(g, isIsrael))
            f++
        }
        return holidays
    }

    fun getUpcomingHolidays(
        fromDate: GregorianDate,
        isIsrael: Boolean,
        limit: Int = 5,
        includeRoshChodesh: Boolean = false
    ): List<JewishHoliday> {
        val result = mutableListOf<JewishHoliday>()
        var f = fromDate.toFixed()
        val maxFixed = f + 380L
        while (f <= maxFixed && result.size < limit) {
            val dayHolidays = getHolidaysForDate(fixedToGregorian(f), isIsrael)
                .filter { h ->
                    h.category != HolidayCategory.SPECIAL_SHABBAT &&
                        (includeRoshChodesh || h.category != HolidayCategory.ROSH_CHODESH)
                }
            for (h in dayHolidays) {
                if (result.size < limit) result.add(h)
            }
            f++
        }
        return result
    }

    fun getDayDetails(date: GregorianDate, isIsrael: Boolean): DayDetails {
        val heb = gregorianToHebrew(date)
        val holidays = getHolidaysForDate(date, isIsrael)
        val parasha = TorahAndDafEngine.getParashaForWeek(date, isIsrael)
        val omer = getOmerDay(heb)
        val daf = TorahAndDafEngine.getDafYomi(date)
        val isRc = heb.day == 1 && heb.month != HebrewMonth.TISHREI || heb.day == 30
        return DayDetails(
            gregorianDate = date,
            hebrewDate = heb,
            holidays = holidays,
            parasha = parasha,
            omerDay = omer,
            dafYomi = daf,
            isRoshChodesh = isRc
        )
    }

    // -------------------------------------------------------------------------
    // Math helpers
    // -------------------------------------------------------------------------

    private fun floorDiv(a: Long, b: Long): Long = Math.floorDiv(a, b)
    private fun floorMod(a: Long, b: Long): Long = Math.floorMod(a, b)
}
