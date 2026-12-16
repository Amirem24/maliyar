package com.maliyar.app.util

import java.time.LocalDate

/** A date in the Solar Hijri (Jalali) calendar. */
data class JDate(val year: Int, val month: Int, val day: Int)

/** A month in the Solar Hijri calendar (month is 1-based). */
data class JMonth(val year: Int, val month: Int) : Comparable<JMonth> {
    override fun compareTo(other: JMonth): Int =
        if (year != other.year) year.compareTo(other.year) else month.compareTo(other.month)

    fun previous(): JMonth {
        val (y, m) = Jalali.previousMonth(year, month)
        return JMonth(y, m)
    }

    fun next(): JMonth {
        val (y, m) = Jalali.nextMonth(year, month)
        return JMonth(y, m)
    }

    fun range(): EpochRange = Jalali.monthRange(year, month)

    fun label(): String = Jalali.monthLabel(year, month)
}

/** Inclusive start and exclusive end as epoch days. */
data class EpochRange(val start: Long, val endExclusive: Long) {
    operator fun contains(day: Long): Boolean = day >= start && day < endExclusive
}

/**
 * Solar Hijri (Jalali) calendar utilities.
 * The conversion algorithm is a Kotlin port of the well-known jalaali algorithm
 * (https://github.com/jalaali/jalaali-js, MIT license).
 */
object Jalali {

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178,
    )

    /** Julian Day Number of 1970-01-01. */
    private const val JDN_EPOCH_OFFSET = 2440588L

    val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )

    /** Index 0 is Saturday (first day of the week in Iran). */
    val weekDayNames = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

    val weekDayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    private data class JalCal(val leap: Int, val gy: Int, val march: Int)

    // Truncating division/remainder semantics are intentional (mirrors the reference algorithm).

    private fun jalCal(jy: Int, withoutLeap: Boolean): JalCal {
        require(jy in BREAKS.first() until BREAKS.last()) { "Invalid Jalali year: $jy" }
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0
        var i = 1
        while (i < BREAKS.size) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + ((jump % 33) / 4)
            jp = jm
            i++
        }
        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33 + 3) / 4)
        if (jump % 33 == 4 && jump - n == 4) leapJ += 1
        val gy = jy + 621
        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        var leap = 0
        if (!withoutLeap) {
            if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
            leap = ((n + 1) % 33 - 1) % 4
            if (leap == -1) leap = 4
        }
        return JalCal(leap, gy, march)
    }

    private fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Long {
        val a = (gm - 8) / 6
        val b = Math.floorMod(gm + 9, 12)
        var d = ((gy + a + 100100L) * 1461L) / 4L
        d += (153L * b + 2L) / 5L
        d += gd - 34840408L
        d -= (((gy + 100100L + a) / 100L) * 3L) / 4L
        d += 752L
        return d
    }

    private fun jdnToGregorian(jdn: Long): Triple<Int, Int, Int> {
        var j = 4L * jdn + 139361631L
        j += (((4L * jdn + 183187720L) / 146097L) * 3L) / 4L * 4L - 3908L
        val i = (Math.floorMod(j, 1461L) / 4L) * 5L + 308L
        val gd = (Math.floorMod(i, 153L) / 5L).toInt() + 1
        val gm = ((i / 153L) % 12L).toInt() + 1
        val gy = (j / 1461L).toInt() - 100100 + (8 - gm) / 6
        return Triple(gy, gm, gd)
    }

    private fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Long {
        val r = jalCal(jy, true)
        return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31L - (jm / 7L) * (jm - 7L) + jd - 1L
    }

    private fun jdnToJalali(jdn: Long): JDate {
        val (gy, _, _) = jdnToGregorian(jdn)
        var jy = gy - 621
        val r = jalCal(jy, false)
        val jdn1f = gregorianToJdn(gy, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + (k / 31).toInt()
                val jd = (k % 31).toInt() + 1
                return JDate(jy, jm, jd)
            }
            k -= 186
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        val jm = 7 + (k / 30).toInt()
        val jd = (k % 30).toInt() + 1
        return JDate(jy, jm, jd)
    }

    // ---- Public API ----

    fun fromGregorian(date: LocalDate): JDate = jdnToJalali(date.toEpochDay() + JDN_EPOCH_OFFSET)

    fun toGregorian(jy: Int, jm: Int, jd: Int): LocalDate =
        LocalDate.ofEpochDay(jalaliToJdn(jy, jm, jd) - JDN_EPOCH_OFFSET)

    fun isLeapYear(jy: Int): Boolean = jalCal(jy, false).leap == 0

    fun monthLength(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        isLeapYear(jy) -> 30
        else -> 29
    }

    /** 0 = Saturday ... 6 = Friday. */
    fun weekDayIndex(date: LocalDate): Int = (date.dayOfWeek.value + 1) % 7

    fun weekDayName(date: LocalDate): String = weekDayNames[weekDayIndex(date)]

    fun monthLabel(jy: Int, jm: Int): String = "${monthNames[jm - 1]} ${Fmt.fa(jy)}"

    /** e.g. ۱۴۰۵/۰۹/۲۵ */
    fun formatShort(date: LocalDate): String {
        val j = fromGregorian(date)
        return Fmt.fa("${j.year}/${j.month.toString().padStart(2, '0')}/${j.day.toString().padStart(2, '0')}")
    }

    /** e.g. ۲۵ آذر ۱۴۰۵ */
    fun formatLong(date: LocalDate): String {
        val j = fromGregorian(date)
        return "${Fmt.fa(j.day)} ${monthNames[j.month - 1]} ${Fmt.fa(j.year)}"
    }

    /** e.g. سه‌شنبه ۲۵ آذر ۱۴۰۵ */
    fun formatFull(date: LocalDate): String = "${weekDayName(date)} ${formatLong(date)}"

    /** e.g. ۲۵ آذر */
    fun formatDayMonth(date: LocalDate): String {
        val j = fromGregorian(date)
        return "${Fmt.fa(j.day)} ${monthNames[j.month - 1]}"
    }

    fun nextMonth(jy: Int, jm: Int): Pair<Int, Int> = if (jm == 12) jy + 1 to 1 else jy to jm + 1

    fun previousMonth(jy: Int, jm: Int): Pair<Int, Int> = if (jm == 1) jy - 1 to 12 else jy to jm - 1

    fun monthRange(jy: Int, jm: Int): EpochRange {
        val start = toGregorian(jy, jm, 1).toEpochDay()
        val (ny, nm) = nextMonth(jy, jm)
        val endExclusive = toGregorian(ny, nm, 1).toEpochDay()
        return EpochRange(start, endExclusive)
    }

    fun currentMonth(date: LocalDate = LocalDate.now()): JMonth {
        val j = fromGregorian(date)
        return JMonth(j.year, j.month)
    }

    fun monthOf(epochDay: Long): JMonth = currentMonth(LocalDate.ofEpochDay(epochDay))

    /**
     * First date on or after [onOrAfter] whose Jalali day-of-month equals [dayOfMonth]
     * (clamped to the last day of shorter months).
     */
    fun nextOccurrence(dayOfMonth: Int, onOrAfter: LocalDate): LocalDate {
        val day = dayOfMonth.coerceIn(1, 31)
        val j = fromGregorian(onOrAfter)
        val candidateDay = minOf(day, monthLength(j.year, j.month))
        val candidate = toGregorian(j.year, j.month, candidateDay)
        if (!candidate.isBefore(onOrAfter)) return candidate
        val (ny, nm) = nextMonth(j.year, j.month)
        return toGregorian(ny, nm, minOf(day, monthLength(ny, nm)))
    }

    /** The same recurring day in the Jalali month following [epochDay]. */
    fun nextMonthOccurrence(epochDay: Long, dayOfMonth: Int): Long {
        val day = dayOfMonth.coerceIn(1, 31)
        val j = fromGregorian(LocalDate.ofEpochDay(epochDay))
        val (ny, nm) = nextMonth(j.year, j.month)
        return toGregorian(ny, nm, minOf(day, monthLength(ny, nm))).toEpochDay()
    }

    /** e.g. ۱ آذر ۱۴۰۵ تا ۳۰ آذر ۱۴۰۵ */
    fun formatRange(startEpochDayInclusive: Long, endEpochDayInclusive: Long): String {
        val start = LocalDate.ofEpochDay(minOf(startEpochDayInclusive, endEpochDayInclusive))
        val end = LocalDate.ofEpochDay(maxOf(startEpochDayInclusive, endEpochDayInclusive))
        return "${formatLong(start)} تا ${formatLong(end)}"
    }

    /** Human friendly day title used as transaction list header. */
    fun dayTitle(epochDay: Long, today: LocalDate = LocalDate.now()): String {
        if (epochDay == today.toEpochDay()) return "امروز"
        if (epochDay == today.minusDays(1).toEpochDay()) return "دیروز"
        val date = LocalDate.ofEpochDay(epochDay)
        val jd = fromGregorian(date)
        val base = "${weekDayName(date)} ${Fmt.fa(jd.day)} ${monthNames[jd.month - 1]}"
        val todayYear = fromGregorian(today).year
        return if (jd.year == todayYear) base else "$base ${Fmt.fa(jd.year)}"
    }
}
