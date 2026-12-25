package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.common.SELECTED_LANGUAGE
import com.maxrave.domain.data.entities.SearchHistory
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.albums.AlbumsResult
import com.maxrave.domain.data.model.searchResult.artists.ArtistsResult
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.model.searchResult.songs.SongsResult
import com.maxrave.domain.data.model.mood.Mood
import com.maxrave.domain.data.model.searchResult.videos.VideosResult
import com.maxrave.domain.data.type.SearchResultType
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.HomeRepository
import com.maxrave.domain.repository.SearchRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.toQueryList
import com.maxrave.logger.LogLevel
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.extension.normalizeNfd
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.albums
import simpmusic.composeapp.generated.resources.all
import simpmusic.composeapp.generated.resources.artists
import simpmusic.composeapp.generated.resources.playlists
import simpmusic.composeapp.generated.resources.podcasts
import simpmusic.composeapp.generated.resources.songs
import simpmusic.composeapp.generated.resources.videos

// State cho tìm kiếm
data class SearchScreenState(
    val searchType: SearchType = SearchType.ALL,
    val overview: SearchOverview = SearchOverview(),
    val searchSongsResult: List<SongsResult> = emptyList(),
    val searchVideosResult: List<VideosResult> = emptyList(),
    val searchAlbumsResult: List<AlbumsResult> = emptyList(),
    val searchArtistsResult: List<ArtistsResult> = emptyList(),
    val searchPlaylistsResult: List<PlaylistsResult> = emptyList(),
    val searchPodcastsResult: List<PlaylistsResult> = emptyList(),
    val suggestQueries: List<String> = emptyList(),
    val suggestYTItems: List<SearchResultType> = emptyList(),
)

/** The All tab: YouTube's own top result, then the first few of each kind, without that result again. */
data class SearchOverview(
    val top: SearchResultType? = null,
    val songs: List<SongsResult> = emptyList(),
    val videos: List<VideosResult> = emptyList(),
    val artists: List<ArtistsResult> = emptyList(),
    val albums: List<AlbumsResult> = emptyList(),
    val playlists: List<PlaylistsResult> = emptyList(),
) {
    /** Each kind that has results, under the tab that lists all of it. */
    val sections: List<Pair<SearchType, List<SearchResultType>>>
        get() =
            listOf(
                SearchType.SONGS to songs,
                SearchType.VIDEOS to videos,
                SearchType.ARTISTS to artists,
                SearchType.ALBUMS to albums,
                SearchType.PLAYLISTS to playlists,
            ).filter { it.second.isNotEmpty() }

    val isEmpty: Boolean get() = top == null && sections.isEmpty()
}

// Loại tìm kiếm
enum class SearchType {
    ALL,
    SONGS,
    VIDEOS,
    ARTISTS,
    ALBUMS,
    PLAYLISTS,
    PODCASTS,
}

fun SearchType.toStringRes(): StringResource =
    when (this) {
        SearchType.ALL -> Res.string.all
        SearchType.SONGS -> Res.string.songs
        SearchType.VIDEOS -> Res.string.videos
        SearchType.ALBUMS -> Res.string.albums
        SearchType.ARTISTS -> Res.string.artists
        SearchType.PLAYLISTS -> Res.string.playlists
        SearchType.PODCASTS -> Res.string.podcasts
    }

// UI state cho tìm kiếm
sealed class SearchScreenUIState {
    object Empty : SearchScreenUIState()

    object Loading : SearchScreenUIState()

    object Success : SearchScreenUIState()

    object Error : SearchScreenUIState()
}

class SearchViewModel(
    private val dataStoreManager: DataStoreManager,
    private val searchRepository: SearchRepository,
    private val homeRepository: HomeRepository,
    private val songRepository: SongRepository,
) : BaseViewModel() {
    /**
     * Fork: the songs played most recently, newest first, for the row at the top of the search
     * landing — YouTube Music shows the same row there. Re-read each time the landing shows.
     */
    private val _recentSongs: MutableStateFlow<List<SongEntity>> = MutableStateFlow(emptyList())
    val recentSongs: StateFlow<List<SongEntity>> get() = _recentSongs.asStateFlow()

    fun loadRecentSongs() {
        viewModelScope.launch {
            _recentSongs.value = runCatching { songRepository.getRecentSong(RECENT_SONG_COUNT, 0) }.getOrDefault(emptyList())
        }
    }

    private val _searchScreenUIState = MutableStateFlow<SearchScreenUIState>(SearchScreenUIState.Empty)
    val searchScreenUIState: StateFlow<SearchScreenUIState> get() = _searchScreenUIState.asStateFlow()

    private val _searchScreenState = MutableStateFlow(SearchScreenState())
    val searchScreenState: StateFlow<SearchScreenState> get() = _searchScreenState.asStateFlow()

    private val _searchHistory: MutableStateFlow<List<String>> = MutableStateFlow(emptyList())
    val searchHistory: StateFlow<List<String>> get() = _searchHistory.asStateFlow()

    /** Browse categories shown on the empty search screen, the way YouTube Music itself does. */
    private val _moodAndGenres: MutableStateFlow<Mood?> = MutableStateFlow(null)
    val moodAndGenres: StateFlow<Mood?> get() = _moodAndGenres.asStateFlow()

    /** Cover art per category params, filled in as tiles scroll into view. */
    private val _moodArtwork: MutableStateFlow<Map<String, String>> = MutableStateFlow(emptyMap())
    val moodArtwork: StateFlow<Map<String, String>> get() = _moodArtwork.asStateFlow()

    private val requestedArtwork = mutableSetOf<String>()

    var regionCode: String? = null
    var language: String? = null

    init {
        regionCode = runBlocking { dataStoreManager.location.first() }
        language = runBlocking { dataStoreManager.getString(SELECTED_LANGUAGE).first() }
        getSearchHistory()
        getMoodAndGenres()
    }

    /**
     * Fetched once for the app's lifetime — this ViewModel is a Koin `single`, and the category
     * list changes about as often as YouTube ships a new mood, so re-fetching on every visit to
     * the search tab would be pure waste.
     */
    private fun getMoodAndGenres() {
        if (_moodAndGenres.value != null) return
        viewModelScope.launch {
            homeRepository.getMoodAndMomentsData().collect { resource ->
                if (resource is Resource.Success) {
                    _moodAndGenres.value = resource.data
                }
            }
        }
    }

    /**
     * Resolve the cover for one category. Called from the tile itself, so only categories the user
     * actually scrolls to cost a request — [requestedArtwork] keeps a tile scrolling in and out of
     * view from firing it again.
     */
    fun loadMoodArtwork(params: String) {
        if (!requestedArtwork.add(params)) return
        viewModelScope.launch {
            homeRepository.getMoodCategoryArtwork(params).collect { url ->
                if (url != null) {
                    _moodArtwork.update { it + (params to url) }
                }
            }
        }
    }

    private fun getSearchHistory() {
        viewModelScope.launch {
            searchRepository.getSearchHistory().collect { values ->
                if (values.isNotEmpty()) {
                    values.toQueryList().reversed().let { list ->
                        _searchHistory.value = list
                        log("Search history updated: $list")
                    }
                } else {
                    _searchHistory.value = emptyList()
                    log("Search history is empty")
                }
            }
        }
    }

    fun insertSearchHistory(query: String) {
        viewModelScope.launch {
            searchRepository.insertSearchHistory(SearchHistory(query = query)).collectLatest {
                Logger.d(tag, "Inserted search history: $query, $it")
                getSearchHistory()
            }
        }
    }

    fun deleteSearchHistory() {
        viewModelScope.launch {
            searchRepository.deleteSearchHistory()
            delay(1000)
            getSearchHistory()
        }
    }

    /**
     * The All tab. Everything is asked at once and only first pages are read, so it answers about as
     * fast as one tab; a kind that fails is left out, and only all of them failing is an error.
     */
    private fun searchAll(query: String) {
        startSearch(SearchType.ALL) {
            val top = async { searchRepository.getSearchTopResult(query) }
            val songs = async { searchRepository.getSearchDataSong(query, morePages = 0).first() }
            val videos = async { searchRepository.getSearchDataVideo(query, morePages = 0).first() }
            val artists = async { searchRepository.getSearchDataArtist(query, morePages = 0).first() }
            val albums = async { searchRepository.getSearchDataAlbum(query, morePages = 0).first() }
            val playlists = async { searchRepository.getSearchDataPlaylist(query, morePages = 0).first() }
            val results = listOf(songs, videos, artists, albums, playlists).awaitAll()
            val pick = top.await()
            if (pick == null && results.all { it is Resource.Error }) {
                _searchScreenUIState.value = SearchScreenUIState.Error
                return@startSearch
            }
            val overview =
                searchOverview(
                    top = pick,
                    songs = songs.await().data.orEmpty(),
                    videos = videos.await().data.orEmpty(),
                    artists = artists.await().data.orEmpty(),
                    albums = albums.await().data.orEmpty(),
                    playlists = playlists.await().data.orEmpty(),
                )
            _searchScreenState.update { it.copy(overview = overview) }
            found(SearchType.ALL, query)
        }
    }

    private fun searchSongs(query: String) {
        startSearch(SearchType.SONGS) {
            searchRepository.getSearchDataSong(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        _searchScreenState.update { it.copy(searchSongsResult = values.data.orEmpty()) }
                        found(SearchType.SONGS, query)
                    }
                    is Resource.Error -> _searchScreenUIState.value = SearchScreenUIState.Error
                }
            }
        }
    }

    private fun searchVideos(query: String) {
        startSearch(SearchType.VIDEOS) {
            searchRepository.getSearchDataVideo(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        _searchScreenState.update { it.copy(searchVideosResult = values.data.orEmpty()) }
                        found(SearchType.VIDEOS, query)
                    }
                    is Resource.Error -> _searchScreenUIState.value = SearchScreenUIState.Error
                }
            }
        }
    }

    fun suggestQuery(query: String) {
        viewModelScope.launch {
            searchRepository.getSuggestQuery(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        values.data?.let { suggestData ->
                            _searchScreenState.update { state ->
                                state.copy(
                                    suggestQueries = suggestData.queries,
                                    suggestYTItems = suggestData.recommendedItems,
                                )
                            }
                        }
                    }

                    is Resource.Error -> {
                        // Không cần xử lý lỗi đặc biệt cho gợi ý
                        log("Error fetching suggest queries: ${values.message}", LogLevel.ERROR)
                    }
                }
            }
        }
    }

    private fun searchAlbums(query: String) {
        startSearch(SearchType.ALBUMS) {
            searchRepository.getSearchDataAlbum(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        values.data?.let { albumsList ->
                            _searchScreenState.update { state ->
                                state.copy(
                                    searchAlbumsResult = albumsList,
                                )
                            }
                        }
                        found(SearchType.ALBUMS, query)
                    }

                    is Resource.Error -> {
                        _searchScreenUIState.value = SearchScreenUIState.Error
                    }
                }
            }
        }
    }

    private fun searchPodcast(query: String) {
        startSearch(SearchType.PODCASTS) {
            searchRepository.getSearchDataPodcast(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        values.data?.let { podcastList ->
                            _searchScreenState.update { state ->
                                state.copy(
                                    searchPodcastsResult = podcastList,
                                )
                            }
                        }
                        found(SearchType.PODCASTS, query)
                    }

                    is Resource.Error -> {
                        _searchScreenUIState.value = SearchScreenUIState.Error
                    }
                }
            }
        }
    }

    private fun searchArtists(query: String) {
        startSearch(SearchType.ARTISTS) {
            searchRepository.getSearchDataArtist(query).collect { values ->
                when (values) {
                    is Resource.Success -> {
                        values.data?.let { artistsList ->
                            _searchScreenState.update { state ->
                                state.copy(
                                    searchArtistsResult = artistsList,
                                )
                            }
                        }
                        found(SearchType.ARTISTS, query)
                    }

                    is Resource.Error -> {
                        _searchScreenUIState.value = SearchScreenUIState.Error
                    }
                }
            }
        }
    }

    /** YouTube's own (featured) playlists first, then community ones. */
    private fun searchPlaylists(query: String) {
        startSearch(SearchType.PLAYLISTS) {
            val featured = async { searchRepository.getSearchDataFeaturedPlaylist(query).first() }
            val community = async { searchRepository.getSearchDataPlaylist(query).first() }
            val featuredResult = featured.await()
            val communityResult = community.await()
            if (featuredResult is Resource.Error && communityResult is Resource.Error) {
                _searchScreenUIState.value = SearchScreenUIState.Error
                return@startSearch
            }
            _searchScreenState.update { state ->
                state.copy(
                    searchPlaylistsResult =
                        (featuredResult.data.orEmpty() + communityResult.data.orEmpty()).distinctBy { it.browseId },
                )
            }
            found(SearchType.PLAYLISTS, query)
        }
    }

    /** The query each tab's results belong to, so going back to a tab does not search again. */
    private val loadedQuery = mutableMapOf<SearchType, String>()
    private var searchJob: Job? = null

    /** One search at a time: a slower one for a tab already left must not change what is on screen. */
    private fun startSearch(
        type: SearchType,
        search: suspend CoroutineScope.() -> Unit,
    ) {
        searchJob?.cancel()
        loadedQuery.remove(type)
        setSearchType(type)
        _searchScreenUIState.value = SearchScreenUIState.Loading
        searchJob = viewModelScope.launch(block = search)
    }

    private fun found(
        type: SearchType,
        query: String,
    ) {
        loadedQuery[type] = query
        _searchScreenUIState.value = SearchScreenUIState.Success
    }

    /** Shows a results tab, searching it the first time it is opened for [query]. */
    fun openResultsTab(
        type: SearchType,
        query: String,
    ) {
        setSearchType(type)
        if (query.isBlank()) return
        if (loadedQuery[type] == query) {
            searchJob?.cancel()
            _searchScreenUIState.value = SearchScreenUIState.Success
            return
        }
        search(query, type)
    }

    /** Searches [query] for one tab, whether or not that tab already holds it. A new search starts on All. */
    fun search(
        query: String,
        type: SearchType = SearchType.ALL,
    ) {
        when (type) {
            SearchType.ALL -> searchAll(query)
            SearchType.SONGS -> searchSongs(query)
            SearchType.VIDEOS -> searchVideos(query)
            SearchType.ARTISTS -> searchArtists(query)
            SearchType.ALBUMS -> searchAlbums(query)
            SearchType.PLAYLISTS -> searchPlaylists(query)
            SearchType.PODCASTS -> searchPodcast(query)
        }
    }

    fun setSearchType(searchType: SearchType) {
        _searchScreenState.update { state ->
            state.copy(searchType = searchType)
        }
    }
}
// How many recently played songs the search landing offers.
private const val RECENT_SONG_COUNT = 15

// How many of each kind the All tab lists before its tab takes over.
private const val OVERVIEW_TRACKS = 4
private const val OVERVIEW_OTHERS = 3

/** Without a card from YouTube the best song (or video) stands in, and nothing is listed twice. */
internal fun searchOverview(
    top: SearchResultType?,
    songs: List<SongsResult>,
    videos: List<VideosResult>,
    artists: List<ArtistsResult>,
    albums: List<AlbumsResult>,
    playlists: List<PlaylistsResult>,
): SearchOverview {
    val card = top ?: songs.firstOrNull() ?: videos.firstOrNull() ?: artists.firstOrNull() ?: albums.firstOrNull() ?: playlists.firstOrNull()
    val shown = card?.resultId()
    return SearchOverview(
        top = card,
        songs = songs.filter { it.resultId() != shown }.take(OVERVIEW_TRACKS),
        videos = videos.filter { it.resultId() != shown }.take(OVERVIEW_TRACKS),
        artists = artists.filter { it.resultId() != shown }.take(OVERVIEW_OTHERS),
        albums = albums.filter { it.resultId() != shown }.take(OVERVIEW_OTHERS),
        playlists = playlists.filter { it.resultId() != shown }.take(OVERVIEW_OTHERS),
    )
}

internal fun SearchResultType.resultId(): String? =
    when (this) {
        is SongsResult -> videoId
        is VideosResult -> videoId
        is ArtistsResult -> browseId
        is AlbumsResult -> browseId
        is PlaylistsResult -> browseId.removePrefix("VL")
        else -> null
    }
