package com.maliyar.app

import com.maliyar.app.util.Jalali
import com.maliyar.app.util.RecurringSchedule
import org.junit.Assert.assertEquals
import org.junit.Test

class RecurringScheduleTest {

    private fun day(jy: Int, jm: Int, jd: Int): Long =
        Jalali.toGregorian(jy, jm, jd).toEpochDay()

    @Test
    fun generatesOccurrenceOnOrBeforeTodayAndAdvances() {
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1405, 9, 25),
            dayOfMonth = 25,
            todayEpochDay = day(1405, 9, 25),
        )
        assertEquals(listOf(day(1405, 9, 25)), occurrences)
        assertEquals(day(1405, 10, 25), next)
    }

    @Test
    fun futureRuleGeneratesNothing() {
        val start = day(1405, 10, 25)
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = start,
            dayOfMonth = 25,
            todayEpochDay = day(1405, 9, 25),
        )
        assertEquals(emptyList<Long>(), occurrences)
        assertEquals(start, next)
    }

    @Test
    fun catchesUpMultipleMissedMonths() {
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1405, 6, 15),
            dayOfMonth = 15,
            todayEpochDay = day(1405, 9, 20),
        )
        assertEquals(
            listOf(day(1405, 6, 15), day(1405, 7, 15), day(1405, 8, 15), day(1405, 9, 15)),
            occurrences,
        )
        assertEquals(day(1405, 10, 15), next)
    }

    @Test
    fun clampsDay31AcrossShortMonthsAndNonLeapEsfand() {
        // 1404 is not a leap year (Esfand has 29 days); start in Shahrivar (31 days).
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1404, 6, 31),
            dayOfMonth = 31,
            todayEpochDay = day(1404, 12, 29),
        )
        assertEquals(
            listOf(
                day(1404, 6, 31),
                day(1404, 7, 30),
                day(1404, 8, 30),
                day(1404, 9, 30),
                day(1404, 10, 30),
                day(1404, 11, 30),
                day(1404, 12, 29),
            ),
            occurrences,
        )
        assertEquals(day(1405, 1, 31), next)
    }

    @Test
    fun clampsToLeapEsfandDay30() {
        // 1403 is leap: Esfand 30 exists.
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1404, 1, 1),
            dayOfMonth = 30,
            todayEpochDay = day(1404, 1, 5),
            limit = 1,
        )
        assertEquals(listOf(day(1404, 1, 1)), occurrences)
        assertEquals(day(1404, 2, 30), next)

        // Bahman 30 -> Esfand 30 exists in leap year 1403 (unlike non-leap 1404).
        val (leapOccurrences, leapNext) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1403, 11, 30),
            dayOfMonth = 30,
            todayEpochDay = day(1403, 12, 30),
        )
        assertEquals(listOf(day(1403, 11, 30), day(1403, 12, 30)), leapOccurrences)
        assertEquals(day(1404, 1, 30), leapNext)
    }

    @Test
    fun generatesSingleDueOccurrenceAndClampsNext() {
        val (occurrences, next) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1404, 6, 31),
            dayOfMonth = 31,
            todayEpochDay = day(1404, 7, 5),
        )
        assertEquals(listOf(day(1404, 6, 31)), occurrences)
        assertEquals(day(1404, 7, 30), next)
    }

    @Test
    fun respectsLimitAndSafetyCap() {
        val (limited, limitedNext) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1400, 1, 1),
            dayOfMonth = 1,
            todayEpochDay = day(1420, 1, 1),
            limit = 3,
        )
        assertEquals(listOf(day(1400, 1, 1), day(1400, 2, 1), day(1400, 3, 1)), limited)
        assertEquals(day(1400, 4, 1), limitedNext)

        assertEquals(240, RecurringSchedule.MAX_CATCH_UP)
        val (capped, cappedNext) = RecurringSchedule.dueOccurrences(
            nextEpochDay = day(1380, 1, 1),
            dayOfMonth = 1,
            todayEpochDay = day(1420, 1, 1),
        )
        assertEquals(RecurringSchedule.MAX_CATCH_UP, capped.size)
        assertEquals(day(1380, 1, 1), capped.first())
        assertEquals(day(1399, 12, 1), capped.last())
        assertEquals(day(1400, 1, 1), cappedNext)
    }
}
