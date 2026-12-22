package com.example.calendar

import com.example.data.OmerNusach

data class DailyStudyItem(
    val id: String,
    val cycleTitle: String,
    val englishRef: String,
    val hebrewRef: String,
    val detail: String
)

data class OmerDayInfo(
    val dayNumber: Int, // 1..49
    val weeks: Int,
    val remainderDays: Int,
    val sefirahEnglish: String,
    val sefirahHebrew: String,
    val middahReflection: String,
    val englishCount: String,
    val hebrewCount: String
)

data class ChanukahBlessing(
    val title: String,
    val hebrew: String,
    val transliteration: String,
    val english: String,
    val firstNightOnly: Boolean = false
)

/**
 * Pure Kotlin Jewish Daily Learning & Ritual Reference Engine:
 * - Daf Yomi (delegates to TorahAndDafEngine)
 * - Mishnah Yomit (2 Mishnayot/day cycle)
 * - Rambam Yomi (1-chapter & 3-chapter Mishneh Torah cycles)
 * - Nach Yomi (1 chapter/day of Prophets & Writings — 742 chapters)
 * - Pirkei Avot (weekly Shabbat chapter between Pesach and Rosh Hashanah)
 * - Sefirat HaOmer (49 days, Sefirot middah & Ashkenaz/Sefard/Edot HaMizrach texts)
 * - Chanukah Menorah blessings & lighting guide
 */
object DailyStudyEngine {

    private data class BookChapterCount(val english: String, val hebrew: String, val count: Int)

    // Mishnah Yomit — 63 tractates (approximate Mishnayot totals per tractate = 4,192 Mishnayot -> 2,096 days)
    private val MISHNAH_TRACTATES = listOf(
        BookChapterCount("Berakhot", "ברכות", 57),
        BookChapterCount("Peah", "פאה", 69),
        BookChapterCount("Demai", "דמאי", 53),
        BookChapterCount("Kilayim", "כלאים", 77),
        BookChapterCount("Sheviit", "שביעית", 89),
        BookChapterCount("Terumot", "תרומות", 101),
        BookChapterCount("Maasrot", "מעשרות", 40),
        BookChapterCount("Maaser Sheni", "מעשר שני", 57),
        BookChapterCount("Challah", "חלה", 38),
        BookChapterCount("Orlah", "ערלה", 35),
        BookChapterCount("Bikkurim", "ביכורים", 39),
        BookChapterCount("Shabbat", "שבת", 139),
        BookChapterCount("Eruvin", "עירובין", 96),
        BookChapterCount("Pesachim", "פסחים", 89),
        BookChapterCount("Shekalim", "שקלים", 52),
        BookChapterCount("Yoma", "יומא", 61),
        BookChapterCount("Sukkah", "סוכה", 53),
        BookChapterCount("Beitzah", "ביצה", 42),
        BookChapterCount("Rosh Hashanah", "ראש השנה", 35),
        BookChapterCount("Taanit", "תענית", 34),
        BookChapterCount("Megillah", "מגילה", 33),
        BookChapterCount("Moed Katan", "מועד קטן", 24),
        BookChapterCount("Chagigah", "חגיגה", 23),
        BookChapterCount("Yevamot", "יבמות", 128),
        BookChapterCount("Ketubot", "כתובות", 111),
        BookChapterCount("Nedarim", "נדרים", 90),
        BookChapterCount("Nazir", "נזיר", 60),
        BookChapterCount("Sotah", "סוטה", 67),
        BookChapterCount("Gittin", "גיטין", 75),
        BookChapterCount("Kiddushin", "קידושין", 47),
        BookChapterCount("Bava Kamma", "בבא קמא", 79),
        BookChapterCount("Bava Metzia", "בבא מציעא", 101),
        BookChapterCount("Bava Batra", "בבא בתרא", 86),
        BookChapterCount("Sanhedrin", "סנהדרין", 71),
        BookChapterCount("Makkot", "מכות", 34),
        BookChapterCount("Shevuot", "שבועות", 62),
        BookChapterCount("Eduyot", "עדיות", 74),
        BookChapterCount("Avodah Zarah", "עבודה זרה", 50),
        BookChapterCount("Avot", "אבות", 108),
        BookChapterCount("Horayot", "הוריות", 20),
        BookChapterCount("Zevachim", "זבחים", 101),
        BookChapterCount("Menachot", "מנחות", 93),
        BookChapterCount("Chullin", "חולין", 74),
        BookChapterCount("Bekhorot", "בכורות", 73),
        BookChapterCount("Arakhin", "ערכין", 50),
        BookChapterCount("Temurah", "תמורה", 35),
        BookChapterCount("Keritot", "כריתות", 43),
        BookChapterCount("Meilah", "מעילה", 38),
        BookChapterCount("Tamid", "תמיד", 34),
        BookChapterCount("Middot", "מידות", 34),
        BookChapterCount("Kinnim", "קינים", 15),
        BookChapterCount("Kelim", "כלים", 254),
        BookChapterCount("Ohalot", "אהלות", 134),
        BookChapterCount("Negaim", "נגעים", 115),
        BookChapterCount("Parah", "פרה", 96),
        BookChapterCount("Tahorot", "טהרות", 92),
        BookChapterCount("Mikvaot", "מקוואות", 71),
        BookChapterCount("Niddah", "נדה", 79),
        BookChapterCount("Makhshirin", "מכשירין", 54),
        BookChapterCount("Zavim", "זבים", 32),
        BookChapterCount("Tevul Yom", "טבול יום", 26),
        BookChapterCount("Yadayim", "ידיים", 30),
        BookChapterCount("Oktzin", "עוקצין", 28)
    )
    private val TOTAL_MISHNAYOT = MISHNAH_TRACTATES.sumOf { it.count }
    private val MISHNAH_EPOCH = HebrewCalendarEngine.gregorianToFixed(2021, 9, 2)

    // Rambam Mishneh Torah — 83 Hilchot sections totaling 1,000 chapters
    private val RAMBAM_SECTIONS = listOf(
        BookChapterCount("Yesodei HaTorah", "יסודי התורה", 10),
        BookChapterCount("De'ot", "דעות", 7),
        BookChapterCount("Talmud Torah", "תלמוד תורה", 7),
        BookChapterCount("Avodat Kochavim", "עבודת כוכבים", 12),
        BookChapterCount("Teshuvah", "תשובה", 10),
        BookChapterCount("Kriat Shema", "קריאת שמע", 4),
        BookChapterCount("Tefillah", "תפילה", 15),
        BookChapterCount("Tefillin & Mezuzah", "תפילין ומזוזה", 10),
        BookChapterCount("Tzitzit", "ציצית", 3),
        BookChapterCount("Berakhot", "ברכות", 11),
        BookChapterCount("Milah", "מילה", 3),
        BookChapterCount("Shabbat", "שבת", 30),
        BookChapterCount("Eruvin", "עירובין", 8),
        BookChapterCount("Shevitat Asor", "שביתת עשור", 3),
        BookChapterCount("Yom Tov", "יום טוב", 8),
        BookChapterCount("Chametz uMatzah", "חמץ ומצה", 8),
        BookChapterCount("Shofar, Sukkah & Lulav", "שופר סוכה ולולב", 8),
        BookChapterCount("Shekalim", "שקלים", 4),
        BookChapterCount("Kiddush HaChodesh", "קידוש החודש", 19),
        BookChapterCount("Ta'aniyot", "תעניות", 5),
        BookChapterCount("Megillah & Chanukah", "מגילה וחנוכה", 4),
        BookChapterCount("Ishut", "אישות", 25),
        BookChapterCount("Gerushin", "גירושין", 13),
        BookChapterCount("Yibum vChalitzah", "ייבום וחליצה", 8),
        BookChapterCount("Ma'achalot Asurot", "מאכלות אסורות", 17),
        BookChapterCount("Shechitah", "שחיטה", 14),
        BookChapterCount("Shevuot", "שבועות", 12),
        BookChapterCount("Nedarim", "נדרים", 13),
        BookChapterCount("Nezirut", "נזירות", 10),
        BookChapterCount("Kilayim", "כלאים", 10),
        BookChapterCount("Matnot Aniyim", "מתנות עניים", 10),
        BookChapterCount("Terumot", "תרומות", 15),
        BookChapterCount("Ma'aser", "מעשר", 14),
        BookChapterCount("Shemittah vYovel", "שמיטה ויובל", 13),
        BookChapterCount("Beit HaBechirah", "בית הבחירה", 8),
        BookChapterCount("Klei HaMikdash", "כלי המקדש", 10),
        BookChapterCount("Korban Pesach", "קרבן פסח", 10),
        BookChapterCount("Ma'aseh HaKorbanot", "מעשה הקרבנות", 19),
        BookChapterCount("Temidin uMusafin", "תמידין ומוספין", 10),
        BookChapterCount("Tumat Met", "טומאת מת", 25),
        BookChapterCount("Parah Adumah", "פרה אדומה", 15),
        BookChapterCount("Mikvaot", "מקוואות", 11),
        BookChapterCount("Nezikin", "נזקי ממון", 14),
        BookChapterCount("Genevah", "גניבה", 9),
        BookChapterCount("Gezelah vAvedah", "גזילה ואבידה", 18),
        BookChapterCount("Chovel uMazik", "חובל ומזיק", 8),
        BookChapterCount("Mechirah", "מכירה", 30),
        BookChapterCount("Zechiyah uMatanah", "זכייה ומתנה", 12),
        BookChapterCount("Shechenim", "שכנים", 14),
        BookChapterCount("Sheluchin vShutafin", "שלוחין ושותפין", 10),
        BookChapterCount("Sechirut", "שכירות", 13),
        BookChapterCount("Malveh vLoveh", "מלווה ולווה", 27),
        BookChapterCount("To'en vNitan", "טוען ונטען", 16),
        BookChapterCount("Nachalot", "נחלות", 11),
        BookChapterCount("Sanhedrin", "סנהדרין", 26),
        BookChapterCount("Edut", "עדות", 22),
        BookChapterCount("Mamrim", "ממרים", 7),
        BookChapterCount("Evel", "אבל", 14),
        BookChapterCount("Melachim", "מלכים ומלחמות", 12)
    )
    private val TOTAL_RAMBAM_CHAPTERS = RAMBAM_SECTIONS.sumOf { it.count }
    private val RAMBAM_EPOCH = HebrewCalendarEngine.gregorianToFixed(2023, 4, 22)

    // Nach Yomi — 742 chapters across Prophets & Writings
    private val NACH_BOOKS = listOf(
        BookChapterCount("Joshua", "יהושע", 24),
        BookChapterCount("Judges", "שופטים", 21),
        BookChapterCount("I Samuel", "שמואל א", 31),
        BookChapterCount("II Samuel", "שמואל ב", 24),
        BookChapterCount("I Kings", "מלכים א", 22),
        BookChapterCount("II Kings", "מלכים ב", 25),
        BookChapterCount("Isaiah", "ישעיהו", 66),
        BookChapterCount("Jeremiah", "ירמיהו", 52),
        BookChapterCount("Ezekiel", "יחזקאל", 48),
        BookChapterCount("Hosea", "הושע", 14),
        BookChapterCount("Joel", "יואל", 4),
        BookChapterCount("Amos", "עמוס", 9),
        BookChapterCount("Obadiah", "עובדיה", 1),
        BookChapterCount("Jonah", "יונה", 4),
        BookChapterCount("Micah", "מיכה", 7),
        BookChapterCount("Nahum", "נחום", 3),
        BookChapterCount("Habakkuk", "חבקוק", 3),
        BookChapterCount("Zephaniah", "צפניה", 3),
        BookChapterCount("Haggai", "חגי", 2),
        BookChapterCount("Zechariah", "זכריה", 14),
        BookChapterCount("Malachi", "מלאכי", 3),
        BookChapterCount("Psalms", "תהלים", 150),
        BookChapterCount("Proverbs", "משלי", 31),
        BookChapterCount("Job", "איוב", 42),
        BookChapterCount("Song of Songs", "שיר השירים", 8),
        BookChapterCount("Ruth", "רות", 4),
        BookChapterCount("Lamentations", "איכה", 5),
        BookChapterCount("Ecclesiastes", "קהלת", 12),
        BookChapterCount("Esther", "אסתר", 10),
        BookChapterCount("Daniel", "דניאל", 12),
        BookChapterCount("Ezra", "עזרא", 10),
        BookChapterCount("Nehemiah", "נחמיה", 13),
        BookChapterCount("I Chronicles", "דברי הימים א", 29),
        BookChapterCount("II Chronicles", "דברי הימים ב", 36)
    )
    private val TOTAL_NACH_CHAPTERS = NACH_BOOKS.sumOf { it.count }
    private val NACH_EPOCH = HebrewCalendarEngine.gregorianToFixed(2023, 11, 1)

    fun getDailyStudySchedule(date: GregorianDate, isIsrael: Boolean): List<DailyStudyItem> {
        val daf = TorahAndDafEngine.getDafYomi(date)
        val mishnah = getMishnahYomit(date)
        val rambam1 = getRambamChapter(date, chaptersPerDay = 1)
        val rambam3 = getRambamChapter(date, chaptersPerDay = 3)
        val nach = getNachYomi(date)
        val avot = getPirkeiAvot(date, isIsrael)

        return buildList {
            add(
                DailyStudyItem(
                    id = "daf_yomi",
                    cycleTitle = "Daf Yomi",
                    englishRef = daf.formatEnglish(),
                    hebrewRef = daf.formatHebrew(),
                    detail = "Babylonian Talmud • 1 folio per day"
                )
            )
            add(mishnah)
            add(rambam1)
            add(rambam3)
            add(nach)
            if (avot != null) add(avot)
        }
    }

    private fun getMishnahYomit(date: GregorianDate): DailyStudyItem {
        val dayIndex = Math.floorMod(date.toFixed() - MISHNAH_EPOCH, (TOTAL_MISHNAYOT / 2).toLong()).toInt()
        val startIdx = (dayIndex * 2) % TOTAL_MISHNAYOT
        val first = lookupInBooks(MISHNAH_TRACTATES, startIdx)
        val second = lookupInBooks(MISHNAH_TRACTATES, (startIdx + 1) % TOTAL_MISHNAYOT)
        val eng = if (first.first.english == second.first.english) {
            "${first.first.english} §${first.second}–${second.second}"
        } else {
            "${first.first.english} §${first.second} – ${second.first.english} §${second.second}"
        }
        val heb = "${first.first.hebrew} ${HebrewCalendarEngine.toHebrewNumeral(first.second)}"
        return DailyStudyItem("mishnah_yomit", "Mishnah Yomit", eng, heb, "2 Mishnayot per day")
    }

    private fun getRambamChapter(date: GregorianDate, chaptersPerDay: Int): DailyStudyItem {
        val dayDelta = date.toFixed() - RAMBAM_EPOCH
        val startIdx = Math.floorMod(dayDelta * chaptersPerDay, TOTAL_RAMBAM_CHAPTERS.toLong()).toInt()
        val first = lookupInBooks(RAMBAM_SECTIONS, startIdx)
        if (chaptersPerDay == 1) {
            return DailyStudyItem(
                id = "rambam_1",
                cycleTitle = "Rambam (1 Ch.)",
                englishRef = "${first.first.english} Ch. ${first.second}",
                hebrewRef = "${first.first.hebrew} פרק ${HebrewCalendarEngine.toHebrewNumeral(first.second)}",
                detail = "Mishneh Torah • 3-year cycle"
            )
        }
        val last = lookupInBooks(RAMBAM_SECTIONS, (startIdx + 2) % TOTAL_RAMBAM_CHAPTERS)
        val eng = if (first.first.english == last.first.english) {
            "${first.first.english} Ch. ${first.second}–${last.second}"
        } else {
            "${first.first.english} ${first.second} – ${last.first.english} ${last.second}"
        }
        return DailyStudyItem(
            id = "rambam_3",
            cycleTitle = "Rambam (3 Ch.)",
            englishRef = eng,
            hebrewRef = "${first.first.hebrew} פרקים ${HebrewCalendarEngine.toHebrewNumeral(first.second)}–${HebrewCalendarEngine.toHebrewNumeral(last.second)}",
            detail = "Mishneh Torah • 1-year cycle"
        )
    }

    private fun getNachYomi(date: GregorianDate): DailyStudyItem {
        val idx = Math.floorMod(date.toFixed() - NACH_EPOCH, TOTAL_NACH_CHAPTERS.toLong()).toInt()
        val res = lookupInBooks(NACH_BOOKS, idx)
        return DailyStudyItem(
            id = "nach_yomi",
            cycleTitle = "Nach Yomi",
            englishRef = "${res.first.english} Ch. ${res.second}",
            hebrewRef = "${res.first.hebrew} פרק ${HebrewCalendarEngine.toHebrewNumeral(res.second)}",
            detail = "Prophets & Writings • 1 chapter daily"
        )
    }

    fun getPirkeiAvot(date: GregorianDate, isIsrael: Boolean): DailyStudyItem? {
        val daysToShabbat = (6 - date.dayOfWeek) % 7
        val shabbat = date.plusDays(daysToShabbat.toLong())
        val hShabbat = HebrewCalendarEngine.gregorianToHebrew(shabbat)
        val pesachEnd = HebrewCalendarEngine.hebrewToFixed(
            hShabbat.year, HebrewMonth.NISAN.number, if (isIsrael) 21 else 22
        )
        val roshHashanahNext = HebrewCalendarEngine.hebrewNewYear(hShabbat.year + 1)
        val sFixed = shabbat.toFixed()
        if (sFixed <= pesachEnd || sFixed >= roshHashanahNext) return null

        val firstShabbatAfterPesach = pesachEnd + ((6 - Math.floorMod(pesachEnd, 7L).toInt() + 7) % 7).let { if (it == 0) 7 else it }
        val weekIdx = ((sFixed - firstShabbatAfterPesach) / 7L).toInt()
        if (weekIdx < 0) return null
        val chapter = (weekIdx % 6) + 1
        return DailyStudyItem(
            id = "pirkei_avot",
            cycleTitle = "Pirkei Avot",
            englishRef = "Chapter $chapter (Shabbat)",
            hebrewRef = "פרקי אבות פרק ${HebrewCalendarEngine.toHebrewNumeral(chapter)}",
            detail = "Ethics of the Fathers • Summer Shabbat study"
        )
    }

    private fun lookupInBooks(books: List<BookChapterCount>, index: Int): Pair<BookChapterCount, Int> {
        var rem = index
        for (b in books) {
            if (rem < b.count) return b to (rem + 1)
            rem -= b.count
        }
        return books.first() to 1
    }

    // -------------------------------------------------------------------------
    // Sefirat HaOmer — 49 Days, Sefirot & Blessings
    // -------------------------------------------------------------------------

    private val SEFIROT = listOf(
        Triple("Chesed", "חסד", "Loving-kindness & generosity"),
        Triple("Gevurah", "גבורה", "Discipline, restraint & strength"),
        Triple("Tiferet", "תפארת", "Harmony, compassion & truth"),
        Triple("Netzach", "נצח", "Endurance, ambition & perseverance"),
        Triple("Hod", "הוד", "Humility, gratitude & splendor"),
        Triple("Yesod", "יסוד", "Bonding, integrity & foundation"),
        Triple("Malchut", "מלכות", "Nobility, leadership & sovereignty")
    )

    fun getOmerBlessing(nusach: OmerNusach): Triple<String, String, String> {
        val hebrew = "בָּרוּךְ אַתָּה יְיָ אֱלֹהֵינוּ מֶלֶךְ הָעוֹלָם, אֲשֶׁר קִדְּשָׁנוּ בְּמִצְוֹתָיו וְצִוָּנוּ עַל סְפִירַת הָעוֹמֶר."
        val translit = "Baruch atah Adonai Eloheinu Melech ha'olam, asher kid'shanu b'mitzvotav v'tzivanu al sefirat ha'omer."
        val english = when (nusach) {
            OmerNusach.ASHKENAZ -> "Blessed are You, Lord our God, King of the universe, Who has sanctified us with His commandments and commanded us concerning the counting of the Omer."
            OmerNusach.SEFARD -> "Blessed are You, Lord our God, King of the universe, Who sanctified us with His commandments and commanded us regarding the counting of the Omer (Nusach Sefard: La'Omer)."
            OmerNusach.EDOT_HAMIZRACH -> "Blessed are You, Lord our God, King of the universe, Who sanctified us with His commandments and commanded us concerning the counting of the Omer (Edot HaMizrach: La'Omer)."
        }
        return Triple(hebrew, translit, english)
    }

    fun getOmerDayInfo(day: Int, nusach: OmerNusach): OmerDayInfo {
        val d = day.coerceIn(1, 49)
        val weeks = d / 7
        val rem = d % 7
        val outer = SEFIROT[(d - 1) / 7]
        val inner = SEFIROT[(d - 1) % 7]
        val sefEng = "${inner.first} she'b'${outer.first}"
        val sefHeb = "${inner.second} שב${outer.second}"
        val reflection = "${inner.third} within ${outer.third.lowercase()}."

        val suffix = if (nusach == OmerNusach.ASHKENAZ) "ba'Omer" else "la'Omer"
        val hebrewSuffix = if (nusach == OmerNusach.ASHKENAZ) "בָּעוֹמֶר" else "לָעוֹמֶר"

        val engCount = buildString {
            append("Today is $d ${if (d == 1) "day" else "days"}")
            if (weeks > 0) {
                append(", which ${if (weeks == 1 && rem == 0) "is" else "are"} $weeks ${if (weeks == 1) "week" else "weeks"}")
                if (rem > 0) append(" and $rem ${if (rem == 1) "day" else "days"}")
            }
            append(" $suffix.")
        }
        val hebCount = buildString {
            append("הַיּוֹם ")
            append(HebrewCalendarEngine.toHebrewNumeral(d))
            append(if (d == 1) " יוֹם " else " יָמִים ")
            if (weeks > 0) {
                append("שֶׁהֵם $weeks ")
                append(if (weeks == 1) "שָׁבוּעַ" else "שָׁבוּעוֹת")
                if (rem > 0) append(" וְ-$rem ${if (rem == 1) "יוֹם" else "יָמִים"}")
                append(" ")
            }
            append(hebrewSuffix)
        }
        return OmerDayInfo(d, weeks, rem, sefEng, sefHeb, reflection, engCount, hebCount)
    }

    // -------------------------------------------------------------------------
    // Chanukah Menorah Guide & Blessings
    // -------------------------------------------------------------------------

    val CHANUKAH_BLESSINGS = listOf(
        ChanukahBlessing(
            title = "1. Lighting the Chanukah Candles",
            hebrew = "בָּרוּךְ אַתָּה יְיָ אֱלֹהֵינוּ מֶלֶךְ הָעוֹלָם, אֲשֶׁר קִדְּשָׁנוּ בְּמִצְוֹתָיו וְצִוָּנוּ לְהַדְלִיק נֵר שֶׁל חֲנֻכָּה.",
            transliteration = "Baruch atah Adonai Eloheinu Melech ha'olam, asher kid'shanu b'mitzvotav v'tzivanu l'hadlik ner shel Chanukah.",
            english = "Blessed are You, Lord our God, King of the universe, Who sanctified us with His commandments and commanded us to kindle the Chanukah light."
        ),
        ChanukahBlessing(
            title = "2. Miracles of Old (She'asah Nissim)",
            hebrew = "בָּרוּךְ אַתָּה יְיָ אֱלֹהֵינוּ מֶלֶךְ הָעוֹלָם, שֶׁעָשָׂה נִסִּים לַאֲבוֹתֵינוּ בַּיָּמִים הָהֵם בַּזְּמַן הַזֶּה.",
            transliteration = "Baruch atah Adonai Eloheinu Melech ha'olam, she'asah nissim la'avoteinu bayamim hahem bazman hazeh.",
            english = "Blessed are You, Lord our God, King of the universe, Who performed miracles for our ancestors in those days at this season."
        ),
        ChanukahBlessing(
            title = "3. Shehecheyanu (First Night Only)",
            hebrew = "בָּרוּךְ אַתָּה יְיָ אֱלֹהֵינוּ מֶלֶךְ הָעוֹלָם, שֶׁהֶחֱיָנוּ וְקִיְּמָנוּ וְהִגִּיעָנוּ לַזְּמַן הַזֶּה.",
            transliteration = "Baruch atah Adonai Eloheinu Melech ha'olam, shehecheyanu v'kiy'manu v'higianu lazman hazeh.",
            english = "Blessed are You, Lord our God, King of the universe, Who has kept us alive, sustained us, and brought us to this season.",
            firstNightOnly = true
        )
    )
}
