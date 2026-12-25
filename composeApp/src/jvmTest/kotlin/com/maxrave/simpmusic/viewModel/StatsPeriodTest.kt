package com.maxrave.simpmusic.viewModel

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class StatsPeriodTest {
    private fun month(
        year: Int,
        month: Int,
    ) = StatsPeriod(StatsPeriod.Kind.MONTH, year, month)

    @Test
    fun monthAndYearSpanTheirWholeDays() {
        assertEquals(LocalDate(2028, 2, 29), month(2028, 2).end)
        val year = StatsPeriod.of(StatsPeriod.Kind.YEAR, LocalDate(2026, 7, 4))
        assertEquals(LocalDate(2026, 1, 1), year.start)
        assertEquals(LocalDate(2026, 12, 31), year.end)
    }

    @Test
    fun previousCrossesTheYear() {
        assertEquals(month(2025, 12), month(2026, 1).previous())
    }

    @Test
    fun runningPeriodComparesAsManyDays() {
        val range = month(2026, 12).comparisonRange(today = LocalDate(2026, 12, 10))
        assertEquals(LocalDate(2026, 11, 1) to LocalDate(2026, 11, 10), range)
    }

    @Test
    fun finishedPeriodComparesWithAllOfTheOneBefore() {
        val range = month(2026, 11).comparisonRange(today = LocalDate(2026, 12, 10))
        assertEquals(LocalDate(2026, 10, 1) to LocalDate(2026, 10, 31), range)
    }

    @Test
    fun aShorterMonthBeforeIsNotOverrun() {
        val range = month(2026, 3).comparisonRange(today = LocalDate(2026, 3, 31))
        assertEquals(LocalDate(2026, 2, 1) to LocalDate(2026, 2, 28), range)
    }

    @Test
    fun rulerHoldsEveryMonthSinceTheFirstPlay() {
        val months = statsPeriods(StatsPeriod.Kind.MONTH, LocalDate(2025, 11, 20), LocalDate(2026, 2, 3))
        assertEquals(listOf(month(2025, 11), month(2025, 12), month(2026, 1), month(2026, 2)), months)
    }
}
