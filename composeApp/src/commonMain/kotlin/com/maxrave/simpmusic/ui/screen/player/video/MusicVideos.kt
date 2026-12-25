package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.lifecycle.compose.LifecycleStartEffect
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.domain.data.model.searchResult.videos.VideosResult
import com.maxrave.domain.data.player.LiveStreamRegistry
import com.maxrave.domain.extension.isVideo
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.mediaservice.handler.NowPlayingTrackState
import com.maxrave.domain.mediaservice.musicvideo.MusicVideoPlayer
import com.maxrave.domain.mediaservice.musicvideo.SongVideoMap
import com.maxrave.domain.repository.MusicVideoRepository
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.viewModel.NowPlayingScreenData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The song playing and the music video found for it, if any. */
@Immutable
data class MusicVideoState(
    val songId: String? = null,
    val videoId: String? = null,
)

/**
 * Finds the music video of the song that is playing and runs it, silent, beside the song while a screen
 * asks for it, after Mochy Music (github.com/realidkroo/Mochy-Music, GPL-3.0). The song's own sound never
 * changes; only the picture is the video's.
 *
 * Only for songs: a track that is a video already plays with its own picture.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MusicVideos(
    private val scope: CoroutineScope,
    nowPlaying: StateFlow<NowPlayingTrackState?>,
    private val screen: StateFlow<NowPlayingScreenData>,
    showsVideo: StateFlow<Boolean>,
    private val repository: MusicVideoRepository,
    private val dataStoreManager: DataStoreManager,
    private val player: MusicVideoPlayer?,
) {
    /** False where no second player exists yet (iPhone). */
    val available: Boolean = player != null

    private data class Song(
        val id: String,
        val title: String,
        val artist: String,
        val durationSeconds: Int?,
        val hasPicture: Boolean,
    )

    private val _state = MutableStateFlow(MusicVideoState())
    val state: StateFlow<MusicVideoState> = _state.asStateFlow()

    // Kept true a moment after the last screen goes, so the player turning into the full screen keeps the
    // same picture going.
    private val viewers = MutableStateFlow(0)
    private val watched: StateFlow<Boolean> =
        viewers
            .map { it > 0 }
            .distinctUntilChanged()
            .transformLatest { watching ->
                if (!watching) delay(LINGER_MS)
                emit(watching)
            }.stateIn(scope, SharingStarted.Eagerly, false)

    // The mini player: nothing shows the video, but it is kept loaded for when the player is pulled up.
    private val miniViewers = MutableStateFlow(0)
    private val resting: Flow<Boolean> = miniViewers.map { it > 0 }.distinctUntilChanged()
    private val kept: Flow<Boolean> = combine(watched, resting) { watching, mini -> watching || mini }.distinctUntilChanged()

    /** The song and the video to run beside it now, or null; paired with whether anything shows it. */
    private val wanted: Flow<Pair<MusicVideoState, Boolean>?> =
        combine(_state, watched, resting, showsVideo) { found, watching, mini, video ->
            if ((watching || mini) && video && found.videoId != null) found to watching else null
        }.distinctUntilChanged()

    /** The video whose picture is ready to be shown now, or null. */
    val shown: StateFlow<String?> =
        if (player == null) {
            MutableStateFlow(null)
        } else {
            combine(wanted, player.readyVideoId) { want, ready -> want?.first?.videoId?.takeIf { it == ready } }
                .stateIn(scope, SharingStarted.Eagerly, null)
        }

    private val timings = LinkedHashMap<String, SongVideoMap>()
    private val soundTried = HashSet<String>()

    init {
        if (player != null) {
            scope.launch {
                nowPlaying
                    .map { it?.toSong() }
                    .distinctUntilChanged()
                    .flatMapLatest { song -> if (song == null) flowOf(null to "") else choice(song.id).map { song to it } }
                    .combine(kept) { (song, choice), watching -> Triple(song, choice, watching) }
                    .collectLatest { (song, choice, watching) -> find(song, choice, watching) }
            }
            scope.launch {
                wanted.collectLatest { want ->
                    val songId = want?.first?.songId
                    val videoId = want?.first?.videoId
                    when {
                        songId == null || videoId == null -> player.hide()
                        want.second -> run(player, songId, videoId)
                        else -> {
                            // Loaded, not played, and not listened to for its timing: that waits to be seen.
                            player.show(songId, videoId, timings["$songId>$videoId"])
                            player.rest()
                        }
                    }
                }
            }
        }
    }

    fun addViewer() = viewers.update { it + 1 }

    fun removeViewer() = viewers.update { it - 1 }

    fun addMiniViewer() = miniViewers.update { it + 1 }

    fun removeMiniViewer() = miniViewers.update { it - 1 }

    /** The video picked for a song by hand: its id, [NO_VIDEO], or empty while it is found by itself. */
    fun choice(songId: String): Flow<String> = dataStoreManager.getString(KEY + songId).map { it.orEmpty() }.distinctUntilChanged()

    fun choose(
        songId: String,
        videoId: String,
    ) {
        scope.launch { dataStoreManager.putString(KEY + songId, videoId) }
    }

    suspend fun search(query: String): List<VideosResult> = repository.search(query)

    private fun NowPlayingTrackState.toSong(): Song? {
        val id = mediaItem.mediaId.takeIf { it.isNotEmpty() } ?: return null
        return Song(
            id = id,
            title = songEntity?.title ?: mediaItem.metadata.title.orEmpty(),
            artist = songEntity?.artistName?.joinToString(", ") ?: mediaItem.metadata.artist.orEmpty(),
            durationSeconds = songEntity?.durationSeconds,
            hasPicture = mediaItem.isVideo() || LiveStreamRegistry.isLive(id),
        )
    }

    private suspend fun find(
        song: Song?,
        choice: String,
        watching: Boolean,
    ) {
        if (song == null || song.hasPicture || choice.isNotEmpty()) {
            _state.value = MusicVideoState(song?.id, choice.takeIf { it.isNotEmpty() && it != NO_VIDEO && song?.hasPicture == false })
            return
        }
        if (_state.value.songId != song.id) _state.value = MusicVideoState(song.id)
        if (!watching) return
        delay(SETTLE_MS)
        try {
            _state.value = MusicVideoState(song.id, repository.findVideo(song.id, song.title, listOf(song.artist).filter { it.isNotBlank() }, song.durationSeconds))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Asked again the next time the player is opened.
            Logger.w(TAG, "No video looked up for ${song.id}: ${e.message}")
        }
    }

    // Shown at once from the same second as the song, then moved to where the song really is in it.
    private suspend fun run(
        player: MusicVideoPlayer,
        songId: String,
        videoId: String,
    ) {
        val key = "$songId>$videoId"
        player.show(songId, videoId, timings[key])
        if (songId == videoId || (timings[key] != null && key in soundTried)) return
        fun use(map: SongVideoMap) {
            Logger.i(TAG, "$songId in $videoId: $map")
            timings[key] = map
            if (timings.size > KEPT) timings.remove(timings.keys.first())
            player.show(songId, videoId, map)
        }
        if (key !in soundTried) {
            // The start first, so the picture is right within seconds; then the whole, for what comes later.
            val start = player.matchBySound(songId, videoId, start = true)
            if (start != null) use(start)
            val whole = player.matchBySound(songId, videoId, start = false)
            if (whole != null) use(whole)
            // Marked once it has an answer: skipped halfway, it is listened to again next time.
            soundTried += key
            if (start != null || whole != null) return
        }
        // Not the same recording: the captions still say roughly where each line is sung. Only then, since a
        // chorus sung three times is easily taken for another.
        screen
            .map { it.lyricsData?.takeIf { shown -> shown.videoId == songId }?.lyrics }
            .distinctUntilChanged()
            .collectLatest { lyrics ->
                val map = lyrics?.let { captions(videoId, it) }
                if (map != null) use(map) else Logger.i(TAG, "$songId in $videoId: no timing found")
            }
    }

    private suspend fun captions(
        videoId: String,
        lyrics: Lyrics,
    ): SongVideoMap? =
        try {
            repository.matchByCaptions(videoId, lyrics)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(TAG, "Captions of $videoId: ${e.message}")
            null
        }

    companion object {
        const val NO_VIDEO = "none"
        private const val TAG = "MusicVideo"
        private const val KEY = "music_video_song_"
        private const val KEPT = 100

        // Skipping through songs looks nothing up.
        private const val SETTLE_MS = 500L
        private const val LINGER_MS = 1_500L
    }
}

/** Has [videos] find and run the song's video while this is on screen. */
@Composable
internal fun WatchMusicVideo(
    videos: MusicVideos,
    enabled: Boolean = true,
) {
    LifecycleStartEffect(videos, enabled) {
        if (enabled) videos.addViewer()
        onStopOrDispose { if (enabled) videos.removeViewer() }
    }
}

/** Has [videos] keep the song's video loaded while the mini player is on screen, ready to be pulled up. */
@Composable
internal fun KeepMusicVideoReady(
    videos: MusicVideos,
    enabled: Boolean,
) {
    LifecycleStartEffect(videos, enabled) {
        if (enabled) videos.addMiniViewer()
        onStopOrDispose { if (enabled) videos.removeMiniViewer() }
    }
}
