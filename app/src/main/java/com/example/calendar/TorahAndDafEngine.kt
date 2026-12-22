package com.example.calendar

/**
 * Computes the Weekly Torah Portion (Parashat HaShavua) for both Israel and Diaspora
 * calendars and the exact Babylonian Talmud Daf Yomi daily page.
 */
object TorahAndDafEngine {

    private data class RawParasha(
        val english: String,
        val hebrew: String,
        val book: String,
        val reference: String
    )

    private val PARASHIYOT = listOf(
        // Genesis (Bereshit) 0..11
        RawParasha("Bereshit", "בראשית", "Genesis", "Gen. 1:1–6:8"),
        RawParasha("Noach", "נח", "Genesis", "Gen. 6:9–11:32"),
        RawParasha("Lech-Lecha", "לך לך", "Genesis", "Gen. 12:1–17:27"),
        RawParasha("Vayera", "וירא", "Genesis", "Gen. 18:1–22:24"),
        RawParasha("Chayei Sara", "חיי שרה", "Genesis", "Gen. 23:1–25:18"),
        RawParasha("Toldot", "תולדות", "Genesis", "Gen. 25:19–28:9"),
        RawParasha("Vayetzei", "ויצא", "Genesis", "Gen. 28:10–32:3"),
        RawParasha("Vayishlach", "וישלח", "Genesis", "Gen. 32:4–36:43"),
        RawParasha("Vayeshev", "וישב", "Genesis", "Gen. 37:1–40:23"),
        RawParasha("Miketz", "מקץ", "Genesis", "Gen. 41:1–44:17"),
        RawParasha("Vayigash", "ויגש", "Genesis", "Gen. 44:18–47:27"),
        RawParasha("Vayechi", "ויחי", "Genesis", "Gen. 47:28–50:26"),
        // Exodus (Shemot) 12..22
        RawParasha("Shemot", "שמות", "Exodus", "Ex. 1:1–6:1"),
        RawParasha("Vaera", "וארא", "Exodus", "Ex. 6:2–9:35"),
        RawParasha("Bo", "בא", "Exodus", "Ex. 10:1–13:16"),
        RawParasha("Beshalach", "בשלח", "Exodus", "Ex. 13:17–17:16"),
        RawParasha("Yitro", "יתרו", "Exodus", "Ex. 18:1–20:23"),
        RawParasha("Mishpatim", "משפטים", "Exodus", "Ex. 21:1–24:18"),
        RawParasha("Terumah", "תרומה", "Exodus", "Ex. 25:1–27:19"),
        RawParasha("Tetzaveh", "תצוה", "Exodus", "Ex. 27:20–30:10"),
        RawParasha("Ki Tisa", "כי תשא", "Exodus", "Ex. 30:11–34:35"),
        RawParasha("Vayakhel", "ויקהל", "Exodus", "Ex. 35:1–38:20"),
        RawParasha("Pekudei", "פקודי", "Exodus", "Ex. 38:21–40:38"),
        // Leviticus (Vayikra) 23..32
        RawParasha("Vayikra", "ויקרא", "Leviticus", "Lev. 1:1–5:26"),
        RawParasha("Tzav", "צו", "Leviticus", "Lev. 6:1–8:36"),
        RawParasha("Shemini", "שמיני", "Leviticus", "Lev. 9:1–11:47"),
        RawParasha("Tazria", "תזריע", "Leviticus", "Lev. 12:1–13:59"),
        RawParasha("Metzora", "מצורע", "Leviticus", "Lev. 14:1–15:33"),
        RawParasha("Acharei Mot", "אחרי מות", "Leviticus", "Lev. 16:1–18:30"),
        RawParasha("Kedoshim", "קדושים", "Leviticus", "Lev. 19:1–20:27"),
        RawParasha("Emor", "אמור", "Leviticus", "Lev. 21:1–24:23"),
        RawParasha("Behar", "בהר", "Leviticus", "Lev. 25:1–26:2"),
        RawParasha("Bechukotai", "בחוקותי", "Leviticus", "Lev. 26:3–27:34"),
        // Numbers (Bemidbar) 33..42
        RawParasha("Bemidbar", "במדבר", "Numbers", "Num. 1:1–4:20"),
        RawParasha("Nasso", "נשא", "Numbers", "Num. 4:21–7:89"),
        RawParasha("Beha'alotcha", "בהעלותך", "Numbers", "Num. 8:1–12:16"),
        RawParasha("Sh'lach", "שלח", "Numbers", "Num. 13:1–15:41"),
        RawParasha("Korach", "קורח", "Numbers", "Num. 16:1–18:32"),
        RawParasha("Chukat", "חוקת", "Numbers", "Num. 19:1–22:1"),
        RawParasha("Balak", "בלק", "Numbers", "Num. 22:2–25:9"),
        RawParasha("Pinchas", "פינחס", "Numbers", "Num. 25:10–30:1"),
        RawParasha("Matot", "מטות", "Numbers", "Num. 30:2–32:42"),
        RawParasha("Masei", "מסעי", "Numbers", "Num. 33:1–36:13"),
        // Deuteronomy (Devarim) 43..52
        RawParasha("Devarim", "דברים", "Deuteronomy", "Deut. 1:1–3:22"),
        RawParasha("Vaetchanan", "ואתחנן", "Deuteronomy", "Deut. 3:23–7:11"),
        RawParasha("Eikev", "עקב", "Deuteronomy", "Deut. 7:12–11:25"),
        RawParasha("Re'eh", "ראה", "Deuteronomy", "Deut. 11:26–16:17"),
        RawParasha("Shoftim", "שופטים", "Deuteronomy", "Deut. 16:18–21:9"),
        RawParasha("Ki Teitzei", "כי תצא", "Deuteronomy", "Deut. 21:10–25:19"),
        RawParasha("Ki Tavo", "כי תבוא", "Deuteronomy", "Deut. 26:1–29:8"),
        RawParasha("Nitzavim", "נצבים", "Deuteronomy", "Deut. 29:9–30:20"),
        RawParasha("Vayeilech", "וילך", "Deuteronomy", "Deut. 31:1–31:30"),
        RawParasha("Ha'azinu", "האזינו", "Deuteronomy", "Deut. 32:1–32:52")
    )

    // Simple cache per (hebrewYear, isIsrael) -> Map<shabbatFixedDay, ParashaInfo>
    private val scheduleCache = HashMap<Pair<Int, Boolean>, Map<Long, ParashaInfo>>()

    /**
     * Returns the Parashat HaShavua for the upcoming Shabbat of the given date's week
     * (or that day itself if it is Shabbat). Returns null if that Shabbat is a Yom Tov / Chol HaMoed
     * with a festival reading instead of a regular weekly portion.
     */
    fun getParashaForWeek(date: GregorianDate, isIsrael: Boolean): ParashaInfo? {
        val daysUntilShabbat = (6 - date.dayOfWeek) % 7
        val shabbatFixed = date.toFixed() + daysUntilShabbat
        val shabbatHebrew = HebrewCalendarEngine.fixedToHebrew(shabbatFixed)
        val schedule = getScheduleForHebrewYear(shabbatHebrew.year, isIsrael)
        return schedule[shabbatFixed]
    }

    private fun getScheduleForHebrewYear(year: Int, isIsrael: Boolean): Map<Long, ParashaInfo> {
        val key = year to isIsrael
        scheduleCache[key]?.let { return it }

        val map = HashMap<Long, ParashaInfo>()
        val rhThis = HebrewCalendarEngine.hebrewNewYear(year)
        val rhNext = HebrewCalendarEngine.hebrewNewYear(year + 1)

        // 1) Shabbatot between Rosh Hashanah and Sukkot (1..14 Tishrei)
        val rhDow = Math.floorMod(rhThis, 7L).toInt()
        val firstShabbatAfterRh = rhThis + ((6 - rhDow + 7) % 7).let { if (it == 0) 7 else it }
        // Check Shabbatot in 1..14 Tishrei (excluding 1 Tishrei, 10 Tishrei)
        val earlyShabbatot = mutableListOf<Long>()
        var s = rhThis + ((6 - rhDow) % 7)
        val sukkot1 = HebrewCalendarEngine.hebrewToFixed(year, HebrewMonth.TISHREI.number, 15)
        while (s < sukkot1) {
            val h = HebrewCalendarEngine.fixedToHebrew(s)
            if (h.day != 1 && h.day != 2 && h.day != 10) {
                earlyShabbatot.add(s)
            }
            s += 7
        }
        when (earlyShabbatot.size) {
            1 -> map[earlyShabbatot[0]] = single(52) // Ha'azinu
            2 -> {
                map[earlyShabbatot[0]] = single(51) // Vayeilech
                map[earlyShabbatot[1]] = single(52) // Ha'azinu
            }
        }

        // 2) Regular Shabbatot from Simchat Torah until next Rosh Hashanah
        val simchatTorah = HebrewCalendarEngine.hebrewToFixed(
            year,
            HebrewMonth.TISHREI.number,
            if (isIsrael) 22 else 23
        )
        val simchatDow = Math.floorMod(simchatTorah, 7L).toInt()
        val shabbatBereshit = simchatTorah + ((6 - simchatDow + 7) % 7).let { if (it == 0) 7 else it }

        val regularShabbatot = mutableListOf<Long>()
        var cur = shabbatBereshit
        while (cur < rhNext) {
            if (!isFestivalShabbat(cur, isIsrael)) {
                regularShabbatot.add(cur)
            }
            cur += 7
        }

        // Key halachic anchors
        val shavuotFixed = HebrewCalendarEngine.hebrewToFixed(year, HebrewMonth.SIVAN.number, 6)
        val tishaBavFixed = HebrewCalendarEngine.hebrewToFixed(year, HebrewMonth.AV.number, 9)

        // Index of Shabbat right before Shavuot -> must be Bemidbar (33)
        val bemidbarShabbat = regularShabbatot.lastOrNull { it < shavuotFixed }
        // Index of Shabbat on or before Tisha B'Av -> must be Devarim (43)
        val devarimShabbat = regularShabbatot.lastOrNull { it <= tishaBavFixed }

        val leap = HebrewCalendarEngine.isHebrewLeapYear(year)
        val pesachStart = HebrewCalendarEngine.hebrewToFixed(year, HebrewMonth.NISAN.number, 15)

        // Segment A: Bereshit (0) .. Bechukotai (32) across Shabbatot strictly before bemidbarShabbat
        val segAShabbatot = if (bemidbarShabbat != null) {
            regularShabbatot.filter { it < bemidbarShabbat }
        } else {
            emptyList()
        }
        // There are 33 parashiyot (0..32). Combinable pairs in order of priority:
        // Vayakhel+Pekudei (21,22), Tazria+Metzora (26,27), Acharei+Kedoshim (28,29), Behar+Bechukotai (31,32)
        val pairsNeededA = (33 - segAShabbatot.size).coerceIn(0, 4)
        val combineA = HashSet<Int>()
        if (leap) {
            // In leap years, Vayakhel-Pekudei is never combined; combine from Behar-Bechukotai backwards if needed
            val order = listOf(31, 28, 26, 21)
            for (i in 0 until pairsNeededA) combineA.add(order[i])
        } else {
            // In non-leap years: combine Tazria-Metzora, Acharei-Kedoshim, Behar-Bechukotai, Vayakhel-Pekudei
            val prePesachCount = segAShabbatot.count { it < pesachStart }
            // If prePesachCount <= 24, Vayakhel-Pekudei is combined (25 parashiyot Bereshit..Tzav fit in 24 slots)
            if (pairsNeededA >= 4) {
                combineA.addAll(listOf(21, 26, 28, 31))
            } else {
                if (prePesachCount <= 24 && pairsNeededA > 0) combineA.add(21)
                val remaining = listOf(26, 28, 31)
                for (p in remaining) {
                    if (combineA.size < pairsNeededA) combineA.add(p)
                }
            }
        }
        assignSegment(map, segAShabbatot, 0, 32, combineA)

        // Segment B: Bemidbar (33) .. Masei (42) across [bemidbarShabbat .. < devarimShabbat]
        val segBShabbatot = if (bemidbarShabbat != null && devarimShabbat != null) {
            regularShabbatot.filter { it >= bemidbarShabbat && it < devarimShabbat }
        } else {
            emptyList()
        }
        val pairsNeededB = (10 - segBShabbatot.size).coerceIn(0, 2)
        val combineB = HashSet<Int>()
        // Matot-Masei (41) is first to combine; Chukat-Balak (38) combines if 2 pairs needed
        if (pairsNeededB >= 1) combineB.add(41)
        if (pairsNeededB >= 2) combineB.add(38)
        assignSegment(map, segBShabbatot, 33, 42, combineB)

        // Segment C: Devarim (43) .. Nitzavim (50) [or Vayeilech (51)] across [devarimShabbat .. < rhNext]
        val segCShabbatot = if (devarimShabbat != null) {
            regularShabbatot.filter { it >= devarimShabbat }
        } else {
            emptyList()
        }
        // Check if next Rosh Hashanah allows Vayeilech after RH (i.e. next year's earlyShabbatot has 2 Shabbatot)
        val nextRhDow = Math.floorMod(rhNext, 7L).toInt()
        val combineNitzavimVayeilech = nextRhDow == 1 || nextRhDow == 2 // Mon or Tue RH -> only 1 Shabbat between RH & Sukkot (Ha'azinu)
        val endIndexC = if (combineNitzavimVayeilech) 51 else 50
        val combineC = if (combineNitzavimVayeilech && segCShabbatot.size <= 8) setOf(50) else emptySet()
        assignSegment(map, segCShabbatot, 43, endIndexC, combineC)

        scheduleCache[key] = map
        return map
    }

    private fun assignSegment(
        map: MutableMap<Long, ParashaInfo>,
        shabbatot: List<Long>,
        startIdx: Int,
        endIdx: Int,
        combineStarts: Set<Int>
    ) {
        var idx = startIdx
        for (shabbat in shabbatot) {
            if (idx > endIdx) break
            if (idx in combineStarts && idx + 1 <= endIdx) {
                map[shabbat] = combined(idx, idx + 1)
                idx += 2
            } else {
                map[shabbat] = single(idx)
                idx += 1
            }
        }
    }

    private fun isFestivalShabbat(fixed: Long, isIsrael: Boolean): Boolean {
        val h = HebrewCalendarEngine.fixedToHebrew(fixed)
        return when (h.month) {
            HebrewMonth.TISHREI -> h.day in 15..(if (isIsrael) 22 else 23) || h.day == 1 || h.day == 2 || h.day == 10
            HebrewMonth.NISAN -> h.day in 15..(if (isIsrael) 21 else 22)
            HebrewMonth.SIVAN -> h.day == 6 || (!isIsrael && h.day == 7)
            else -> false
        }
    }

    private fun single(index: Int): ParashaInfo {
        val p = PARASHIYOT[index]
        return ParashaInfo(p.english, p.hebrew, p.book, p.reference)
    }

    private fun combined(i1: Int, i2: Int): ParashaInfo {
        val p1 = PARASHIYOT[i1]
        val p2 = PARASHIYOT[i2]
        val startRef = p1.reference.substringBefore("–")
        val endRef = p2.reference.substringAfter("–")
        return ParashaInfo(
            englishName = "${p1.english}–${p2.english}",
            hebrewName = "${p1.hebrew}–${p2.hebrew}",
            book = p1.book,
            reference = "$startRef–$endRef"
        )
    }

    // -------------------------------------------------------------------------
    // Daf Yomi (2,711-day Babylonian Talmud Cycle)
    // Cycle 14 began on Sunday, January 5, 2020 (Berakhot 2)
    // -------------------------------------------------------------------------

    private data class Tractate(val english: String, val hebrew: String, val pages: Int)

    private val TRACTATES = listOf(
        Tractate("Berakhot", "ברכות", 63),
        Tractate("Shabbat", "שבת", 156),
        Tractate("Eruvin", "עירובין", 104),
        Tractate("Pesachim", "פסחים", 120),
        Tractate("Shekalim", "שקלים", 21),
        Tractate("Yoma", "יומא", 87),
        Tractate("Sukkah", "סוכה", 55),
        Tractate("Beitzah", "ביצה", 39),
        Tractate("Rosh Hashanah", "ראש השנה", 34),
        Tractate("Taanit", "תענית", 30),
        Tractate("Megillah", "מגילה", 31),
        Tractate("Moed Katan", "מועד קטן", 28),
        Tractate("Chagigah", "חגיגה", 26),
        Tractate("Yevamot", "יבמות", 121),
        Tractate("Ketubot", "כתובות", 111),
        Tractate("Nedarim", "נדרים", 90),
        Tractate("Nazir", "נזיר", 65),
        Tractate("Sotah", "סוטה", 48),
        Tractate("Gittin", "גיטין", 89),
        Tractate("Kiddushin", "קידושין", 81),
        Tractate("Bava Kamma", "בבא קמא", 118),
        Tractate("Bava Metzia", "בבא מציעא", 118),
        Tractate("Bava Batra", "בבא בתרא", 175),
        Tractate("Sanhedrin", "סנהדרין", 112),
        Tractate("Makkot", "מכות", 23),
        Tractate("Shevuot", "שבועות", 48),
        Tractate("Avodah Zarah", "עבודה זרה", 75),
        Tractate("Horayot", "הוריות", 13),
        Tractate("Zevachim", "זבחים", 119),
        Tractate("Menachot", "מנחות", 109),
        Tractate("Chullin", "חולין", 141),
        Tractate("Bekhorot", "בכורות", 60),
        Tractate("Arakhin", "ערכין", 33),
        Tractate("Temurah", "תמורה", 33),
        Tractate("Keritot", "כריתות", 27),
        Tractate("Meilah", "מעילה", 36), // Includes Kinnim, Tamid, Middot in standard Daf Yomi count
        Tractate("Niddah", "נדה", 72)
    )

    private val TOTAL_DAF_DAYS = TRACTATES.sumOf { it.pages } // 2711
    private val CYCLE_14_START_FIXED = HebrewCalendarEngine.gregorianToFixed(2020, 1, 5)

    fun getDafYomi(date: GregorianDate): DafYomiInfo {
        val offset = Math.floorMod(date.toFixed() - CYCLE_14_START_FIXED, TOTAL_DAF_DAYS.toLong()).toInt()
        var remaining = offset
        for (t in TRACTATES) {
            if (remaining < t.pages) {
                return DafYomiInfo(t.english, t.hebrew, remaining + 2)
            }
            remaining -= t.pages
        }
        return DafYomiInfo("Berakhot", "ברכות", 2)
    }
}
