package com.maxrave.simpmusic.viewModel

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/** The last millisecond of the day: timestamps are stored to the millisecond, so 23:59:59 would drop a play at 23:59:59.5. */
internal fun LocalDate.endOfDayInclusive(): LocalDateTime = atTime(23, 59, 59, 999_000_000)

/** One month or one year, the span the Stats page shows. [month] is 1 for a year. */
data class StatsPeriod(
    val kind: Kind,
    val year: Int,
    val month: Int = 1,
) {
    enum class Kind { MONTH, YEAR }

    val start: LocalDate get() = LocalDate(year, month, 1)

    val end: LocalDate
        get() = start.plus(DatePeriod(months = if (kind == Kind.MONTH) 1 else 12)).minus(DatePeriod(days = 1))

    operator fun contains(day: LocalDate): Boolean = day >= start && day <= end

    fun previous(): StatsPeriod = of(kind, start.minus(DatePeriod(days = 1)))

    /**
     * The days of the period before this one to compare with: all of it, or while this one is still
     * running only as many days as it has had, so half a month is not set against a whole one.
     */
    fun comparisonRange(today: LocalDate): Pair<LocalDate, LocalDate> {
        val before = previous()
        if (today !in this) return before.start to before.end
        val sameReach = before.start.plus(DatePeriod(days = start.daysUntil(today)))
        return before.start to minOf(sameReach, before.end)
    }

    companion object {
        fun of(
            kind: Kind,
            day: LocalDate,
        ): StatsPeriod = StatsPeriod(kind, day.year, if (kind == Kind.MONTH) day.month.number else 1)
    }
}

/** Every month or year from the one holding [first] to the one holding [today], oldest first. */
internal fun statsPeriods(
    kind: StatsPeriod.Kind,
    first: LocalDate,
    today: LocalDate,
): List<StatsPeriod> {
    val last = StatsPeriod.of(kind, today)
    var at = StatsPeriod.of(kind, minOf(first, today))
    return buildList {
        while (at != last) {
            add(at)
            at = StatsPeriod.of(kind, at.end.plus(DatePeriod(days = 1)))
        }
        add(last)
    }
}
