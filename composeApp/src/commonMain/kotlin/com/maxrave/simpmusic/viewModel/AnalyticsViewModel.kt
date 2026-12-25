package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.ArtistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.entities.analytics.PlaybackEventEntity
import com.maxrave.domain.data.entities.analytics.query.TopPlayedAlbum
import com.maxrave.domain.data.entities.analytics.query.TopPlayedArtist
import com.maxrave.domain.data.entities.analytics.query.TopPlayedTracks
import com.maxrave.domain.data.model.analytics.AnalyticsPeriodStats
import com.maxrave.domain.data.model.analytics.ListeningYear
import com.maxrave.domain.data.model.analytics.GenreStats
import com.maxrave.domain.extension.now
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.AnalyticsRepository
import com.maxrave.domain.repository.ArtistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.utils.LocalResource
import com.maxrave.domain.utils.Resource
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime

class AnalyticsViewModel(
    private val analyticsRepository: AnalyticsRepository,
    private val songRepository: SongRepository,
    private val artistRepository: ArtistRepository,
    private val albumRepository: AlbumRepository,
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    private val _analyticsUIState: MutableStateFlow<AnalyticsUiState> =
        MutableStateFlow(AnalyticsUiState())
    val analyticsUIState: StateFlow<AnalyticsUiState> get() = _analyticsUIState.asStateFlow()

    /**
     * The signed-in YouTube account's name, printed on the listening receipt; null when signed out.
     * The same key Home reads its account name from — sign-in, account switch and sign-out keep it.
     */
    val accountName: StateFlow<String?> =
        dataStoreManager
            .getString("AccountName")
            .map { name -> name?.takeIf { it.isNotBlank() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // One job per top list, cancelled before its replacement starts. Each loader collects a flow
    // inside its own launch, and nothing used to stop the previous one: step back two periods
    // quickly and the first load could land after the second and overwrite it, putting the wrong
    // period's list on screen. Replacing the job makes the latest request the only one that writes.
    private var topTracksJob: Job? = null
    private var topArtistsJob: Job? = null
    private var topAlbumsJob: Job? = null
    private var listeningYearJob: Job? = null
    private var periodStatsJob: Job? = null

    // Set by [showRange]. A view model opened for one fixed range must not have its lists replaced
    // by the navigator's own "latest period" load, which [init] starts asynchronously and which can
    // therefore arrive after the range was set.
    private var rangePinned = false

    init {
        getRecentlyRecord()
        viewModelScope.launch {
            val saved = dataStoreManager.getString(ANALYTICS_PERIOD_KIND_KEY).firstOrNull()
            val kind = StatsPeriod.Kind.entries.firstOrNull { it.name == saved } ?: StatsPeriod.Kind.MONTH
            val today = now().date
            val first = analyticsRepository.getFirstPlaybackTime()?.date ?: today
            _analyticsUIState.update { it.copy(period = StatsPeriod.of(kind, today), firstPlay = first) }
            loadPeriod()
        }
    }

    companion object {
        private const val ANALYTICS_PERIOD_KIND_KEY = "analytics_period_kind"
        private const val GENRE_REFRESH_EVERY = 5
    }

    private fun loadPeriod() {
        val period = _analyticsUIState.value.period ?: return
        // The running month or year stops at today.
        val last = minOf(period.end, now().date)
        val start = period.start.atTime(0, 0)
        val end = last.endOfDayInclusive()
        // Pinned means the span was chosen by whoever opened this screen; the ruler's own period
        // must not replace it, neither the lists nor the dates that describe them.
        if (!rangePinned) {
            _analyticsUIState.update { it.copy(periodStart = period.start, periodEnd = last) }
            getTopTracks(start, end)
            getTopArtists(start, end)
            getTopAlbums(start, end)
        }
        getPeriodStats(period)
        getListeningYear(period.year)
    }

    /** The month or year the ruler has landed on. */
    fun selectPeriod(period: StatsPeriod) {
        if (period == _analyticsUIState.value.period) return
        _analyticsUIState.update { it.copy(period = period) }
        loadPeriod()
    }

    /** Switches the ruler between months and years, staying in the year on screen. */
    fun setPeriodKind(kind: StatsPeriod.Kind) {
        val state = _analyticsUIState.value
        val period = state.period ?: return
        if (period.kind == kind) return
        val today = now().date
        // A year opens on its latest month that has been: this one, or December for an earlier year.
        val day = minOf(if (kind == StatsPeriod.Kind.MONTH) period.end else period.start, today)
        selectPeriod(StatsPeriod.of(kind, day))
        viewModelScope.launch {
            dataStoreManager.putString(ANALYTICS_PERIOD_KIND_KEY, kind.name)
        }
    }

    /** Loaded once per year: stepping between weeks of the same year keeps the calendar as it is. */
    private fun getListeningYear(year: Int) {
        if (_analyticsUIState.value.listeningYear.data?.year == year) return
        listeningYearJob?.cancel()
        listeningYearJob =
            viewModelScope.launch {
                val loaded = analyticsRepository.getListeningYear(year)
                _analyticsUIState.update { it.copy(listeningYear = LocalResource.Success(loaded)) }
            }
    }

    /**
     * This period and the one before it, fetched as a matched pair, then the songs the repeat and
     * new-finds cards name. The previous one is left out when empty: comparing with nothing says
     * nothing.
     */
    private fun getPeriodStats(period: StatsPeriod) {
        periodStatsJob?.cancel()
        periodStatsJob = viewModelScope.launch {
            _analyticsUIState.update { it.copy(stats = LocalResource.Loading()) }
            val today = now().date
            val (beforeStart, beforeEnd) = period.comparisonRange(today)
            val current = analyticsRepository.getPeriodStats(period.start.atTime(0, 0), minOf(period.end, today).endOfDayInclusive())
            val previous = analyticsRepository.getPeriodStats(beforeStart.atTime(0, 0), beforeEnd.endOfDayInclusive())
            val songs =
                (listOfNotNull(current.repeatDay?.videoId) + current.newTracks.map { it.videoId })
                    .distinct()
                    .mapNotNull { songRepository.getSongById(it).lastOrNull() }
                    .associateBy { it.videoId }
            _analyticsUIState.update {
                it.copy(
                    stats = LocalResource.Success(current),
                    previousStats = previous.takeIf { p -> !p.isEmpty },
                    previousIsPartial = today in period,
                    periodSongs = songs,
                )
            }
        }
    }

    /**
     * Shows the top lists for one fixed span, for a screen opened on a period the user picked
     * elsewhere — the Analytics screen hands its visible period to the playlist it opens.
     *
     * Days are inclusive at both ends, the same rule [rangeFor] uses, so a play at 23:59 on the last
     * day is counted in this span and not dropped.
     */
    fun showRange(
        start: LocalDate,
        end: LocalDate,
        wholeLastSecond: Boolean = false,
    ) {
        rangePinned = true
        _analyticsUIState.update { it.copy(periodStart = start, periodEnd = end) }
        val startTime = start.atTime(0, 0)
        // A list opened from a custom range counts to the last millisecond of its day, as Analytics
        // does for that range; the presets keep their 23:59:59.
        val endTime = if (wholeLastSecond) end.endOfDayInclusive() else end.atTime(23, 59, 59)
        getTopTracks(startTime, endTime)
        getTopArtists(startTime, endTime)
        getTopAlbums(startTime, endTime)
    }

    private fun getTopTracks(
        start: LocalDateTime,
        end: LocalDateTime,
    ) {
        topTracksJob?.cancel()
        topTracksJob = viewModelScope.launch {
            _analyticsUIState.update { it.copy(topTracks = LocalResource.Loading()) }
            analyticsRepository
                .queryTopPlayedSongsInRange(startTimestamp = start, endTimestamp = end)
                .collect { topPlayedTracks ->
                    topPlayedTracks
                        .mapNotNull {
                            val song = songRepository.getSongById(it.videoId).lastOrNull() ?: return@mapNotNull null
                            it to song
                        }.let { pairs ->
                            _analyticsUIState.update { it.copy(topTracks = LocalResource.Success(pairs)) }
                        }
                }
        }
    }

    private fun getTopArtists(
        start: LocalDateTime,
        end: LocalDateTime,
    ) {
        topArtistsJob?.cancel()
        topArtistsJob = viewModelScope.launch {
            _analyticsUIState.update { it.copy(topArtists = LocalResource.Loading()) }
            analyticsRepository
                .queryTopArtistsInRange(startTimestamp = start, endTimestamp = end)
                .collect { topPlayedArtists ->
                    topPlayedArtists
                        .mapNotNull { topPlayedArtist ->
                            val artist =
                                artistRepository.getArtistById(topPlayedArtist.channelId).lastOrNull()
                                    ?: getArtistFromYouTube(topPlayedArtist.channelId)
                                    ?: return@mapNotNull null
                            topPlayedArtist to artist
                        }.let { pairs ->
                            _analyticsUIState.update { it.copy(topArtists = LocalResource.Success(pairs)) }
                        }
                }
        }
    }

    private suspend fun getArtistFromYouTube(channelId: String): ArtistEntity? =
        artistRepository
            .getArtistData(channelId)
            .lastOrNull()
            ?.takeIf {
                it is Resource.Success && it.data != null
            }.let { it?.data }
            ?.let {
                val entity =
                    ArtistEntity(
                        channelId = channelId,
                        name = it.name,
                        thumbnails = it.thumbnails?.lastOrNull()?.url,
                        followed = false,
                        followedAt = null,
                        inLibrary = now(),
                    )
                artistRepository.insertArtist(entity)
                entity
            }

    private fun getTopAlbums(
        start: LocalDateTime,
        end: LocalDateTime,
    ) {
        topAlbumsJob?.cancel()
        topAlbumsJob = viewModelScope.launch {
            _analyticsUIState.update { it.copy(topAlbums = LocalResource.Loading()) }
            analyticsRepository
                .queryTopAlbumsInRange(startTimestamp = start, endTimestamp = end)
                .collect { topPlayedAlbums ->
                    topPlayedAlbums
                        .mapNotNull {
                            val album = albumRepository.getAlbum(it.albumBrowseId).lastOrNull() ?: return@mapNotNull null
                            it to album
                        }.let { pairs ->
                            _analyticsUIState.update { it.copy(topAlbums = LocalResource.Success(pairs)) }
                        }
                }
        }
    }

    private fun getRecentlyRecord() {
        viewModelScope.launch {
            analyticsRepository
                .getPlaybackEventsByOffset(
                    offset = 0,
                    limit = 5,
                ).collect { events ->
                    events
                        .mapNotNull { event ->
                            val song = songRepository.getSongById(event.videoId).lastOrNull() ?: return@mapNotNull null
                            event to song
                        }.let {
                            if (it.isNotEmpty()) {
                                _analyticsUIState.update { state ->
                                    state.copy(
                                        recentlyRecord = LocalResource.Success(it),
                                    )
                                }
                            }
                        }
                }
        }
    }

    /**
     * The genres of the period on screen, then the lookup of at most 50 of its songs that were
     * never asked. Called only by the Analytics screen, inside its own LaunchedEffect: the lists in
     * Library create this view model too and must not start a lookup, and leaving the screen must
     * stop it. Re-reads the chart every five songs and when done.
     */
    suspend fun loadGenres(
        start: LocalDate,
        end: LocalDate,
    ) {
        val startTime = start.atTime(0, 0)
        val endTime = end.endOfDayInclusive()
        // The previous period's genres must not stay beside this period's numbers, as the other
        // sections go back to loading too.
        _analyticsUIState.update { it.copy(genres = LocalResource.Loading(), genreLookupRemaining = 0) }
        _analyticsUIState.update { it.copy(genres = LocalResource.Success(analyticsRepository.getGenreStats(startTime, endTime))) }
        var sinceRefresh = 0
        // Re-read inside this same coroutine, never a launch of its own: changing the period cancels
        // the screen's effect, and a detached read could land after it and paint the old period.
        analyticsRepository.fillMissingGenres(startTime, endTime) { remaining ->
            _analyticsUIState.update { it.copy(genreLookupRemaining = remaining) }
            sinceRefresh++
            if (sinceRefresh >= GENRE_REFRESH_EVERY || remaining == 0) {
                sinceRefresh = 0
                val stats = analyticsRepository.getGenreStats(startTime, endTime)
                _analyticsUIState.update { it.copy(genres = LocalResource.Success(stats)) }
            }
        }
        _analyticsUIState.update { it.copy(genreLookupRemaining = 0) }
    }

}

data class AnalyticsUiState(
    /** The month or year on the ruler; null until the first load. */
    val period: StatsPeriod? = null,
    /** The day of the first play in the history, where the ruler starts. */
    val firstPlay: LocalDate? = null,
    val periodStart: LocalDate? = null,
    val periodEnd: LocalDate? = null,
    val stats: LocalResource<AnalyticsPeriodStats> = LocalResource.Loading(),
    /** Null when the previous period held nothing — the screen then shows no comparison. */
    val previousStats: AnalyticsPeriodStats? = null,
    /** True while the period is still running, so it is compared with as many days of the last one. */
    val previousIsPartial: Boolean = false,
    /** The songs named by the repeat and new-finds cards, by video id. */
    val periodSongs: Map<String, SongEntity> = emptyMap(),
    val recentlyRecord: LocalResource<List<Pair<PlaybackEventEntity, SongEntity>>> = LocalResource.Loading(),
    val topTracks: LocalResource<List<Pair<TopPlayedTracks, SongEntity>>> = LocalResource.Loading(),
    val topArtists: LocalResource<List<Pair<TopPlayedArtist, ArtistEntity>>> = LocalResource.Loading(),
    val topAlbums: LocalResource<List<Pair<TopPlayedAlbum, AlbumEntity>>> = LocalResource.Loading(),
    /** The calendar year holding the period on screen, for the listening calendar and milestones. */
    val listeningYear: LocalResource<ListeningYear> = LocalResource.Loading(),
    val genres: LocalResource<GenreStats> = LocalResource.Loading(),
    /** Songs of the period still waiting for a genre lookup while the screen is open. */
    val genreLookupRemaining: Int = 0,
) {
    /** The ranges the Analytics pill used to offer; top lists saved with one still name it. */
    enum class DayRange(
        val lengthInDays: Int,
    ) {
        LAST_7_DAYS(7),
        LAST_30_DAYS(30),
        LAST_90_DAYS(90),
        THIS_YEAR(365),
    }
}
