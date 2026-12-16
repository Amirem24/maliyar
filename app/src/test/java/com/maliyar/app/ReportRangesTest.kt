package com.maliyar.app

import com.maliyar.app.ui.reports.ReportDateRange
import com.maliyar.app.ui.reports.ReportPreset
import com.maliyar.app.ui.reports.ReportRanges
import com.maliyar.app.util.JMonth
import com.maliyar.app.util.Jalali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportRangesTest {

    // 25 Azar 1405
    private val today = Jalali.toGregorian(1405, 9, 25)
    private val current = Jalali.currentMonth(today)

    private fun monthRange(month: JMonth): ReportDateRange {
        val range = month.range()
        return ReportDateRange(range.start, range.endExclusive - 1)
    }

    @Test
    fun thisMonthCoversWholeCurrentMonth() {
        val expected = monthRange(current)
        assertEquals(expected, ReportRanges.preset(ReportPreset.THIS_MONTH, today))
        assertEquals(Jalali.toGregorian(1405, 9, 1).toEpochDay(), expected.startEpochDay)
        assertEquals(Jalali.toGregorian(1405, 9, 30).toEpochDay(), expected.endEpochDay)
    }

    @Test
    fun lastMonthCoversPreviousMonth() {
        assertEquals(monthRange(current.previous()), ReportRanges.preset(ReportPreset.LAST_MONTH, today))
        val range = ReportRanges.preset(ReportPreset.LAST_MONTH, today)
        assertEquals(Jalali.toGregorian(1405, 8, 1).toEpochDay(), range.startEpochDay)
        assertEquals(Jalali.toGregorian(1405, 8, 30).toEpochDay(), range.endEpochDay)
    }

    @Test
    fun lastThreeMonthsStartsTwoMonthsBackAndEndsToday() {
        val startMonth = current.previous().previous()
        val expected = ReportDateRange(startMonth.range().start, today.toEpochDay())
        assertEquals(expected, ReportRanges.preset(ReportPreset.LAST_3_MONTHS, today))
        assertEquals(Jalali.toGregorian(1405, 7, 1).toEpochDay(), expected.startEpochDay)
        assertEquals(today.toEpochDay(), expected.endEpochDay)
    }

    @Test
    fun lastSixMonthsStartsFiveMonthsBackAndEndsToday() {
        var startMonth = current
        repeat(5) { startMonth = startMonth.previous() }
        val expected = ReportDateRange(startMonth.range().start, today.toEpochDay())
        assertEquals(expected, ReportRanges.preset(ReportPreset.LAST_6_MONTHS, today))
        assertEquals(Jalali.toGregorian(1405, 4, 1).toEpochDay(), expected.startEpochDay)
        assertEquals(today.toEpochDay(), expected.endEpochDay)
    }

    @Test
    fun thisYearStartsFarvardinFirstAndEndsToday() {
        val j = Jalali.fromGregorian(today)
        val expected = ReportDateRange(
            Jalali.toGregorian(j.year, 1, 1).toEpochDay(),
            today.toEpochDay(),
        )
        assertEquals(expected, ReportRanges.preset(ReportPreset.THIS_YEAR, today))
        assertEquals(Jalali.toGregorian(1405, 1, 1).toEpochDay(), expected.startEpochDay)
        assertEquals(today.toEpochDay(), expected.endEpochDay)
    }

    @Test
    fun customPresetFallsBackToCurrentMonth() {
        assertEquals(
            ReportRanges.preset(ReportPreset.THIS_MONTH, today),
            ReportRanges.preset(ReportPreset.CUSTOM, today),
        )
    }

    @Test
    fun rangesAreInclusiveOrderedAndNonEmpty() {
        for (preset in ReportPreset.entries) {
            val range = ReportRanges.preset(preset, today)
            assertTrue("$preset start must be <= end", range.startEpochDay <= range.endEpochDay)
        }
        val year = ReportRanges.preset(ReportPreset.THIS_YEAR, today)
        val six = ReportRanges.preset(ReportPreset.LAST_6_MONTHS, today)
        val three = ReportRanges.preset(ReportPreset.LAST_3_MONTHS, today)
        val last = ReportRanges.preset(ReportPreset.LAST_MONTH, today)
        val thisMonth = ReportRanges.preset(ReportPreset.THIS_MONTH, today)
        assertTrue(year.startEpochDay <= six.startEpochDay)
        assertTrue(six.startEpochDay <= three.startEpochDay)
        assertTrue(three.startEpochDay <= last.startEpochDay)
        assertTrue(last.startEpochDay < thisMonth.startEpochDay)
    }

    @Test
    fun rangesAcrossYearBoundary() {
        // 10 Farvardin 1405: last month is Esfand 1404 (29 days, non-leap).
        val farvardin = Jalali.toGregorian(1405, 1, 10)
        val last = ReportRanges.preset(ReportPreset.LAST_MONTH, farvardin)
        assertEquals(Jalali.toGregorian(1404, 12, 1).toEpochDay(), last.startEpochDay)
        assertEquals(Jalali.toGregorian(1404, 12, 29).toEpochDay(), last.endEpochDay)

        // 2 Ordibehesht 1405: last 3 months start in Esfand 1404, last 6 in Azar 1404.
        val ordibehesht = Jalali.toGregorian(1405, 2, 2)
        val three = ReportRanges.preset(ReportPreset.LAST_3_MONTHS, ordibehesht)
        assertEquals(Jalali.toGregorian(1404, 12, 1).toEpochDay(), three.startEpochDay)
        assertEquals(ordibehesht.toEpochDay(), three.endEpochDay)

        val six = ReportRanges.preset(ReportPreset.LAST_6_MONTHS, ordibehesht)
        assertEquals(Jalali.toGregorian(1404, 9, 1).toEpochDay(), six.startEpochDay)
        assertEquals(ordibehesht.toEpochDay(), six.endEpochDay)

        val year = ReportRanges.preset(ReportPreset.THIS_YEAR, ordibehesht)
        assertEquals(Jalali.toGregorian(1405, 1, 1).toEpochDay(), year.startEpochDay)
        assertEquals(ordibehesht.toEpochDay(), year.endEpochDay)
    }
}
