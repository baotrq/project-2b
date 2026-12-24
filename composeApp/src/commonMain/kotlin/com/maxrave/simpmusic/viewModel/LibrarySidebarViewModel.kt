package com.maxrave.simpmusic.viewModel

import androidx.lifecycle.viewModelScope
import com.maxrave.common.LOCAL_PLAYLIST_ID
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.ArtistRepository
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.PodcastRepository
import com.maxrave.domain.utils.isRadioPlaylistId
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock

/**
 * Feeds the Desktop sidebar: everything the user keeps (the three collections, local, saved and
 * YouTube account playlists, saved albums, followed artists, favourite podcasts), what is pinned and
 * in which order, which queue is playing, which sections are folded, and whether the sidebar is.
 */
class LibrarySidebarViewModel(
    private val dataStoreManager: DataStoreManager,
    commonRepository: CommonRepository,
    localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
    albumRepository: AlbumRepository,
    artistRepository: ArtistRepository,
    podcastRepository: PodcastRepository,
) : BaseViewModel() {
    private val refreshes = MutableStateFlow(0)

    // The YouTube account's own playlists are read from the network, so they are kept here and read
    // again only when the sign-in changes or the copy is older than ACCOUNT_REFRESH_MS.
    private val accountPlaylists = MutableStateFlow<List<PlaylistsResult>>(emptyList())
    private var accountReadAt = 0L
    private var accountJob: Job? = null
    private var youTubeLoggedIn = false

    init {
        viewModelScope.launch {
            dataStoreManager.loggedIn.map { it == DataStoreManager.TRUE }.distinctUntilChanged().collect { loggedIn ->
                youTubeLoggedIn = loggedIn
                accountReadAt = 0L
                if (loggedIn) readAccountPlaylists() else accountPlaylists.value = emptyList()
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val localItems =
        refreshes.flatMapLatest {
            combine(
                localPlaylistRepository.observeAllLocalPlaylists(),
                playlistRepository.getLikedPlaylists(),
                albumRepository.getLikedAlbums(),
                artistRepository.getFollowedArtists(),
                podcastRepository.getFavoritePodcasts(),
            ) { local, playlists, albums, artists, podcasts ->
                local.map {
                    LibrarySidebarItem(
                        key = "local_${it.id}",
                        kind = LibrarySidebarKind.PLAYLIST,
                        title = it.title,
                        subtitle = null,
                        trackCount = it.tracks?.size ?: 0,
                        thumbnail = it.thumbnail,
                        addedAt = it.inLibrary,
                        destination = LocalPlaylistDestination(it.id),
                        queueId = LOCAL_PLAYLIST_ID + it.id,
                        youtubeId = it.youtubePlaylistId?.removePrefix("VL"),
                    )
                } +
                    playlists.map {
                        LibrarySidebarItem(
                            key = "playlist_${it.id.removePrefix("VL")}",
                            kind = LibrarySidebarKind.PLAYLIST,
                            title = it.title,
                            subtitle = it.author,
                            thumbnail = it.thumbnails,
                            addedAt = it.favoriteAt ?: it.inLibrary,
                            destination = PlaylistDestination(it.id),
                            queueId = it.id,
                            youtubeId = it.id.removePrefix("VL"),
                        )
                    } +
                    albums.map {
                        LibrarySidebarItem(
                            key = "album_${it.browseId}",
                            kind = LibrarySidebarKind.ALBUM,
                            title = it.title,
                            subtitle = it.artistName?.joinToString(", "),
                            thumbnail = it.thumbnails,
                            addedAt = it.favoriteAt ?: it.inLibrary,
                            destination = AlbumDestination(it.browseId),
                            queueId = it.browseId,
                        )
                    } +
                    artists.map {
                        LibrarySidebarItem(
                            key = "artist_${it.channelId}",
                            kind = LibrarySidebarKind.ARTIST,
                            title = it.name,
                            subtitle = null,
                            thumbnail = it.thumbnails,
                            addedAt = it.followedAt ?: it.inLibrary,
                            destination = ArtistDestination(it.channelId),
                            queueId = null,
                        )
                    } +
                    podcasts.map {
                        LibrarySidebarItem(
                            key = "podcast_${it.podcastId}",
                            kind = LibrarySidebarKind.PODCAST,
                            title = it.title,
                            subtitle = it.authorName,
                            thumbnail = it.thumbnail,
                            addedAt = it.favoriteTime ?: it.inLibrary,
                            destination = PodcastDestination(it.podcastId),
                            queueId = it.podcastId,
                        )
                    }
            }
        }

    val items: StateFlow<List<LibrarySidebarItem>> =
        combine(localItems, accountPlaylists, commonRepository.getLibraryOverview()) { local, account, overview ->
            val collections =
                listOf(
                    Triple(COLLECTION_FAVORITE, LibraryDynamicPlaylistType.Favorite, overview.favorite.count),
                    Triple(COLLECTION_DOWNLOADED, LibraryDynamicPlaylistType.Downloaded, overview.downloaded.count),
                    Triple(COLLECTION_MOST_PLAYED, LibraryDynamicPlaylistType.MostPlayed, overview.mostPlayed.count),
                ).map { (key, type, count) ->
                    LibrarySidebarItem(
                        key = key,
                        kind = LibrarySidebarKind.COLLECTION,
                        title = "",
                        subtitle = null,
                        thumbnail = null,
                        addedAt = null,
                        destination = LibraryDynamicPlaylistDestination(type = type.toStringParams()),
                        queueId = null,
                        trackCount = count,
                        collection = type,
                    )
                }
            // A YouTube playlist already in the library (imported or saved) is listed once, as that copy.
            val known = local.mapNotNull { it.youtubeId }.toSet()
            val live =
                account
                    .filter { it.playlistType() == PlaylistType.Type.YOUTUBE_PLAYLIST && !it.browseId.isRadioPlaylistId() }
                    // Liked Music is Favorite.
                    .filter { it.browseId.removePrefix("VL") != "LM" }
                    .filter { it.browseId.removePrefix("VL") !in known }
                    .distinctBy { it.browseId.removePrefix("VL") }
                    .map {
                        val id = it.browseId.removePrefix("VL")
                        LibrarySidebarItem(
                            key = "youtube_$id",
                            kind = LibrarySidebarKind.PLAYLIST,
                            title = it.title,
                            subtitle = "YouTube Music",
                            thumbnail = it.thumbnails.lastOrNull()?.url,
                            addedAt = null,
                            destination = PlaylistDestination(id, isYourYouTubePlaylist = true),
                            queueId = id,
                            youtubeId = id,
                        )
                    }
            collections + local + live
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Pinned keys in the order they are shown. Unset means the three collections, in this order. */
    val pins: StateFlow<List<String>> =
        dataStoreManager
            .getString(PINS_KEY)
            .map { stored -> stored?.let { s -> s.split('\n').filter { it.isNotBlank() } } ?: DEFAULT_PINS }
            .stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_PINS)

    val closedSections: StateFlow<Set<LibrarySidebarKind>> =
        dataStoreManager
            .getString(CLOSED_SECTIONS_KEY)
            .map { stored ->
                stored
                    ?.split(',')
                    ?.mapNotNull { name -> LibrarySidebarKind.entries.firstOrNull { it.name == name } }
                    ?.toSet()
                    .orEmpty()
            }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    // The id the playing queue was started from, in the same shape LibrarySidebarItem.queueId uses.
    val playingQueueId: StateFlow<String?> =
        mediaPlayerHandler.queueData
            .map { it?.data?.playlistId?.removePrefix("VL") }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val collapsed: StateFlow<Boolean> =
        dataStoreManager
            .getString(COLLAPSED_KEY)
            .map { it == DataStoreManager.TRUE }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun refresh() {
        refreshes.update { it + 1 }
        if (youTubeLoggedIn && Clock.System.now().toEpochMilliseconds() - accountReadAt > ACCOUNT_REFRESH_MS) {
            readAccountPlaylists()
        }
    }

    private fun readAccountPlaylists() {
        if (accountJob?.isActive == true) return
        accountJob =
            viewModelScope.launch {
                val list = runCatching { playlistRepository.getLibraryPlaylist().first() }.getOrNull()
                if (list != null) {
                    accountPlaylists.value = list
                    accountReadAt = Clock.System.now().toEpochMilliseconds()
                } else {
                    Logger.d(TAG, "YouTube account playlists could not be read")
                }
            }
    }

    fun setCollapsed(collapsed: Boolean) {
        viewModelScope.launch {
            dataStoreManager.putString(COLLAPSED_KEY, if (collapsed) DataStoreManager.TRUE else DataStoreManager.FALSE)
        }
    }

    fun togglePin(key: String) {
        val current = pins.value
        savePins(if (key in current) current - key else current + key)
    }

    fun setPinOrder(keys: List<String>) = savePins(keys)

    private fun savePins(keys: List<String>) {
        viewModelScope.launch { dataStoreManager.putString(PINS_KEY, keys.distinct().joinToString("\n")) }
    }

    fun toggleSection(kind: LibrarySidebarKind) {
        val current = closedSections.value
        val next = if (kind in current) current - kind else current + kind
        viewModelScope.launch { dataStoreManager.putString(CLOSED_SECTIONS_KEY, next.joinToString(",") { it.name }) }
    }

    companion object {
        private const val TAG = "LibrarySidebar"
        private const val COLLAPSED_KEY = "desktop_sidebar_collapsed"
        private const val PINS_KEY = "desktop_sidebar_pins"
        private const val CLOSED_SECTIONS_KEY = "desktop_sidebar_closed_sections"
        private const val ACCOUNT_REFRESH_MS = 5 * 60 * 1000L
        const val COLLECTION_FAVORITE = "collection_favorite"
        const val COLLECTION_DOWNLOADED = "collection_downloaded"
        const val COLLECTION_MOST_PLAYED = "collection_most_played"
        private val DEFAULT_PINS = listOf(COLLECTION_FAVORITE, COLLECTION_DOWNLOADED, COLLECTION_MOST_PLAYED)
    }
}

/** The sidebar's sections, in the order they are shown. Unpinned collections sit in Playlists. */
enum class LibrarySidebarKind { COLLECTION, PLAYLIST, ALBUM, ARTIST, PODCAST }

data class LibrarySidebarItem(
    val key: String,
    val kind: LibrarySidebarKind,
    // Empty for a collection, whose name is a string resource the UI resolves.
    val title: String,
    // The playlist's author, the album's artists or the podcast's host; null where the kind says enough.
    val subtitle: String?,
    val thumbnail: String?,
    // Null for what has no date here (collections, live YouTube account playlists): listed last by Recents.
    val addedAt: LocalDateTime?,
    val destination: Any,
    // What the player's queue carries as its playlist id while this item plays; null if it never does.
    val queueId: String?,
    // Local playlists and collections show their size, since they have no author to show instead.
    val trackCount: Int? = null,
    val collection: LibraryDynamicPlaylistType? = null,
    // The YouTube playlist this item is (or was imported from), so the live account list can skip it.
    val youtubeId: String? = null,
)
