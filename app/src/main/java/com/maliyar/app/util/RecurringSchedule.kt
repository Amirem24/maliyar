package com.maliyar.app.util

/** Pure helpers for computing due occurrences of a monthly recurring rule. */
object RecurringSchedule {

    /** Safety cap for catching up many missed months at once. */
    const val MAX_CATCH_UP = 240

    /**
     * Returns every occurrence that is due on or before [todayEpochDay], starting at
     * [nextEpochDay], together with the next occurrence after the last generated one.
     * Occurrences follow Jalali months and clamp [dayOfMonth] to each month's length.
     */
    fun dueOccurrences(
        nextEpochDay: Long,
        dayOfMonth: Int,
        todayEpochDay: Long,
        limit: Int = MAX_CATCH_UP,
    ): Pair<List<Long>, Long> {
        val occurrences = ArrayList<Long>()
        var next = nextEpochDay
        while (next <= todayEpochDay && occurrences.size < limit) {
            occurrences.add(next)
            next = Jalali.nextMonthOccurrence(next, dayOfMonth)
        }
        return occurrences to next
    }
}
