package com.maxrave.simpmusic.ui.navigation.destination.home

import com.maxrave.simpmusic.viewModel.WrappedPeriod
import kotlinx.datetime.Month
import kotlinx.datetime.number
import kotlinx.serialization.Serializable

/**
 * The Wrapped reel for a year, or for one [month] of it (1..12, 0 for the whole year). The caller
 * says which, because the name card in Settings opens a month where the entry cards open the year.
 */
@Serializable
data class WrappedDestination(
    val year: Int,
    val month: Int = 0,
) {
    constructor(period: WrappedPeriod) : this(period.year, period.month?.number ?: 0)

    val period: WrappedPeriod get() = WrappedPeriod(year, month.takeIf { it in 1..12 }?.let { Month(it) })
}
