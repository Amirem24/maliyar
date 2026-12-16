package com.maliyar.app

import com.maliyar.app.util.EpochRange
import com.maliyar.app.util.JDate
import com.maliyar.app.util.Jalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliTest {

    @Test
    fun knownGregorianToJalaliConversions() {
        assertEquals(JDate(1403, 1, 1), Jalali.fromGregorian(LocalDate.of(2024, 3, 20)))
        assertEquals(JDate(1402, 12, 29), Jalali.fromGregorian(LocalDate.of(2024, 3, 19)))
        assertEquals(JDate(1403, 12, 30), Jalali.fromGregorian(LocalDate.of(2025, 3, 20)))
        assertEquals(JDate(1404, 1, 1), Jalali.fromGregorian(LocalDate.of(2025, 3, 21)))
        assertEquals(JDate(1378, 10, 11), Jalali.fromGregorian(LocalDate.of(2000, 1, 1)))
        assertEquals(JDate(1348, 10, 11), Jalali.fromGregorian(LocalDate.of(1970, 1, 1)))
    }

    @Test
    fun knownJalaliToGregorianConversions() {
        assertEquals(LocalDate.of(2024, 3, 20), Jalali.toGregorian(1403, 1, 1))
        assertEquals(LocalDate.of(2024, 3, 19), Jalali.toGregorian(1402, 12, 29))
        assertEquals(LocalDate.of(2025, 3, 20), Jalali.toGregorian(1403, 12, 30))
        assertEquals(LocalDate.of(2025, 3, 21), Jalali.toGregorian(1404, 1, 1))
        assertEquals(LocalDate.of(2000, 1, 1), Jalali.toGregorian(1378, 10, 11))
    }

    @Test
    fun roundTripForEveryDay() {
        var date = LocalDate.of(1990, 1, 1)
        val end = LocalDate.of(2040, 12, 31)
        while (!date.isAfter(end)) {
            val j = Jalali.fromGregorian(date)
            val back = Jalali.toGregorian(j.year, j.month, j.day)
            assertEquals("Round trip failed for $date -> $j", date, back)
            date = date.plusDays(1)
        }
    }

    @Test
    fun leapYearsAndMonthLengths() {
        assertTrue(Jalali.isLeapYear(1403))
        assertFalse(Jalali.isLeapYear(1404))
        assertFalse(Jalali.isLeapYear(1402))
        assertTrue(Jalali.isLeapYear(1399))

        assertEquals(31, Jalali.monthLength(1404, 1))
        assertEquals(31, Jalali.monthLength(1404, 6))
        assertEquals(30, Jalali.monthLength(1404, 7))
        assertEquals(30, Jalali.monthLength(1404, 11))
        assertEquals(29, Jalali.monthLength(1404, 12))
        assertEquals(30, Jalali.monthLength(1403, 12))
    }

    @Test
    fun weekDayIndexStartsOnSaturday() {
        // 2024-03-20 was a Wednesday (چهارشنبه) -> index 4
        assertEquals(4, Jalali.weekDayIndex(LocalDate.of(2024, 3, 20)))
        // 2024-03-23 was a Saturday (شنبه) -> index 0
        assertEquals(0, Jalali.weekDayIndex(LocalDate.of(2024, 3, 23)))
    }

    @Test
    fun monthRangeCoversExactJalaliMonth() {
        val range = Jalali.monthRange(1403, 12)
        assertEquals(LocalDate.of(2025, 2, 19).toEpochDay(), range.start) // 1403-12-01
        assertEquals(LocalDate.of(2025, 3, 21).toEpochDay(), range.endExclusive) // 1404-01-01
        assertEquals(30L, range.endExclusive - range.start)

        assertTrue(LocalDate.of(2025, 3, 20).toEpochDay() in range) // 1403-12-30
        assertFalse(LocalDate.of(2025, 3, 21).toEpochDay() in range) // 1404-01-01
        assertFalse(LocalDate.of(2025, 2, 18).toEpochDay() in range)
    }

    @Test
    fun monthNavigationWrapsAroundYear() {
        assertEquals(1403 to 12, Jalali.previousMonth(1404, 1))
        assertEquals(1405 to 1, Jalali.nextMonth(1404, 12))
        assertEquals(1404 to 6, Jalali.nextMonth(1404, 5))
        assertEquals(1404 to 5, Jalali.previousMonth(1404, 6))
    }

    @Test
    fun formatting() {
        val d = LocalDate.of(2024, 3, 20)
        assertEquals("۱۴۰۳/۰۱/۰۱", Jalali.formatShort(d))
        assertEquals("۱ فروردین ۱۴۰۳", Jalali.formatLong(d))
        assertEquals("چهارشنبه ۱ فروردین ۱۴۰۳", Jalali.formatFull(d))
        assertEquals("فروردین ۱۴۰۳", Jalali.monthLabel(1403, 1))
        assertEquals("۱ فروردین", Jalali.formatDayMonth(d))
    }

    @Test
    fun dayTitleUsesTodayYesterdayAndYearSuffix() {
        val today = LocalDate.of(2026, 12, 16)
        assertEquals("امروز", Jalali.dayTitle(today.toEpochDay(), today))
        assertEquals("دیروز", Jalali.dayTitle(today.minusDays(1).toEpochDay(), today))

        val sameYear = Jalali.dayTitle(today.minusDays(10).toEpochDay(), today)
        assertFalse(sameYear.contains("۱۴۰۵"))

        val lastYear = Jalali.dayTitle(LocalDate.of(2026, 3, 20).toEpochDay(), today)
        assertTrue(lastYear.contains("۱۴۰۴"))
    }

    @Test
    fun epochRangeContainsRespectsBounds() {
        val range = EpochRange(10, 20)
        assertTrue(10L in range)
        assertTrue(19L in range)
        assertFalse(9L in range)
        assertFalse(20L in range)
    }

    @Test
    fun nextOccurrenceIsInclusiveAndRollsForward() {
        val date = Jalali.toGregorian(1405, 9, 25)
        assertEquals(date, Jalali.nextOccurrence(25, date))
        assertEquals(Jalali.toGregorian(1405, 9, 26), Jalali.nextOccurrence(26, date))
        assertEquals(Jalali.toGregorian(1405, 10, 1), Jalali.nextOccurrence(1, date))
        assertEquals(Jalali.toGregorian(1405, 10, 25), Jalali.nextOccurrence(25, date.plusDays(1)))

        // Day 1 after late Esfand rolls over to Farvardin 1 of the next year.
        val lateEsfand = Jalali.toGregorian(1405, 12, 20)
        assertEquals(Jalali.toGregorian(1406, 1, 1), Jalali.nextOccurrence(1, lateEsfand))
    }

    @Test
    fun nextOccurrenceClampsToShorterMonths() {
        // Month 7 (Mehr) has 30 days: day 31 is clamped to Mehr 30.
        val mehrEarly = Jalali.toGregorian(1404, 7, 5)
        assertEquals(Jalali.toGregorian(1404, 7, 30), Jalali.nextOccurrence(31, mehrEarly))
        // On Mehr 30 (the clamped day) the occurrence is still today; the day after moves to Aban 30.
        assertEquals(
            Jalali.toGregorian(1404, 7, 30),
            Jalali.nextOccurrence(31, Jalali.toGregorian(1404, 7, 30)),
        )
        assertEquals(
            Jalali.toGregorian(1404, 8, 30),
            Jalali.nextOccurrence(31, Jalali.toGregorian(1404, 7, 30).plusDays(1)),
        )

        // 1404 is not a leap year: Esfand has 29 days, so day 30 is clamped to Esfand 29.
        assertFalse(Jalali.isLeapYear(1404))
        assertEquals(
            Jalali.toGregorian(1404, 12, 29),
            Jalali.nextOccurrence(30, Jalali.toGregorian(1404, 12, 3)),
        )

        // 1403 is a leap year: Esfand 30 exists.
        assertTrue(Jalali.isLeapYear(1403))
        assertEquals(
            Jalali.toGregorian(1403, 12, 30),
            Jalali.nextOccurrence(30, Jalali.toGregorian(1403, 12, 3)),
        )
    }

    @Test
    fun nextMonthOccurrenceMovesToFollowingMonthAndClamps() {
        val shahrivar31 = Jalali.toGregorian(1404, 6, 31).toEpochDay()
        assertEquals(
            Jalali.toGregorian(1404, 7, 30).toEpochDay(),
            Jalali.nextMonthOccurrence(shahrivar31, 31),
        )
        assertEquals(
            Jalali.toGregorian(1404, 7, 20).toEpochDay(),
            Jalali.nextMonthOccurrence(shahrivar31, 20),
        )

        // Esfand 29 (non-leap 1404) -> Farvardin 31 of 1405 for day 31.
        val esfand29 = Jalali.toGregorian(1404, 12, 29).toEpochDay()
        assertEquals(
            Jalali.toGregorian(1405, 1, 31).toEpochDay(),
            Jalali.nextMonthOccurrence(esfand29, 31),
        )

        // Mehr 30 -> Aban has 30 days, so day 31 clamps to Aban 30.
        val mehr30 = Jalali.toGregorian(1405, 7, 30).toEpochDay()
        assertEquals(
            Jalali.toGregorian(1405, 8, 30).toEpochDay(),
            Jalali.nextMonthOccurrence(mehr30, 31),
        )
    }

    @Test
    fun formatRangeIsInclusiveAndNormalizesReversedBounds() {
        val start = Jalali.toGregorian(1403, 1, 1).toEpochDay()
        val end = Jalali.toGregorian(1403, 1, 31).toEpochDay()
        assertEquals("۱ فروردین ۱۴۰۳ تا ۳۱ فروردین ۱۴۰۳", Jalali.formatRange(start, end))
        assertEquals(Jalali.formatRange(start, end), Jalali.formatRange(end, start))
    }
}
