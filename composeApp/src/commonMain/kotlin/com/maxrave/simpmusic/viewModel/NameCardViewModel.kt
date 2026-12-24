package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.domain.extension.now
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.AnalyticsRepository
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.random.Random

/**
 * What the name card in Settings prints.
 *
 * @property listeningSince the day of the first play still in the history, or null when there is none.
 */
data class NameCardHolder(
    val name: String? = null,
    val thumbnailUrl: String? = null,
    val number: String = "",
    val listeningSince: LocalDate? = null,
)

/** What is under the card's silver strip. */
sealed interface NameCardRecap {
    val period: WrappedPeriod

    data class Ready(
        override val period: WrappedPeriod,
    ) : NameCardRecap

    data class NotEnough(
        override val period: WrappedPeriod,
        val activeDays: Int,
    ) : NameCardRecap

    /** Local tracking is off, so nothing is being counted. */
    data class NoTracking(
        override val period: WrappedPeriod,
    ) : NameCardRecap
}

class NameCardViewModel(
    private val dataStoreManager: DataStoreManager,
    private val analyticsRepository: AnalyticsRepository,
) : BaseViewModel() {
    val holder: StateFlow<NameCardHolder> =
        combine(
            // The keys Home reads its account from: sign-in, account switch and sign-out keep them.
            dataStoreManager.getString("AccountName"),
            dataStoreManager.getString("AccountThumbUrl"),
            dataStoreManager.getString(KEY_NUMBER),
            flow { emit(analyticsRepository.getFirstPlaybackTime()?.date) },
        ) { name, thumbnailUrl, number, since ->
            NameCardHolder(name?.takeIf { it.isNotBlank() }, thumbnailUrl, number.orEmpty(), since)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NameCardHolder())

    init {
        // Only a number on a card: drawn once per install, and never sent anywhere.
        viewModelScope.launch {
            if (dataStoreManager.getString(KEY_NUMBER).first().isNullOrBlank()) {
                dataStoreManager.putString(KEY_NUMBER, Random.nextLong(10_000_000_000L, 100_000_000_000L).toString())
            }
        }
    }

    /**
     * The recap waiting under the strip: the one the calendar asks for, or last month's when that one
     * (a year begun in December, say) has too little in it.
     */
    suspend fun recap(): NameCardRecap {
        val today = now().date
        val featured = WrappedPeriod.featured(today)
        if (dataStoreManager.localTrackingEnabled.first() != DataStoreManager.TRUE) return NameCardRecap.NoTracking(featured)
        var featuredDays = 0
        for (period in listOf(featured, WrappedPeriod.lastMonth(today)).distinct()) {
            val activeDays = analyticsRepository.getPeriodStats(period.start, period.end).activeDays
            if (activeDays >= period.requiredActiveDays) return NameCardRecap.Ready(period)
            if (period == featured) featuredDays = activeDays
        }
        return NameCardRecap.NotEnough(featured, featuredDays)
    }

    private companion object {
        const val KEY_NUMBER = "name_card_number"
    }
}
