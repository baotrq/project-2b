package com.maxrave.simpmusic.viewModel

import org.koin.core.component.inject
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.maxrave.domain.repository.LocalPlaylistRepository
import androidx.lifecycle.viewModelScope
import com.maxrave.domain.data.model.importdata.ImportLink
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.domain.data.model.importdata.ImportSource
import com.maxrave.domain.data.model.importdata.PlaylistImportProgress
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.PlaylistImportRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.utils.isRadioPlaylistId
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Key that tells two sources apart across services. */
val ImportSource.key: String get() = "${service.name}:$id"

data class ImportPlaylistUiState(
    val link: String = "",
    /** What the link box holds, once recognised; null while empty or not a playlist link. */
    val linkSource: ImportSource? = null,
    val linkInvalid: Boolean = false,
    val preview: ImportSource? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val spotifyLoggedIn: Boolean = false,
    val spotifyLibrary: List<ImportSource>? = null,
    val spotifyLoading: Boolean = false,
    val spotifyError: String? = null,
    val appleLoggedIn: Boolean = false,
    val appleLibrary: List<ImportSource>? = null,
    val appleLoading: Boolean = false,
    val appleError: String? = null,
    val youTubeLoggedIn: Boolean = false,
    val youTubeLibrary: List<ImportSource>? = null,
    val youTubeLoading: Boolean = false,
    /** YouTube's own Liked Music cover, for its row; null until the account list is read. */
    val youTubeLikedCover: String? = null,
    val selected: Set<String> = emptySet(),
)

/** One import run over one or more playlists. */
data class ImportRun(
    val index: Int,
    val count: Int,
    val currentTitle: String,
    val progress: PlaylistImportProgress,
    val results: List<ImportRunResult> = emptyList(),
    val finished: Boolean = false,
)

data class ImportRunResult(
    val title: String,
    val outcome: PlaylistImportProgress,
)

/** Where a local playlist came from, shown as a label on the Playlists page. */
enum class PlaylistOrigin { SPOTIFY, APPLE_MUSIC, YOUTUBE, LOCAL }

data class LibraryPlaylistRow(
    val id: Long,
    val title: String,
    val thumbnail: String?,
    val songCount: Int,
    val origin: PlaylistOrigin,
    /** The [ImportSource.key] of the playlist it came from, used to tell which account playlists are imported. */
    val sourceKey: String?,
    /** Its songs were also liked into Favorites. */
    val inFavorites: Boolean = false,
)

class ImportPlaylistViewModel(
    private val importRepository: PlaylistImportRepository,
    private val playlistRepository: PlaylistRepository,
    private val dataStoreManager: DataStoreManager,
) : BaseViewModel() {
    private val _uiState = MutableStateFlow(ImportPlaylistUiState())
    val uiState: StateFlow<ImportPlaylistUiState> = _uiState.asStateFlow()

    private val _run = MutableStateFlow<ImportRun?>(null)
    val run: StateFlow<ImportRun?> = _run.asStateFlow()

    private val localPlaylistRepository: LocalPlaylistRepository by inject()

    /** Every local playlist, newest first, labelled by where it came from; null until first read. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val localPlaylists: StateFlow<List<LibraryPlaylistRow>?> =
        // The import's origin record lands after the playlist row, so re-read on either.
        combine(localPlaylistRepository.observeAllLocalPlaylists(), importRepository.importChanges()) { list, _ -> list }
            .mapLatest { list ->
                list.sortedByDescending { it.inLibrary }.map { entity ->
                    val source = importRepository.sourceOf(entity.id)
                    LibraryPlaylistRow(
                        id = entity.id,
                        title = entity.title,
                        thumbnail = entity.thumbnail?.takeIf { it.isNotBlank() },
                        songCount = entity.tracks?.size ?: 0,
                        origin =
                            when {
                                source?.service == ImportService.SPOTIFY -> PlaylistOrigin.SPOTIFY
                                source?.service == ImportService.APPLE_MUSIC -> PlaylistOrigin.APPLE_MUSIC
                                entity.youtubePlaylistId != null -> PlaylistOrigin.YOUTUBE
                                else -> PlaylistOrigin.LOCAL
                            },
                        sourceKey =
                            (source ?: entity.youtubePlaylistId?.let { ImportSource(ImportService.YOUTUBE, it.removePrefix("VL")) })?.key,
                        inFavorites = source?.isLikedSongs == true,
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private var previewJob: Job? = null
    private var runJob: Job? = null

    init {
        viewModelScope.launch {
            dataStoreManager.spdc.map { it.isNotEmpty() }.distinctUntilChanged().collect { loggedIn ->
                _uiState.update { it.copy(spotifyLoggedIn = loggedIn, spotifyLibrary = if (loggedIn) it.spotifyLibrary else null) }
                if (loggedIn) loadSpotifyLibrary()
            }
        }
        viewModelScope.launch {
            importRepository.appleMusicSignedIn.collect { loggedIn ->
                _uiState.update { it.copy(appleLoggedIn = loggedIn, appleLibrary = if (loggedIn) it.appleLibrary else null, appleError = null) }
                if (loggedIn) loadAppleLibrary()
            }
        }
        viewModelScope.launch {
            dataStoreManager.loggedIn.map { it == DataStoreManager.TRUE }.distinctUntilChanged().collect { loggedIn ->
                _uiState.update { it.copy(youTubeLoggedIn = loggedIn, youTubeLibrary = if (loggedIn) it.youTubeLibrary else null) }
                if (loggedIn) loadYouTubeLibrary()
            }
        }
    }

    fun setLink(text: String) {
        val source = ImportLink.parse(text)
        _uiState.update {
            it.copy(
                link = text,
                linkSource = source,
                linkInvalid = text.isNotBlank() && source == null,
                preview = if (source?.key == it.preview?.key) it.preview else null,
                previewError = null,
            )
        }
        previewJob?.cancel()
        if (source == null || source.key == _uiState.value.preview?.key) return
        previewJob =
            viewModelScope.launch {
                // Wait for typing to stop before asking the network.
                delay(400)
                _uiState.update { it.copy(previewLoading = true) }
                importRepository
                    .preview(source)
                    .onSuccess { preview -> _uiState.update { it.copy(preview = preview, previewLoading = false) } }
                    .onFailure { e -> _uiState.update { it.copy(previewError = e.message, previewLoading = false) } }
            }
    }

    fun loadSpotifyLibrary() {
        if (_uiState.value.spotifyLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(spotifyLoading = true, spotifyError = null) }
            importRepository
                .spotifyLibrary()
                .onSuccess { list -> _uiState.update { it.copy(spotifyLibrary = list, spotifyLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(spotifyError = e.message, spotifyLoading = false) } }
        }
    }

    fun loadAppleLibrary() {
        if (_uiState.value.appleLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(appleLoading = true, appleError = null) }
            importRepository
                .appleMusicLibrary()
                .onSuccess { list -> _uiState.update { it.copy(appleLibrary = list, appleLoading = false) } }
                .onFailure { e -> _uiState.update { it.copy(appleError = e.message, appleLoading = false) } }
        }
    }

    fun signOutAppleMusic() {
        viewModelScope.launch {
            importRepository.signOutAppleMusic()
            // What was ticked belonged to that library.
            _uiState.update { state -> state.copy(selected = state.selected.filterNot { it.startsWith(ImportService.APPLE_MUSIC.name) }.toSet()) }
        }
    }

    fun loadYouTubeLibrary() {
        if (_uiState.value.youTubeLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(youTubeLoading = true) }
            val account = runCatching { playlistRepository.getLibraryPlaylist().first() }.getOrNull().orEmpty()
            val likedCover = account.firstOrNull { it.browseId.removePrefix("VL") == "LM" }?.thumbnails?.lastOrNull()?.url
            val list =
                account
                    .filter { it.playlistType() == PlaylistType.Type.YOUTUBE_PLAYLIST && !it.browseId.isRadioPlaylistId() }
                    // Liked Music goes to Favorites, not to a playlist.
                    .filter { it.browseId.removePrefix("VL") != "LM" }
                    .map {
                        ImportSource(
                            service = ImportService.YOUTUBE,
                            id = it.browseId.removePrefix("VL"),
                            title = it.title,
                            thumbnail = it.thumbnails.lastOrNull()?.url,
                            owner = it.author.takeIf { a -> a.isNotBlank() },
                            trackCount = it.itemCount.filter { c -> c.isDigit() }.toIntOrNull(),
                        )
                    }.distinctBy { it.key }
            _uiState.update { it.copy(youTubeLibrary = list, youTubeLoading = false, youTubeLikedCover = likedCover) }
        }
    }

    fun toggle(source: ImportSource) {
        _uiState.update {
            it.copy(selected = if (source.key in it.selected) it.selected - source.key else it.selected + source.key)
        }
    }

    /** Ticks exactly [sources]. */
    fun select(sources: List<ImportSource>) {
        _uiState.update { it.copy(selected = sources.map { source -> source.key }.toSet()) }
    }

    fun importLink() {
        val state = _uiState.value
        val source = state.preview ?: state.linkSource ?: return
        start(listOf(source))
    }

    fun importSelected() {
        val state = _uiState.value
        val all = state.spotifyLibrary.orEmpty() + state.appleLibrary.orEmpty() + state.youTubeLibrary.orEmpty()
        val chosen = all.filter { it.key in state.selected }
        if (chosen.isNotEmpty()) start(chosen)
    }


    private fun start(sources: List<ImportSource>) {
        if (runJob?.isActive == true) return
        runJob =
            viewModelScope.launch {
                val results = mutableListOf<ImportRunResult>()
                sources.forEachIndexed { index, source ->
                    val title = source.title.ifBlank { source.id }
                    var last: PlaylistImportProgress = PlaylistImportProgress.Reading
                    _run.value = ImportRun(index, sources.size, title, last, results.toList())
                    importRepository.import(source).collect { progress ->
                        last = progress
                        _run.value = ImportRun(index, sources.size, title, progress, results.toList())
                    }
                    results += ImportRunResult((last as? PlaylistImportProgress.Done)?.title?.ifBlank { null } ?: title, last)
                }
                _run.value = ImportRun(sources.size - 1, sources.size, "", PlaylistImportProgress.Reading, results.toList(), finished = true)
                _uiState.update { it.copy(selected = emptySet()) }
            }
    }

    /** Closes the result dialog; a run still going is stopped. */
    fun dismissRun() {
        runJob?.cancel()
        runJob = null
        _run.value = null
    }
}
