package com.maxrave.simpmusic.viewModel

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class WrappedPeriodTest {
    @Test
    fun theNameCardOpensLastMonthUntilTheYearIsNearlyOver() {
        assertEquals(WrappedPeriod(2026, Month.OCTOBER), WrappedPeriod.featured(LocalDate(2026, 11, 30)))
        assertEquals(WrappedPeriod(2026), WrappedPeriod.featured(LocalDate(2026, 12, 1)))
        // January still belongs to the year that has just ended, which is the whole one.
        assertEquals(WrappedPeriod(2026), WrappedPeriod.featured(LocalDate(2027, 1, 31)))
        assertEquals(WrappedPeriod(2027, Month.JANUARY), WrappedPeriod.featured(LocalDate(2027, 2, 1)))
    }

    @Test
    fun aMonthCoversItselfAndNoMore() {
        val february = WrappedPeriod(2028, Month.FEBRUARY)
        assertEquals(29, february.days)
        assertEquals(LocalDate(2028, 2, 1), february.firstDay)
        assertEquals(LocalDate(2028, 2, 29), february.lastDay)
        assertEquals(LocalDate(2026, 12, 31), WrappedPeriod(2026, Month.DECEMBER).lastDay)
    }

    @Test
    fun aYearCoversItselfAndNoMore() {
        assertEquals(365, WrappedPeriod(2026).days)
        assertEquals(366, WrappedPeriod(2028).days)
        assertEquals(LocalDate(2026, 12, 31), WrappedPeriod(2026).lastDay)
    }

    @Test
    fun eachPeriodIsComparedWithTheOneBefore() {
        assertEquals(WrappedPeriod(2025), WrappedPeriod(2026).previous)
        assertEquals(WrappedPeriod(2025, Month.DECEMBER), WrappedPeriod(2026, Month.JANUARY).previous)
    }
}
