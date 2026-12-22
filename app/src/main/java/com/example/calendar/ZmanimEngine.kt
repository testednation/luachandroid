package com.example.calendar

import com.example.data.ZmanimOpinion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pure Kotlin NOAA Astronomical Solar Calculator for Halachic Zmanim.
 * Supports GRA & Magen Avraham opinions, elevation horizon dip adjustment,
 * and great-circle bearing & distance to the Western Wall in Jerusalem.
 */
object ZmanimEngine {

    const val KOTEL_LAT = 31.7767
    const val KOTEL_LON = 35.2345

    val WORLD_CITIES = listOf(
        CityLocation("Jerusalem", "Israel", 31.7683, 35.2137, "Asia/Jerusalem", true),
        CityLocation("Tel Aviv", "Israel", 32.0853, 34.7818, "Asia/Jerusalem", true),
        CityLocation("New York", "USA", 40.7128, -74.0060, "America/New_York", false),
        CityLocation("Los Angeles", "USA", 34.0522, -118.2437, "America/Los_Angeles", false),
        CityLocation("Miami", "USA", 25.7617, -80.1918, "America/New_York", false),
        CityLocation("Chicago", "USA", 41.8781, -87.6298, "America/Chicago", false),
        CityLocation("Boston", "USA", 42.3601, -71.0589, "America/New_York", false),
        CityLocation("San Francisco", "USA", 37.7749, -122.4194, "America/Los_Angeles", false),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832, "America/Toronto", false),
        CityLocation("Montreal", "Canada", 45.5017, -73.5673, "America/Toronto", false),
        CityLocation("London", "UK", 51.5072, -0.1276, "Europe/London", false),
        CityLocation("Paris", "France", 48.8566, 2.3522, "Europe/Paris", false),
        CityLocation("Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin", false),
        CityLocation("Amsterdam", "Netherlands", 52.3676, 4.9041, "Europe/Amsterdam", false),
        CityLocation("Antwerp", "Belgium", 51.2194, 4.4025, "Europe/Brussels", false),
        CityLocation("Buenos Aires", "Argentina", -34.6037, -58.3816, "America/Argentina/Buenos_Aires", false),
        CityLocation("São Paulo", "Brazil", -23.5505, -46.6333, "America/Sao_Paulo", false),
        CityLocation("Melbourne", "Australia", -37.8136, 144.9631, "Australia/Melbourne", false),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney", false),
        CityLocation("Johannesburg", "South Africa", -26.2041, 28.0473, "Africa/Johannesburg", false)
    )

    fun calculateDailyZmanim(
        date: GregorianDate,
        location: CityLocation,
        candleLightingMinutesBeforeSunset: Int = 18,
        havdalahOpinion: HavdalahOpinion = HavdalahOpinion.STARS_8_5_DEG,
        zmanimOpinion: ZmanimOpinion = ZmanimOpinion.GRA,
        elevationMeters: Int = 0
    ): DailyZmanim {
        val tz = TimeZone.getTimeZone(location.timeZoneId)
        val dayStartMillis = date.toEpochMillisStartOfDay(tz)
        val utcOffsetHours = tz.getOffset(dayStartMillis + 12L * 3600L * 1000L) / 3600000.0

        val jd = julianDay(date.year, date.month, date.day)
        val solar = solarParameters(jd)

        // Solar Noon in local minutes from midnight
        val solarNoonMin = 720.0 - 4.0 * location.longitude - solar.eqTime + utcOffsetHours * 60.0

        fun eventMillis(zenithDeg: Double, isMorning: Boolean): Long? {
            val ha = hourAngleDegrees(location.latitude, solar.declinationDeg, zenithDeg) ?: return null
            val minutes = if (isMorning) solarNoonMin - ha * 4.0 else solarNoonMin + ha * 4.0
            return dayStartMillis + (minutes * 60_000.0).toLong()
        }

        // Elevation horizon dip adjustment (~0.0347° * sqrt(elevation in meters))
        val elevationDipDeg = if (elevationMeters > 0) 0.0347 * sqrt(elevationMeters.toDouble()) else 0.0
        val horizonZenith = 90.833 + elevationDipDeg

        val alot161 = eventMillis(90.0 + 16.1, true)
        val misheyakir115 = eventMillis(90.0 + 11.5, true)
        val sunrise = eventMillis(horizonZenith, true)
        val sunset = eventMillis(horizonZenith, false)
        val tzeit85 = eventMillis(90.0 + 8.5, false)
        val chatzot = dayStartMillis + (solarNoonMin * 60_000.0).toLong()

        val shaahZmanitGra = if (sunrise != null && sunset != null) (sunset - sunrise) / 12.0 else null
        val sofShemaGra = if (sunrise != null && shaahZmanitGra != null) sunrise + (shaahZmanitGra * 3.0).toLong() else null
        val sofTefilahGra = if (sunrise != null && shaahZmanitGra != null) sunrise + (shaahZmanitGra * 4.0).toLong() else null
        val minchaGedola = if (sunrise != null && shaahZmanitGra != null) sunrise + (shaahZmanitGra * 6.5).toLong() else null
        val minchaKetana = if (sunrise != null && shaahZmanitGra != null) sunrise + (shaahZmanitGra * 9.5).toLong() else null
        val plagHaMincha = if (sunrise != null && shaahZmanitGra != null) sunrise + (shaahZmanitGra * 10.75).toLong() else null

        // Magen Avraham (72 min before sunrise to 72 min after sunset)
        val mgaStart = sunrise?.minus(72L * 60_000L)
        val mgaEnd = sunset?.plus(72L * 60_000L)
        val shaahMga = if (mgaStart != null && mgaEnd != null) (mgaEnd - mgaStart) / 12.0 else null
        val sofShemaMga = if (mgaStart != null && shaahMga != null) mgaStart + (shaahMga * 3.0).toLong() else null
        val sofTefilahMga = if (mgaStart != null && shaahMga != null) mgaStart + (shaahMga * 4.0).toLong() else null

        val candleLighting = sunset?.minus(candleLightingMinutesBeforeSunset.toLong() * 60_000L)
        val havdalah = when (havdalahOpinion) {
            HavdalahOpinion.STARS_8_5_DEG -> tzeit85 ?: sunset?.plus(42L * 60_000L)
            HavdalahOpinion.FIFTY_MIN -> sunset?.plus(50L * 60_000L)
            HavdalahOpinion.RABBEINU_TAM -> sunset?.plus(72L * 60_000L)
        }

        val isMgaPrimary = zmanimOpinion == ZmanimOpinion.MGA
        val elevNote = if (elevationMeters > 0) " (${elevationMeters}m elev.)" else ""

        val items = listOf(
            ZmanItem("alot", "Alot HaShachar", "עלות השחר", "Dawn (16.1° below horizon)", alot161, ZmanGroup.MORNING),
            ZmanItem("misheyakir", "Misheyakir", "משיכיר", "Earliest Tallit & Tefillin (11.5°)", misheyakir115, ZmanGroup.MORNING),
            ZmanItem("sunrise", "Netz HaChama", "הנץ החמה", "Sunrise$elevNote", sunrise, ZmanGroup.MORNING, isHighlighted = true),
            ZmanItem("shema_mga", "Sof Zman Shema (MGA)", "סוף זמן ק״ש (מג״א)", "Latest Shema — Magen Avraham", sofShemaMga, ZmanGroup.MORNING, isHighlighted = isMgaPrimary),
            ZmanItem("shema_gra", "Sof Zman Shema (GRA)", "סוף זמן ק״ש (גר״א)", "Latest Shema — Vilna Gaon", sofShemaGra, ZmanGroup.MORNING, isHighlighted = !isMgaPrimary),
            ZmanItem("tefilah_mga", "Sof Zman Tefilah (MGA)", "סוף זמן תפילה (מג״א)", "Latest Shacharit — Magen Avraham", sofTefilahMga, ZmanGroup.MORNING, isHighlighted = isMgaPrimary),
            ZmanItem("tefilah_gra", "Sof Zman Tefilah (GRA)", "סוף זמן תפילה (גר״א)", "Latest Shacharit — Vilna Gaon", sofTefilahGra, ZmanGroup.MORNING, isHighlighted = !isMgaPrimary),
            ZmanItem("chatzot", "Chatzot HaYom", "חצות היום", "Halachic solar midday", chatzot, ZmanGroup.MIDDAY),
            ZmanItem("mincha_gedola", "Mincha Gedola", "מנחה גדולה", "Earliest afternoon prayer", minchaGedola, ZmanGroup.MIDDAY),
            ZmanItem("mincha_ketana", "Mincha Ketana", "מנחה קטנה", "Preferred earliest Mincha", minchaKetana, ZmanGroup.MIDDAY),
            ZmanItem("plag", "Plag HaMincha", "פלג המנחה", "1.25 halachic hours before sunset", plagHaMincha, ZmanGroup.MIDDAY),
            ZmanItem("candles", "Candle Lighting", "הדלקת נרות", "$candleLightingMinutesBeforeSunset min before sunset", candleLighting, ZmanGroup.EVENING, isHighlighted = true),
            ZmanItem("sunset", "Shkiah", "שקיעה", "Sunset$elevNote", sunset, ZmanGroup.EVENING, isHighlighted = true),
            ZmanItem("tzeit", "Tzeit HaKochavim", "צאת הכוכבים", "Nightfall — 3 medium stars (8.5°)", tzeit85, ZmanGroup.EVENING),
            ZmanItem("havdalah", "Shabbat / Chag Ends", "צאת שבת", havdalahOpinion.label, havdalah, ZmanGroup.EVENING, isHighlighted = true)
        )

        return DailyZmanim(
            date = date,
            location = location,
            sunriseMillis = sunrise,
            sunsetMillis = sunset,
            candleLightingMillis = candleLighting,
            havdalahMillis = havdalah,
            items = items
        )
    }

    fun getUpcomingShabbat(
        fromDate: GregorianDate,
        location: CityLocation,
        candleLightingOffset: Int,
        havdalahOpinion: HavdalahOpinion,
        elevationMeters: Int = 0
    ): ShabbatTimes {
        val daysToShabbat = (6 - fromDate.dayOfWeek) % 7
        val shabbatDate = fromDate.plusDays(daysToShabbat.toLong())
        val fridayDate = shabbatDate.minusDays(1)
        val fridayZmanim = calculateDailyZmanim(
            fridayDate, location, candleLightingOffset, havdalahOpinion, elevationMeters = elevationMeters
        )
        val shabbatZmanim = calculateDailyZmanim(
            shabbatDate, location, candleLightingOffset, havdalahOpinion, elevationMeters = elevationMeters
        )
        val parasha = TorahAndDafEngine.getParashaForWeek(shabbatDate, location.isIsrael)
        val specialShabbat = HebrewCalendarEngine.getHolidaysForDate(shabbatDate, location.isIsrael)
            .firstOrNull { it.category == HolidayCategory.SPECIAL_SHABBAT }?.name

        return ShabbatTimes(
            fridayDate = fridayDate,
            shabbatDate = shabbatDate,
            parasha = parasha,
            candleLightingMillis = fridayZmanim.candleLightingMillis,
            havdalahMillis = shabbatZmanim.havdalahMillis,
            specialShabbatName = specialShabbat
        )
    }

    /**
     * Great-circle initial bearing in degrees [0..360) from (lat, lon) to the Western Wall in Jerusalem.
     */
    fun bearingToJerusalem(latDeg: Double, lonDeg: Double): Double {
        val lat1 = Math.toRadians(latDeg)
        val lat2 = Math.toRadians(KOTEL_LAT)
        val dLon = Math.toRadians(KOTEL_LON - lonDeg)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val brng = Math.toDegrees(atan2(y, x))
        return (brng + 360.0) % 360.0
    }

    /**
     * Haversine distance in kilometers from (lat, lon) to the Western Wall in Jerusalem.
     */
    fun distanceToJerusalemKm(latDeg: Double, lonDeg: Double): Int {
        val r = 6371.0
        val dLat = Math.toRadians(KOTEL_LAT - latDeg)
        val dLon = Math.toRadians(KOTEL_LON - lonDeg)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(latDeg)) * cos(Math.toRadians(KOTEL_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (r * c).toInt()
    }

    fun formatTime(timeMillis: Long?, timeZoneId: String): String {
        if (timeMillis == null) return "—"
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(timeMillis))
    }

    fun formatTime24(timeMillis: Long?, timeZoneId: String): String {
        if (timeMillis == null) return "—"
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date(timeMillis))
    }

    fun formatCurrentLocalTime(timeZoneId: String): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone(timeZoneId)
        return sdf.format(Date())
    }

    // -------------------------------------------------------------------------
    // NOAA Solar Equations
    // -------------------------------------------------------------------------

    private data class SolarParams(val eqTime: Double, val declinationDeg: Double)

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + a / 4
        return kotlin.math.floor(365.25 * (y + 4716)) +
            kotlin.math.floor(30.6001 * (m + 1)) +
            day + b - 1524.5
    }

    private fun solarParameters(jd: Double): SolarParams {
        val t = (jd - 2451545.0) / 36525.0
        val l0 = (280.46646 + t * (36000.76983 + 0.0003032 * t)) % 360.0
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val mRad = Math.toRadians(m)
        val c = sin(mRad) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * mRad) * (0.019993 - 0.000101 * t) +
            sin(3 * mRad) * 0.000289
        val trueLong = l0 + c
        val omega = 125.04 - 1934.136 * t
        val lambda = trueLong - 0.00569 - 0.00478 * sin(Math.toRadians(omega))
        val obliq0 = 23.0 + (26.0 + (21.448 - t * (46.8150 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliq = obliq0 + 0.00256 * cos(Math.toRadians(omega))

        val sinDecl = sin(Math.toRadians(obliq)) * sin(Math.toRadians(lambda))
        val declDeg = Math.toDegrees(asin(sinDecl.coerceIn(-1.0, 1.0)))

        val y = tan(Math.toRadians(obliq / 2.0)).let { it * it }
        val l0Rad = Math.toRadians(l0)
        val eqTime = 4.0 * Math.toDegrees(
            y * sin(2 * l0Rad) -
                2 * e * sin(mRad) +
                4 * e * y * sin(mRad) * cos(2 * l0Rad) -
                0.5 * y * y * sin(4 * l0Rad) -
                1.25 * e * e * sin(2 * mRad)
        )
        return SolarParams(eqTime, declDeg)
    }

    private fun hourAngleDegrees(latDeg: Double, declDeg: Double, zenithDeg: Double): Double? {
        val latRad = Math.toRadians(latDeg)
        val declRad = Math.toRadians(declDeg)
        val zenRad = Math.toRadians(zenithDeg)
        val cosH = (cos(zenRad) / (cos(latRad) * cos(declRad))) - tan(latRad) * tan(declRad)
        if (cosH < -1.0 || cosH > 1.0) return null
        return Math.toDegrees(acos(cosH))
    }
}
